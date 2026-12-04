package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
final class PlusScreen extends Screen {
 private final Screen parent;private TextFieldWidget key;
 PlusScreen(Screen p){super(Text.literal("IceVisuals Plus"));parent=p;}
 @Override protected void init(){int x=width/2-150,y=height/2-124;key=new TextFieldWidget(textRenderer,x+12,y+112,276,20,Text.literal("Ключ Plus"));key.setMaxLength(64);addDrawableChild(key);addDrawableChild(ButtonWidget.builder(Text.literal("Активировать"),b->{PlusAccess.activate(key.getText());key.setText("");PlusAccess.tick();}).dimensions(x+12,y+138,132,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Отключить"),b->PlusAccess.clear()).dimensions(x+150,y+138,138,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Косметика"),b->{if(PlusAccess.active())client.setScreen(new CosmeticsScreen(this));}).dimensions(x+12,y+165,132,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Тема"),b->{if(PlusAccess.active()){var s=IceVisualsClient.settings;s.plusTheme=(s.plusTheme+1)%3;s.save();}}).dimensions(x+150,y+165,138,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Иконка в TAB"),b->{if(PlusAccess.active()){var s=IceVisualsClient.settings;s.plusBadge=(s.plusBadge+1)%3;s.save();}}).dimensions(x+12,y+192,132,20).build());addDrawableChild(ButtonWidget.builder(Text.literal("Назад"),b->close()).dimensions(x+150,y+192,138,20).build());}
 @Override public void render(DrawContext c,int mx,int my,float d){int x=width/2-150,y=height/2-124;FrostShape.round(c,x,y,300,248,14,0xFFF0F7FC);c.drawText(textRenderer,"IceVisuals Plus  •  150 ₽ / 30 дней",x+12,y+12,0xFF916A15,true);c.drawText(textRenderer,textRenderer.trimToWidth(PlusAccess.status(),276),x+12,y+30,0xFF397EBA,false);String[] lines={"Все функции Free + косметика без доплат","Иконка рядом с ником и эксклюзивные темы","20 пресетов вместо 3","Ранний доступ — по мере выхода тестовых версий","Введите ключ, полученный у администратора."};for(int i=0;i<lines.length;i++)c.drawText(textRenderer,lines[i],x+12,y+45+i*12,0xFF23394B,false);super.render(c,mx,my,d);c.drawText(textRenderer,PlusAccess.active()?"Иконка: "+PlusAccess.badge()+"  •  Тема "+(IceVisualsClient.settings.plusTheme+1):"Free: косметика и Plus-настройки закрыты",x+12,y+221,0xFF397EBA,false);}
 @Override public void close(){client.setScreen(parent);}
}
