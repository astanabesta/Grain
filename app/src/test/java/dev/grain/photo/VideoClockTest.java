package dev.grain.photo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Picture/sound timestamps in a clip, and the REC pill's clock. */
public class VideoClockTest {

  @Test
  public void pictureTimestampsStartAtZeroAndNeverGoBackwards() {
    long start = 1_000_000_000_000L;
    assertEquals(0, VideoClock.videoPtsNanos(start, start));
    assertEquals(0, VideoClock.videoPtsNanos(start - 5_000_000L, start));
    assertEquals(33_333_333L, VideoClock.videoPtsNanos(start + 33_333_333L, start));
    assertEquals(0, VideoClock.videoPtsNanos(5_000L, 0));
  }

  @Test
  public void encoderTimestampsAreMeasuredFromTheirFirstOne() {
    // an encoder that starts at zero is left alone
    assertEquals(0, VideoClock.relative(0, 0));
    assertEquals(33_333, VideoClock.relative(33_333, 0));
    // one that passes the frame clock through starts at zero as well
    long first = 812_345_678_901L;
    assertEquals(0, VideoClock.relative(first, first));
    assertEquals(66_667, VideoClock.relative(first + 66_667, first));
    assertEquals(0, VideoClock.relative(first - 10, first));
  }

  @Test
  public void soundWaitsForTheFirstPicture() {
    long start = 2_000_000_000_000L;
    long chunk = 20_000_000L; // 20 ms of audio
    assertFalse("no picture yet", VideoClock.keepAudio(start - chunk, start, 0));
    assertFalse("chunk ended well before the picture", VideoClock.keepAudio(start - 100_000_000L, start - 80_000_000L, start));
    assertTrue("chunk straddles the first picture", VideoClock.keepAudio(start - chunk, start, start));
    assertTrue("chunk after the picture", VideoClock.keepAudio(start + chunk, start + 2 * chunk, start));
    assertEquals(0, VideoClock.audioPtsUs(start - chunk, start));
    assertEquals(40_000, VideoClock.audioPtsUs(start + 40_000_000L, start));
  }

  @Test
  public void timestampsStayStrictlyIncreasing() {
    assertEquals(1000, VideoClock.monotonic(1000, 999));
    assertEquals(1001, VideoClock.monotonic(1000, 1000));
    assertEquals(1001, VideoClock.monotonic(900, 1000));
    assertEquals(0, VideoClock.monotonic(0, -1));
  }

  @Test
  public void pillClockIsMinutesAndSeconds() {
    assertEquals("0:00", VideoClock.mmss(0));
    assertEquals("0:07", VideoClock.mmss(7));
    assertEquals("0:59", VideoClock.mmss(59));
    assertEquals("1:00", VideoClock.mmss(60));
    assertEquals("4:52", VideoClock.mmss(292));
    assertEquals("5:00", VideoClock.mmss(300));
    assertEquals("0:00", VideoClock.mmss(-5));
  }
}
