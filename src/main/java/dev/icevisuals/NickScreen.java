package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
final class NickScreen extends Screen {
 private final Screen parent;private TextFieldWidget field;
 NickScreen(Screen p){super(Text.literal("Фейк ник"));parent=p;}
 @Override protected void init(){field=new TextFieldWidget(textRenderer,width/2-90,height/2-15,180,20,Text.literal("Ник"));field.setMaxLength(32);field.setText(IceVisualsClient.settings.nickname);addDrawableChild(field);addDrawableChild(IceButton.make(Text.literal("Сохранить"),b->{var s=IceVisualsClient.settings;s.nickname=field.getText().trim();s.fakeName=!s.nickname.isEmpty();s.save();close();}).dimensions(width/2-90,height/2+12,88,20));addDrawableChild(IceButton.make(Text.literal("Отключить"),b->{IceVisualsClient.settings.fakeName=false;IceVisualsClient.settings.save();close();}).dimensions(width/2+2,height/2+12,88,20));}
 @Override public void render(DrawContext c,int x,int y,float d){IceUi.backdrop(c,width,height);IceUi.panel(c,width/2-105,height/2-47,210,90);c.drawText(textRenderer,"Введи локальный ник для TAB",width/2-90,height/2-32,IceUi.TEXT,false);super.render(c,x,y,d);}
 @Override public void close(){client.setScreen(parent);}
}
