package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.BlockHitResult;
final class CombatEffects {
 private static LivingEntity last;private static float hp,change;private static long effect;private static boolean critical,attack;
 static void tick(MinecraftClient m,IceSettings s){if(m.player==null||m.world==null){last=null;change=0;effect=0;attack=false;critical=false;return;}boolean a=m.options.attackKey.isPressed();if(a&&!attack&&m.crosshairTarget instanceof EntityHitResult hit&&hit.getEntity() instanceof LivingEntity){critical=!m.player.isOnGround()&&m.player.getVelocity().y<0;change=0;}attack=a;if(m.crosshairTarget instanceof EntityHitResult hit&&hit.getEntity() instanceof LivingEntity e){if(e==last&&e.getHealth()!=hp){change=hp-e.getHealth();effect=System.currentTimeMillis();}else if(e!=last)change=0;last=e;hp=e.getHealth();}else last=null;}
 static void render(DrawContext c,MinecraftClient m,IceSettings s){if(m.player==null)return;int w=m.getWindow().getScaledWidth(),h=m.getWindow().getScaledHeight(),x=w/2,y=h/2;long age=System.currentTimeMillis()-effect;int color=critical?0xFFFF5555:0xFFFFD060;
 if(age>=0&&age<s.particleLife){if(s.damageNumbers&&change!=0)c.drawText(m.textRenderer,String.format(java.util.Locale.ROOT,"%+.1f",-change),x+12,y-18-(int)(age/40),change<0?0xFF66FF88:color,true);if(s.hitParticles&&change>0)for(int i=0;i<12;i++){double a=i*Math.PI/6;int px=x+(int)(Math.cos(a)*age/15),py=y+(int)(Math.sin(a)*age/15);c.fill(px,py,px+s.particleSize,py+s.particleSize,color);}if(s.criticalEffect&&critical&&change>0)c.drawText(m.textRenderer,"КРИТ",x-12,y+15,color,true);}
 if(s.weather||s.autumn){long t=System.currentTimeMillis();for(int i=0;i<40;i++){int px=Math.floorMod(i*127+(int)(t/80),Math.max(1,w)),py=Math.floorMod(i*71+(int)(t/(s.weatherMode==2?12:35)),Math.max(1,h));c.fill(px,py,px+2,py+((s.autumn||(s.weather&&s.weatherMode==1))?3:s.weatherMode==1?8:2),(s.autumn||(s.weather&&s.weatherMode==1))?0xBBD99842:0xAA9CE8FF);}}
 if(s.blockOverlay&&m.crosshairTarget instanceof BlockHitResult){c.fill(x-9,y-9,x+9,y-8,0xFF9CE8FF);c.fill(x-9,y+8,x+9,y+9,0xFF9CE8FF);}
 if(s.hitboxHelpers&&m.crosshairTarget instanceof EntityHitResult){c.fill(x-10,y,x-5,y+1,0xFF9CE8FF);c.fill(x+5,y,x+10,y+1,0xFF9CE8FF);}
}
 static void menu(DrawContext c,TextRenderer tr,int x,int y,int w,int mx,int my,boolean click){var s=IceVisualsClient.settings;String[] names={"Damage Numbers","Hit Particles","Critical Effect","Custom Weather","Autumn Mode","Block Overlay","Hitbox Helpers","PvP-сейв"};boolean[] v={s.damageNumbers,s.hitParticles,s.criticalEffect,s.weather,s.autumn,s.blockOverlay,s.hitboxHelpers,s.pvpSave};int cw=(w-30)/2;for(int i=0;i<8;i++){int xx=x+12+i%2*(cw+6),yy=y+65+i/2*27;FrostShape.round(c,xx,yy,cw,23,5,0xFFFFFFFF);c.drawText(tr,names[i],xx+4,yy+7,0xFF23394B,false);FrostShape.round(c,xx+cw-29,yy+6,23,12,6,v[i]?0xFF559BDA:0xFF687681);FrostShape.round(c,xx+cw-29+(v[i]?12:1),yy+7,10,10,5,0xFFFFFFFF);if(click&&mx>=xx&&mx<xx+cw&&my>=yy&&my<yy+23){switch(i){case 0->s.damageNumbers=!v[i];case 1->s.hitParticles=!v[i];case 2->s.criticalEffect=!v[i];case 3->{MinecraftClient mc=MinecraftClient.getInstance();mc.setScreen(new WeatherScreen(mc.currentScreen));}case 4->s.autumn=!v[i];case 5->s.blockOverlay=!v[i];case 6->s.hitboxHelpers=!v[i];case 7->s.pvpSave=!v[i];}s.save();}}}
}
