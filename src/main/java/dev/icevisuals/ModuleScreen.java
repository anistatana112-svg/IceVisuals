package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
final class ModuleScreen extends Screen {
 private final Screen parent;private int tab,offset,selected=-1;private boolean left,right;
 private static final String[][] N={{"Crosshair Editor","Custom Weather","Durability","Kill Effect","Totem Effect","Armor Color","Trails / Echo","Fog / Blur","Motion Blur","Hand Animations","Target ESP"},{"Memory Manager","Optimization","Chunk Optimizer"},{"Damager Helper","Mace Helper","Колесо меток","Keybind Manager"}};
 ModuleScreen(Screen p){this(p,0);}
 ModuleScreen(Screen p,int initialTab){super(Text.literal("IceVisuals"));parent=p;tab=initialTab;}
 private boolean on(int i){var s=IceVisualsClient.settings;return tab==0?switch(i){case 0->s.crosshairEditor;case 1->s.weather;case 2->s.armor;default->false;}:tab==1?i==0&&s.memoryManager: i==0?s.damagerHelper:i==1&&s.maceHelper;}
 private boolean available(int i){return tab==0?i<3:tab==1?i<2:i<2;}
 private void toggle(int i){var s=IceVisualsClient.settings;if(tab==0){switch(i){case 0->s.crosshairEditor=!s.crosshairEditor;case 1->client.setScreen(new WeatherScreen(this));case 2->s.armor=!s.armor;}}else if(tab==1){if(i==0)s.memoryManager=!s.memoryManager;else if(i==1)selected=i;}else{if(i==0)s.damagerHelper=!s.damagerHelper;if(i==1)s.maceHelper=!s.maceHelper;}s.save();}
 private boolean hit(int mx,int my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
 private boolean btn(DrawContext c,String t,int x,int y,int w,int mx,int my,boolean click){FrostShape.round(c,x,y,w,20,5,0xFFFFFFFF);c.drawText(textRenderer,t,x+5,y+6,0xFF23394B,false);return click&&hit(mx,my,x,y,w,20);}
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){offset=Math.max(0,Math.min(Math.max(0,N[tab].length-4),offset-(int)Math.signum(vertical)));return true;}
 @Override public void render(DrawContext c,int mx,int my,float d){boolean l=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==1,r=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),1)==1;boolean click=l&&!left,rc=r&&!right;left=l;right=r;int w=Math.min(360,width-12),x=(width-w)/2,y=(height-210)/2;FrostShape.round(c,x,y,w,210,9,0xFFF0F7FC);String[] tabs={"Визуалы","Оптимизация","Игровые"};for(int i=0;i<3;i++)if(btn(c,tabs[i],x+8+i*(w-16)/3,y+8,(w-22)/3,mx,my,click)){tab=i;offset=0;selected=-1;}
 var s=IceVisualsClient.settings;if(selected>=0){c.drawText(textRenderer,N[tab][selected],x+12,y+42,0xFF397EBA,false);if(tab==0&&selected==0){if(btn(c,"Размер: "+s.crosshairSize,x+12,y+60,140,mx,my,click)){s.crosshairSize=s.crosshairSize%12+1;s.save();}if(btn(c,"Зазор: "+s.crosshairGap,x+12,y+84,140,mx,my,click)){s.crosshairGap=(s.crosshairGap+1)%10;s.save();}if(btn(c,"Цвет",x+12,y+108,140,mx,my,click)){s.crosshairColor=s.crosshairColor==0xFF9CE8FF?0xFFFF5555:s.crosshairColor==0xFFFF5555?0xFFFFFFFF:0xFF9CE8FF;s.save();}}else if(tab==1&&selected==1){c.drawText(textRenderer,"Ручной профиль дальности",x+12,y+60,0xFF23394B,false);for(int i=0;i<3;i++){int n=6+i*4;if(btn(c,n+" чанков",x+12+i*85,y+80,80,mx,my,click)){client.options.getViewDistance().setValue(n);client.options.write();}}}else c.drawText(textRenderer,available(selected)?"ЛКМ — переключить в списке":"В разработке",x+12,y+65,0xFF23394B,false);if(btn(c,"Назад",x+12,y+178,80,mx,my,click))selected=-1;return;}
 int max=Math.max(0,N[tab].length-4);if(l&&hit(mx,my,x+w-16,y+39,12,120))offset=Math.max(0,Math.min(max,Math.round((my-y-39)*max/120f)));for(int j=0;j<4&&j+offset<N[tab].length;j++){int i=j+offset,yy=y+39+j*30;FrostShape.round(c,x+10,yy,w-32,25,5,0xFFFFFFFF);c.drawText(textRenderer,N[tab][i],x+16,yy+8,0xFF23394B,false);if(available(i)){FrostShape.round(c,x+w-59,yy+6,23,12,6,on(i)?0xFF559BDA:0xFF687681);FrostShape.round(c,x+w-59+(on(i)?12:1),yy+7,10,10,5,0xFFFFFFFF);}else c.drawText(textRenderer,"В разработке",x+w-110,yy+8,0xFF718899,false);if(hit(mx,my,x+10,yy,w-32,25)){if(click&&available(i))toggle(i);if(rc)selected=i;}}
 if(max>0){c.fill(x+w-13,y+39,x+w-9,y+159,0xFFDCE8EF);c.fill(x+w-13,y+39+offset*100/max,x+w-9,y+59+offset*100/max,0xFF559BDA);}if(btn(c,"Назад",x+12,y+178,80,mx,my,click))close();}
 @Override public void close(){client.setScreen(parent);}
}
