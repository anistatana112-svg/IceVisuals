package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
final class NickScreen extends Screen {
 private final Screen parent;private TextFieldWidget field;
 NickScreen(Screen p){super(Text.literal("Фейк ник"));parent=p;}
 @Override protected void init(){field=new TextFieldWidget(textRenderer,width/2-90,height/2-15,180,20,Text.literal("Ник"));field.setMaxLength(32);field.setText(IceVisualsClient.settings.nickname);addDrawableChild(field);addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить"),b->{var s=IceVisualsClient.settings;s.nickname=field.getText().trim();s.fakeName=!s.nickname.isEmpty();s.save();close();}).dimensions(width/2-90,height/2+12,88,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Отключить"),b->{IceVisualsClient.settings.fakeName=false;IceVisualsClient.settings.save();close();}).dimensions(width/2+2,height/2+12,88,20).build());}
 @Override public void render(DrawContext c,int x,int y,float d){c.fill(0,0,width,height,0xAA102030);c.drawText(textRenderer,"Введи локальный ник для TAB",width/2-90,height/2-32,0xFFFFFFFF,false);super.render(c,x,y,d);}
 @Override public void close(){client.setScreen(parent);}
}
