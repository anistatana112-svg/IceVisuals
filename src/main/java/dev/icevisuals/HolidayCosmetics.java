package dev.icevisuals;

import java.util.*;
import java.io.*;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** Original solid, shaded headwear and the supplied portrait cape. */
final class HolidayCosmetics {
 static final int HEAD_COUNT=6;
 private static final int WHITE=0xFFF4FAFF,RED=0xFFD52741,BLUE=0xFF3F88C9,GREEN=0xFF147755,GOLD=0xFFF2CC68;
 static void hat(List<CosmeticWorldRenderer.Face> o,int style){
  // Raised above the outer skin layer, no geometry below the crown of the head.
  if(style==3||style==4){
   int col=style==3?RED:BLUE;
   ShoulderPets.ellipsoid(o,0,.235f,0,.305f,.065f,.305f,WHITE,24,6);
   ShoulderPets.cone(o,0,.255f,0,.025f,.23f,-.015f,.272f,.172f,col,24);
   ShoulderPets.cone(o,.025f,.485f,-.015f,.115f,.17f,-.04f,.172f,.078f,col,20);
   ShoulderPets.cone(o,.14f,.655f,-.055f,.11f,-.06f,-.025f,.078f,.025f,col,16);
   ShoulderPets.ellipsoid(o,.26f,.59f,-.08f,.075f,.075f,.075f,WHITE,16,8);
   if(style==4)for(int i=0;i<8;i++){double a=i*Math.PI/4;ShoulderPets.ellipsoid(o,(float)Math.cos(a)*.269f,.31f,(float)Math.sin(a)*.269f,.023f,.023f,.023f,GOLD,8,4);}
  }else{
   // Green elf cap, broad velvet band, bent tip and a golden bell.
   ShoulderPets.ellipsoid(o,0,.24f,0,.305f,.065f,.305f,RED,24,6);
   ShoulderPets.cone(o,0,.255f,0,0,.22f,0,.27f,.16f,GREEN,24);
   ShoulderPets.cone(o,0,.475f,0,-.14f,.17f,.01f,.16f,.075f,GREEN,20);
   ShoulderPets.cone(o,-.14f,.645f,.01f,-.13f,-.075f,.01f,.075f,.018f,GREEN,16);
   ShoulderPets.ellipsoid(o,-.285f,.555f,.02f,.052f,.056f,.052f,GOLD,12,6);
   for(int i=0;i<8;i++){double a=i*Math.PI/4;ShoulderPets.ellipsoid(o,(float)Math.cos(a)*.294f,.24f,(float)Math.sin(a)*.294f,.024f,.024f,.024f,GOLD,8,4);}
  }
 }
 static List<CosmeticWorldRenderer.Face> cape(int step){
  var o=new ArrayList<CosmeticWorldRenderer.Face>();
  try(var in=HolidayCosmetics.class.getResourceAsStream("/assets/icevisuals/portrait-cape.png.b64")){
   if(in==null)return List.of();
   var im=ImageIO.read(new ByteArrayInputStream(Base64.getMimeDecoder().decode(in.readAllBytes())));
   int w=im.getWidth(),h=im.getHeight();var m=new Matrix4f();
   // Thin, solid fabric with an image on the outer face and a dark lining.
   for(int y=0;y<h;y+=step)for(int x=0;x<w;x+=step){
    float a=(.5f-x/(float)w)*.64f,b=(.5f-Math.min(w,x+step)/(float)w)*.64f,top=-y/(float)h*.94f,bottom=-Math.min(h,y+step)/(float)h*.94f;
    int r=0,g=0,b0=0,n=0;for(int yy=y;yy<Math.min(h,y+step);yy++)for(int xx=x;xx<Math.min(w,x+step);xx++){int c=im.getRGB(xx,yy);r+=(c>>16)&255;g+=(c>>8)&255;b0+=c&255;n++;}
    int color=0xff000000|(r/n)<<16|(g/n)<<8|(b0/n);
    CosmeticWorldRenderer.quad(o,m,color,v(a,top,-.026f),v(b,top,-.026f),v(b,bottom,-.026f),v(a,bottom,-.026f));
   }
   CosmeticWorldRenderer.quad(o,m,0xFF172E3C,v(-.32f,0,0),v(.32f,0,0),v(.32f,-.94f,0),v(-.32f,-.94f,0));
   for(float x:new float[]{-.32f,.32f})CosmeticWorldRenderer.quad(o,m,0xFF74C5D7,v(x,0,0),v(x,0,-.026f),v(x,-.94f,-.026f),v(x,-.94f,0));
   for(float y:new float[]{0,-.94f})CosmeticWorldRenderer.quad(o,m,0xFF74C5D7,v(-.32f,y,0),v(.32f,y,0),v(.32f,y,-.026f),v(-.32f,y,-.026f));
  }catch(Exception e){org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Portrait cape unavailable",e);}
  return List.copyOf(o);
 }
 private static float[] v(float x,float y,float z){return new float[]{x,y,z};}
}
