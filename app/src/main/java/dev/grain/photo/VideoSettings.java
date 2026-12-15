package dev.grain.photo;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Video-mode settings: the thirteen rows of the VIDEO menu tab, their choices, defaults and
 * cycling. Pure Java with no Android classes, so every rule is exercised by fast JVM unit tests.
 *
 * <p>The frame geometry lives here too: a clip is the part of the upright camera frame the screen
 * shows, so the file size follows from the shape and the quality, and the long side always matches
 * the short side the quality names (1080 or 2160).
 */
public final class VideoSettings {
  public static final String QUALITY = "quality",
      SHAPE = "shape",
      BITRATE = "bitrate",
      CODEC = "codec",
      STABILIZATION = "stabilization",
      FLICKER = "flicker",
      MICROPHONE = "microphone",
      MIC_TUNING = "micTuning",
      NOISE_REDUCTION = "noiseReduction",
      AUTO_GAIN = "autoGain",
      AUDIO_QUALITY = "audioQuality",
      CLIP_LIMIT = "clipLimit",
      REC_LAMP = "recLamp";

  /** Menu order of the VIDEO tab. */
  public static final String[] KEYS = {
    QUALITY,
    SHAPE,
    BITRATE,
    CODEC,
    STABILIZATION,
    FLICKER,
    MICROPHONE,
    MIC_TUNING,
    NOISE_REDUCTION,
    AUTO_GAIN,
    AUDIO_QUALITY,
    CLIP_LIMIT,
    REC_LAMP
  };

  public static final String[] QUALITIES = {"1080p", "4K"};
  public static final String[] SHAPES = {"BODY", "4:3", "1:1"};
  public static final String[] BITRATES = {"STANDARD", "HIGH"};
  public static final String[] CODECS = {"H.264", "HEVC"};
  public static final String[] ON_OFF = {"ON", "OFF"};
  public static final String[] FLICKERS = {"AUTO", "50 Hz", "60 Hz", "OFF"};
  public static final String[] MIC_TUNINGS = {"CAMCORDER", "STANDARD", "RAW"};
  public static final String[] AUDIO_QUALITIES = {"STANDARD", "HIGH"};
  /** Clip limits in seconds. Five minutes is the hard maximum: a clip stops and saves itself. */
  public static final int[] CLIP_LIMITS = {300, 180, 60};

  public static final int FRAME_RATE = 30;
  public static final int SHORT_SIDE_1080 = 1080, SHORT_SIDE_4K = 2160;

  private final Map<String, String> values = new LinkedHashMap<>();

  public VideoSettings() {
    reset();
  }

  /** Every setting back to its default. */
  public void reset() {
    values.put(QUALITY, "1080p");
    values.put(SHAPE, "BODY");
    values.put(BITRATE, "STANDARD");
    values.put(CODEC, "H.264");
    values.put(STABILIZATION, "ON");
    values.put(FLICKER, "AUTO");
    values.put(MICROPHONE, "ON");
    values.put(MIC_TUNING, "CAMCORDER");
    values.put(NOISE_REDUCTION, "ON");
    values.put(AUTO_GAIN, "ON");
    values.put(AUDIO_QUALITY, "STANDARD");
    values.put(CLIP_LIMIT, "300");
    values.put(REC_LAMP, "ON");
  }

  /** The choices a row cycles through, in menu order. */
  public static String[] choices(String key) {
    switch (key) {
      case QUALITY:
        return QUALITIES;
      case SHAPE:
        return SHAPES;
      case BITRATE:
        return BITRATES;
      case CODEC:
        return CODECS;
      case STABILIZATION:
      case MICROPHONE:
      case NOISE_REDUCTION:
      case AUTO_GAIN:
      case REC_LAMP:
        return ON_OFF;
      case FLICKER:
        return FLICKERS;
      case MIC_TUNING:
        return MIC_TUNINGS;
      case AUDIO_QUALITY:
        return AUDIO_QUALITIES;
      case CLIP_LIMIT:
        return new String[] {"300", "180", "60"};
      default:
        return new String[0];
    }
  }

  public static String rowName(String key) {
    switch (key) {
      case QUALITY:
        return "VIDEO QUALITY";
      case SHAPE:
        return "FRAME SHAPE";
      case BITRATE:
        return "BITRATE";
      case CODEC:
        return "CODEC";
      case STABILIZATION:
        return "STABILIZATION";
      case FLICKER:
        return "FLICKER REDUCTION";
      case MICROPHONE:
        return "MICROPHONE";
      case MIC_TUNING:
        return "MICROPHONE TUNING";
      case NOISE_REDUCTION:
        return "NOISE REDUCTION";
      case AUTO_GAIN:
        return "AUTO GAIN";
      case AUDIO_QUALITY:
        return "AUDIO QUALITY";
      case CLIP_LIMIT:
        return "CLIP LIMIT";
      case REC_LAMP:
        return "REC LAMP";
      default:
        return key;
    }
  }

  public String get(String key) {
    String v = values.get(key);
    return v == null ? "" : v;
  }

  /** Sets a row; an unknown key or an unknown choice is ignored and returns false. */
  public boolean set(String key, String value) {
    if (value == null || !values.containsKey(key)) return false;
    for (String c : choices(key)) if (c.equals(value)) {
      values.put(key, value);
      return true;
    }
    return false;
  }

  /** Next (dir > 0) or previous (dir < 0) choice of a row; returns the new value. */
  public String cycle(String key, int dir) {
    String[] options = choices(key);
    if (options.length == 0) return "";
    int at = 0;
    String now = get(key);
    for (int i = 0; i < options.length; i++) if (options[i].equals(now)) at = i;
    String next = options[Math.floorMod(at + (dir < 0 ? -1 : 1), options.length)];
    values.put(key, next);
    return next;
  }

  /** What the menu row shows. */
  public String label(String key) {
    if (QUALITY.equals(key)) return is4K() ? "4K · 30" : "1080p · 30";
    if (CLIP_LIMIT.equals(key)) return clipLimitLabel();
    return get(key);
  }

  /** True for the 9:16 frame, which keeps the UHD size; 4:3 and 1:1 take the sensor's picture. */
  public boolean isBodyShape() {
    return "BODY".equals(get(SHAPE));
  }

  public boolean is4K() {
    return "4K".equals(get(QUALITY));
  }

  public boolean hevc() {
    return "HEVC".equals(get(CODEC));
  }

  public boolean stabilization() {
    return "ON".equals(get(STABILIZATION));
  }

  public boolean microphone() {
    return "ON".equals(get(MICROPHONE));
  }

  public boolean noiseReduction() {
    return "ON".equals(get(NOISE_REDUCTION));
  }

  public boolean autoGain() {
    return "ON".equals(get(AUTO_GAIN));
  }

  public boolean recLamp() {
    return "ON".equals(get(REC_LAMP));
  }

  public String flicker() {
    return get(FLICKER);
  }

  public String micTuning() {
    return get(MIC_TUNING);
  }

  public int clipLimitSeconds() {
    try {
      int s = Integer.parseInt(get(CLIP_LIMIT));
      for (int limit : CLIP_LIMITS) if (limit == s) return s;
    } catch (NumberFormatException ignored) {
    }
    return CLIP_LIMITS[0];
  }

  public String clipLimitLabel() {
    int s = clipLimitSeconds();
    return (s / 60) + ":" + String.format(java.util.Locale.US, "%02d", s % 60);
  }

  /** Width ÷ height of the picture on a phone held upright: BODY is 9:16, 4:3 stands upright as 3:4. */
  public double portraitAspect() {
    switch (get(SHAPE)) {
      case "4:3":
        return 3.0 / 4;
      case "1:1":
        return 1;
      default:
        return 9.0 / 16;
    }
  }

  /** The frame shape as the screen shows it, e.g. "9:16" upright or "16:9" with the camera back turned. */
  public String frameRatioLabel(boolean sideways) {
    String shape = get(SHAPE);
    if ("1:1".equals(shape)) return "1:1";
    if ("4:3".equals(shape)) return sideways ? "4:3" : "3:4";
    return sideways ? "16:9" : "9:16";
  }

  /**
   * The encoded frame in pixels, both even. Upright the short side is the quality's 1080 or 2160;
   * a sideways camera back swaps the two so the file plays the way the phone was held.
   */
  public int[] frameSize(boolean sideways) {
    int shortSide = is4K() ? SHORT_SIDE_4K : SHORT_SIDE_1080;
    double a = portraitAspect();
    int w, h;
    if (a <= 1) {
      w = shortSide;
      h = even((int) Math.round(shortSide / a));
    } else {
      h = shortSide;
      w = even((int) Math.round(shortSide * a));
    }
    return sideways ? new int[] {h, w} : new int[] {w, h};
  }

  /**
   * The encoded frame in pixels for a camera stream of {@code streamWidth} × {@code streamHeight}
   * (the sensor's own orientation, width first), turned like {@link #frameSize} turns it. 1080p
   * does not depend on the stream. At 4K the 9:16 frame stays UHD (2160 × 3840), while 4:3 and 1:1
   * take the stream's whole picture: a 4080 × 3060 stream gives 3060 × 4080 and 3060 × 3060, a
   * 2880 × 2160 stream gives 2160 × 2880 and 2160 × 2160.
   */
  public int[] frameSizeFor(boolean sideways, int streamWidth, int streamHeight) {
    int[] upright = frameSize(false);
    if (is4K() && !isBodyShape() && streamWidth > 0 && streamHeight > 0) {
      int shortSide = even(Math.min(streamWidth, streamHeight));
      int longSide = even(Math.max(streamWidth, streamHeight));
      upright =
          "1:1".equals(get(SHAPE))
              ? new int[] {shortSide, shortSide}
              : new int[] {shortSide, longSide};
    }
    return sideways ? new int[] {upright[1], upright[0]} : upright;
  }

  /**
   * Whether a stream of this size fills the 4K frame with real pixels: its short side reaches the
   * 4K short side and its long side reaches the frame's long side. A smaller stream means the clip
   * cannot be 4K, whatever the menu says.
   */
  public boolean frameFitsStream(int streamWidth, int streamHeight) {
    if (!is4K()) return true;
    if (streamWidth <= 0 || streamHeight <= 0) return false;
    int[] frame = frameSize(false);
    return Math.min(streamWidth, streamHeight) >= Math.min(frame[0], frame[1])
        && Math.max(streamWidth, streamHeight) >= Math.max(frame[0], frame[1]);
  }

  private static int even(int v) {
    return v - (v % 2);
  }

  /**
   * Video bitrate in bits per second for a frame of this size. Ten megabits per 1080p frame is the
   * standard setting; HIGH is 1.7× that, and HEVC needs three quarters of it for the same picture.
   */
  public int videoBitrate(int width, int height) {
    double pixels = (double) width * height;
    double base = 10_000_000.0 * pixels / (1080.0 * 1920.0);
    if ("HIGH".equals(get(BITRATE))) base *= 1.7;
    if (hevc()) base *= 0.75;
    long rounded = Math.round(base / 100_000.0) * 100_000L;
    return (int) Math.max(2_000_000L, Math.min(120_000_000L, rounded));
  }

  public int audioBitrate() {
    return "HIGH".equals(get(AUDIO_QUALITY)) ? 192_000 : 96_000;
  }

  public int audioChannels() {
    return "HIGH".equals(get(AUDIO_QUALITY)) ? 2 : 1;
  }

  /** One line for toasts and receipts. */
  public String summary() {
    int[] size = frameSize(false);
    return get(QUALITY)
        + " · "
        + FRAME_RATE
        + " · "
        + get(CODEC)
        + " · "
        + get(BITRATE)
        + " · "
        + (microphone() ? "sound on" : "muted");
  }

  /** A copy of every row, for saving. */
  public Map<String, String> toMap() {
    return new LinkedHashMap<>(values);
  }

  /** Restores rows from a saved map; unknown keys and unknown choices are ignored. */
  public void fromMap(Map<String, ?> saved) {
    if (saved == null) return;
    for (String key : KEYS) {
      Object v = saved.get(key);
      if (v instanceof String) set(key, (String) v);
    }
  }
}
