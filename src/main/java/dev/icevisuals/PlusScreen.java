package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
final class PlusScreen extends Screen {
 private final Screen parent;
 PlusScreen(Screen p){super(Text.literal("IceVisuals • Устройство"));parent=p;}
 @Override protected void init(){
  int x=width/2-160,y=height/2-145;
  addDrawableChild(ButtonWidget.builder(Text.literal("Войти заново"),b->{PlusAccess.clear();client.setScreen(new LoginScreen(null,0));}).dimensions(x+12,y+126,142,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Личный кабинет"),b->net.minecraft.util.Util.getOperatingSystem().open(java.net.URI.create(PlusAccess.ACCOUNT_URL))).dimensions(x+166,y+126,142,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Отвязать локально"),b->{PlusAccess.clear();client.setScreen(new LoginScreen(null,0));}).dimensions(x+12,y+153,142,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Назад"),b->close()).dimensions(x+166,y+153,142,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Косметика"),b->{if(PlusAccess.active())client.setScreen(new CosmeticsScreen(this));}).dimensions(x+12,y+207,142,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Тема"),b->{if(PlusAccess.active()){var s=IceVisualsClient.settings;s.plusTheme=(s.plusTheme+1)%3;s.save();}}).dimensions(x+166,y+207,142,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Иконка в TAB"),b->{if(PlusAccess.active()){var s=IceVisualsClient.settings;s.plusBadge=(s.plusBadge+1)%3;s.save();}}).dimensions(x+12,y+234,142,20).build());
 }
 @Override public void render(DrawContext c,int mx,int my,float d){int x=width/2-160,y=height/2-145;FrostShape.round(c,x,y,320,290,14,0xFFF0F7FC);
 c.drawText(textRenderer,"УСТРОЙСТВО • IceVisuals",x+12,y+12,0xFF397EBA,true);
 c.drawText(textRenderer,textRenderer.trimToWidth(PlusAccess.status(),296),x+12,y+30,0xFF23394B,false);
 String[] lines={"Аккаунт связан с личным кабинетом.","Подписка проверяется автоматически.","Для смены аккаунта нажми Войти заново.","Пароль не сохраняется."};
 for(int i=0;i<lines.length;i++)c.drawText(textRenderer,lines[i],x+12,y+45+i*12,0xFF23394B,false);
 c.drawText(textRenderer,"Plus • 150 ₽ / 30 дней",x+12,y+185,0xFF916A15,true);
 c.drawText(textRenderer,PlusAccess.active()?"Подписка активна":"Free • Plus выдаётся через кабинет",x+12,y+195,0xFF397EBA,false);
 super.render(c,mx,my,d);c.drawText(textRenderer,"Передаётся хеш установки и игровое время.",x+12,y+266,0xFF536F83,false);}
 @Override public void close(){client.setScreen(parent);}
}
