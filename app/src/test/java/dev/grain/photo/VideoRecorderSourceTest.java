package dev.grain.photo;

import static org.junit.Assert.assertEquals;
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
 * Guards the encoder call order in VideoRecorder's source. MediaCodec only hands out an input
 * surface while it is configured and not yet started; v0.9.47 asked for it after start() and every
 * recording failed on a real phone. No Android runtime is needed to check the order.
 */
public class VideoRecorderSourceTest {

  @Test
  public void inputSurfaceIsCreatedBetweenConfigureAndStart() {
    String body = body(source(), "private MediaCodec surfaceEncoder(");
    int configure = body.indexOf(".configure(");
    int surface = body.indexOf(".createInputSurface()");
    int start = body.indexOf(".start()");
    assertTrue("configure() must come first", configure >= 0);
    assertTrue("createInputSurface() must follow configure()", surface > configure);
    assertTrue("start() must follow createInputSurface()", start > surface);
  }

  @Test
  public void onlyTheSurfaceEncoderAsksForAnInputSurface() {
    String src = source();
    // the leading dot keeps the mention in the method's own javadoc out of the count
    assertEquals("exactly one createInputSurface() call", 1, count(src, ".createInputSurface()"));
    String opener = body(src, "private MediaCodec openVideoEncoder(");
    assertTrue("the video encoder goes through surfaceEncoder()", opener.contains("surfaceEncoder("));
    assertFalse("the video encoder must not use the byte-buffer helper", opener.contains("configured("));
    assertFalse("start() must not create the surface itself", body(src, "Surface start() {").contains("createInputSurface"));
  }

  private static int count(String text, String needle) {
    int n = 0;
    for (int at = text.indexOf(needle); at >= 0; at = text.indexOf(needle, at + needle.length())) n++;
    return n;
  }

  /** The text of one method, from its signature to its closing brace at two-space indent. */
  private static String body(String src, String signature) {
    int at = src.indexOf(signature);
    if (at < 0) fail("no method starting with: " + signature);
    int end = src.indexOf("\n  }", at);
    if (end < 0) fail("unterminated method: " + signature);
    return src.substring(at, end);
  }

  /** The recorder's source, found from the working directory or from the compiled test's own place. */
  private static String source() {
    String rel = "src/main/java/dev/grain/photo/VideoRecorder.java";
    List<File> starts = new ArrayList<>();
    starts.add(new File("").getAbsoluteFile());
    try {
      URL where = VideoRecorderSourceTest.class.getProtectionDomain().getCodeSource().getLocation();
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
    fail("VideoRecorder.java not found from " + new File("").getAbsolutePath());
    return "";
  }
}
