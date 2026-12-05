package dev.icevisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;

/** Cached, tinted rounded masks; no per-frame scanline generation or texture uploads. */
final class FrostShape {
 private static final int MAX_RADIUS=24,CELL=200,ATLAS_SIZE=5*CELL;
 private static final Identifier MASKS=Identifier.of("icevisuals","textures/gui/rounded_masks.png");
 private FrostShape(){}
 private static void quad(DrawContext c,int x,int y,int w,int h,int u,int v,int rw,int rh,int color){
  if(w>0&&h>0)c.drawTexture(RenderPipelines.GUI_TEXTURED,MASKS,x,y,(float)u,(float)v,w,h,rw,rh,ATLAS_SIZE,ATLAS_SIZE,color);
 }
 static void round(DrawContext c,int x,int y,int w,int h,int r,int color){
  if(w<=0||h<=0||(color>>>24)==0)return;
  r=Math.max(0,Math.min(MAX_RADIUS,Math.min(r,Math.min(w,h)/2)));
  if(r==0){c.fill(x,y,x+w,y+h,color);return;}
  int u=((r-1)%5)*CELL+2,v=((r-1)/5)*CELL+2,iw=w-2*r,ih=h-2*r;
  // Nine slices from a single immutable mask atlas. The centre and edges stretch, never tile.
  quad(c,x,y,r,r,u,v,4*r,4*r,color);
  quad(c,x+r,y,iw,r,u+4*r,v,1,4*r,color);
  quad(c,x+w-r,y,r,r,u+4*r+1,v,4*r,4*r,color);
  quad(c,x,y+r,r,ih,u,v+4*r,4*r,1,color);
  quad(c,x+r,y+r,iw,ih,u+4*r,v+4*r,1,1,color);
  quad(c,x+w-r,y+r,r,ih,u+4*r+1,v+4*r,4*r,1,color);
  quad(c,x,y+h-r,r,r,u,v+4*r+1,4*r,4*r,color);
  quad(c,x+r,y+h-r,iw,r,u+4*r,v+4*r+1,1,4*r,color);
  quad(c,x+w-r,y+h-r,r,r,u+4*r+1,v+4*r+1,4*r,4*r,color);
 }
 static void snow(DrawContext c,int x,int y){
  int col=IceUi.accent();c.fill(x-1,y-6,x+1,y+7,col);
  for(int i=-5;i<=5;i++){c.fill(x+i,y+i/2,x+i+1,y+i/2+1,col);c.fill(x+i,y-i/2,x+i+1,y-i/2+1,col);}
 }
}
