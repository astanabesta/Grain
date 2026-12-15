package dev.grain.photo;

import android.annotation.SuppressLint;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.media.MediaRecorder;
import android.media.audiofx.AutomaticGainControl;
import android.media.audiofx.NoiseSuppressor;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import android.view.Surface;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Records one clip: the GPU viewfinder draws every camera frame into this recorder's encoder
 * surface (so the film look is baked into the file), a hardware encoder turns those frames into
 * H.264 or HEVC, and the microphone is encoded to AAC and muxed alongside.
 *
 * <p>Everything runs on two threads: a pump thread that drains both encoders and writes the MP4,
 * and a microphone thread that only reads PCM and hands it over. Nothing here touches the UI.
 *
 * <p>The clip clock starts with the first picture frame. Picture timestamps come from the moment
 * a frame is drawn into the encoder; sound is stamped on the same clock, so the two tracks line up
 * without any drift correction.
 */
final class VideoRecorder {
  private static final String TAG = "GrainVideo";
  static final int SAMPLE_RATE = 48000;
  /** How long the pump waits for the encoders to flush after a stop before saving what it has. */
  private static final long FINISH_TIMEOUT_MS = 4000;

  /** A finished clip. */
  static final class Clip {
    final File file;
    final long durationMs;
    final long frames;
    final int width, height;
    /** True when no sound track made it into the file (microphone off, denied or unavailable). */
    final boolean muted;
    /** True when the clip stopped by itself at the clip limit. */
    final boolean hitLimit;
    /** The codec the phone actually encoded with, and whether it differed from the setting. */
    final String codec;
    final boolean codecFallback;
    /** True when 4K was asked for but the phone's encoder only took 1080p. */
    final boolean sizeFallback;
    /** Microphone channels in the file (0 when the clip is muted). */
    final int audioChannels;
    final long sizeBytes;

    Clip(
        File file,
        long durationMs,
        long frames,
        int width,
        int height,
        boolean muted,
        boolean hitLimit,
        String codec,
        boolean codecFallback,
        boolean sizeFallback,
        int audioChannels,
        long sizeBytes) {
      this.file = file;
      this.durationMs = durationMs;
      this.frames = frames;
      this.width = width;
      this.height = height;
      this.muted = muted;
      this.hitLimit = hitLimit;
      this.codec = codec;
      this.codecFallback = codecFallback;
      this.sizeFallback = sizeFallback;
      this.audioChannels = audioChannels;
      this.sizeBytes = sizeBytes;
    }
  }

  interface Listener {
    /** The clip is complete and saved at {@link Clip#file}. Called on the main thread. */
    void onClipSaved(Clip clip);

    /** Nothing usable was written; the partial file is gone. Called on the main thread. */
    void onClipFailed(String reason);

    /** The clip reached its limit: stop and save it now. Called on the main thread. */
    default void onClipLimit() {}
  }

  private static final class AudioChunk {
    final byte[] bytes;
    final long ptsUs;

    AudioChunk(byte[] bytes, long ptsUs) {
      this.bytes = bytes;
      this.ptsUs = ptsUs;
    }
  }

  private static final class Sample {
    final int track;
    final byte[] bytes;
    final int flags;
    final long ptsUs;

    Sample(int track, byte[] bytes, int flags, long ptsUs) {
      this.track = track;
      this.bytes = bytes;
      this.flags = flags;
      this.ptsUs = ptsUs;
    }
  }

  private final Handler main = new Handler(Looper.getMainLooper());
  private final Listener listener;
  private VideoSettings settings;
  private final File output;
  private final boolean sideways;
  /** The camera stream the frames are drawn from (sensor orientation); 0 when it is not known. */
  private final int streamWidth, streamHeight;

  private int width, height;
  /** The frame the clip was asked for, before the encoder had its say. */
  private int wantedWidth, wantedHeight;

  /** 0 = the full frame, 1 = the UHD frame for the shape, 2 = 1080p. */
  private int attempt;

  /** The chosen codec would not take the full frame: the other one is tried first. */
  private boolean codecSwapped;
  /** Sound was asked for (microphone on and permission granted). */
  private final boolean wantSound;
  private final long limitMs;
  /** Sound is actually being captured. */
  private volatile boolean sound;
  private volatile String codec;
  private volatile boolean codecFallback;
  private boolean sizeFallback;

  private HandlerThread thread;
  private MediaCodec videoEncoder, audioEncoder;
  private MediaMuxer muxer;
  private Surface inputSurface;
  private AudioRecord audioRecord;
  private NoiseSuppressor suppressor;
  private AutomaticGainControl gainControl;
  private int audioChannels = 1;
  private Thread audioThread;
  private final AtomicBoolean audioStop = new AtomicBoolean();
  private final ConcurrentLinkedDeque<AudioChunk> audioQueue = new ConcurrentLinkedDeque<>();
  private volatile boolean audioInputDone;

  private int videoTrack = -1, audioTrack = -1;
  private boolean muxerStarted;
  private long audioSamples;
  private final List<Sample> pending = new ArrayList<>();
  private final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
  private volatile long videoStartNanos;
  private long firstVideoPtsUs = -1;
  private long lastVideoPtsUs = -1, lastAudioInPtsUs = -1, lastAudioOutPtsUs = -1;
  private volatile long frames;
  private volatile boolean stopRequested, videoEos, audioEos, audioEosQueued, videoEosSignalled;
  private volatile boolean hitLimit;
  private volatile boolean failed;
  private volatile String failure;

  private final Runnable limitRunnable = this::limitReached;

  private void limitReached() {
    if (stopRequested) return;
    hitLimit = true;
    // the host takes the picture away from the encoder first, then calls stop()
    listener.onClipLimit();
    // ...and if it did not, stop here so a clip can never run past its limit
    main.postDelayed(this::stop, 1500);
  }

  VideoRecorder(
      VideoSettings settings, boolean sideways, boolean wantSound, File output, Listener listener) {
    this(settings, sideways, wantSound, output, listener, 0, 0);
  }

  /**
   * @param streamWidth the camera stream the frames are drawn from, in the sensor's orientation
   * @param streamHeight the same, height first; 0 when the stream is not known
   */
  VideoRecorder(
      VideoSettings settings,
      boolean sideways,
      boolean wantSound,
      File output,
      Listener listener,
      int streamWidth,
      int streamHeight) {
    this.settings = settings;
    this.sideways = sideways;
    this.wantSound = wantSound;
    this.output = output;
    this.listener = listener;
    this.streamWidth = streamWidth;
    this.streamHeight = streamHeight;
    this.limitMs = settings.clipLimitSeconds() * 1000L;
    this.codec = settings.hevc() ? "HEVC" : "H.264";
  }

  /**
   * Opens the encoders and the output file and starts the pump; the returned surface is what the
   * viewfinder must draw each frame into. Returns null when the recorder could not start, after
   * reporting the reason through the listener.
   */
  Surface start() {
    int[] size = frameForAttempt();
    if (attempt == 0) {
      wantedWidth = size[0];
      wantedHeight = size[1];
    }
    width = size[0];
    height = size[1];
    try {
      videoEncoder = openVideoEncoder(); // also creates inputSurface
      muxer = new MediaMuxer(output.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
    } catch (Throwable t) {
      Log.w(TAG, "could not start the video encoder", t);
      if (nextAttempt()) {
        release();
        return start();
      }
      failNow("This phone could not start the " + codec + " encoder: " + describe(t));
      return null;
    }
    if (attempt > 0) sizeFallback = true;
    if (wantSound) openAudio();
    thread = new HandlerThread("GrainVideo");
    thread.start();
    new Handler(thread.getLooper()).post(this::pump);
    if (sound) {
      audioThread = new Thread(this::audioLoop, "GrainVideoAudio");
      audioThread.start();
    }
    main.postDelayed(limitRunnable, limitMs);
    return inputSurface;
  }

  /** Asks the recorder to finish and save. Safe from any thread; returns at once. */
  void stop() {
    stopRequested = true;
    audioStop.set(true);
  }

  /** Called on the GL thread for every picture frame drawn into the encoder surface. */
  void onVideoFrame(long frameNanos) {
    frames++;
    if (videoStartNanos == 0) videoStartNanos = frameNanos;
  }

  /** The clip limit in milliseconds. */
  long limitMs() {
    return limitMs;
  }

  /** The encoded frame size, valid once {@link #start()} has returned. */
  int width() {
    return width;
  }

  int height() {
    return height;
  }

  /** The frame the clip was asked for, valid once {@link #start()} has returned. */
  int wantedWidth() {
    return wantedWidth;
  }

  int wantedHeight() {
    return wantedHeight;
  }

  /** The frame for this attempt: the full one, the UHD one for the shape, or 1080p. */
  private int[] frameForAttempt() {
    if (attempt == 0) return settings.frameSizeFor(sideways, streamWidth, streamHeight);
    if (attempt == 1) return settings.frameSize(sideways);
    VideoSettings fullHd = new VideoSettings();
    fullHd.fromMap(settings.toMap());
    fullHd.set(VideoSettings.QUALITY, "1080p");
    return fullHd.frameSize(sideways);
  }

  /**
   * Moves on to the next smaller frame after the encoder refused one. The chosen codec goes first;
   * if it will not take the full frame the other codec gets one try at it before the frame shrinks,
   * and 1080p is the last resort. A 1080p clip never shrinks.
   */
  private boolean nextAttempt() {
    if (!settings.is4K() || attempt >= 2) return false;
    if (attempt == 0 && !codecSwapped) {
      codecSwapped = true;
      return true;
    }
    // a smaller frame goes to the chosen codec first again
    codecSwapped = false;
    attempt++;
    return true;
  }

  // ── encoders ────────────────────────────────────────────────────────────────

  private static final String MIME_AVC = MediaFormat.MIMETYPE_VIDEO_AVC,
      MIME_HEVC = MediaFormat.MIMETYPE_VIDEO_HEVC,
      MIME_AAC = MediaFormat.MIMETYPE_AUDIO_AAC;

  private MediaFormat videoFormat(String mime, boolean withProfile) {
    MediaFormat format = MediaFormat.createVideoFormat(mime, width, height);
    format.setInteger(
        MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
    int bitrate = settings.videoBitrate(width, height);
    // settings.videoBitrate() discounts HEVC only when the settings ask for it: an H.264 fallback
    // needs the full rate back, and an HEVC fallback for an H.264 setting needs the discount
    if (MIME_AVC.equals(mime) && settings.hevc()) bitrate = bitrate * 4 / 3;
    if (MIME_HEVC.equals(mime) && !settings.hevc()) bitrate = bitrate * 3 / 4;
    format.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
    format.setInteger(MediaFormat.KEY_FRAME_RATE, VideoSettings.FRAME_RATE);
    format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
    try {
      // no B-frames: frames leave the encoder in the order they went in, and a stop is not delayed
      format.setInteger(MediaFormat.KEY_LATENCY, 1);
    } catch (Throwable ignored) {
      // optional
    }
    if (withProfile) {
      try {
        format.setInteger(
            MediaFormat.KEY_PROFILE,
            MIME_HEVC.equals(mime)
                ? MediaCodecInfo.CodecProfileLevel.HEVCProfileMain
                : MediaCodecInfo.CodecProfileLevel.AVCProfileHigh);
        if (Math.max(width, height) > 1920) {
          // 4K needs level 5.1; left unnamed, some encoders refuse the format outright. The
          // sensor's whole 4:3 picture (12.5 MP) is past 5.1: HEVC level 6, H.264 level 6.1.
          boolean beyondUhd = (long) width * height > 4096L * 2304L;
          format.setInteger(
              MediaFormat.KEY_LEVEL,
              MIME_HEVC.equals(mime)
                  ? (beyondUhd
                      ? MediaCodecInfo.CodecProfileLevel.HEVCMainTierLevel6
                      : MediaCodecInfo.CodecProfileLevel.HEVCMainTierLevel51)
                  : (beyondUhd
                      ? MediaCodecInfo.CodecProfileLevel.AVCLevel61
                      : MediaCodecInfo.CodecProfileLevel.AVCLevel51));
        }
      } catch (Throwable ignored) {
        // some encoders do not publish profiles; the default is fine
      }
    }
    try {
      // sRGB frames from the viewfinder, encoded as BT.709 limited range
      format.setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709);
      format.setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO);
      format.setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED);
    } catch (Throwable ignored) {
      // optional colour tags
    }
    return format;
  }

  private MediaCodec openVideoEncoder() throws IOException {
    String mime = settings.hevc() ? MIME_HEVC : MIME_AVC;
    if (codecSwapped) mime = MIME_HEVC.equals(mime) ? MIME_AVC : MIME_HEVC;
    String other = MIME_HEVC.equals(mime) ? MIME_AVC : MIME_HEVC;
    try {
      return surfaceEncoder(mime, videoFormat(mime, true));
    } catch (Throwable withProfile) {
      try {
        return surfaceEncoder(mime, videoFormat(mime, false));
      } catch (Throwable plain) {
        // The chosen codec will not start (the phone has none, or it will not take this frame):
        // try the other one and say so in the receipt.
        try {
          MediaCodec fallback = surfaceEncoder(other, videoFormat(other, false));
          codecFallback = true;
          codec = MIME_HEVC.equals(other) ? "HEVC" : "H.264";
          return fallback;
        } catch (Throwable second) {
          throw asIoException(plain);
        }
      }
    }
  }

  /**
   * A started video encoder that is fed from {@link #inputSurface}. The surface has to be created
   * while the codec is configured and not yet started: {@code createInputSurface()} refuses to run
   * in any other state ("valid only at Configured state; currently at Running state").
   */
  private MediaCodec surfaceEncoder(String mime, MediaFormat format) throws IOException {
    MediaCodec encoder = MediaCodec.createEncoderByType(mime);
    try {
      // An encoder that cannot take the frame says so here, before it is configured: that is the
      // cue to try the next codec or size instead of failing the whole clip.
      try {
        MediaCodecInfo.VideoCapabilities video =
            encoder.getCodecInfo().getCapabilitiesForType(mime).getVideoCapabilities();
        if (video != null && !video.isSizeSupported(width, height))
          throw new IOException(
              "the " + mime + " encoder does not take " + width + " × " + height);
      } catch (IOException refused) {
        throw refused;
      } catch (Throwable ignored) {
        // capabilities unknown: configure() decides
      }
      encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
      inputSurface = encoder.createInputSurface();
      encoder.start();
      return encoder;
    } catch (Throwable t) {
      if (inputSurface != null) {
        try {
          inputSurface.release();
        } catch (Throwable ignored) {
        }
        inputSurface = null;
      }
      try {
        encoder.release();
      } catch (Throwable ignored) {
      }
      throw asIoException(t);
    }
  }

  private static MediaCodec configured(String mime, MediaFormat format) throws IOException {
    MediaCodec codec = MediaCodec.createEncoderByType(mime);
    try {
      codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
      codec.start();
      return codec;
    } catch (Throwable t) {
      try {
        codec.release();
      } catch (Throwable ignored) {
      }
      throw asIoException(t);
    }
  }

  private static IOException asIoException(Throwable t) {
    return t instanceof IOException ? (IOException) t : new IOException(describe(t));
  }

  @SuppressLint("MissingPermission") // the caller only asks for sound once RECORD_AUDIO is granted
  private void openAudio() {
    try {
      int source = audioSource();
      AudioRecord record = openRecord(source);
      if (record == null && source != MediaRecorder.AudioSource.MIC)
        record = openRecord(MediaRecorder.AudioSource.MIC); // RAW / CAMCORDER is not on every phone
      if (record == null) throw new IllegalStateException("the microphone would not open");
      audioRecord = record;
      if (settings.noiseReduction() && NoiseSuppressor.isAvailable()) {
        try {
          suppressor = NoiseSuppressor.create(record.getAudioSessionId());
          if (suppressor != null) suppressor.setEnabled(true);
        } catch (Throwable ignored) {
        }
      }
      if (settings.autoGain() && AutomaticGainControl.isAvailable()) {
        try {
          gainControl = AutomaticGainControl.create(record.getAudioSessionId());
          if (gainControl != null) gainControl.setEnabled(true);
        } catch (Throwable ignored) {
        }
      }
      MediaFormat format = MediaFormat.createAudioFormat(MIME_AAC, SAMPLE_RATE, audioChannels);
      format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
      format.setInteger(MediaFormat.KEY_BIT_RATE, settings.audioBitrate());
      format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384);
      audioEncoder = configured(MIME_AAC, format);
      sound = true;
    } catch (Throwable t) {
      // a missing or busy microphone must not lose the picture: record the clip silently
      Log.w(TAG, "microphone unavailable; recording without sound", t);
      closeAudio();
      sound = false;
    }
  }

  /** Opens the microphone with one audio source, or returns null when this phone does not offer it. */
  @SuppressLint("MissingPermission") // the caller only asks for sound once RECORD_AUDIO is granted
  private AudioRecord openRecord(int source) {
    int channels = settings.audioChannels();
    int mask = channels == 2 ? AudioFormat.CHANNEL_IN_STEREO : AudioFormat.CHANNEL_IN_MONO;
    int min = AudioRecord.getMinBufferSize(SAMPLE_RATE, mask, AudioFormat.ENCODING_PCM_16BIT);
    if (min <= 0 && channels == 2) {
      channels = 1;
      mask = AudioFormat.CHANNEL_IN_MONO;
      min = AudioRecord.getMinBufferSize(SAMPLE_RATE, mask, AudioFormat.ENCODING_PCM_16BIT);
    }
    if (min <= 0) return null;
    try {
      AudioRecord record =
          new AudioRecord.Builder()
              .setAudioSource(source)
              .setAudioFormat(
                  new AudioFormat.Builder()
                      .setSampleRate(SAMPLE_RATE)
                      .setChannelMask(mask)
                      .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                      .build())
              .setBufferSizeInBytes(Math.max(min * 2, SAMPLE_RATE * channels))
              .build();
      if (record.getState() != AudioRecord.STATE_INITIALIZED) {
        record.release();
        return null;
      }
      audioChannels = channels;
      return record;
    } catch (Throwable t) {
      Log.w(TAG, "microphone source " + source + " is not available", t);
      return null;
    }
  }

  private int audioSource() {
    switch (settings.micTuning()) {
      case "RAW":
        return MediaRecorder.AudioSource.UNPROCESSED;
      case "STANDARD":
        return MediaRecorder.AudioSource.MIC;
      default:
        return MediaRecorder.AudioSource.CAMCORDER;
    }
  }

  // ── microphone thread ───────────────────────────────────────────────────────

  private void audioLoop() {
    Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
    AudioRecord record = audioRecord;
    if (record == null) return;
    int frameBytes = 2 * audioChannels;
    byte[] buffer = new byte[2048 * frameBytes];
    try {
      record.startRecording();
      if (record.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING)
        throw new IllegalStateException("the microphone did not start");
      while (!audioStop.get()) {
        int bytes = record.read(buffer, 0, buffer.length);
        if (bytes <= 0) {
          if (bytes < 0) throw new IllegalStateException("microphone read error " + bytes);
          continue;
        }
        long end = System.nanoTime();
        long start = end - (long) (bytes / frameBytes) * 1_000_000_000L / SAMPLE_RATE;
        long base = videoStartNanos;
        if (!VideoClock.keepAudio(start, end, base)) continue; // the picture has not started yet
        audioQueue.addLast(
            new AudioChunk(
                Arrays.copyOf(buffer, bytes), VideoClock.audioPtsUs(start, base)));
      }
    } catch (Throwable t) {
      Log.w(TAG, "microphone capture stopped", t);
    } finally {
      try {
        record.stop();
      } catch (Throwable ignored) {
      }
      audioInputDone = true;
    }
  }

  // ── pump thread ─────────────────────────────────────────────────────────────

  private void pump() {
    long deadline = 0;
    try {
      while (true) {
        drainVideo();
        if (sound) drainAudio();
        if (videoEos && (!sound || audioEos)) break;
        if (stopRequested) {
          if (!videoEosSignalled) {
            videoEosSignalled = true;
            try {
              videoEncoder.signalEndOfInputStream();
            } catch (Throwable t) {
              Log.w(TAG, "could not end the video stream", t);
              videoEos = true;
            }
          }
          if (deadline == 0) deadline = SystemClock.uptimeMillis() + FINISH_TIMEOUT_MS;
          else if (SystemClock.uptimeMillis() > deadline) {
            Log.w(TAG, "encoders did not flush in time; saving what was written");
            break;
          }
        }
        SystemClock.sleep(stopRequested ? 2 : 5);
      }
    } catch (Throwable t) {
      Log.w(TAG, "recording pump failed", t);
      fail("Recording failed: " + describe(t));
    }
    finish();
  }

  private void drainVideo() {
    MediaCodec codec = videoEncoder;
    if (codec == null || videoEos) return;
    while (true) {
      int status = codec.dequeueOutputBuffer(info, 0);
      if (status == MediaCodec.INFO_TRY_AGAIN_LATER) return;
      if (status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
        addTrack(codec.getOutputFormat(), true);
        continue;
      }
      if (status < 0) continue;
      try {
        ByteBuffer out = codec.getOutputBuffer(status);
        boolean config = (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0;
        if (!config && info.size > 0 && out != null) {
          out.position(info.offset);
          out.limit(info.offset + info.size);
          // measured from the encoder's first frame, in case it did not start at zero
          if (firstVideoPtsUs < 0) firstVideoPtsUs = info.presentationTimeUs;
          info.presentationTimeUs =
              VideoClock.monotonic(
                  VideoClock.relative(info.presentationTimeUs, firstVideoPtsUs), lastVideoPtsUs);
          lastVideoPtsUs = info.presentationTimeUs;
          write(videoTrack, out);
        }
        if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) videoEos = true;
      } finally {
        try {
          codec.releaseOutputBuffer(status, false);
        } catch (Throwable ignored) {
        }
      }
      if (videoEos) return;
    }
  }

  private void drainAudio() {
    MediaCodec codec = audioEncoder;
    if (codec == null || audioEos) return;
    while (true) {
      AudioChunk chunk = audioQueue.pollFirst();
      if (chunk == null) break;
      int index = codec.dequeueInputBuffer(0);
      if (index < 0) {
        audioQueue.addFirst(chunk); // encoder is full: try again on the next pass
        break;
      }
      ByteBuffer in = codec.getInputBuffer(index);
      if (in == null) continue;
      in.clear();
      int n = Math.min(in.remaining(), chunk.bytes.length);
      in.put(chunk.bytes, 0, n);
      long pts = VideoClock.monotonic(chunk.ptsUs, lastAudioInPtsUs);
      lastAudioInPtsUs = pts;
      codec.queueInputBuffer(index, 0, n, pts, 0);
    }
    if (audioInputDone && audioQueue.isEmpty() && !audioEosQueued) {
      int index = codec.dequeueInputBuffer(10_000);
      if (index >= 0) {
        codec.queueInputBuffer(
            index, 0, 0, Math.max(0, lastAudioInPtsUs), MediaCodec.BUFFER_FLAG_END_OF_STREAM);
        audioEosQueued = true;
      }
    }
    while (true) {
      int status = codec.dequeueOutputBuffer(info, 0);
      if (status == MediaCodec.INFO_TRY_AGAIN_LATER) return;
      if (status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
        addTrack(codec.getOutputFormat(), false);
        continue;
      }
      if (status < 0) continue;
      try {
        ByteBuffer out = codec.getOutputBuffer(status);
        boolean config = (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0;
        if (!config && info.size > 0 && out != null) {
          out.position(info.offset);
          out.limit(info.offset + info.size);
          info.presentationTimeUs = VideoClock.monotonic(info.presentationTimeUs, lastAudioOutPtsUs);
          lastAudioOutPtsUs = info.presentationTimeUs;
          write(audioTrack, out);
          audioSamples++;
        }
        if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) audioEos = true;
      } finally {
        try {
          codec.releaseOutputBuffer(status, false);
        } catch (Throwable ignored) {
        }
      }
      if (audioEos) return;
    }
  }

  private void addTrack(MediaFormat format, boolean video) {
    if (muxerStarted || muxer == null || failed) return;
    int track;
    try {
      track = muxer.addTrack(format);
    } catch (Throwable t) {
      fail("This phone rejected the video file format: " + describe(t));
      return;
    }
    if (video) videoTrack = track;
    else audioTrack = track;
    if (videoTrack >= 0 && (!sound || audioTrack >= 0)) startMuxer();
  }

  private void startMuxer() {
    if (muxerStarted || muxer == null) return;
    try {
      muxer.start();
    } catch (Throwable t) {
      fail("Could not start the video file: " + describe(t));
      return;
    }
    muxerStarted = true;
    for (Sample s : pending) {
      info.set(0, s.bytes.length, s.ptsUs, s.flags);
      try {
        muxer.writeSampleData(s.track, ByteBuffer.wrap(s.bytes), info);
      } catch (Throwable t) {
        Log.w(TAG, "buffered sample dropped", t);
      }
    }
    pending.clear();
  }

  private void write(int track, ByteBuffer buffer) {
    if (track < 0 || muxer == null || failed) return;
    try {
      if (muxerStarted) {
        muxer.writeSampleData(track, buffer, info);
        return;
      }
      // the file cannot start until every track is known: hold the first samples in memory
      byte[] copy = new byte[info.size];
      buffer.get(copy);
      pending.add(new Sample(track, copy, info.flags, info.presentationTimeUs));
      if (track == videoTrack && pending.size() >= 90) {
        // the microphone never produced a track (it can fail after it has opened): stop waiting
        sound = false;
        startMuxer();
      }
    } catch (Throwable t) {
      fail("Could not write the video file: " + describe(t));
    }
  }

  private void fail(String reason) {
    if (failed) return;
    failed = true;
    failure = reason;
    stopRequested = true;
    audioStop.set(true);
  }

  /** Nothing can be recorded: report at once and leave no file behind. */
  private void failNow(String reason) {
    failed = true;
    failure = reason;
    stopRequested = true;
    audioStop.set(true);
    release();
    if (output.exists() && !output.delete()) Log.w(TAG, "could not remove " + output);
    main.post(() -> listener.onClipFailed(reason));
  }

  private void finish() {
    main.removeCallbacks(limitRunnable);
    audioStop.set(true);
    if (audioThread != null) {
      try {
        audioThread.join(1500);
      } catch (InterruptedException ignored) {
      }
      audioThread = null;
    }
    String why = failure;
    boolean ok = !failed;
    if (ok && frames == 0) {
      ok = false;
      why = "The camera did not deliver any picture to the recorder";
    }
    if (ok) {
      try {
        if (!muxerStarted && videoTrack >= 0) startMuxer();
        if (muxerStarted) muxer.stop();
        else {
          ok = false;
          why = "The camera did not deliver any picture to the recorder";
        }
      } catch (Throwable t) {
        ok = false;
        why = "Could not finish the video file: " + describe(t);
      }
    }
    long durationMs = Math.max(0, lastVideoPtsUs / 1000L);
    long frameCount = frames;
    boolean muted = audioSamples == 0;
    String usedCodec = codec;
    boolean fellBack = codecFallback;
    boolean smaller = sizeFallback;
    boolean limit = hitLimit;
    int w = width, h = height;
    int channels = audioSamples == 0 ? 0 : audioChannels;
    release();
    if (ok && output.isFile() && output.length() > 0) {
      Clip clip =
          new Clip(
              output,
              durationMs,
              frameCount,
              w,
              h,
              muted,
              limit,
              usedCodec,
              fellBack,
              smaller,
              channels,
              output.length());
      main.post(() -> listener.onClipSaved(clip));
    } else {
      if (output.exists() && !output.delete()) Log.w(TAG, "could not remove " + output);
      final String reason = why == null ? "Recording failed" : why;
      main.post(() -> listener.onClipFailed(reason));
    }
  }

  private void release() {
    closeQuietly(videoEncoder);
    videoEncoder = null;
    if (inputSurface != null) {
      try {
        inputSurface.release();
      } catch (Throwable ignored) {
      }
      inputSurface = null;
    }
    closeQuietly(audioEncoder);
    audioEncoder = null;
    closeAudio();
    if (muxer != null) {
      try {
        muxer.release();
      } catch (Throwable ignored) {
      }
      muxer = null;
    }
    if (thread != null) {
      thread.quitSafely();
      thread = null;
    }
  }

  private void closeAudio() {
    if (suppressor != null) {
      try {
        suppressor.release();
      } catch (Throwable ignored) {
      }
      suppressor = null;
    }
    if (gainControl != null) {
      try {
        gainControl.release();
      } catch (Throwable ignored) {
      }
      gainControl = null;
    }
    if (audioRecord != null) {
      try {
        audioRecord.stop(); // unblocks a read the microphone thread may still be waiting on
      } catch (Throwable ignored) {
      }
      try {
        audioRecord.release();
      } catch (Throwable ignored) {
      }
      audioRecord = null;
    }
  }

  private static void closeQuietly(MediaCodec codec) {
    if (codec == null) return;
    try {
      codec.stop();
    } catch (Throwable ignored) {
    }
    try {
      codec.release();
    } catch (Throwable ignored) {
    }
  }

  private static String describe(Throwable t) {
    String message = t.getMessage();
    return message == null || message.isEmpty() ? t.getClass().getSimpleName() : message;
  }
}
