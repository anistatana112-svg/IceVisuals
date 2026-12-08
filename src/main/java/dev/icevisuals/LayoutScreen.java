package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
final class LayoutScreen extends Screen {
 private final Screen parent;private int drag=-1,dx,dy;private boolean was;
 @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){int[] xs={width/2-105,8,width/2+25,width-115,8,4,width-104,8,width/2-97,width-188,width-184,8},ys={7,height/2-65,height/2+15,height/2+30,38,height-105,height/2-40,height/2+80,height/2+28,40,height-112,90};for(int i=0;i<N.length;i++){int x=HudLayout.x(N[i],xs[i]),y=HudLayout.y(N[i],ys[i]);float z=HudLayout.scale(N[i]);if(mx>=x&&mx<x+W[i]*z&&my>=y&&my<y+(i==9?NearHud.height(IceVisualsClient.settings):i==10?InventoryHud.height(IceVisualsClient.settings):H[i])*z){IceVisualsClient.settings.scales.put(N[i],Math.max(.4f,Math.min(2f,z+(float)Math.signum(vertical)*.1f)));IceVisualsClient.settings.save();return true;}}return false;}
 private static final String[] N={"Watermark","Armor","Target","Cooldown","Music","Chat","Scoreboard","Keybinds","FallSense","Near","Inventory","Memory"};
 private static final int[] W={210,76,176,107,200,150,100,145,194,180,180,100},H={26,140,88,120,88,65,75,58,36,142,78,23};
 LayoutScreen(Screen p){super(Text.literal("Редактор HUD"));parent=p;}
 @Override public void render(DrawContext c,int mx,int my,float delta){boolean down=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS;int[] xs={width/2-105,8,width/2+25,width-115,8,4,width-104,8,width/2-97,width-188,width-184,8},ys={7,height/2-65,height/2+15,height/2+30,38,height-105,height/2-40,height/2+80,height/2+28,40,height-112,90};c.fill(0,0,width,height,0x66080D15);for(int i=N.length-1;i>=0;i--){int x=HudLayout.x(N[i],xs[i]),y=HudLayout.y(N[i],ys[i]);int ww=Math.round(W[i]*HudLayout.scale(N[i])),hh=Math.round((i==9?NearHud.height(IceVisualsClient.settings):i==10?InventoryHud.height(IceVisualsClient.settings):H[i])*HudLayout.scale(N[i]));if(down&&!was&&drag<0&&mx>=x&&mx<x+ww&&my>=y&&my<y+hh){drag=i;dx=mx-x;dy=my-y;}if(down&&drag==i){x=Math.max(0,Math.min(width-ww,mx-dx));y=Math.max(0,Math.min(height-hh,my-dy));HudLayout.set(N[i],x,y);}IceUi.hud(c,x,y,ww,hh);IceUi.label(c,textRenderer,N[i]+"  "+Math.round(HudLayout.scale(N[i])*100)+"%",x+5,y+5,ww-10,drag==i?IceUi.accent():IceUi.TEXT);}if(!down&&was){drag=-1;IceVisualsClient.settings.save();}was=down;c.drawText(textRenderer,"ЛКМ — двигать • Колесо — размер • Esc",width/2-80,height-12,0xFFFFFFFF,true);}
 @Override public void close(){IceVisualsClient.settings.save();client.setScreen(parent);}
}
