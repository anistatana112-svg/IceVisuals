package dev.icevisuals;
import net.minecraft.client.gui.DrawContext;
final class FrostShape {
 static void round(DrawContext c,int x,int y,int w,int h,int r,int color){if(w<=0||h<=0)return;r=Math.min(Math.min(w,h)/2,Math.max(r,Math.min(w,h)>=20?Math.min(18,Math.min(w,h)/2):r));int rgb=color&0xFFFFFF;boolean glass=w>=65&&h>=20&&((rgb==0xFFFFFF)||(rgb==0xF0F7FC)||(rgb==0x101E30));if(!glass){solid(c,x,y,w,h,r,color);return;}int a=(color>>>24);int base=(Math.min(a, rgb==0x101E30?185:210)<<24)|rgb;solid(c,x,y,w,h,r,base);int radius=Math.min(r,Math.min(w,h)/2);for(int i=1;i<Math.min(h/2,12);i++){int inset=(int)Math.ceil(radius-Math.sqrt(Math.max(0,radius*radius-Math.pow(Math.max(0,radius-i-.5),2))));if(w>2*inset+2)c.fill(x+inset+1,y+i,x+w-inset-1,y+i+1,((int)(35*(1-i/12f))<<24)|0xFFFFFF);}if(w>2*radius)c.fill(x+radius,y,x+w-radius,y+1,0x88FFFFFF);if(h>2*radius){c.fill(x,y+radius,x+1,y+h-radius,0x44FFFFFF);c.fill(x+w-1,y+radius,x+w,y+h-radius,0x339CE8FF);}if(w>2*radius)c.fill(x+radius,y+h-1,x+w-radius,y+h,0x449CE8FF);}
 private static void solid(DrawContext c,int x,int y,int w,int h,int r,int color){
 if(w<=0||h<=0)return;r=Math.max(0,Math.min(r,Math.min(w,h)/2));if(r==0){c.fill(x,y,x+w,y+h,color);return;}
 for(int i=0;i<h;i++){double dy=Math.max(0,r-Math.min(i+.5,h-i-.5));double edge=r-Math.sqrt(Math.max(0,r*r-dy*dy));int inset=(int)Math.floor(edge);double coverage=1-(edge-inset);int alpha=(int)Math.round((color>>>24)*coverage);int inner=inset+1;if(w>2*inner)c.fill(x+inner,y+i,x+w-inner,y+i+1,color);if(w>2*inset&&alpha>0){int aa=(alpha<<24)|(color&0xFFFFFF);c.fill(x+inset,y+i,x+inset+1,y+i+1,aa);if(w-inset-1!=inset)c.fill(x+w-inset-1,y+i,x+w-inset,y+i+1,aa);}}
 }
 static void snow(DrawContext c,int x,int y){int col=0xFF9CE8FF;c.fill(x-1,y-7,x+1,y+8,col);for(int i=-5;i<=5;i++){c.fill(x+i,y+i/2,x+i+1,y+i/2+1,col);c.fill(x+i,y-i/2,x+i+1,y-i/2+1,col);}c.fill(x-3,y-5,x+3,y-4,col);c.fill(x-3,y+4,x+3,y+5,col);}
}
