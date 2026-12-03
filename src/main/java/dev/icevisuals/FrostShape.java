package dev.icevisuals;
import net.minecraft.client.gui.DrawContext;
final class FrostShape {
 static void round(DrawContext c,int x,int y,int w,int h,int r,int color){if(w<=0||h<=0)return;r=Math.max(0,Math.min(r,Math.min(w,h)/2));for(int i=0;i<h;i++){double dy=i<r?r-i-.5:i>=h-r?i-(h-r)+.5:0;int a=(int)Math.ceil(r-Math.sqrt(Math.max(0,r*r-dy*dy)));if(w>2*a)c.fill(x+a,y+i,x+w-a,y+i+1,color);}}
 static void snow(DrawContext c,int x,int y){int col=0xFF9CE8FF;c.fill(x-1,y-7,x+1,y+8,col);for(int i=-5;i<=5;i++){c.fill(x+i,y+i/2,x+i+1,y+i/2+1,col);c.fill(x+i,y-i/2,x+i+1,y-i/2+1,col);}c.fill(x-3,y-5,x+3,y-4,col);c.fill(x-3,y+4,x+3,y+5,col);}
}
