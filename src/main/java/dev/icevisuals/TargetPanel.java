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
 int ice=0xFF9CE8FF;FrostShape.round(c,x,y,176,82,8,0xDF101E30);
 var entry=m.getNetworkHandler()==null?null:m.getNetworkHandler().getPlayerListEntry(p.getUuid());
 if(entry!=null)PlayerSkinDrawer.draw(c,entry.getSkinTextures().body().texturePath(),x+6,y+6,24);
 c.drawText(m.textRenderer,m.textRenderer.trimToWidth(p.getName().getString(),132),x+36,y+6,ice,true);
 c.drawText(m.textRenderer,String.format(java.util.Locale.ROOT,"%.1f / %.1f HP",p.getHealth(),p.getMaxHealth()),x+36,y+17,0xFFE1F6FF,false);
 c.fill(x+36,y+28,x+168,y+31,0xFF344A60);c.fill(x+36,y+28,x+36+Math.round(132*Math.max(0,Math.min(1,p.getHealth()/p.getMaxHealth()))),y+31,ice);
 boolean right=p.getMainArm()==Arm.RIGHT;
 ItemStack[] items={p.getEquippedStack(EquipmentSlot.HEAD),p.getEquippedStack(EquipmentSlot.CHEST),p.getEquippedStack(EquipmentSlot.LEGS),p.getEquippedStack(EquipmentSlot.FEET),right?p.getMainHandStack():p.getOffHandStack(),right?p.getOffHandStack():p.getMainHandStack()};
 String[] labels={"Ш","Н","П","Б","Пр","Лев"};
 for(int i=0;i<6;i++){int xx=x+5+i*28;ItemStack st=items[i];c.drawText(m.textRenderer,labels[i],xx+3,y+35,ice,false);c.drawItem(st,xx+4,y+45);if(st.isDamageable()&&st.getMaxDamage()>0){int remain=Math.max(0,st.getMaxDamage()-st.getDamage()),pct=Math.round(100f*remain/st.getMaxDamage());int color=pct<=15?0xFFFF5555:pct<=40?0xFFFFD060:ice;c.drawText(m.textRenderer,pct+"%",xx,y+63,color,false);c.drawText(m.textRenderer,m.textRenderer.trimToWidth(Integer.toString(remain),26),xx,y+72,color,false);}else if(!st.isEmpty())c.drawText(m.textRenderer,"x"+st.getCount(),xx,y+63,ice,false);}
 }
}
