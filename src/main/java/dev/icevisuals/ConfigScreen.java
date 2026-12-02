package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.*;
final class ConfigScreen extends Screen {
 private final Screen parent;private TextFieldWidget name;private List<String> profiles=List.of();private int offset;private String status="";
 ConfigScreen(Screen p){super(Text.literal("Configs"));parent=p;}
 private void refresh(){try{profiles=ConfigProfiles.list();offset=Math.min(offset,Math.max(0,profiles.size()-5));}catch(Exception e){status="Ошибка чтения профилей";}}
 @Override protected void init(){int x=width/2-145,y=height/2-100;name=new TextFieldWidget(textRenderer,x,y+22,190,20,Text.literal("Имя профиля"));name.setMaxLength(52);addDrawableChild(name);addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить"),b->{try{ConfigProfiles.save(name.getText());status="Профиль сохранён";refresh();}catch(Exception e){status="Ошибка: "+e.getMessage();}}).dimensions(x+196,y+22,94,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Загрузить"),b->{try{ConfigProfiles.load(name.getText());status="Профиль применён";}catch(Exception e){status="Не удалось загрузить профиль";}}).dimensions(x,y+47,90,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Папка .cfg"),b->{try{java.nio.file.Files.createDirectories(ConfigProfiles.DIR);net.minecraft.util.Util.getOperatingSystem().open(ConfigProfiles.DIR.toUri());}catch(Exception e){status="Не удалось открыть папку";}}).dimensions(x+95,y+47,95,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Обновить"),b->refresh()).dimensions(x+195,y+47,95,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Назад"),b->close()).dimensions(x,y+177,75,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Удалить"),b->{String selected=name.getText();client.setScreen(new net.minecraft.client.gui.screen.ConfirmScreen(ok->{client.setScreen(this);if(ok)try{ConfigProfiles.delete(selected);status="Профиль удалён";refresh();}catch(Exception e){status="Ошибка удаления";}},Text.literal("Удалить профиль?"),Text.literal(selected)));}).dimensions(x+80,y+177,90,20).build());refresh();}
 private boolean was;
 @Override public void render(DrawContext c,int mx,int my,float delta){int x=width/2-145,y=height/2-100;FrostShape.round(c,x-10,y-10,310,218,9,0xFFF0F7FC);c.drawText(textRenderer,"IceVisuals • Configs",x,y,0xFF397EBA,true);boolean down=org.lwjgl.glfw.GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==1;for(int i=0;i<5&&i+offset<profiles.size();i++){String p=profiles.get(i+offset);int yy=y+73+i*16;boolean hover=mx>=x&&mx<x+290&&my>=yy&&my<yy+15;FrostShape.round(c,x,yy,290,15,4,hover?0xFFB8DDF6:0xFFFFFFFF);c.drawText(textRenderer,textRenderer.trimToWidth(p,280),x+4,yy+3,0xFF23394B,false);if(hover&&down&&!was)name.setText(p);}was=down;c.drawText(textRenderer,textRenderer.trimToWidth(status,290),x,y+158,0xFF397EBA,false);super.render(c,mx,my,delta);}
 @Override public boolean mouseScrolled(double x,double y,double h,double v){offset=Math.max(0,Math.min(Math.max(0,profiles.size()-5),offset-(int)Math.signum(v)));return true;}
 @Override public void close(){client.setScreen(parent);}
}
