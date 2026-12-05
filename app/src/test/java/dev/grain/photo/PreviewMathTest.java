package dev.grain.photo;
import org.junit.Test;
import static org.junit.Assert.*;
public class PreviewMathTest {
  @Test public void portraitRearDoesNotRotateSensorTwice(){float[] p=PreviewMath.destinationCorners(300,400,1440,1080,90,0,1);assertArrayEquals(new float[]{0,0,300,0,300,400,0,400},p,.01f);}
  @Test public void portraitFrontDoesNotRotateSensorTwice(){float[] p=PreviewMath.destinationCorners(300,400,1440,1080,270,0,1);assertArrayEquals(new float[]{0,0,300,0,300,400,0,400},p,.01f);}
  @Test public void squarePreviewCropsWithoutStretch(){float[] p=PreviewMath.destinationCorners(300,300,1440,1080,90,0,1);assertArrayEquals(new float[]{0,-50,300,-50,300,350,0,350},p,.01f);}
  @Test public void digitalZoomScalesAboutCenter(){float[] p=PreviewMath.destinationCorners(300,400,1440,1080,90,0,2);assertArrayEquals(new float[]{-150,-200,450,-200,450,600,-150,600},p,.01f);}
  @Test public void upsideDownDisplayGetsOnlyItsOwnRotation(){float[] p=PreviewMath.destinationCorners(300,400,1440,1080,90,180,1);assertArrayEquals(new float[]{300,400,0,400,0,0,300,0},p,.01f);}
  @Test public void landscapeDisplayPreservesCenter(){float[] p=PreviewMath.destinationCorners(400,300,1440,1080,90,90,1);for(int i=0;i<4;i++){assertEquals(400,p[i*2]+p[((i+2)%4)*2],.01f);assertEquals(300,p[i*2+1]+p[((i+2)%4)*2+1],.01f);}}
  @Test public void readBackIsHeldOffWhileThePreviewSettles(){assertFalse(PreviewMath.canReadBack(1000,1500,true,100,100));assertFalse(PreviewMath.canReadBack(1499,1500,true,100,100));assertTrue(PreviewMath.canReadBack(1500,1500,true,100,100));}
  @Test public void readBackNeedsASurface(){assertFalse(PreviewMath.canReadBack(2000,0,false,100,100));}
  @Test public void readBackNeedsASizedView(){assertFalse(PreviewMath.canReadBack(2000,0,true,0,100));assertFalse(PreviewMath.canReadBack(2000,0,true,100,0));}
  @Test public void readBackRejectsABitmapSmallerThanThePixelsWeWant(){assertTrue(PreviewMath.fitsTarget(160,120,160,120));assertFalse(PreviewMath.fitsTarget(159,120,160,120));assertFalse(PreviewMath.fitsTarget(160,120,160,121));assertFalse(PreviewMath.fitsTarget(0,0,160,120));}
  @Test public void aBiggerBitmapStillFits(){assertTrue(PreviewMath.fitsTarget(1920,1200,160,120));}

  // ── a phone held sideways: the view stays upright, the picture turns inside it ──

  @Test public void sidewaysViewfinderShowsTheWholePictureNotAZoom(){
    // the phone's own upright view with a 16:9 stream behind it, the screen turned a quarter
    for(int rot: new int[]{90,270}){
      float[] p=PreviewMath.destinationCorners(1080,1920,1920,1080,90,rot,1);
      float w=Math.max(p[0],Math.max(p[2],Math.max(p[4],p[6])))-Math.min(p[0],Math.min(p[2],Math.min(p[4],p[6])));
      float h=Math.max(p[1],Math.max(p[3],Math.max(p[5],p[7])))-Math.min(p[1],Math.min(p[3],Math.min(p[5],p[7])));
      assertEquals("width at "+rot,1080,w,.01f);
      assertEquals("height at "+rot,1920,h,.01f);
      // the picture is turned the opposite way to the screen, so that it reads upright on it
      assertEquals("turn at "+rot,(360-rot)%360,PreviewMath.turnOf(p));
    }
  }

  @Test public void pictureTurnIsReadFromTheCornerOrder(){
    assertEquals(0,PreviewMath.turnOf(new float[]{0,0,10,0,10,20,0,20}));
    assertEquals(90,PreviewMath.turnOf(new float[]{10,0,10,20,0,20,0,0}));
    assertEquals(180,PreviewMath.turnOf(new float[]{10,20,0,20,0,0,10,0}));
    assertEquals(270,PreviewMath.turnOf(new float[]{0,20,0,0,10,0,10,20}));
    // the viewfinder's own picture is never turned
    assertEquals(0,PreviewMath.turnOf(PreviewMath.destinationCorners(1080,1920,1920,1080,90,0,1)));
    assertEquals(180,PreviewMath.turnOf(PreviewMath.destinationCorners(1080,1920,1920,1080,90,180,1)));
  }

  @Test public void turnIntoFrameTurnsAboutTheMiddle(){
    assertArrayEquals(new float[]{.25f,.75f},PreviewMath.turnIntoFrame(.25f,.75f,0),1e-6f);
    assertArrayEquals(new float[]{.25f,.25f},PreviewMath.turnIntoFrame(.25f,.75f,90),1e-6f);
    assertArrayEquals(new float[]{.75f,.25f},PreviewMath.turnIntoFrame(.25f,.75f,180),1e-6f);
    assertArrayEquals(new float[]{.75f,.75f},PreviewMath.turnIntoFrame(.25f,.75f,270),1e-6f);
  }

  @Test public void clipFrameIsFullAndUprightAtEveryScreenTurn(){
    // BODY, 4:3 and 1:1 on a 1080-wide screen, plus the 706 x 1254 view of the phone that reported this
    for(int[] view: new int[][]{{1080,1920},{1080,1440},{1080,1080},{706,1254}}){
      for(int rot: new int[]{0,90,180,270}){
        float[] p=PreviewMath.destinationCorners(view[0],view[1],1920,1080,90,rot,1);
        int clipTurn=(360-PreviewMath.turnOf(p))%360;
        float[][] q=new float[4][];
        float minX=9,maxX=-9,minY=9,maxY=-9;
        for(int i=0;i<4;i++){
          q[i]=PreviewMath.turnIntoFrame(p[i*2]/view[0],p[i*2+1]/view[1],clipTurn);
          minX=Math.min(minX,q[i][0]);maxX=Math.max(maxX,q[i][0]);
          minY=Math.min(minY,q[i][1]);maxY=Math.max(maxY,q[i][1]);
        }
        String tag="view "+view[0]+"x"+view[1]+" screen turned "+rot+": ";
        assertTrue(tag+"leaves a black bar",minX<=.001f&&maxX>=.999f&&minY<=.001f&&maxY>=.999f);
        // the picture's up (BL -> TL) is the frame's up; its right (TL -> TR) is the frame's right
        assertEquals(tag+"up is skewed",0,q[0][0]-q[3][0],.001f);
        assertTrue(tag+"picture is upside down",q[0][1]<q[3][1]);
        assertTrue(tag+"picture is mirrored",q[1][0]>q[0][0]);
        assertEquals(tag+"right is skewed",0,q[1][1]-q[0][1],.001f);
      }
    }
  }

  @Test public void clipFrameShapeFollowsTheTurnedViewfinder(){
    VideoSettings v=new VideoSettings();
    for(String shape: new String[]{"BODY","4:3","1:1"}){
      v.set(VideoSettings.SHAPE,shape);
      int[] upright=v.frameSize(false);
      for(int rot: new int[]{0,90,180,270}){
        boolean sideways=rot%180!=0;
        int[] size=v.frameSize(sideways);
        double viewAspect=sideways?(double)upright[1]/upright[0]:(double)upright[0]/upright[1];
        assertEquals(shape+" at "+rot,viewAspect,(double)size[0]/size[1],.01);
      }
    }
  }
}
