package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
final class LoginScreen extends Screen {
 private final Screen parent;private final int tab;private TextFieldWidget user,password;private ButtonWidget submit;
 LoginScreen(Screen p,int t){super(Text.literal("Вход в IceVisuals"));parent=p;tab=t;}
 @Override protected void init(){
  int x=width/2-150,y=height/2-112;
  user=new TextFieldWidget(textRenderer,x+15,y+64,270,20,Text.literal("Логин"));user.setMaxLength(16);addDrawableChild(user);
  password=new TextFieldWidget(textRenderer,x+15,y+108,270,20,Text.literal("Пароль"));password.setMaxLength(128);password.setRenderTextProvider((value,offset)->net.minecraft.text.OrderedText.styledForwardsVisitedString("•".repeat(value.length()),net.minecraft.text.Style.EMPTY));addDrawableChild(password);
  submit=addDrawableChild(ButtonWidget.builder(Text.literal("Войти"),b->{if(!PlusAccess.busy()){PlusAccess.login(user.getText(),password.getText());password.setText("");}}).dimensions(x+15,y+139,270,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Создать аккаунт / сайт"),b->net.minecraft.util.Util.getOperatingSystem().open(java.net.URI.create(PlusAccess.ACCOUNT_URL))).dimensions(x+15,y+165,175,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Назад"),b->close()).dimensions(x+197,y+165,88,20).build());
  setInitialFocus(user);
 }
 @Override public void tick(){super.tick();if(PlusAccess.linked()){password.setText("");client.setScreen(new ModuleScreen(parent,tab));}}
 @Override public void render(DrawContext c,int mx,int my,float delta){int x=width/2-150,y=height/2-112;FrostShape.round(c,x,y,300,224,14,0xFFF0F7FC);
 c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,IceVisualsClient.LOGO,x+14,y+10,0f,0f,28,28,48,48,48,48);
 c.drawText(textRenderer,"Вход в IceVisuals",x+50,y+13,0xFF397EBA,true);c.drawText(textRenderer,"Один аккаунт для Free и Plus",x+50,y+26,0xFF23394B,false);
 c.drawText(textRenderer,"Логин от сайта",x+15,y+51,0xFF23394B,false);c.drawText(textRenderer,"Пароль от сайта",x+15,y+95,0xFF23394B,false);
 submit.active=!PlusAccess.busy();super.render(c,mx,my,delta);
 c.drawText(textRenderer,textRenderer.trimToWidth(PlusAccess.status(),270),x+15,y+194,0xFF397EBA,false);c.drawText(textRenderer,textRenderer.trimToWidth("Пароль не сохраняется. Вход привязывает устройство.",270),x+15,y+207,0xFF536F83,false);
 }
 @Override public void close(){if(password!=null)password.setText("");client.setScreen(parent);}
}
