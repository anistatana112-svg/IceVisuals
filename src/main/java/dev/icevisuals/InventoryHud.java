package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

final class InventoryHud {
 static final int WIDTH=180;
 static int height(IceSettings s){return s.inventoryHotbar?96:78;}
 static void render(DrawContext c,MinecraftClient m,IceSettings s){
  if(!s.inventoryHud||m.player==null)return;
  int x=HudLayout.x("Inventory",m.getWindow().getScaledWidth()-184),y=HudLayout.y("Inventory",m.getWindow().getScaledHeight()-112);
  HudLayout.begin(c,"Inventory",x,y);try{
   IceUi.hud(c,x,y,WIDTH,height(s));c.drawText(m.textRenderer,"Inventory",x+7,y+6,IceUi.accent(),false);
   var inv=m.player.getInventory();int rows=s.inventoryHotbar?4:3;
   for(int row=0;row<rows;row++)for(int col=0;col<9;col++){
    int xx=x+5+col*19,yy=y+18+row*18,index=row==3?col:9+row*9+col;
    FrostShape.round(c,xx,yy,18,17,3,IceUi.SURFACE);
    var stack=inv.getStack(index);if(stack.isEmpty())continue;
    c.drawItem(stack,xx+1,yy);c.drawStackOverlay(m.textRenderer,stack,xx+1,yy);
   }
  }finally{HudLayout.end(c);}
 }
}
