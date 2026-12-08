package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.item.ItemStack;

final class ExtraVisuals {
 private static final EquipmentSlot[] ARMOR={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
 private static final java.util.Set<Object> SEEN_COOLDOWNS=new java.util.HashSet<>();
 static boolean enabled(IceSettings s,int n){return switch(n){case 0->s.armor;case 1->s.target;case 2->s.cooldown;case 3->s.snow;default->s.fakeName;};}
 static void toggle(IceSettings s,int n){switch(n){case 0->s.armor=!s.armor;case 1->s.target=!s.target;case 2->s.cooldown=!s.cooldown;case 3->s.snow=!s.snow;default->s.fakeName=!s.fakeName;}s.save();}
 static int durability(ItemStack st){return st.isDamageable()&&st.getMaxDamage()>0?Math.max(0,Math.min(100,Math.round(100f*(1f-(float)st.getDamage()/st.getMaxDamage())))):-1;}
 static int condition(int pct){return pct<=10?0xFFFF777D:pct<=35?0xFFF2C58A:IceUi.accent();}
 static void render(DrawContext c,MinecraftClient m,IceSettings s){
  if(m.player==null||m.world==null)return;
  int w=m.getWindow().getScaledWidth(),h=m.getWindow().getScaledHeight();var p=m.player;int ice=IceUi.accent();
  if(s.snow||(s.weather&&s.weatherMode==0)){long t=System.currentTimeMillis();for(int i=0;i<FrameBudget.particles(28);i++){int x=Math.floorMod(i*137+(int)(t/180),Math.max(1,w));int y=Math.floorMod(i*83+(int)(t/45),Math.max(1,h));c.fill(x,y,x+1+(i%2),y+1+(i%2),0x889CE8FF);}}
  if(s.armor){
   int x=HudLayout.x("Armor",8),y=HudLayout.y("Armor",h/2-65);
   HudLayout.begin(c,"Armor",x,y);
   try{
    IceUi.hud(c,x,y,76,140);
    c.drawText(m.textRenderer,"Armor",x+7,y+6,IceUi.TEXT,false);
    c.fill(x+7,y+18,x+69,y+19,IceUi.LINE);
    int min=101;
    for(int i=0;i<ARMOR.length;i++){
     ItemStack st=p.getEquippedStack(ARMOR[i]);int yy=y+22+i*22,pct=durability(st);
     FrostShape.round(c,x+6,yy,18,19,3,IceUi.SURFACE);c.drawItem(st,x+7,yy+1);
     if(pct>=0){
      min=Math.min(min,pct);int color=condition(pct);
      c.drawText(m.textRenderer,pct+"%",x+29,yy+1,color,false);
      IceUi.bar(c,x+29,yy+12,39,pct/100f,color);
     }else c.drawText(m.textRenderer,st.isEmpty()?"—":"OK",x+29,yy+5,IceUi.MUTED,false);
    }
    c.fill(x+7,y+111,x+69,y+112,IceUi.LINE);
    FrostShape.round(c,x+8,y+117,26,18,3,IceUi.SURFACE);
    FrostShape.round(c,x+42,y+117,26,18,3,IceUi.SURFACE);
    c.drawItem(p.getMainHandStack(),x+13,y+118);c.drawItem(p.getOffHandStack(),x+47,y+118);
    if(min<=10){String alert="Прочность брони "+min+"%!";IceUi.hud(c,x,y-24,Math.max(76,m.textRenderer.getWidth(alert)+12),20);c.drawText(m.textRenderer,alert,x+6,y-18,0xFFFF777D,false);}
   }finally{HudLayout.end(c);}
  }
  if(s.target&&m.crosshairTarget instanceof EntityHitResult hit&&hit.getEntity() instanceof PlayerEntity target){
   int x=HudLayout.x("Target",w/2+25),y=HudLayout.y("Target",h/2+15);HudLayout.begin(c,"Target",x,y);
   try{TargetPanel.draw(c,m,target,x,y);}finally{HudLayout.end(c);}
  }
  if(s.cooldown){
   var cd=p.getItemCooldownManager();var inv=p.getInventory();SEEN_COOLDOWNS.clear();int row=0;
   int x=HudLayout.x("Cooldown",w-115),y=HudLayout.y("Cooldown",h/2+30);
   HudLayout.begin(c,"Cooldown",x,y);
   try{
    for(int i=0;i<inv.size()&&row<5;i++){
     var st=inv.getStack(i);if(st.isEmpty()||!cd.isCoolingDown(st)||!SEEN_COOLDOWNS.add(cd.getGroup(st)))continue;
     int yy=y+row++*24;float f=cd.getCooldownProgress(st,0f);
     IceUi.hud(c,x,yy,107,21);c.drawItem(st,x+4,yy+2);
     String value=Math.round(f*100)+"%";
     IceUi.label(c,m.textRenderer,st.getName().getString(),x+24,yy+4,Math.max(1,73-m.textRenderer.getWidth(value)),IceUi.TEXT);c.drawText(m.textRenderer,value,x+101-m.textRenderer.getWidth(value),yy+4,ice,false);
     IceUi.bar(c,x+24,yy+15,77,f,ice);
    }
   }finally{HudLayout.end(c);}
  }
 }
}
