package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
final class ExtraVisuals {
 static boolean enabled(IceSettings s,int n){return switch(n){case 0->s.armor;case 1->s.target;case 2->s.cooldown;case 3->s.snow;default->s.fakeName;};}
 static void toggle(IceSettings s,int n){switch(n){case 0->s.armor=!s.armor;case 1->s.target=!s.target;case 2->s.cooldown=!s.cooldown;case 3->s.snow=!s.snow;default->s.fakeName=!s.fakeName;}s.save();}
 static void render(DrawContext c,MinecraftClient m,IceSettings s){
 if(m.player==null||m.world==null)return;
 var matrix=c.getMatrices();matrix.pushMatrix();
 try { int w=m.getWindow().getScaledWidth(),h=m.getWindow().getScaledHeight();var p=m.player;int ice=0xFF9CE8FF;
 if(s.snow){long t=System.currentTimeMillis();for(int i=0;i<28;i++){int x=Math.floorMod(i*137+(int)(t/180),Math.max(1,w));int y=Math.floorMod(i*83+(int)(t/45),Math.max(1,h));c.fill(x,y,x+1+(i%2),y+1+(i%2),0x889CE8FF);}}
 if(s.armor){int x=HudLayout.x("Armor",8),y=HudLayout.y("Armor",h/2-65);HudLayout.begin(c,"Armor",x,y);c.fill(x,y,x+55,y+140,0xD0101E30);c.fill(x,y,x+2,y+140,ice);c.drawText(m.textRenderer,"Armor",x+5,y+4,ice,false);int min=101;int i=0;for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){var st=p.getEquippedStack(slot);int yy=y+16+i++*20;c.drawItem(st,x+5,yy);if(st.isDamageable()&&st.getMaxDamage()>0){int pct=Math.max(0,Math.min(100,Math.round(100f*(1f-(float)st.getDamage()/st.getMaxDamage()))));min=Math.min(min,pct);c.drawText(m.textRenderer,pct+"%",x+23,yy+4,pct<=10?0xFFFF5555:ice,false);}}c.drawItem(p.getMainHandStack(),x+5,y+98);c.drawItem(p.getOffHandStack(),x+5,y+118);HudLayout.end(c);if(min<=10)c.drawText(m.textRenderer,"Прочность брони "+min+"%!",w/2-55,h/2-40,0xFFFF5555,false);}
 if(s.target&&m.crosshairTarget instanceof EntityHitResult hit&&hit.getEntity() instanceof PlayerEntity target){int x=HudLayout.x("Target",w/2+25),y=HudLayout.y("Target",h/2+15);HudLayout.begin(c,"Target",x,y);TargetPanel.draw(c,m,target,x,y);HudLayout.end(c);}
 if(s.cooldown){var cd=p.getItemCooldownManager();var inv=p.getInventory();var seen=new java.util.HashSet<Object>();int row=0;HudLayout.begin(c,"Cooldown",HudLayout.x("Cooldown",w-115),HudLayout.y("Cooldown",h/2+30));for(int i=0;i<inv.size()&&row<5;i++){var st=inv.getStack(i);if(st.isEmpty()||!cd.isCoolingDown(st)||!seen.add(cd.getGroup(st)))continue;int x=HudLayout.x("Cooldown",w-115),y=HudLayout.y("Cooldown",h/2+30)+row++*22;float f=cd.getCooldownProgress(st,0f);c.fill(x,y,x+107,y+20,0xD0101E30);c.drawItem(st,x+2,y+2);c.drawText(m.textRenderer,Math.round(f*100)+"%",x+22,y+3,ice,false);c.fill(x+22,y+14,x+22+Math.round(80*f),y+17,ice);}HudLayout.end(c);}
 } finally {matrix.popMatrix();}
 }
}
