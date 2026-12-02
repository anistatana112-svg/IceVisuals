package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
final class PcAnalysis {
 private static Integer original;private static long next;private static double average;private static int samples;
 static String summary(MinecraftClient m){return "CPU: "+Runtime.getRuntime().availableProcessors()+" потоков | RAM Java: "+Runtime.getRuntime().maxMemory()/1048576+" MB | FPS: "+m.getCurrentFps();}
 static String recommendation(MinecraftClient m){return "Рекомендуемая дальность: "+(m.getCurrentFps()<40?6:m.getCurrentFps()<75?10:14)+" чанков";}
 static void tick(MinecraftClient m,IceSettings s){if(!s.chunkOptimizer||s.optimization){if(original!=null){if(!s.optimization)m.options.getViewDistance().setValue(original);original=null;}samples=0;average=0;return;}if(m.world==null||m.currentScreen!=null)return;if(original==null)original=m.options.getViewDistance().getValue();int fps=m.getCurrentFps();if(fps<=0)return;average=samples==0?fps:average*.95+fps*.05;samples++;long now=System.currentTimeMillis();if(samples<100||now<next)return;next=now+10000;int distance=m.options.getViewDistance().getValue(),goal=Math.max(30,Math.min(120,s.targetFps));if(average<goal*.8&&distance>4)m.options.getViewDistance().setValue(distance-1);else if(average>goal*1.25&&distance<original)m.options.getViewDistance().setValue(distance+1);}
}
