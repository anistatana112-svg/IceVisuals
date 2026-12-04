package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import java.util.function.Consumer;

/** Custom widget appearance, Minecraft input routing and accessible focus. */
final class IceButton extends ClickableWidget {
 private final Consumer<IceButton> action;
 private IceButton(Text message,Consumer<IceButton> action,int x,int y,int w,int h){
  super(x,y,w,h,message);this.action=action;
 }
 static Factory make(Text message,Consumer<IceButton> action){return new Factory(message,action);}
 record Factory(Text message,Consumer<IceButton> action){
  IceButton dimensions(int x,int y,int w,int h){return new IceButton(message,action,x,y,w,h);}
 }
 @Override public void onClick(Click click,boolean doubled){if(active)action.accept(this);}
 @Override public boolean keyPressed(KeyInput input){
  if(active&&visible&&isFocused()&&input.isEnterOrSpace()){action.accept(this);return true;}
  return false;
 }
 @Override protected void appendClickableNarrations(NarrationMessageBuilder builder){appendDefaultNarrations(builder);}
 @Override protected void renderWidget(DrawContext c,int mx,int my,float delta){
  int x=getX(),y=getY(),w=getWidth(),h=getHeight();
  FrostShape.round(c,x,y,w,h,5,active&&(isHovered()||isFocused())?IceUi.HOVER:IceUi.SURFACE);
  if(isFocused())c.fill(x+5,y+h-2,x+w-5,y+h-1,IceUi.accent());
  IceUi.center(c,MinecraftClient.getInstance().textRenderer,getMessage().getString(),x,y,w,h,active?IceUi.TEXT:IceUi.MUTED);
 }
}
