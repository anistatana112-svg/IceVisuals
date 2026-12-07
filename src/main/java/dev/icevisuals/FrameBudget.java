package dev.icevisuals;

import net.minecraft.client.MinecraftClient;

/** Measures rendered frame intervals, not server TPS. Never changes the FPS limiter. */
public final class FrameBudget {
    private static final QualityGovernor policy=new QualityGovernor();
    private static volatile int level;
    private static long last,span;
    private static int frames,slow;
    private static Object world;
    private static volatile int measuredFps;
    private FrameBudget(){}
    public static void sample(){
        var mc=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
        if(s==null||!IceVisualsClient.modulesEnabled()||!s.adaptiveFps||mc.world==null||mc.player==null){
            world=null;level=measuredFps=0;policy.reset();clearWindow();return;
        }
        if(world!=mc.world){world=mc.world;level=measuredFps=0;policy.reset();clearWindow();}
        if(mc.currentScreen!=null||!mc.isWindowFocused()){policy.pause();clearWindow();return;}
        long now=System.nanoTime();
        if(last==0){last=now;return;}
        long dt=now-last;last=now;
        if(dt<=0)return;
        int goal=Math.max(10,Math.min(Math.max(30,Math.min(144,s.targetFps)),mc.options.getMaxFps().getValue()));
        span+=dt;frames++;
        if(dt>Math.max(45_000_000L,2_500_000_000L/goal))slow++;
        if(span>=1_000_000_000L){
            double fps=frames*1e9/span;
            measuredFps=(int)Math.round(fps);
            level=policy.update(fps,slow/(double)frames,goal);
            span=0;frames=slow=0;
        }
    }
    private static void clearWindow(){last=span=0;frames=slow=0;}
    public static int level(){return level;}
    static int particles(int full){return switch(level){case 1->Math.max(1,full*2/3);case 2->Math.max(1,full/3);case 3->Math.max(1,full/6);default->full;};}
    static int cosmeticDistance(){return switch(level){case 1->48;case 2->32;case 3->24;default->64;};}
    static boolean allowMotionBlur(){return level==0;}
    static String status(){return (measuredFps>0?measuredFps+" FPS • ":"")+switch(level){case 1->"Лёгкий";case 2->"PvP";case 3->"Максимальная экономия";default->"Полное качество";};}
}
