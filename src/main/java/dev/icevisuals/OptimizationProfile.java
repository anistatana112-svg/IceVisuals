package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
final class OptimizationProfile {
 private static Integer previous;
 static void tick(MinecraftClient m,IceSettings s){if(s.optimization&&previous==null)apply(m,s);else if(!s.optimization&&previous!=null)apply(m,s);}
 static void apply(MinecraftClient m,IceSettings s){if(s.optimization){if(previous==null)previous=m.options.getViewDistance().getValue();m.options.getViewDistance().setValue(Math.max(2,Math.min(32,s.optimizationDistance)));}else if(previous!=null){m.options.getViewDistance().setValue(previous);previous=null;}}
}
