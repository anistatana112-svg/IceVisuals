package dev.icevisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** A dedicated compact editor keeps all axes visible without crowding Small Hand. */
final class SwordPoseScreen extends Screen {
    private final Screen parent;
    private boolean down;
    private int dragging=-1;
    SwordPoseScreen(Screen parent){super(Text.literal("Положение меча"));this.parent=parent;}
    @Override protected void init(){super.init();down=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS;}
    @Override public void render(DrawContext c,int mx,int my,float dt){
        var s=IceVisualsClient.settings;
        boolean pressed=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS;
        boolean click=pressed&&!down;down=pressed;
        if(!pressed&&dragging>=0){dragging=-1;s.save();}
        int w=Math.min(310,width-12),h=Math.min(218,height-12),x=(width-w)/2,y=(height-h)/2;
        IceUi.backdrop(c,width,height);IceUi.panel(c,x,y,w,h);
        IceUi.label(c,textRenderer,"Положение меча",x+14,y+12,w-28,IceUi.accent());
        int sx=x+15,sw=w-30,step=Math.max(22,Math.min(34,(h-77)/3));
        String[] names={"X • наклон","Y • поворот","Z • боковой угол"};
        for(int i=0;i<3;i++){
            int sy=y+43+i*step;
            if(click&&mx>=sx&&mx<=sx+sw&&my>=sy-5&&my<=sy+10)dragging=i;
            if(pressed&&dragging==i){int angle=Math.clamp(Math.round((mx-sx)*360f/Math.max(1,sw))-180,-180,180);switch(i){case 0->s.swordPitch=angle;case 1->s.swordYaw=angle;case 2->s.swordSideAngle=angle;}}
            int angle=i==0?s.swordPitch:i==1?s.swordYaw:s.swordSideAngle;
            IceUi.label(c,textRenderer,names[i]+"   "+angle+"°",sx,sy-13,sw,IceUi.TEXT);
            float progress=(angle+180)/360f;
            IceUi.bar(c,sx,sy,sw,progress,IceUi.accent());
            FrostShape.round(c,sx+Math.round((sw-8)*progress),sy-2,8,8,4,IceUi.TEXT);
        }
        int bw=(w-36)/2;
        if(IceUi.button(c,textRenderer,"Боковой",x+12,y+h-61,bw,20,mx,my,click,false)){s.swordPitch=0;s.swordYaw=0;s.swordSideAngle=45;s.save();}
        if(IceUi.button(c,textRenderer,"Сброс",x+24+bw,y+h-61,bw,20,mx,my,click,false)){s.swordPitch=s.swordYaw=s.swordSideAngle=0;s.save();}
        if(IceUi.button(c,textRenderer,"Готово",x+12,y+h-31,w-24,20,mx,my,click,false))close();
    }
    @Override public void close(){IceVisualsClient.settings.save();client.setScreen(parent);}
}
