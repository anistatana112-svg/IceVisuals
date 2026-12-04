package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
final class WeatherScreen extends Screen {
 private final Screen parent;
 WeatherScreen(Screen p){super(Text.literal("Custom Weather"));parent=p;}
 @Override protected void init(){String[] names={"ЗИМА — снег","ОСЕНЬ — листья","Выключить"};for(int i=0;i<3;i++){final int mode=i;addDrawableChild(IceButton.make(Text.literal(names[i]),b->{var s=IceVisualsClient.settings;s.weather=mode!=2;s.autumn=false;s.weatherMode=mode==1?1:0;s.save();close();}).dimensions(width/2-90,height/2-25+i*24,180,20));}}
 @Override public void render(DrawContext c,int x,int y,float d){IceUi.backdrop(c,width,height);IceUi.panel(c,width/2-105,height/2-58,210,120);c.drawText(textRenderer,"Выбор сезона",width/2-90,height/2-45,IceUi.accent(),false);super.render(c,x,y,d);}
 @Override public void close(){client.setScreen(parent);}
}
