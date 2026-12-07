package dev.icevisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

final class SoundScreen extends Screen {
    private final Screen parent;private boolean was;private String message="";private int binding=-1,offset;
    SoundScreen(Screen p){super(Text.literal("Custom Sounds"));parent=p;}
    @Override protected void init(){was=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS;CustomSounds.reload();}
    @Override public void render(DrawContext c,int mx,int my,float delta){
        if(!IceVisualsClient.modulesEnabled()){close();return;}
        boolean down=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS,click=down&&!was;was=down;
        int w=Math.min(420,width-12),h=Math.min(250,height-12),x=(width-w)/2,y=(height-h)/2;
        IceUi.backdrop(c,width,height);IceUi.panel(c,x,y,w,h);
        IceUi.label(c,textRenderer,"Custom Sounds",x+12,y+10,w-24,IceUi.accent());
        int row=Math.max(16,Math.min(26,(h-69)/6)),left=x+10,right=x+w-10;
        var s=IceVisualsClient.settings;
        if(binding>=0){
            IceUi.label(c,textRenderer,"Привязка: "+CustomSounds.LABELS[binding],left,y+28,w-20,IceUi.TEXT);
            var recent=CustomSounds.recent();int rows=Math.max(1,(h-78)/19);offset=Math.max(0,Math.min(offset,Math.max(0,recent.size()-rows)));
            if(recent.isEmpty())IceUi.label(c,textRenderer,"Сначала воспроизведите нужный звук в игре.",left,y+51,w-20,IceUi.MUTED);
            for(int i=0;i<rows&&i+offset<recent.size();i++){String id=recent.get(i+offset);if(IceUi.button(c,textRenderer,id,left,y+47+i*19,w-20,17,mx,my,click,false)){CustomSounds.assign(binding,id);binding=-1;message="Событие привязано: "+id;return;}}
            if(IceUi.button(c,textRenderer,"Назад",right-54,y+h-26,54,17,mx,my,click,false))binding=-1;return;
        }
        for(int i=0;i<CustomSounds.KEYS.length;i++){
            int yy=y+27+i*row;
            boolean ready=CustomSounds.ready(i);
            IceUi.label(c,textRenderer,CustomSounds.LABELS[i]+"  "+CustomSounds.KEYS[i]+".mp3",left,yy+3,Math.max(0,w-207),ready?IceUi.TEXT:IceUi.MUTED);
            if(IceUi.button(c,textRenderer,"ID",right-147,yy,30,row-2,mx,my,click,false)){binding=i;offset=0;return;}
            int pct=s.soundVolumes[i];
            if(IceUi.button(c,textRenderer,"-",right-113,yy,18,row-2,mx,my,click,false)){s.soundVolumes[i]=Math.max(0,pct-5);s.save();}
            IceUi.center(c,textRenderer,s.soundVolumes[i]+"%",right-93,yy,43,row-2,IceUi.TEXT);
            if(IceUi.button(c,textRenderer,"+",right-48,yy,18,row-2,mx,my,click,false)){s.soundVolumes[i]=Math.min(100,pct+5);s.save();}
            if(IceUi.button(c,textRenderer,">",right-27,yy,27,row-2,mx,my,click,false))message=CustomSounds.preview(i)?"Пробное воспроизведение":"Добавьте файл MP3/WAV";
        }
        int bottom=y+h-39;
        if(IceUi.button(c,textRenderer,"Папка звуков",left,bottom,96,17,mx,my,click,false)){
            try{java.nio.file.Files.createDirectories(CustomSounds.DIR);net.minecraft.util.Util.getOperatingSystem().open(CustomSounds.DIR.toUri());}catch(Exception e){message="Не удалось открыть папку";}
        }
        if(IceUi.button(c,textRenderer,"Обновить",left+100,bottom,68,17,mx,my,click,false)){CustomSounds.reload();message="Загрузка файлов…";}
        if(IceUi.button(c,textRenderer,"Назад",right-54,bottom,54,17,mx,my,click,false)){close();return;}
        IceUi.label(c,textRenderer,message.isEmpty()?"MP3 / WAV • до 12 сек. • events.properties":message,left,bottom+22,w-20,IceUi.MUTED);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(binding>=0){offset=Math.max(0,offset-(int)Math.signum(vertical));return true;}return super.mouseScrolled(x,y,horizontal,vertical);}
    @Override public void close(){if(binding>=0){binding=-1;return;}client.setScreen(parent);}
}
