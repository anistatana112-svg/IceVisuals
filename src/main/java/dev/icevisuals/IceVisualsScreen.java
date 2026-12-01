package dev.icevisuals;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.text.OrderedText;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
public final class IceVisualsScreen extends Screen {
 public enum Tab {VISUALS,UPDATE,EXTRAS,COMBAT}
 private final Screen parent;private final UpdateChecker updates;private Tab tab;
 private int selected=-1;private boolean leftDown,rightDown;
 private static final String[] N={"Armor HUD","Target HUD","Cooldown HUD","Watermark","Снежинки","Фейк ник","Custom Sky","Trajectories","Music HUD","Уведомления"};
 private static final String[] D={"Показывает броню, прочность и обе руки.","Имя и здоровье игрока под прицелом.","Активные перезарядки предметов.","Логотип, время, FPS и пинг.","Падающие снежинки на экране.","Псевдоним в личной панели.","Зимний экранный градиент.","Примерная дальность попадания стрелы.","Управление системным плеером Windows.","Сообщения о новых версиях."};
 public IceVisualsScreen(Screen parent,UpdateChecker updates,Tab tab){super(Text.literal("IceVisuals"));this.parent=parent;this.updates=updates;this.tab=tab;}
 public Screen parentScreen(){return parent;}
 private boolean on(int i){var s=IceVisualsClient.settings;return switch(i){case 0->s.armor;case 1->s.target;case 2->s.cooldown;case 3->s.watermark;case 4->s.snow;case 5->s.fakeName;case 6->s.customSky;case 7->s.trajectories;case 8->s.music;default->s.updateNotifications;};}
 private void toggle(int i){var s=IceVisualsClient.settings;switch(i){case 0->s.armor=!s.armor;case 1->s.target=!s.target;case 2->s.cooldown=!s.cooldown;case 3->s.watermark=!s.watermark;case 4->s.snow=!s.snow;case 5->s.fakeName=!s.fakeName;case 6->s.customSky=!s.customSky;case 7->s.trajectories=!s.trajectories;case 8->s.music=!s.music;case 9->s.updateNotifications=!s.updateNotifications;}s.save();}
 private static boolean hit(int mx,int my,int x,int y,int w,int h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
 private void round(DrawContext c,int x,int y,int w,int h,int r,int color){c.fill(x+r,y,x+w-r,y+h,color);for(int i=0;i<r;i++){int a=(int)Math.ceil(r-Math.sqrt(r*r-(r-i-.5)*(r-i-.5)));c.fill(x+a,y+i,x+w-a,y+i+1,color);c.fill(x+a,y+h-i-1,x+w-a,y+h-i,color);}c.fill(x,y+r,x+r,y+h-r,color);c.fill(x+w-r,y+r,x+w,y+h-r,color);}
 private void label(DrawContext c,String s,int x,int y,int color){c.drawText(textRenderer,s,x,y,color,false);}
 private boolean button(DrawContext c,String s,int x,int y,int w,int mx,int my,boolean click){boolean hover=hit(mx,my,x,y,w,20);round(c,x,y,w,20,5,hover?0xFFD8EAF5:0xFFE9F1F6);label(c,s,x+5,y+6,0xFF20384B);return hover&&click;}
 @Override public void render(DrawContext c,int mx,int my,float delta){
 boolean l=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS,r=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),1)==GLFW.GLFW_PRESS;boolean click=l&&!leftDown,rc=r&&!rightDown;leftDown=l;rightDown=r;
 int w=Math.min(370,width-16),h=Math.min(224,height-12),x=(width-w)/2,y=(height-h)/2;int ink=0xFF23394B,blue=0xFF397EBA;
 c.fill(0,0,width,height,0x330D2438);round(c,x,y,w,h,9,0xFFF0F7FC);
 FrostShape.snow(c,x+17,y+14);label(c,"IceVisuals",x+29,y+10,blue);label(c,updates.currentVersion(),x+12,y+23,0xFF718899);
 
 if(button(c,"×",x+w-27,y+5,19,mx,my,click)){close();return;}
 String[] tabs={"HUD","Визуалы","Бой","Оптим.","Игровые","Update"};Tab[] values={Tab.VISUALS,Tab.EXTRAS,Tab.COMBAT,Tab.EXTRAS,Tab.EXTRAS,Tab.UPDATE};int tw=(w-24)/6;
 for(int i=0;i<6;i++){int tx=x+12+i*tw;if(button(c,tabs[i],tx,y+36,tw-3,mx,my,click)){if(i==3||i==4){client.setScreen(new ModuleScreen(this,i-2));return;}tab=values[i];selected=-1;}if(i!=3&&i!=4&&tab==values[i])c.fill(tx+5,y+54,tx+tw-8,y+56,blue);}
 if(tab==Tab.COMBAT){CombatEffects.menu(c,textRenderer,x,y,w,mx,my,click);return;}
 if(tab==Tab.UPDATE){label(c,"Версия: "+updates.currentVersion(),x+12,y+65,ink);String status=switch(updates.state()){case NEW_VERSION->"Вышло обновление! Пора обновиться.";case CURRENT->"Установлена актуальная версия.";case NO_RELEASES->"Релизов пока нет.";case ERROR->updates.errorMessage();default->"Проверка обновлений...";};label(c,status,x+12,y+79,blue);var rel=updates.release();if(rel!=null){label(c,"Что изменилось:",x+12,y+93,ink);int yy=y+106;for(OrderedText line:textRenderer.wrapLines(Text.literal(rel.changes()),w-24)){if(yy>y+h-34)break;c.drawText(textRenderer,line,x+12,yy,ink,false);yy+=10;}}if(button(c,"Проверить",x+12,y+h-25,100,mx,my,click))updates.check();if(button(c,"GitHub Releases",x+118,y+h-25,112,mx,my,click))Util.getOperatingSystem().open(rel==null?UpdateChecker.RELEASES_URL:rel.url());return;}
 if(selected>=0){int i=selected;label(c,N[i]+" — настройки",x+12,y+65,blue);int yy=y+80;for(OrderedText line:textRenderer.wrapLines(Text.literal(D[i]),w-24)){c.drawText(textRenderer,line,x+12,yy,ink,false);yy+=11;}if(button(c,on(i)?"Выключить":"Включить",x+12,y+105,105,mx,my,click))toggle(i);
 if(i<=2){String[] a={"Влево","Вправо","Вверх","Вниз","Меньше","Больше"};int bw=(w-30)/3;for(int j=0;j<6;j++)if(button(c,a[j],x+12+(j%3)*bw,y+130+(j/3)*22,bw-3,mx,my,click))NewVisuals.move(IceVisualsClient.settings,j);}
 if(i==8){String[] a={"Назад","Пауза","Далее"};int[] keys={177,179,176};for(int j=0;j<3;j++)if(button(c,a[j],x+12+j*80,y+135,76,mx,my,click))NewVisuals.media(keys[j]);}
 if(button(c,"Назад к модулям",x+12,y+h-25,130,mx,my,click))selected=-1;return;}
 int[] ids=tab==Tab.VISUALS?new int[]{0,1,2,3,8,9}:new int[]{4,5,6,7};int cw=(w-30)/2;String hint="ЛКМ — переключить • ПКМ — настройки";
 for(int j=0;j<ids.length;j++){int i=ids[j],xx=x+12+(j%2)*(cw+6),yy=y+65+(j/2)*29;boolean hover=hit(mx,my,xx,yy,cw,24);round(c,xx,yy,cw,24,5,hover?0xFFDDEDF7:0xFFFFFFFF);label(c,N[i],xx+7,yy+8,ink);int sx=xx+cw-29;round(c,sx,yy+6,23,12,6,on(i)?0xFF559BDA:0xFF687681);round(c,sx+(on(i)?12:1),yy+7,10,10,5,0xFFFFFFFF);if(hover){hint=D[i];if(click){if(i==5){client.setScreen(new NickScreen(this));return;}toggle(i);}if(rc)selected=i;}}
 if(tab==Tab.EXTRAS&&button(c,"Все визуалы",x+135,y+h-52,105,mx,my,click)){client.setScreen(new ModuleScreen(this,0));return;}
 if(button(c,"Редактор HUD",x+12,y+h-52,115,mx,my,click)){client.setScreen(new LayoutScreen(this));return;}
 int yy=y+h-29;for(OrderedText line:textRenderer.wrapLines(Text.literal(hint),w-24)){c.drawText(textRenderer,line,x+12,yy,0xFF536F83,false);yy+=10;}
 }
 @Override public void close(){client.setScreen(parent);}
}
