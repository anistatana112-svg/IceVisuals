package dev.icevisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** The same player surface is used in-game (open chat to interact) and in module settings. */
public final class MusicHud {
    static final int WIDTH=200, HEIGHT=88;
    static void render(DrawContext c,MinecraftClient m,int x,int y,int mouseX,int mouseY){
        MediaStatus.poll();
        IceUi.hud(c,x,y,WIDTH,HEIGHT);
        CoverArt.draw(c,m,x+6,y+6);
        IceUi.label(c,m.textRenderer,MediaStatus.title,x+50,y+9,144,IceUi.TEXT);
        IceUi.label(c,m.textRenderer,MediaStatus.artist,x+50,y+22,144,IceUi.MUTED);
        IceUi.label(c,m.textRenderer,MediaStatus.notice.isEmpty()?MediaStatus.status():MediaStatus.notice,x+50,y+35,144,IceUi.accent());
        long length=MediaStatus.duration(),position=MediaStatus.position();
        String current=MediaStatus.time(position),end=length>0?MediaStatus.time(length):"—";
        c.drawText(m.textRenderer,current,x+7,y+46,IceUi.MUTED,false);
        c.drawText(m.textRenderer,end,x+WIDTH-7-m.textRenderer.getWidth(end),y+46,IceUi.MUTED,false);
        int barX=x+7,barW=WIDTH-14;
        float fraction=length>0?(float)((double)position/length):0;
        IceUi.bar(c,barX,y+58,barW,fraction,IceUi.accent());
        if(length>0)FrostShape.round(c,barX+Math.round((barW-6)*fraction),y+57,6,6,3,IceUi.TEXT);
        if(MediaStatus.seekable()&&IceUi.hit(mouseX,mouseY,barX,y+54,barW,12)){
            long target=Math.round(length*((mouseX-barX)/(double)(barW-1)));
            String time=MediaStatus.time(target);
            int tx=Math.max(barX,Math.min(barX+barW-m.textRenderer.getWidth(time),mouseX-m.textRenderer.getWidth(time)/2));
            FrostShape.round(c,tx-2,y+44,m.textRenderer.getWidth(time)+4,12,3,IceUi.PANEL);
            c.drawText(m.textRenderer,time,tx,y+46,IceUi.TEXT,false);
        }
        button(c,m,"Назад","previous",x+7,y+67,57,mouseX,mouseY);
        button(c,m,MediaStatus.playing()?"Пауза":"Играть","toggle",x+68,y+67,64,mouseX,mouseY);
        button(c,m,"Далее","next",x+136,y+67,57,mouseX,mouseY);
    }
    private static void button(DrawContext c,MinecraftClient m,String label,String action,int x,int y,int w,int mx,int my){
        boolean enabled=MediaStatus.supported(action);
        FrostShape.round(c,x,y,w,15,4,enabled&&IceUi.hit(mx,my,x,y,w,15)?IceUi.HOVER:IceUi.SURFACE);
        IceUi.center(c,m.textRenderer,label,x,y,w,15,enabled?IceUi.TEXT:0xFF65768A);
    }
    static boolean click(int mx,int my,int x,int y){
        if(IceUi.hit(mx,my,x+7,y+54,WIDTH-14,12)){
            if(MediaStatus.seekable())MediaStatus.control("seek",Math.round(MediaStatus.duration()*((mx-x-7)/(double)(WIDTH-15))));
            return true;
        }
        if(IceUi.hit(mx,my,x+7,y+67,57,15)){MediaStatus.control("previous",0);return true;}
        if(IceUi.hit(mx,my,x+68,y+67,64,15)){MediaStatus.control("toggle",0);return true;}
        if(IceUi.hit(mx,my,x+136,y+67,57,15)){MediaStatus.control("next",0);return true;}
        return false;
    }
    public static boolean clickHud(double mx,double my){
        var m=MinecraftClient.getInstance();
        if(!IceVisualsClient.modulesEnabled()||!IceVisualsClient.settings.music||m.player==null||m.options.hudHidden)return false;
        int x=HudLayout.x("Music",8),y=HudLayout.y("Music",38);
        float scale=HudLayout.scale("Music");
        return click(x+(int)Math.floor((mx-x)/scale),y+(int)Math.floor((my-y)/scale),x,y);
    }
}
