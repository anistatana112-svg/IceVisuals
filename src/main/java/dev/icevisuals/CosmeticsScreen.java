package dev.icevisuals;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
final class CosmeticsScreen extends Screen {
 private final Screen parent;private int category;private boolean was;
 private static final String[] C={"Головные уборы","Крылья","Плащи","Аксессуары"};
 CosmeticsScreen(Screen parent){super(Text.literal("Косметика"));this.parent=parent;}
 @Override public void render(DrawContext c,int mx,int my,float delta){boolean down=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS,click=down&&!was;was=down;int w=Math.min(410,width-12),h=Math.min(250,height-12),x=(width-w)/2,y=(height-h)/2;FrostShape.round(c,x,y,w,h,9,0xFFF0F7FC);ProfilePreview.draw(c,client,x+12,y+8,24);c.drawText(textRenderer,ProfilePreview.name(client),x+42,y+10,0xFF23394B,false);c.drawText(textRenderer,"Косметика",x+42,y+23,0xFF397EBA,false);
 int bw=(w-24)/2;for(int i=0;i<C.length;i++){int xx=x+10+i%2*(bw+4),yy=y+40+i/2*24;FrostShape.round(c,xx,yy,bw,21,5,category==i?0xFFB8DDF6:0xFFFFFFFF);c.drawText(textRenderer,C[i],xx+5,yy+6,0xFF23394B,false);if(click&&mx>=xx&&mx<xx+bw&&my>=yy&&my<yy+21)category=i;}
 c.drawText(textRenderer,C[category],x+12,y+94,0xFF397EBA,false);c.drawText(textRenderer,"Нет доступных моделей",x+12,y+112,0xFF23394B,false);c.drawText(textRenderer,"Оригинальные ресурсы AresStaff не добавлены.",x+12,y+126,0xFF536F83,false);
 FrostShape.round(c,x+12,y+h-30,75,20,5,0xFFFFFFFF);c.drawText(textRenderer,"Назад",x+20,y+h-24,0xFF23394B,false);if(click&&mx>=x+12&&mx<x+87&&my>=y+h-30&&my<y+h-10)close();}
 @Override public void close(){client.setScreen(parent);}
}
