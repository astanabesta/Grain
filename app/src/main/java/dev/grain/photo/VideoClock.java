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

  /** Presentation time of a picture frame in microseconds; never negative. */
  static long videoPtsUs(long frameNanos, long startNanos) {
    if (startNanos <= 0 || frameNanos <= startNanos) return 0;
    return (frameNanos - startNanos) / 1000L;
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
