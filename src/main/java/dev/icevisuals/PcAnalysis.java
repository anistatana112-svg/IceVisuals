package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
final class PcAnalysis {
 static String summary(MinecraftClient m){return "CPU: "+Runtime.getRuntime().availableProcessors()+" потоков | RAM Java: "+Runtime.getRuntime().maxMemory()/1048576+" MB | FPS: "+m.getCurrentFps();}
 static String recommendation(MinecraftClient m){return "Рекомендуемая дальность: "+(m.getCurrentFps()<40?6:m.getCurrentFps()<75?10:14)+" чанков";}
}
