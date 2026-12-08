package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
final class NewVisuals {
 private static String trajectory="";private static long trajectoryAt;private static Object trajectoryWorld;
 private static String lastTrack="";private static long scrollStart;
 private static void marquee(DrawContext c,MinecraftClient m,String text,int x,int y,int width,int color){int tw=m.textRenderer.getWidth(text);if(tw<=width){c.drawText(m.textRenderer,text,x,y,color,false);return;}int gap=24,cycle=tw+gap;long elapsed=Math.max(0,System.nanoTime()/1000000-scrollStart-1200);float offset=(elapsed/35f)%cycle;c.enableScissor(x,y,x+width,y+10);try{var mat=c.getMatrices();mat.pushMatrix();try{mat.translate(-offset,0);c.drawText(m.textRenderer,text,x,y,color,false);c.drawText(m.textRenderer,text,x+cycle,y,color,false);}finally{mat.popMatrix();}}finally{c.disableScissor();}}

 static void move(IceSettings s,int k){switch(k){case 0->s.hudX-=5;case 1->s.hudX+=5;case 2->s.hudY-=5;case 3->s.hudY+=5;case 4->s.hudScale=Math.max(.35f,s.hudScale-.1f);case 5->s.hudScale=Math.min(2f,s.hudScale+.1f);}s.save();}
 static void media(int key){MediaStatus.control(switch(key){case 177->"previous";case 176->"next";default->"toggle";},0);}
 static void render(DrawContext c,MinecraftClient m,IceSettings s){if(m.player==null||m.world==null)return;int w=m.getWindow().getScaledWidth(),h=m.getWindow().getScaledHeight();
 if(s.customSky)for(int i=0;i<32;i++)c.fill(0,i,w,i+1,((32-i)*2<<24)|0x73B8E8);
 if(s.music){
  int mx=HudLayout.x("Music",8),my=HudLayout.y("Music",38);
  HudLayout.begin(c,"Music",mx,my);try{
  int mouseX=-999,mouseY=-999;
  if(m.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen){
   float scale=HudLayout.scale("Music");
   mouseX=mx+(int)Math.floor((m.mouse.getX()*w/m.getWindow().getWidth()-mx)/scale);
   mouseY=my+(int)Math.floor((m.mouse.getY()*h/m.getWindow().getHeight()-my)/scale);
  }
  MusicHud.render(c,m,mx,my,mouseX,mouseY);}finally{HudLayout.end(c);}
 }
 if(s.trajectories){var p=m.player;var st=p.getMainHandStack();boolean bow=st.isOf(Items.BOW);boolean cross=st.isOf(Items.CROSSBOW);if(!bow&&!cross){trajectory="";trajectoryAt=0;return;}if(bow&&!p.isUsingItem()){trajectory="";trajectoryAt=0;return;}var charge=st.get(net.minecraft.component.DataComponentTypes.CHARGED_PROJECTILES);if(cross&&(charge==null||charge.getProjectiles().isEmpty()||charge.getProjectiles().getFirst().isOf(Items.FIREWORK_ROCKET))){trajectory="";trajectoryAt=0;return;}float f=Math.min(1f,p.getItemUseTime()/20f);f=Math.min(1f,(f*f+2*f)/3f);if(bow&&f<.1f){trajectory="";trajectoryAt=0;return;}
 long now=System.nanoTime();if(trajectoryWorld!=m.world){trajectoryWorld=m.world;trajectoryAt=0;trajectory="";}
 if(now-trajectoryAt>=(FrameBudget.level()>=2?100_000_000L:50_000_000L)||trajectoryAt==0){trajectoryAt=now;trajectory="";Vec3d start=p.getEyePos(),pos=start,v=p.getRotationVec(1f).multiply(bow?f*3:3.15);for(int i=0;i<100;i++){Vec3d next=pos.add(v);var hit=m.world.raycast(new RaycastContext(pos,next,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));if(hit.getType()!=HitResult.Type.MISS){trajectory=String.format(java.util.Locale.ROOT,"~%.1f м",start.distanceTo(hit.getPos()));break;}pos=next;v=v.multiply(.99).add(0,-.05,0);}}if(!trajectory.isEmpty())c.drawText(m.textRenderer,trajectory,w/2+12,h/2+12,IceUi.accent(),false);}}
}
