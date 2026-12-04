package dev.icevisuals;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;

/** Shared visual language for screens and in-game overlays. */
final class IceUi {
    static final int PANEL=0xFF101722, SURFACE=0xFF192330, HOVER=0xFF243445;
    static final int LINE=0xFF2C3B4D, TEXT=0xFFE7EFF8, MUTED=0xFF94A9BC;
    static final int HUD=0xE8101722;
    static int accent(){
        if(PlusAccess.active()&&IceVisualsClient.settings!=null){
            return switch(Math.floorMod(IceVisualsClient.settings.plusTheme,3)){
                case 1->0xFFB7A7FF;case 2->0xFFF2D09A;default->0xFF82D9F2;
            };
        }
        return 0xFF82D9F2;
    }
    static void backdrop(DrawContext c,int w,int h){c.fill(0,0,w,h,0x99080D15);}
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
        FrostShape.round(c,x,y,23,12,6,value>.5f?accent():0xFF374453);
        FrostShape.round(c,x+2+Math.round(value*11),y+2,8,8,4,value>.5f?PANEL:0xFFB5C4D0);
    }
    static void bar(DrawContext c,int x,int y,int w,float fraction,int color){
        if(w<=0)return;fraction=Float.isFinite(fraction)?Math.max(0,Math.min(1,fraction)):0;
        FrostShape.round(c,x,y,w,4,2,0xFF344353);
        int n=Math.round(w*fraction);if(n>0)FrostShape.round(c,x,y,n,4,2,color);
    }
    static void widgets(DrawContext c,TextRenderer f,Iterable<? extends net.minecraft.client.gui.Element> elements,int mx,int my){
        for(var element:elements)if(element instanceof ButtonWidget b&&b.visible){
            int x=b.getX(),y=b.getY(),w=b.getWidth(),h=b.getHeight();
            c.fill(x,y,x+w,y+h,PANEL);
            boolean hover=hit(mx,my,x,y,w,h);
            FrostShape.round(c,x,y,w,h,5,hover&&b.active?HOVER:SURFACE);
            center(c,f,b.getMessage().getString(),x,y,w,h,b.active?TEXT:MUTED);
        }
    }
}
