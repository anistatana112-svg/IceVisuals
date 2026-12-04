package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
final class LoginScreen extends Screen {
 private final Screen parent;private final int tab;private TextFieldWidget code;
 LoginScreen(Screen p,int t){super(Text.literal("Вход в IceVisuals"));parent=p;tab=t;}
 @Override protected void init(){
  int x=width/2-150,y=height/2-112;
  addDrawableChild(ButtonWidget.builder(Text.literal("1. Войти через браузер"),b->net.minecraft.util.Util.getOperatingSystem().open(java.net.URI.create(PlusAccess.browserUrl()))).dimensions(x+15,y+51,270,24).build());
  code=new TextFieldWidget(textRenderer,x+15,y+101,270,22,Text.literal("Код подтверждения"));code.setMaxLength(2048);code.addFormatter((value,offset)->net.minecraft.text.OrderedText.styledForwardsVisitedString("•".repeat(value.length()),net.minecraft.text.Style.EMPTY));addDrawableChild(code);
  addDrawableChild(ButtonWidget.builder(Text.literal("Вставить код"),b->code.setText(client.keyboard.getClipboard().trim())).dimensions(x+15,y+129,130,22).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Войти"),b->{PlusAccess.accept(code.getText());code.setText("");}).dimensions(x+155,y+129,130,22).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Назад"),b->close()).dimensions(x+15,y+158,270,22).build());
  setInitialFocus(code);
 }
 @Override public void tick(){super.tick();if(PlusAccess.linked()){code.setText("");client.setScreen(new ModuleScreen(parent,tab));}}
 @Override public void render(DrawContext c,int mx,int my,float delta){int x=width/2-150,y=height/2-112;FrostShape.round(c,x,y,300,224,14,0xFFF0F7FC);
 c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,IceVisualsClient.LOGO,x+14,y+10,0f,0f,28,28,48,48,48,48);
 c.drawText(textRenderer,"Вход в IceVisuals",x+50,y+13,0xFF397EBA,true);c.drawText(textRenderer,"Free / Plus • через личный кабинет",x+50,y+26,0xFF23394B,false);
 c.drawText(textRenderer,"2. Скопируйте код с сайта и вставьте",x+15,y+87,0xFF23394B,false);
 super.render(c,mx,my,delta);
 c.drawText(textRenderer,textRenderer.trimToWidth(PlusAccess.status(),270),x+15,y+190,0xFF397EBA,false);
 c.drawText(textRenderer,"Сессия 30 минут. Пароль вводится только на сайте.",x+15,y+205,0xFF536F83,false);
 }
 @Override public void close(){if(code!=null)code.setText("");client.setScreen(parent);}
}
