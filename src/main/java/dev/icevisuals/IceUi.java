package dev.icevisuals;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Shared visual language for screens and in-game overlays. */
final class IceUi {
    static final int PANEL=0xFF0C1422, SURFACE=0xFF18283A, HOVER=0xFF253E55;
    static final int LINE=0xFF38556E, TEXT=0xFFF0F7FF, MUTED=0xFFA8BED1;
    static final int HUD=0xE8101722;
    static int accent(){
        if(PlusAccess.active()&&IceVisualsClient.settings!=null){
            return switch(Math.floorMod(IceVisualsClient.settings.plusTheme,3)){
                case 1->0xFFB7A7FF;case 2->0xFFF2D09A;default->0xFF82D9F2;
            };
        }
        return 0xFF82D9F2;
    }
    static void backdrop(DrawContext c,int w,int h){c.fill(0,0,w,h,0xC208101B);FrostShape.round(c,w/2-Math.min(w/2,360),h/2-Math.min(h/2,220),Math.min(w,720),Math.min(h,440),30,0x1218BCE8);}
    static void panel(DrawContext c,int x,int y,int w,int h){
        FrostShape.round(c,x-2,y+2,w+4,h+3,12,0x36000000);
        FrostShape.round(c,x,y,w,h,10,LINE);
        FrostShape.round(c,x+1,y+1,w-2,h-2,9,PANEL);
    }
    static void hud(DrawContext c,int x,int y,int w,int h){
        FrostShape.round(c,x,y,w,h,6,0xAA344354);
        FrostShape.round(c,x+1,y+1,w-2,h-2,5,HUD);
    }
    static boolean hit(int mx,int my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    static void label(DrawContext c,TextRenderer f,String text,int x,int y,int w,int color){if(w>0)c.drawText(f,f.trimToWidth(text,w),x,y,color,false);}
    static void center(DrawContext c,TextRenderer f,String text,int x,int y,int w,int h,int color){
        String t=f.trimToWidth(text,Math.max(1,w-8));c.drawText(f,t,x+(w-f.getWidth(t))/2,y+(h-f.fontHeight)/2,color,false);
    }
    static boolean button(DrawContext c,TextRenderer f,String text,int x,int y,int w,int h,int mx,int my,boolean click,boolean selected){
        boolean hover=hit(mx,my,x,y,w,h);
        FrostShape.round(c,x,y,w,h,5,selected?accent():hover?HOVER:SURFACE);
        center(c,f,text,x,y,w,h,selected?PANEL:TEXT);
        return hover&&click;
    }
    static void switcher(DrawContext c,int x,int y,float value){
        value=Math.max(0,Math.min(1,value));
        FrostShape.round(c,x,y,25,13,6,value>.5f?accent():0xFF374453);
        FrostShape.round(c,x+2+(int)(value*12f),y+2,9,9,4,value>.5f?PANEL:0xFFB5C4D0);
    }
    static void bar(DrawContext c,int x,int y,int w,float fraction,int color){
        if(w<=0)return;fraction=Float.isFinite(fraction)?Math.max(0,Math.min(1,fraction)):0;
        FrostShape.round(c,x,y,w,4,2,0xFF344353);
        int n=Math.round(w*fraction);if(n>0)FrostShape.round(c,x,y,n,4,2,color);
    }
}
