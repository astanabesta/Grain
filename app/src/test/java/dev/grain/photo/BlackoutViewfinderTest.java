package dev.grain.photo;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BlackoutViewfinderTest {

  @Test
  public void optionBBlackoutViewfinderHidesShutterAndPlacesPreviewInTopLeftEyepiece() {
    Context ctx = RuntimeEnvironment.getApplication();
    AtomicInteger lastKey = new AtomicInteger(-1);
    AtomicBoolean tappedPreview = new AtomicBoolean(false);

    CameraBack back =
        new CameraBack(
            ctx,
            new CameraBack.Host() {
              @Override
              public void key(int key, int value) {
                lastKey.set(key);
              }

              @Override
              public void lcdTap(float rawX, float rawY, float x, float y) {
                tappedPreview.set(true);
              }

              @Override
              public void lcdHold(float x, float y, boolean held) {}

              @Override
              public void pinch(float factor) {}

              @Override
              public void previewRect(RectF rect) {}
            });

    back.measure(
        View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(860, View.MeasureSpec.EXACTLY));
    back.layout(0, 0, 400, 860);
    assertEquals(View.VISIBLE, back.shutter.getVisibility());
    assertEquals(View.VISIBLE, back.eyepiece.getVisibility());

    // Clicking the top-left viewfinder eyepiece triggers K_EYE
    back.eyepiece.performClick();
    assertEquals(CameraBack.K_EYE, lastKey.get());

    // Enter Blackout Viewfinder (Option B + Shutter Ring Hidden)
    back.setEvf(true);
    back.measure(
        View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(860, View.MeasureSpec.EXACTLY));
    back.layout(0, 0, 400, 860);

    assertEquals(View.GONE, back.shutter.getVisibility());
    assertEquals(View.GONE, back.evfBack.getVisibility());
    assertEquals(View.GONE, back.q.getVisibility());
    assertEquals(View.GONE, back.eyepiece.getVisibility());

    RectF vf = back.screenRect();
    assertEquals(16f, vf.left, 0.5f);
    assertEquals(12f, vf.top, 0.5f);
    assertEquals(152f, vf.right, 0.5f);
    assertEquals(104f, vf.bottom, 0.5f);

    // Tapping inside the live top-left viewfinder preview focuses without exiting blackout
    lastKey.set(-1);
    dispatchTap(back.osd, 60f, 50f);
    assertTrue(tappedPreview.get());
    assertEquals(-1, lastKey.get());

    // Tapping in the blacked-out area exits back to the camera body (K_EVF_BACK)
    tappedPreview.set(false);
    dispatchTap(back.osd, 240f, 500f);
    assertFalse(tappedPreview.get());
    assertEquals(CameraBack.K_EVF_BACK, lastKey.get());

    // Landscape Blackout Viewfinder keeps preview in the top-left eyepiece corner
    back.setLandscape(true);
    back.measure(
        View.MeasureSpec.makeMeasureSpec(860, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY));
    back.layout(0, 0, 860, 400);
    RectF landVf = back.screenRect();
    assertEquals(32f, landVf.left, 0.5f);
    assertEquals(8f, landVf.top, 0.5f);
    assertEquals(184f, landVf.right, 0.5f);
    assertEquals(110f, landVf.bottom, 0.5f);
    assertEquals(View.GONE, back.shutter.getVisibility());
  }

  @Test
  public void commandSliderEmitsContinuousZoomDeltasInPlaybackAndDiscreteStepsOtherwise() {
    Context ctx = RuntimeEnvironment.getApplication();
    AtomicBoolean continuousMode = new AtomicBoolean(false);
    AtomicInteger discreteSteps = new AtomicInteger(0);
    final float[] slideSum = {0f};

    CameraBack back =
        new CameraBack(
            ctx,
            new CameraBack.Host() {
              @Override
              public void key(int key, int value) {
                if (key == CameraBack.K_COMMAND) discreteSteps.addAndGet(value);
              }

              @Override
              public boolean commandContinuousZoom() {
                return continuousMode.get();
              }

              @Override
              public void commandSlide(float deltaUnits) {
                slideSum[0] += deltaUnits;
              }

              @Override
              public void lcdTap(float rawX, float rawY, float x, float y) {}

              @Override
              public void lcdHold(float x, float y, boolean held) {}

              @Override
              public void pinch(float factor) {}

              @Override
              public void previewRect(RectF rect) {}
            });

    back.measure(
        View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(860, View.MeasureSpec.EXACTLY));
    back.layout(0, 0, 400, 860);

    // 1. In camera/menu mode (continuousMode == false), dragging emits discrete K_COMMAND steps
    long now = SystemClock.uptimeMillis();
    MotionEvent d1 = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 20f, 12f, 0);
    MotionEvent m1 = MotionEvent.obtain(now, now + 16, MotionEvent.ACTION_MOVE, 68f, 12f, 0);
    MotionEvent u1 = MotionEvent.obtain(now, now + 32, MotionEvent.ACTION_UP, 68f, 12f, 0);
    back.command.dispatchTouchEvent(d1);
    back.command.dispatchTouchEvent(m1);
    back.command.dispatchTouchEvent(u1);
    d1.recycle();
    m1.recycle();
    u1.recycle();
    assertTrue(discreteSteps.get() > 0);
    assertEquals(0f, slideSum[0], 1e-4f);

    // 2. In playback mode (continuousMode == true), dragging emits smooth commandSlide deltas
    continuousMode.set(true);
    discreteSteps.set(0);
    MotionEvent d2 = MotionEvent.obtain(now + 50, now + 50, MotionEvent.ACTION_DOWN, 20f, 12f, 0);
    MotionEvent m2 = MotionEvent.obtain(now + 50, now + 66, MotionEvent.ACTION_MOVE, 55f, 12f, 0);
    MotionEvent m3 = MotionEvent.obtain(now + 50, now + 82, MotionEvent.ACTION_MOVE, 35f, 12f, 0);
    MotionEvent u2 = MotionEvent.obtain(now + 50, now + 98, MotionEvent.ACTION_UP, 35f, 12f, 0);
    back.command.dispatchTouchEvent(d2);
    back.command.dispatchTouchEvent(m2);
    assertTrue(slideSum[0] > 10f);
    float zoomedInDelta = slideSum[0];
    back.command.dispatchTouchEvent(m3);
    assertTrue(slideSum[0] < zoomedInDelta);
    back.command.dispatchTouchEvent(u2);
    d2.recycle();
    m2.recycle();
    m3.recycle();
    u2.recycle();
    assertEquals(0, discreteSteps.get());
  }

  @Test
  public void mainActivityOpensCleanlyAndCyclesThroughEveryDriveMode() throws Exception {
    Context app = RuntimeEnvironment.getApplication();
    app.getSharedPreferences("grain", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("onboardingDone", true)
        .putBoolean("notifyUpdates", false)
        .commit();

    ActivityController<MainActivity> controller =
        Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity activity = controller.get();
    assertFalse("MainActivity must not fail startup", activity.startupFailed);

    // Cycle around every stop on the DRIVE dial (HI-RES 1/2/3, MERGE, VIDEO) and back to SINGLE.
    for (int i = 0; i < MainActivity.DRIVES.length; i++) {
      activity.key(CameraBack.K_DRIVE, 0);
    }
    activity.key(CameraBack.K_Q, 0);
    activity.key(CameraBack.K_Q, 0);

    // VIDEO: the menu gains its tab, its rows change the clip's shape, and the shutter asks for
    // what a clip needs instead of taking a photo. None of it may crash without a camera.
    for (int i = 0; i < MainActivity.DRIVES.length - 1; i++) {
      activity.key(CameraBack.K_DRIVE, 0);
    }
    activity.key(CameraBack.K_OK, 0); // MENU
    // The strip must list the VIDEO tab where its rows are: I.Q., AF, SHOOT, SET UP, VIDEO.
    assertArrayEquals(
        new String[] {"I.Q.", "AF", "SHOOT", "SET UP", "VIDEO"},
        (String[]) menuMethod("menuTabs").invoke(activity));
    for (int i = 0; i < 4; i++) activity.key(CameraBack.K_LEVER, CameraBack.LEVER_RIGHT);
    assertEquals("VIDEO QUALITY", firstRow(activity, 4));
    assertEquals("SOUNDS", firstRow(activity, 3));
    activity.key(CameraBack.K_COMMAND, 1); // VIDEO QUALITY -> 4K
    activity.key(CameraBack.K_LEVER, CameraBack.LEVER_DOWN); // FRAME SHAPE
    activity.key(CameraBack.K_COMMAND, 1); // -> 4:3
    activity.key(CameraBack.K_LEVER, CameraBack.LEVER_DOWN); // BITRATE
    activity.key(CameraBack.K_LEVER, CameraBack.LEVER_DOWN); // CODEC
    activity.key(CameraBack.K_COMMAND, 1); // -> HEVC
    activity.key(CameraBack.K_SHUTTER, 0); // no camera permission here: explains, does not record
    activity.key(CameraBack.K_DISP, 0); // closes the menu
    activity.key(CameraBack.K_SHUTTER, 0);
    assertFalse(activity.startupFailed);

    controller.pause().stop().destroy();
  }

  private static java.lang.reflect.Method menuMethod(String name) throws Exception {
    java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod(name);
    m.setAccessible(true);
    return m;
  }

  /** The name of the first row of a menu tab, or {@code null} when the menu is not open. */
  private static String firstRow(MainActivity activity, int tab) throws Exception {
    java.lang.reflect.Method items = MainActivity.class.getDeclaredMethod("menuItems", int.class);
    items.setAccessible(true);
    Object list = items.invoke(activity, tab);
    if (!(list instanceof java.util.List) || ((java.util.List<?>) list).isEmpty()) return null;
    Object item = ((java.util.List<?>) list).get(0);
    java.lang.reflect.Field name = item.getClass().getDeclaredField("name");
    name.setAccessible(true);
    return (String) name.get(item);
  }

  private static void dispatchTap(View target, float x, float y) {
    long now = SystemClock.uptimeMillis();
    MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
    MotionEvent up = MotionEvent.obtain(now, now + 25, MotionEvent.ACTION_UP, x, y, 0);
    target.dispatchTouchEvent(down);
    target.dispatchTouchEvent(up);
    down.recycle();
    up.recycle();
  }
}
