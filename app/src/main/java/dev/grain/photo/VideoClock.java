package dev.grain.photo;

/**
 * Timing rules shared by the recorder's threads, kept free of Android classes so they can be
 * unit-tested. Picture and sound are stamped on one clock ({@code System.nanoTime()} when the
 * frame is drawn into the encoder and when a microphone chunk has been read), and every timestamp
 * in the file is measured from the first picture frame.
 */
final class VideoClock {
  /** A microphone chunk that ends more than this long before the first picture is dropped. */
  static final long AUDIO_LEAD_TOLERANCE_NANOS = 20_000_000L;

  private VideoClock() {}

  /**
   * Presentation time to hand the encoder for a picture frame, in nanoseconds: the frame's time
   * measured from the first frame of the clip, never negative. Encoders pass this through as the
   * frame's timestamp, so the clip starts at zero on every phone.
   */
  static long videoPtsNanos(long frameNanos, long startNanos) {
    if (startNanos <= 0 || frameNanos <= startNanos) return 0;
    return frameNanos - startNanos;
  }

  /** An encoder's timestamp measured from its first one; never negative. */
  static long relative(long ptsUs, long firstPtsUs) {
    return Math.max(0, ptsUs - firstPtsUs);
  }

  /** Whether a microphone chunk belongs to the clip (the first picture has to exist first). */
  static boolean keepAudio(long chunkStartNanos, long chunkEndNanos, long startNanos) {
    if (startNanos <= 0) return false;
    return chunkEndNanos + AUDIO_LEAD_TOLERANCE_NANOS >= startNanos;
  }

  /** Presentation time of a microphone chunk in microseconds; never negative. */
  static long audioPtsUs(long chunkStartNanos, long startNanos) {
    if (startNanos <= 0 || chunkStartNanos <= startNanos) return 0;
    return (chunkStartNanos - startNanos) / 1000L;
  }

  /**
   * Keeps a track's timestamps strictly increasing: encoders occasionally repeat or step back a
   * timestamp, and a muxer rejects a sample that is not later than the previous one.
   */
  static long monotonic(long ptsUs, long previousUs) {
    return Math.max(ptsUs, previousUs + 1);
  }

  /** m:ss for the REC pill and clip receipts. */
  static String mmss(long totalSeconds) {
    long s = Math.max(0, totalSeconds);
    return (s / 60) + ":" + String.format(java.util.Locale.US, "%02d", s % 60);
  }
}
