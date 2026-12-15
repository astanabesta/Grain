package dev.grain.photo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

/** The VIDEO menu tab: thirteen rows, their defaults, cycling, and the frame geometry they imply. */
public class VideoSettingsTest {

  @Test
  public void thirteenRowsInMenuOrder() {
    assertEquals(13, VideoSettings.KEYS.length);
    assertEquals("VIDEO QUALITY", VideoSettings.rowName(VideoSettings.QUALITY));
    assertEquals("FRAME SHAPE", VideoSettings.rowName(VideoSettings.SHAPE));
    assertEquals("BITRATE", VideoSettings.rowName(VideoSettings.BITRATE));
    assertEquals("CODEC", VideoSettings.rowName(VideoSettings.CODEC));
    assertEquals("STABILIZATION", VideoSettings.rowName(VideoSettings.STABILIZATION));
    assertEquals("FLICKER REDUCTION", VideoSettings.rowName(VideoSettings.FLICKER));
    assertEquals("MICROPHONE", VideoSettings.rowName(VideoSettings.MICROPHONE));
    assertEquals("MICROPHONE TUNING", VideoSettings.rowName(VideoSettings.MIC_TUNING));
    assertEquals("NOISE REDUCTION", VideoSettings.rowName(VideoSettings.NOISE_REDUCTION));
    assertEquals("AUTO GAIN", VideoSettings.rowName(VideoSettings.AUTO_GAIN));
    assertEquals("AUDIO QUALITY", VideoSettings.rowName(VideoSettings.AUDIO_QUALITY));
    assertEquals("CLIP LIMIT", VideoSettings.rowName(VideoSettings.CLIP_LIMIT));
    assertEquals("REC LAMP", VideoSettings.rowName(VideoSettings.REC_LAMP));
    for (String key : VideoSettings.KEYS)
      assertTrue(key + " has no choices", VideoSettings.choices(key).length >= 2);
  }

  @Test
  public void defaultsMatchTheApprovedPrototype() {
    VideoSettings v = new VideoSettings();
    assertEquals("1080p", v.get(VideoSettings.QUALITY));
    assertEquals("BODY", v.get(VideoSettings.SHAPE));
    assertEquals("STANDARD", v.get(VideoSettings.BITRATE));
    assertEquals("H.264", v.get(VideoSettings.CODEC));
    assertEquals("ON", v.get(VideoSettings.STABILIZATION));
    assertEquals("AUTO", v.get(VideoSettings.FLICKER));
    assertEquals("ON", v.get(VideoSettings.MICROPHONE));
    assertEquals("CAMCORDER", v.get(VideoSettings.MIC_TUNING));
    assertEquals("ON", v.get(VideoSettings.NOISE_REDUCTION));
    assertEquals("ON", v.get(VideoSettings.AUTO_GAIN));
    assertEquals("STANDARD", v.get(VideoSettings.AUDIO_QUALITY));
    assertEquals("5:00", v.clipLimitLabel());
    assertEquals("ON", v.get(VideoSettings.REC_LAMP));
    assertEquals("1080p · 30", v.label(VideoSettings.QUALITY));
    assertFalse(v.is4K());
    assertFalse(v.hevc());
    assertTrue(v.stabilization());
    assertTrue(v.microphone());
    assertTrue(v.recLamp());
  }

  @Test
  public void cyclingWrapsBothWaysAndRejectsUnknownValues() {
    VideoSettings v = new VideoSettings();
    assertEquals("4K", v.cycle(VideoSettings.QUALITY, 1));
    assertEquals("4K · 30", v.label(VideoSettings.QUALITY));
    assertEquals("1080p", v.cycle(VideoSettings.QUALITY, 1));
    assertEquals("4K", v.cycle(VideoSettings.QUALITY, -1));
    // AUTO -> OFF -> 60 Hz -> 50 Hz -> AUTO when stepping backwards
    assertEquals("OFF", v.cycle(VideoSettings.FLICKER, -1));
    assertEquals("60 Hz", v.cycle(VideoSettings.FLICKER, -1));
    assertEquals("50 Hz", v.cycle(VideoSettings.FLICKER, -1));
    assertEquals("AUTO", v.cycle(VideoSettings.FLICKER, -1));
    assertEquals("180", v.cycle(VideoSettings.CLIP_LIMIT, 1));
    assertEquals("3:00", v.clipLimitLabel());
    assertEquals("60", v.cycle(VideoSettings.CLIP_LIMIT, 1));
    assertEquals("1:00", v.clipLimitLabel());
    assertEquals("300", v.cycle(VideoSettings.CLIP_LIMIT, 1));
    assertEquals("5:00", v.clipLimitLabel());

    assertFalse(v.set(VideoSettings.CODEC, "AV1"));
    assertFalse(v.set("nope", "ON"));
    assertFalse(v.set(VideoSettings.CODEC, null));
    assertEquals("H.264", v.get(VideoSettings.CODEC));
    assertTrue(v.set(VideoSettings.CODEC, "HEVC"));
    assertTrue(v.hevc());
    assertEquals("", v.cycle("nope", 1));
  }

  @Test
  public void clipLimitNeverLeavesTheFiveMinuteMaximum() {
    VideoSettings v = new VideoSettings();
    for (int i = 0; i < 9; i++) {
      int seconds = v.clipLimitSeconds();
      assertTrue("limit " + seconds, seconds == 60 || seconds == 180 || seconds == 300);
      assertTrue(seconds <= 300);
      v.cycle(VideoSettings.CLIP_LIMIT, 1);
    }
    assertFalse(v.set(VideoSettings.CLIP_LIMIT, "600"));
    assertEquals(300, v.clipLimitSeconds());
    assertFalse(v.set(VideoSettings.CLIP_LIMIT, "abc"));
    assertEquals(300, v.clipLimitSeconds());
  }

  @Test
  public void frameSizeFollowsShapeAndQuality() {
    VideoSettings v = new VideoSettings();
    assertPair(new int[] {1080, 1920}, v.frameSize(false));
    assertPair(new int[] {1920, 1080}, v.frameSize(true));
    v.set(VideoSettings.SHAPE, "4:3");
    assertPair(new int[] {1080, 1440}, v.frameSize(false));
    assertPair(new int[] {1440, 1080}, v.frameSize(true));
    v.set(VideoSettings.SHAPE, "1:1");
    assertPair(new int[] {1080, 1080}, v.frameSize(false));
    assertPair(new int[] {1080, 1080}, v.frameSize(true));
    v.set(VideoSettings.QUALITY, "4K");
    assertPair(new int[] {2160, 2160}, v.frameSize(false));
    v.set(VideoSettings.SHAPE, "BODY");
    assertPair(new int[] {2160, 3840}, v.frameSize(false));
    assertPair(new int[] {3840, 2160}, v.frameSize(true));
    v.set(VideoSettings.SHAPE, "4:3");
    assertPair(new int[] {2160, 2880}, v.frameSize(false));
    assertPair(new int[] {2880, 2160}, v.frameSize(true));

    for (String quality : VideoSettings.QUALITIES) {
      v.set(VideoSettings.QUALITY, quality);
      int shortSide = "4K".equals(quality) ? 2160 : 1080;
      for (String shape : VideoSettings.SHAPES) {
        v.set(VideoSettings.SHAPE, shape);
        for (boolean sideways : new boolean[] {false, true}) {
          int[] size = v.frameSize(sideways);
          assertTrue("even width " + shape, size[0] % 2 == 0);
          assertTrue("even height " + shape, size[1] % 2 == 0);
          assertEquals("short side of " + quality + " " + shape, shortSide, Math.min(size[0], size[1]));
          assertTrue("long side of " + quality + " " + shape, Math.max(size[0], size[1]) >= shortSide);
        }
      }
    }
  }

  @Test
  public void fourThreeAndSquareTakeTheStreamsWholePicture() {
    VideoSettings v = new VideoSettings();
    v.set(VideoSettings.QUALITY, "4K");
    assertTrue(v.isBodyShape());
    // 9:16 stays UHD whatever the stream
    assertPair(new int[] {2160, 3840}, v.frameSizeFor(false, 4080, 3060));
    assertPair(new int[] {3840, 2160}, v.frameSizeFor(true, 4080, 3060));
    v.set(VideoSettings.SHAPE, "4:3");
    assertFalse(v.isBodyShape());
    assertPair(new int[] {3060, 4080}, v.frameSizeFor(false, 4080, 3060));
    assertPair(new int[] {4080, 3060}, v.frameSizeFor(true, 4080, 3060));
    assertPair(new int[] {3024, 4032}, v.frameSizeFor(false, 4032, 3024));
    assertPair(new int[] {2160, 2880}, v.frameSizeFor(false, 2880, 2160));
    v.set(VideoSettings.SHAPE, "1:1");
    assertPair(new int[] {3060, 3060}, v.frameSizeFor(false, 4080, 3060));
    assertPair(new int[] {2160, 2160}, v.frameSizeFor(false, 2880, 2160));
    // an unknown stream falls back to the UHD frame for the shape
    v.set(VideoSettings.SHAPE, "4:3");
    assertPair(new int[] {2160, 2880}, v.frameSizeFor(false, 0, 0));
    // 1080p does not depend on the stream
    v.set(VideoSettings.QUALITY, "1080p");
    assertPair(new int[] {1080, 1440}, v.frameSizeFor(false, 4080, 3060));
    assertPair(new int[] {1440, 1080}, v.frameSizeFor(true, 4080, 3060));
    for (String quality : VideoSettings.QUALITIES) {
      v.set(VideoSettings.QUALITY, quality);
      for (String shape : VideoSettings.SHAPES) {
        v.set(VideoSettings.SHAPE, shape);
        for (boolean sideways : new boolean[] {false, true}) {
          int[] size = v.frameSizeFor(sideways, 4080, 3060);
          assertTrue("even width " + quality + " " + shape, size[0] % 2 == 0);
          assertTrue("even height " + quality + " " + shape, size[1] % 2 == 0);
          assertTrue("the frame fits the stream", v.frameFitsStream(4080, 3060));
        }
      }
    }
  }

  @Test
  public void fourKIsOnlyHonestOnAStreamThatFillsTheFrame() {
    VideoSettings v = new VideoSettings();
    assertTrue("1080p never claims 4K", v.frameFitsStream(1920, 1080));
    v.set(VideoSettings.QUALITY, "4K");
    assertTrue(v.is4K());
    assertFalse("no stream open", v.frameFitsStream(0, 0));
    assertFalse("a 1080p stream is not 4K", v.frameFitsStream(1920, 1080));
    assertFalse("a 1440p stream is not 4K", v.frameFitsStream(2560, 1440));
    assertTrue("a UHD stream", v.frameFitsStream(3840, 2160));
    assertFalse("a 4:3 UHD stream cannot fill 9:16", v.frameFitsStream(2880, 2160));
    v.set(VideoSettings.SHAPE, "4:3");
    assertTrue("a 4:3 UHD stream", v.frameFitsStream(2880, 2160));
    assertTrue("the sensor's own picture", v.frameFitsStream(4080, 3060));
    assertFalse("a 1080p 4:3 stream", v.frameFitsStream(1920, 1440));
    v.set(VideoSettings.SHAPE, "1:1");
    assertTrue("the sensor's own picture", v.frameFitsStream(4080, 3060));
    assertFalse("a 1080p 4:3 stream", v.frameFitsStream(1920, 1440));
  }

  @Test
  public void aspectAndLabelsTrackTheShape() {
    VideoSettings v = new VideoSettings();
    assertEquals(9.0 / 16, v.portraitAspect(), 1e-9);
    assertEquals("9:16", v.frameRatioLabel(false));
    assertEquals("16:9", v.frameRatioLabel(true));
    v.set(VideoSettings.SHAPE, "4:3");
    assertEquals(0.75, v.portraitAspect(), 1e-9);
    assertEquals("3:4", v.frameRatioLabel(false));
    assertEquals("4:3", v.frameRatioLabel(true));
    v.set(VideoSettings.SHAPE, "1:1");
    assertEquals(1, v.portraitAspect(), 1e-9);
    assertEquals("1:1", v.frameRatioLabel(false));
    assertEquals("1:1", v.frameRatioLabel(true));
    // An unknown shape is rejected outright and leaves the previous choice in place.
    assertFalse(v.set(VideoSettings.SHAPE, "bogus"));
    assertEquals("1:1", v.get(VideoSettings.SHAPE));
    assertEquals(1, v.portraitAspect(), 1e-9);
  }

  @Test
  public void bitratesScaleWithTheFrameCodecAndBitrateRow() {
    VideoSettings v = new VideoSettings();
    assertEquals(10_000_000, v.videoBitrate(1080, 1920));
    v.set(VideoSettings.BITRATE, "HIGH");
    assertEquals(17_000_000, v.videoBitrate(1080, 1920));
    v.set(VideoSettings.BITRATE, "STANDARD");
    v.set(VideoSettings.CODEC, "HEVC");
    assertEquals(7_500_000, v.videoBitrate(1080, 1920));
    v.set(VideoSettings.CODEC, "H.264");
    // A square 4K frame carries fewer pixels than 16:9 4K, so it needs a lower bitrate.
    assertTrue(v.videoBitrate(2160, 2160) < v.videoBitrate(2160, 3840));
    assertEquals(40_000_000, v.videoBitrate(2160, 3840));
    assertEquals(22_500_000, v.videoBitrate(2160, 2160));
    assertEquals(96_000, v.audioBitrate());
    assertEquals(1, v.audioChannels());
    v.set(VideoSettings.AUDIO_QUALITY, "HIGH");
    assertEquals(192_000, v.audioBitrate());
    assertEquals(2, v.audioChannels());
  }

  @Test
  public void saveAndRestoreRoundTripsAndIgnoresRubbish() {
    VideoSettings v = new VideoSettings();
    v.set(VideoSettings.QUALITY, "4K");
    v.set(VideoSettings.SHAPE, "4:3");
    v.set(VideoSettings.CODEC, "HEVC");
    v.set(VideoSettings.CLIP_LIMIT, "60");
    v.set(VideoSettings.MIC_TUNING, "RAW");
    Map<String, String> saved = v.toMap();
    assertEquals(13, saved.size());

    VideoSettings other = new VideoSettings();
    other.fromMap(saved);
    assertEquals("4K", other.get(VideoSettings.QUALITY));
    assertEquals("4:3", other.get(VideoSettings.SHAPE));
    assertEquals("HEVC", other.get(VideoSettings.CODEC));
    assertEquals(60, other.clipLimitSeconds());
    assertEquals("RAW", other.micTuning());

    Map<String, Object> junk = new HashMap<>();
    junk.put(VideoSettings.CODEC, "VP9");
    junk.put("unknown", "ON");
    junk.put(VideoSettings.QUALITY, 7);
    other.fromMap(junk);
    assertEquals("HEVC", other.get(VideoSettings.CODEC));
    assertEquals("4K", other.get(VideoSettings.QUALITY));
    other.fromMap(null);
    assertEquals("4K", other.get(VideoSettings.QUALITY));
  }

  private static void assertPair(int[] expected, int[] actual) {
    assertEquals(expected[0], actual[0]);
    assertEquals(expected[1], actual[1]);
  }
}
