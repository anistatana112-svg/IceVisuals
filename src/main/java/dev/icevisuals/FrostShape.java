package dev.icevisuals;
import net.minecraft.client.gui.DrawContext;

/** Rounded raster shapes: one central quad and only corner scanlines. */
final class FrostShape {
 static void round(DrawContext c,int x,int y,int w,int h,int r,int color){
  if(w<=0||h<=0)return;
  r=Math.max(0,Math.min(r,Math.min(w,h)/2));
  if(r==0){c.fill(x,y,x+w,y+h,color);return;}
  if(h>r*2)c.fill(x,y+r,x+w,y+h-r,color);
  for(int i=0;i<r;i++){
   double dy=r-i-.5,edge=r-Math.sqrt(Math.max(0,r*r-dy*dy));
   int inset=(int)Math.floor(edge),alpha=(int)Math.round((color>>>24)*(1-(edge-inset)));
   int lo=x+inset,hi=x+w-inset,top=y+i,bottom=y+h-i-1;
   if(hi-lo>2){c.fill(lo+1,top,hi-1,top+1,color);c.fill(lo+1,bottom,hi-1,bottom+1,color);}
   if(hi>lo&&alpha>0){int aa=(alpha<<24)|(color&0xFFFFFF);c.fill(lo,top,lo+1,top+1,aa);c.fill(lo,bottom,lo+1,bottom+1,aa);if(hi-lo>1){c.fill(hi-1,top,hi,top+1,aa);c.fill(hi-1,bottom,hi,bottom+1,aa);}}
  }
 }
 static void snow(DrawContext c,int x,int y){int col=IceUi.accent();c.fill(x-1,y-6,x+1,y+7,col);for(int i=-5;i<=5;i++){c.fill(x+i,y+i/2,x+i+1,y+i/2+1,col);c.fill(x+i,y-i/2,x+i+1,y-i/2+1,col);}}
}
