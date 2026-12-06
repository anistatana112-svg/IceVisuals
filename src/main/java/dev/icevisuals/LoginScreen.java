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
  addDrawableChild(IceButton.make(Text.literal("1. Войти через браузер"),b->net.minecraft.util.Util.getOperatingSystem().open(java.net.URI.create(PlusAccess.browserUrl()))).dimensions(x+15,y+51,270,24));
  code=new TextFieldWidget(textRenderer,x+15,y+101,270,22,Text.literal("Код подтверждения"));code.setMaxLength(2048);code.setEditableColor(IceUi.TEXT);code.addFormatter((value,offset)->net.minecraft.text.OrderedText.styledForwardsVisitedString("•".repeat(value.length()),net.minecraft.text.Style.EMPTY));addDrawableChild(code);
  addDrawableChild(IceButton.make(Text.literal("Вставить код"),b->code.setText(client.keyboard.getClipboard().trim())).dimensions(x+15,y+129,130,22));
  addDrawableChild(IceButton.make(Text.literal("Войти"),b->{PlusAccess.accept(code.getText());code.setText("");}).dimensions(x+155,y+129,130,22));
  addDrawableChild(IceButton.make(Text.literal("Назад"),b->close()).dimensions(x+15,y+158,270,22));
  setInitialFocus(code);
 }
 @Override public void tick(){super.tick();if(PlusAccess.linked()){code.setText("");client.setScreen(new ModuleScreen(parent,tab));}}
 @Override public void render(DrawContext c,int mx,int my,float delta){int x=width/2-150,y=height/2-112;IceUi.backdrop(c,width,height);IceUi.panel(c,x,y,300,224);
 c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,IceVisualsClient.LOGO,x+14,y+10,0f,0f,28,28,48,48,48,48);
 c.drawText(textRenderer,"Вход в IceVisuals",x+50,y+13,IceUi.accent(),true);c.drawText(textRenderer,"Free / Plus • через личный кабинет",x+50,y+26,IceUi.TEXT,false);
 c.drawText(textRenderer,"2. Скопируйте код с сайта и вставьте",x+15,y+87,IceUi.TEXT,false);
 super.render(c,mx,my,delta);
 c.drawText(textRenderer,textRenderer.trimToWidth(PlusAccess.status(),270),x+15,y+190,IceUi.accent(),false);
 c.drawText(textRenderer,"Вход сохраняется • пароль только на сайте",x+15,y+205,IceUi.MUTED,false);
 }
 @Override public void close(){if(code!=null)code.setText("");client.setScreen(parent);}
}
