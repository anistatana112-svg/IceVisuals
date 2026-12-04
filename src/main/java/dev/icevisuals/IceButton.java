package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Native input and narration, custom visual rendering exactly once. */
final class IceButton extends ButtonWidget.Text {
 private IceButton(net.minecraft.text.Text message,PressAction action,int x,int y,int w,int h){
  super(x,y,w,h,message,action,DEFAULT_NARRATION_SUPPLIER);
 }
 static Factory make(net.minecraft.text.Text message,PressAction action){return new Factory(message,action);}
 record Factory(net.minecraft.text.Text message,PressAction action){
  IceButton dimensions(int x,int y,int w,int h){return new IceButton(message,action,x,y,w,h);}
 }
 @Override protected void renderWidget(DrawContext c,int mx,int my,float delta){
  int x=getX(),y=getY(),w=getWidth(),h=getHeight();
  FrostShape.round(c,x,y,w,h,5,active&&(isHovered()||isFocused())?IceUi.HOVER:IceUi.SURFACE);
  if(isFocused())c.fill(x+5,y+h-2,x+w-5,y+h-1,IceUi.accent());
  IceUi.center(c,MinecraftClient.getInstance().textRenderer,getMessage().getString(),x,y,w,h,active?IceUi.TEXT:IceUi.MUTED);
 }
}
