package dev.icevisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;

/** Single owner of the optional vanilla graphics presets; don't repeatedly rebuild chunks. */
final class OptimizationProfile {
    private static Integer originalDistance,appliedDistance;
    private static Boolean originalShadows;
    private static CloudRenderMode originalClouds;
    private static int previousMode, previousPreset=-1, lowSamples;
    private static long nextSample,nextChange;
    static void tick(MinecraftClient m,IceSettings s){
        if(m.world==null||m.player==null||(!s.optimization&&!s.chunkOptimizer)){restore(m);return;}
        int mode=s.optimization?1:2;
        if(originalDistance==null)originalDistance=m.options.getViewDistance().getValue();
        if(appliedDistance!=null&&!appliedDistance.equals(m.options.getViewDistance().getValue())){
            originalDistance=m.options.getViewDistance().getValue();appliedDistance=null;
        }
        if(mode!=previousMode){lowSamples=0;nextSample=nextChange=0;previousPreset=-1;previousMode=mode;}
        if(mode==1){
            if(originalShadows==null){originalShadows=m.options.getEntityShadows().getValue();m.options.getEntityShadows().setValue(false);}
            if(originalClouds==null){originalClouds=m.options.getCloudRenderMode().getValue();m.options.getCloudRenderMode().setValue(CloudRenderMode.OFF);}
            if(previousPreset!=s.optimizationDistance){previousPreset=s.optimizationDistance;distance(m,Math.min(originalDistance,Math.max(2,Math.min(32,s.optimizationDistance))));}
            return;
        }
        restoreDecorations(m);
        if(m.currentScreen!=null||!m.isWindowFocused()){lowSamples=0;return;}
        long now=System.nanoTime();if(now<nextSample)return;nextSample=now+1_000_000_000L;
        int fps=m.getCurrentFps(),goal=Math.min(Math.max(30,Math.min(144,s.targetFps)),m.options.getMaxFps().getValue());
        if(fps<=0||fps>=goal*.8)lowSamples=0;else lowSamples++;
        int d=m.options.getViewDistance().getValue();
        if(lowSamples>=8&&now>=nextChange&&d>4){distance(m,d-1);lowSamples=0;nextChange=now+30_000_000_000L;}
        // Never raise view distance mid-match: rebuilding chunks can cause a freeze.
    }
    static void apply(MinecraftClient m,IceSettings s){tick(m,s);}
    private static void distance(MinecraftClient m,int value){if(m.options.getViewDistance().getValue()!=value){m.options.getViewDistance().setValue(value);appliedDistance=m.options.getViewDistance().getValue();}}
    private static void restoreDecorations(MinecraftClient m){
        if(originalShadows!=null){if(!m.options.getEntityShadows().getValue())m.options.getEntityShadows().setValue(originalShadows);originalShadows=null;}
        if(originalClouds!=null){if(m.options.getCloudRenderMode().getValue()==CloudRenderMode.OFF)m.options.getCloudRenderMode().setValue(originalClouds);originalClouds=null;}
    }
    static void restore(MinecraftClient m){
        restoreDecorations(m);
        if(originalDistance!=null&&appliedDistance!=null&&appliedDistance.equals(m.options.getViewDistance().getValue()))m.options.getViewDistance().setValue(originalDistance);
        originalDistance=appliedDistance=null;previousMode=lowSamples=0;previousPreset=-1;nextSample=nextChange=0;
    }
}
