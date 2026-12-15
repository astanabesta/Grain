package dev.grain.photo;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * Guards the 4K video session in GrainCamera's source. A 4K preview beside the JPEG/RAW capture
 * streams is a combination most phones refuse, and the fallback then recorded every clip at 1080p
 * ("4K STREAM UNAVAILABLE"). Video takes no stills, so a 4K video session must be the preview
 * alone. No Android runtime is needed to check which outputs the session is given.
 */
public class GrainCameraSourceTest {

  @Test
  public void fourKVideoSessionIsThePreviewAlone() {
    String body = body(source(), "private void createSession(");
    int preview = body.indexOf("outputs.add(previewSurface)");
    int guard = body.indexOf("if (!fourKVideoSession())");
    int jpeg = body.indexOf("outputs.add(jpegReader.getSurface())");
    int raw = body.indexOf("outputs.add(rawReader.getSurface())");
    assertTrue("the preview is always an output", preview >= 0);
    assertTrue("the 4K video guard is missing", guard >= 0);
    assertTrue("the JPEG stream must sit behind the guard", jpeg > guard);
    assertTrue("the RAW stream must sit behind the guard", raw > guard);
    assertFalse("the preview must not sit behind the guard", preview > guard);
    assertTrue("the guard opens a block", body.indexOf("{", guard) < jpeg);
  }

  @Test
  public void theGuardIsVideoModeAndAPreviewLargerThanFullHd() {
    String body = body(source(), "private boolean fourKVideoSession() {");
    assertTrue(body.contains("videoMode"));
    assertTrue(body.contains("s.getWidth() > 1920"));
    assertTrue(body.contains("s.getHeight() > 1920"));
  }

  @Test
  public void stillCaptureIsRefusedWhileTheFourKSessionIsOpen() {
    String body = body(source(), "public void capture(Snapshot snapshot) {");
    int guard = body.indexOf("if (fourKVideoSession())");
    int post = body.indexOf("h.post(");
    assertTrue("capture() must refuse in the 4K video session", guard >= 0);
    assertTrue("and it must refuse before it posts the capture", guard < post);
  }

  @Test
  public void aRefusedFourKStreamFallsBackToTheStandardPreview() {
    String body = body(source(), "public void onConfigureFailed(");
    assertTrue(body.contains("previewMaxLongEdge = 1920"));
    assertTrue(body.contains("listener.previewDowngraded(1920)"));
    assertTrue(body.contains("createSession(token)"));
  }

  @Test
  public void theFullSensorStreamIsTheLargestOneWithThePicturesShape() {
    String src = source();
    assertTrue("open() must ask for the full-sensor stream", src.contains("choosePreviewFullSensor(previewSizes"));
    String body = body(src, "private static Size choosePreviewFullSensor(");
    assertTrue("only streams of the picture's shape count", body.contains("0.02 * desired"));
    assertTrue("1:1 is cropped from the 4:3 picture", body.contains("portraitAspect == 1 ? 4.0 / 3.0"));
    assertTrue("the stream is capped for memory safety", body.contains("16_000_000L"));
  }

  @Test
  public void aRefusedFullSensorStreamKeepsFourKWithTheUhdStream() {
    String body = body(source(), "public void onConfigureFailed(");
    int full = body.indexOf("if (previewFullSensor) {");
    int standard = body.indexOf("previewMaxLongEdge = 1920");
    assertTrue("the full-sensor refusal must be handled", full >= 0);
    assertTrue("and it must come before the 1080p fallback", full < standard);
    assertTrue("it drops the full-sensor request", body.contains("previewFullSensor = false"));
  }

  @Test
  public void closingTheCameraDropsTheRunningStreamSize() {
    String body = body(source(), "public void close() {");
    int drop = body.indexOf("previewSize = null");
    int post = body.indexOf("h.post(");
    assertTrue("close() must drop the stream size", drop >= 0);
    assertTrue("and it must drop it at once, not when the camera thread gets round to it", drop < post);
  }

  /** The text of one method, from its signature to its closing brace at two-space indent. */
  private static String body(String src, String signature) {
    int at = src.indexOf(signature);
    if (at < 0) fail("no method starting with: " + signature);
    int end = src.indexOf("\n  }", at);
    if (end < 0) fail("unterminated method: " + signature);
    return src.substring(at, end);
  }

  /** The camera's source, found from the working directory or from the compiled test's own place. */
  private static String source() {
    String rel = "src/main/java/dev/grain/photo/GrainCamera.java";
    List<File> starts = new ArrayList<>();
    starts.add(new File("").getAbsoluteFile());
    try {
      URL where = GrainCameraSourceTest.class.getProtectionDomain().getCodeSource().getLocation();
      if (where != null) starts.add(new File(where.toURI()));
    } catch (Exception ignored) {
      // no code source: the working directory is the only lead
    }
    for (File start : starts) {
      for (File dir = start; dir != null; dir = dir.getParentFile()) {
        for (String prefix : new String[] {"", "app/"}) {
          File f = new File(dir, prefix + rel);
          if (!f.isFile()) continue;
          try {
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
          } catch (Exception e) {
            fail("could not read " + f + ": " + e);
          }
        }
      }
    }
    fail("GrainCamera.java not found from " + new File("").getAbsolutePath());
    return "";
  }
}
