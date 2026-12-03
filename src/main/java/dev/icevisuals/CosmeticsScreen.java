package dev.icevisuals;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
final class CosmeticsScreen extends Screen {
 private final Screen parent;private int category;private boolean was=true;
 private static final String[] C={"Головные уборы","Крылья","Плащи","Аксессуары"};
 CosmeticsScreen(Screen parent){super(Text.literal("Косметика"));this.parent=parent;}
 private boolean button(DrawContext c,String text,int x,int y,int w,int mx,int my,boolean click,boolean active){boolean hover=mx>=x&&mx<x+w&&my>=y&&my<y+22;FrostShape.round(c,x,y,w,22,6,active?0xFF9CF4FF:hover?0xFFD8F8FF:0xFFFFFFFF);c.drawText(textRenderer,textRenderer.trimToWidth(text,w-10),x+5,y+7,0xFF20384D,false);return hover&&click;}
 @Override public void render(DrawContext c,int mx,int my,float delta){
 boolean down=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==1,click=down&&!was;was=down;
 int w=Math.min(620,width-12),h=Math.min(330,height-12),x=(width-w)/2,y=(height-h)/2;var s=IceVisualsClient.settings;
 FrostShape.round(c,x,y,w,h,10,0xFFF0F7FC);ProfilePreview.draw(c,client,x+10,y+8,24);c.drawText(textRenderer,"Косметика",x+40,y+9,0xFF20384D,false);c.drawText(textRenderer,"Гардероб • "+((s.cosmeticCrown?1:0)+(s.cosmeticWings?1:0))+" из 2",x+40,y+22,0xFF008DAA,false);
 if(button(c,"Сбросить",x+w-146,y+9,76,mx,my,click,false)){s.cosmeticCrown=false;s.cosmeticWings=false;s.save();}
 if(button(c,"Назад",x+w-64,y+9,54,mx,my,click,false)){close();return;}
 int left=Math.max(80,w*25/100),middle=Math.max(80,w*36/100),right=w-left-middle-32,top=y+43,ph=h-53,lx=x+8,cx=lx+left+8,rx=cx+middle+8;
 FrostShape.round(c,lx,top,left,ph,8,0xFFE4F2F9);FrostShape.round(c,cx,top,middle,ph,8,0xFFE4F2F9);FrostShape.round(c,rx,top,right,ph,8,0xFFE4F2F9);
 c.drawText(textRenderer,"РАЗДЕЛЫ",lx+7,top+9,0xFF008DAA,false);
 for(int i=0;i<C.length;i++)if(button(c,C[i],lx+5,top+24+i*25,left-10,mx,my,click,category==i))category=i;
 c.drawText(textRenderer,"НАДЕТО",lx+7,top+132,0xFF008DAA,false);
 if(s.cosmeticCrown)c.drawText(textRenderer,"Crystal Crown",lx+7,top+147,0xFF20384D,false);
 if(s.cosmeticWings)c.drawText(textRenderer,"Crystal Wings",lx+7,top+161,0xFF20384D,false);
 if(!s.cosmeticCrown&&!s.cosmeticWings)c.drawText(textRenderer,"Пусто",lx+7,top+147,0xFF536F83,false);
 c.drawText(textRenderer,"ТВОЙ ОБРАЗ",cx+7,top+9,0xFF008DAA,false);
 int size=Math.min(middle-20,Math.max(24,ph-75)),px=cx+(middle-size)/2,py=top+29;
 FrostShape.round(c,cx+5,py-4,middle-10,Math.min(ph-45,size+12),8,0xFF20384D);
 ProfilePreview.draw(c,client,px,py,size);
 if(s.cosmeticCrown){int a=px+size/4,b=px+size*3/4,yy=py+size/12;c.fill(a,yy,b,yy+5,0xFF00E5FF);for(int i=0;i<3;i++){int q=a+(b-a)*(i+1)/4;c.fill(q-2,yy-6,q+3,yy,0xFFBDFBFF);}}
 if(s.cosmeticWings){int yy=py+size/2;for(int side:new int[]{-1,1})for(int i=0;i<5;i++){int a=cx+middle/2+side*(size/3+i*2);c.fill(a-2,yy-i*5,a+3,yy+15-i*5,0xFF00DFFF);}}
 c.drawText(textRenderer,textRenderer.trimToWidth(ProfilePreview.name(client),middle-14),cx+7,top+ph-15,0xFF20384D,false);
 c.drawText(textRenderer,textRenderer.trimToWidth(C[category],right-12),rx+6,top+9,0xFF008DAA,false);
 if(category<2){boolean enabled=category==0?s.cosmeticCrown:s.cosmeticWings;FrostShape.round(c,rx+5,top+25,right-10,112,7,enabled?0xFFB5F6FF:0xFFFFFFFF);preview(c,rx+(right-66)/2,top+31,category==0);c.drawText(textRenderer,textRenderer.trimToWidth(category==0?"Crystal Crown":"Crystal Wings",right-16),rx+8,top+98,0xFF20384D,false);if(button(c,enabled?"Снять":"Надеть",rx+8,top+111,right-16,mx,my,click,enabled)){if(category==0)s.cosmeticCrown=!enabled;else s.cosmeticWings=!enabled;s.save();}if(button(c,category==0?new String[]{"Корона","Нимб","Рога"}[Math.floorMod(s.headStyle,3)]:new String[]{"Кристалл","Дракон","Кибер","Феникс","Ангел"}[Math.floorMod(s.wingStyle,5)],rx+8,top+139,right-16,mx,my,click,false)){if(category==0)s.headStyle=Math.floorMod(s.headStyle+1,3);else s.wingStyle=Math.floorMod(s.wingStyle+1,5);s.save();}}else c.drawText(textRenderer,"Пока пусто",rx+6,top+30,0xFF536F83,false);
 }
 private static void preview(DrawContext c,int x,int y,boolean crown){
 FrostShape.round(c,x,y,66,62,8,0xFF20384D);
 if(crown){c.fill(x+13,y+35,x+53,y+44,0xFFE9B84C);c.fill(x+13,y+35,x+53,y+37,0xFFFFDE82);for(int i=0;i<3;i++){int cx=x+19+i*14;for(int k=0;k<16;k++){int half=Math.min(k,15-k)/2+1;c.fill(cx-half,y+19+k,cx+half+1,y+20+k,0xFF9CFFFF);c.fill(cx,y+19+k,cx+half+1,y+20+k,0xFF00A8E8);}}}
 else{for(int side:new int[]{-1,1})for(int i=0;i<7;i++){int bx=x+33+side*(4+i*2),by=y+28+i;int dx=side*(23-i*2),dy=-19+i*6;for(int k=0;k<20;k++){float t=k/19f;int px=bx+Math.round(dx*t),py=by+Math.round(dy*t),r=Math.max(1,Math.round(3*(1-t)));c.fill(px-r,py-r,px+r+1,py+r+1,0xFF00A8E8);c.fill(px-r,py-r,px+1,py+1,0xFF9CFFFF);}}}
 }
 @Override public void close(){client.setScreen(parent);}
}
