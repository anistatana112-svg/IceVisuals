package dev.icevisuals;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
final class CosmeticsScreen extends Screen {
 private final Screen parent;private int category;private boolean was=true;
 private static final String[] C={"Головные уборы","Крылья","Плащи","Аксессуары"};
 CosmeticsScreen(Screen parent){super(Text.literal("Косметика"));this.parent=parent;}
 @Override public void render(DrawContext c,int mx,int my,float delta){boolean down=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS,click=down&&!was;was=down;int w=Math.min(410,width-12),h=Math.min(250,height-12),x=(width-w)/2,y=(height-h)/2;FrostShape.round(c,x,y,w,h,9,0xFFF0F7FC);ProfilePreview.draw(c,client,x+12,y+8,24);c.drawText(textRenderer,ProfilePreview.name(client),x+42,y+10,0xFF23394B,false);c.drawText(textRenderer,"Косметика",x+42,y+23,0xFF397EBA,false);
 int bw=(w-24)/2;for(int i=0;i<C.length;i++){int xx=x+10+i%2*(bw+4),yy=y+40+i/2*24;FrostShape.round(c,xx,yy,bw,21,5,category==i?0xFFB8DDF6:0xFFFFFFFF);c.drawText(textRenderer,C[i],xx+5,yy+6,0xFF23394B,false);if(click&&mx>=xx&&mx<xx+bw&&my>=yy&&my<yy+21)category=i;}
 c.drawText(textRenderer,C[category],x+12,y+94,0xFF397EBA,false);if(category<2){var s=IceVisualsClient.settings;boolean enabled=category==0?s.cosmeticCrown:s.cosmeticWings;int xx=x+12,yy=y+108;FrostShape.round(c,xx,yy,w-24,72,6,0xFFFFFFFF);preview(c,xx+5,yy+5,category==0);c.drawText(textRenderer,category==0?"Crystal Crown":"Crystal Wings",xx+78,yy+10,0xFF23394B,false);c.drawText(textRenderer,enabled?"Выбрано":"Выбрать",xx+78,yy+30,0xFF397EBA,false);if(click&&mx>=xx&&mx<xx+w-24&&my>=yy&&my<yy+72){if(category==0)s.cosmeticCrown=!enabled;else s.cosmeticWings=!enabled;s.save();}}else c.drawText(textRenderer,"Нет доступных моделей",x+12,y+112,0xFF23394B,false);
 FrostShape.round(c,x+12,y+h-30,75,20,5,0xFFFFFFFF);c.drawText(textRenderer,"Назад",x+20,y+h-24,0xFF23394B,false);if(click&&mx>=x+12&&mx<x+87&&my>=y+h-30&&my<y+h-10)close();}
 private static void preview(DrawContext c,int x,int y,boolean crown){
 FrostShape.round(c,x,y,66,62,6,0xFF20384D);
 if(crown){c.fill(x+13,y+35,x+53,y+44,0xFFE9B84C);c.fill(x+13,y+35,x+53,y+37,0xFFFFDE82);for(int i=0;i<3;i++){int cx=x+19+i*14;for(int k=0;k<16;k++){int half=Math.min(k,15-k)/2+1;c.fill(cx-half,y+19+k,cx+half+1,y+20+k,0xFFBDEFFF);c.fill(cx,y+19+k,cx+half+1,y+20+k,0xFF397EBA);}}}
 else{for(int side:new int[]{-1,1})for(int i=0;i<7;i++){int bx=x+33+side*(4+i*2),by=y+28+i;int dx=side*(23-i*2),dy=-19+i*6;for(int k=0;k<20;k++){float t=k/19f;int px=bx+Math.round(dx*t),py=by+Math.round(dy*t),r=Math.max(1,Math.round(3*(1-t)));c.fill(px-r,py-r,px+r+1,py+r+1,0xFF397EBA);c.fill(px-r,py-r,px+1,py+1,0xFFBDEFFF);}}}
 }
 @Override public void close(){client.setScreen(parent);}
}
