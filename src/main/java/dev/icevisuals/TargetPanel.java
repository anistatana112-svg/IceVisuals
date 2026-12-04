package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;

final class TargetPanel {
 static void draw(DrawContext c,MinecraftClient m,PlayerEntity p,int x,int y){
  int ice=IceUi.accent();IceUi.hud(c,x,y,176,88);
  FrostShape.round(c,x+6,y+6,28,28,5,IceUi.SURFACE);
  var entry=m.getNetworkHandler()==null?null:m.getNetworkHandler().getPlayerListEntry(p.getUuid());
  if(entry!=null)PlayerSkinDrawer.draw(c,entry.getSkinTextures(),x+8,y+8,24);
  IceUi.label(c,m.textRenderer,p.getName().getString(),x+40,y+7,128,IceUi.TEXT);
  String hp=String.format(java.util.Locale.ROOT,"%.1f / %.1f HP",p.getHealth(),p.getMaxHealth());
  c.drawText(m.textRenderer,hp,x+40,y+19,IceUi.MUTED,false);
  float health=p.getMaxHealth()>0?p.getHealth()/p.getMaxHealth():0;
  IceUi.bar(c,x+40,y+30,128,health,health<=.25f?0xFFFF777D:ice);
  boolean right=p.getMainArm()==Arm.RIGHT;
  ItemStack[] items={p.getEquippedStack(EquipmentSlot.HEAD),p.getEquippedStack(EquipmentSlot.CHEST),p.getEquippedStack(EquipmentSlot.LEGS),p.getEquippedStack(EquipmentSlot.FEET),right?p.getMainHandStack():p.getOffHandStack(),right?p.getOffHandStack():p.getMainHandStack()};
  for(int i=0;i<6;i++){
   int xx=x+5+i*28;ItemStack st=items[i];int pct=ExtraVisuals.durability(st);
   FrostShape.round(c,xx, y+40,26,42,4,IceUi.SURFACE);
   c.drawItem(st,xx+5,y+43);
   if(pct>=0){int color=ExtraVisuals.condition(pct);IceUi.center(c,m.textRenderer,pct+"%",xx,y+60,26,12,color);IceUi.bar(c,xx+3,y+75,20,pct/100f,color);}
   else if(!st.isEmpty())IceUi.center(c,m.textRenderer,"x"+st.getCount(),xx,y+60,26,12,IceUi.MUTED);
  }
 }
}
