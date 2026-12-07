package dev.icevisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Original wardrobe layout: horizontal collection tabs, catalog and live preview. */
final class CosmeticsScreen extends Screen {
 private final Screen parent;
 private int category,offset,lastMouse;
 private float rotation;
 private boolean rotating,was=true;
 private static final String[][] ITEMS={{"Crystal Crown","Neon Halo","Ice Horns","Santa Hat","Frost Santa","Elf Hat"},{"Crystal Wings","Dragon Wings","Cyber Wings","Phoenix Wings","Angel Wings"},{"Portrait Cape"},ShoulderPets.NAMES};
 private static final String[] C={"Головные уборы","Крылья","Плащи","Аксессуары"};
 CosmeticsScreen(Screen parent){super(Text.literal("Косметика"));this.parent=parent;}
 private boolean equipped(IceSettings s,int i){return category==0?s.cosmeticCrown&&Math.floorMod(s.headStyle,HolidayCosmetics.HEAD_COUNT)==i:category==1?s.cosmeticWings&&Math.floorMod(s.wingStyle,5)==i:category==2?s.portraitCape:category==3&&s.shoulderPet==i;}
 @Override public void render(DrawContext c,int mx,int my,float delta){
  if(!PlusAccess.active()){client.setScreen(new PlusScreen(parent));return;}
  boolean down=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==1,click=down&&!was;was=down;
  int w=Math.min(590,width-16),h=Math.min(340,height-16),x=(width-w)/2,y=(height-h)/2;
  var s=IceVisualsClient.settings;
  IceUi.backdrop(c,width,height);IceUi.panel(c,x,y,w,h);
  ProfilePreview.draw(c,client,x+12,y+10,24);
  c.drawText(textRenderer,"Гардероб",x+44,y+10,IceUi.TEXT,false);
  c.drawText(textRenderer,"ICEVISUALS PLUS",x+44,y+23,IceUi.accent(),false);
  if(IceUi.button(c,textRenderer,"Сбросить",x+w-158,y+13,76,20,mx,my,click,false)){s.cosmeticCrown=false;s.cosmeticWings=false;s.shoulderPet=-1;s.portraitCape=false;s.save();}
  if(IceUi.button(c,textRenderer,"Назад",x+w-76,y+13,64,20,mx,my,click,false)){close();return;}
  c.fill(x+12,y+40,x+w-12,y+41,IceUi.LINE);
  int tw=(w-24)/4;
  for(int i=0;i<C.length;i++)if(IceUi.button(c,textRenderer,C[i],x+12+i*tw,y+47,tw-4,20,mx,my,click,category==i)){category=i;offset=0;}
  int top=y+76,ph=h-90,previewW=Math.min(214,Math.max(108,(w-32)*38/100)),catalogW=w-36-previewW;
  int cx=x+12,px=x+w-12-previewW;
  FrostShape.round(c,cx,top,catalogW,ph,7,IceUi.SURFACE);
  FrostShape.round(c,px,top,previewW,ph,7,IceUi.SURFACE);
  IceUi.label(c,textRenderer,C[category]+"  /  "+ITEMS[category].length,cx+9,top+9,catalogW-18,IceUi.MUTED);
  int cols=catalogW>=230?2:1,rows=Math.max(1,(ph-32)/68),cw=(catalogW-18-(cols-1)*6)/cols,count=ITEMS[category].length;
  offset=Math.max(0,Math.min(offset,Math.max(0,(count+cols-1)/cols-rows)));
  c.enableScissor(cx+5,top+25,cx+catalogW-5,top+ph-5);
  try{
   if(count==0)IceUi.center(c,textRenderer,"Пока нет предметов",cx+5,top+25,catalogW-10,ph-32,IceUi.MUTED);
   for(int j=0;j<rows*cols&&offset*cols+j<count;j++){
    int i=offset*cols+j,xx=cx+9+j%cols*(cw+6),yy=top+26+j/cols*68;boolean eq=equipped(s,i);
    FrostShape.round(c,xx,yy,cw,62,6,eq?0xFF2C485A:IceUi.PANEL);
    c.enableScissor(xx+2,yy+2,xx+cw-2,yy+34);
    try{if(category==2)CosmeticWorldRenderer.capePreview(c,xx+cw/2,yy+18,29,0);else if(category==3)CosmeticWorldRenderer.petPreview(c,xx+cw/2,yy+32,25,.35f,i);else CosmeticWorldRenderer.preview(c,xx+cw/2,yy+28,category==0?25:14,.45f,category==0,i);}finally{c.disableScissor();}
    IceUi.center(c,textRenderer,ITEMS[category][i],xx,yy+35,cw,12,IceUi.TEXT);
    if(IceUi.button(c,textRenderer,eq?"Надето • снять":"Надеть",xx+4,yy+47,cw-8,13,mx,my,click&&my<top+ph-5,eq)){
     if(category==0){s.headStyle=i;s.cosmeticCrown=!eq;}else if(category==1){s.wingStyle=i;s.cosmeticWings=!eq;}else if(category==2){s.portraitCape=!eq;}else if(category==3){s.shoulderPet=eq?-1:i;}s.save();
    }
   }
  }finally{c.disableScissor();}
  IceUi.label(c,textRenderer,"ТВОЙ ОБРАЗ",px+9,top+9,previewW-18,IceUi.MUTED);
  int py=top+24,bottom=top+ph-38;
  FrostShape.round(c,px+6,py,previewW-12,Math.max(1,bottom-py),6,IceUi.PANEL);
  if(click&&IceUi.hit(mx,my,px+6,py,previewW-12,bottom-py)){rotating=true;lastMouse=mx;}
  if(!down)rotating=false;if(rotating){rotation+=(mx-lastMouse)*2f;lastMouse=mx;}
  int scale=Math.max(10,Math.min((previewW-14)/3,(bottom-py-8)/2)),center=px+previewW/2;
  c.enableScissor(px+6,py,px+previewW-6,bottom);
  try{
   if(client.player!=null){
    float angle=(float)Math.toRadians(rotation);
    net.minecraft.client.gui.screen.ingame.InventoryScreen.drawEntity(c,px+7,py,px+previewW-7,bottom,scale,.0625f,center+(float)Math.sin(angle)*160,py+(bottom-py)/2,client.player);
   }else ProfilePreview.draw(c,client,center-16,py+Math.max(0,(bottom-py-32)/2),32);
   int headY=py+Math.max(9,(bottom-py-2*scale)/2);
   if(s.cosmeticCrown)CosmeticWorldRenderer.preview(c,center,headY+scale/5,scale*.8f,(float)Math.toRadians(rotation),true,s.headStyle);
   if(s.cosmeticWings)CosmeticWorldRenderer.preview(c,center,headY+scale,scale*.8f,(float)Math.toRadians(rotation),false,s.wingStyle);
   if(s.portraitCape)CosmeticWorldRenderer.capePreview(c,center,headY+scale,scale*.84f,(float)Math.toRadians(rotation));
   if(s.shoulderPet>=0&&s.shoulderPet<4)CosmeticWorldRenderer.petPreview(c,center+Math.round((float)Math.cos(Math.toRadians(rotation))*.51f*scale),headY+Math.round(scale*.50f),scale*.40f,(float)Math.toRadians(rotation),s.shoulderPet);
  }finally{c.disableScissor();}
  IceUi.center(c,textRenderer,ProfilePreview.name(client),px+3,bottom+3,previewW-6,13,IceUi.TEXT);
  IceUi.center(c,textRenderer,((s.cosmeticCrown?1:0)+(s.cosmeticWings?1:0)+(s.shoulderPet>=0?1:0)+(s.portraitCape?1:0))+" / 4  •  надето",px+3,bottom+16,previewW-6,13,IceUi.accent());
 }
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){offset=Math.max(0,Math.min(Math.max(0,ITEMS[category].length-1),offset-(int)Math.signum(vertical)));return true;}
 @Override public void close(){client.setScreen(parent);}
}
