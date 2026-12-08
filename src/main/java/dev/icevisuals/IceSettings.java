package dev.icevisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

public final class IceSettings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("icevisuals.json");
    public boolean watermark = true;
 public boolean communityEnabled=false;
 public boolean fullGamma=false;
 public boolean fallPreview=false;
 public boolean customSounds=false,bodyGlow=false,worldParticles=false,nearHud=false;
 public int[] soundVolumes={65,80,75,75,75,75};
 public int glowColor=0xFF82D9F2,glowRange=64; public boolean glowSelf=false;
 public int worldParticleStyle=0,worldParticleColor=0xFF82D9F2,worldParticleCount=72; public boolean worldTurbulence=true;
 public int nearRows=6,nearRange=128;
 public boolean motionBlur=false; public int motionBlurStrength=45;
 public boolean autoAnalysis=false,chunkOptimizer=false; public int targetFps=60;
 public boolean keybindHud=true; public java.util.Map<String,Integer> binds=new java.util.HashMap<>();
 public boolean handAnimations=false,trails=false; public int handStyle=0,trailDensity=2;
 public int plusTheme=0,plusBadge=0;
 public boolean cosmeticCrown=false,cosmeticWings=false,portraitCape=false; public int wingStyle=0,headStyle=0,shoulderPet=-1;
 public boolean smallOffhand=false,noFire=false; public float offhandScale=.65f,mainHandScale=.85f,swordScale=.60f;
 public int swordSideAngle=0,swordPitch=0,swordYaw=0;
 public java.util.Map<String,Float> scales=new java.util.HashMap<>();
 public boolean killEffect=false,totemEffect=false; public int totemStyle=0,killStyle=0;
 public boolean inventoryHud=false,inventoryHotbar=false;
 public boolean recordingEnabled=true; public int recordingMode=0;
    public boolean optimization=false; public int optimizationDistance=8;
    public boolean adaptiveFps=true;
 public boolean crosshairEditor=false,memoryManager=false,maceHelper=false,damagerHelper=false; public int crosshairSize=5,crosshairGap=3,crosshairColor=0xFF9CE8FF;
    public String discordApplicationId=""; public String discordImageKey="icevisuals"; public boolean discordRpc=true;
    public java.util.Map<String,int[]> positions=new java.util.HashMap<>();
    public boolean damageNumbers=true,hitParticles=true,criticalEffect=true,autumn=false,weather=false,blockOverlay=false,hitboxHelpers=false,pvpSave=true;
    public int particleSize=3,particleLife=500,weatherMode=0;
    public volatile boolean catalogArtwork=true;
    public boolean customSky=false, music=false, trajectories=true;
    public int hudX=0,hudY=0; public float hudScale=1f;
    public boolean armor=true, target=true, cooldown=true, snow=true, fakeName=false;
    public String nickname="IcePlayer";
    public boolean updateNotifications = true;

    static IceSettings normalize(IceSettings saved) { if(saved.shoulderPet < -1 || saved.shoulderPet > 3)saved.shoulderPet=-1; if(saved.binds==null)saved.binds=new java.util.HashMap<>(); if(saved.positions==null)saved.positions=new java.util.HashMap<>(); if(saved.scales==null)saved.scales=new java.util.HashMap<>(); if(saved.binds.containsKey("Small Offhand")){saved.binds.putIfAbsent("Small Hand",saved.binds.remove("Small Offhand"));} saved.binds.keySet().retainAll(java.util.Arrays.asList(ModuleScreen.N));KeyPolicy.normalize(saved.binds); saved.handStyle=Math.floorMod(saved.handStyle,3); saved.trailDensity=Math.max(1,Math.min(4,saved.trailDensity)); saved.particleLife=Math.max(50,Math.min(3000,saved.particleLife)); saved.particleSize=Math.max(1,Math.min(12,saved.particleSize)); saved.offhandScale=Float.isFinite(saved.offhandScale)?Math.max(.40f,Math.min(1f,saved.offhandScale)):.65f;
 saved.mainHandScale=Float.isFinite(saved.mainHandScale)?Math.max(.40f,Math.min(1f,saved.mainHandScale)):.85f;
 saved.swordScale=Float.isFinite(saved.swordScale)?Math.max(.40f,Math.min(1f,saved.swordScale)):.60f;
 saved.swordSideAngle=Math.clamp(saved.swordSideAngle,-180,180);saved.swordPitch=Math.clamp(saved.swordPitch,-180,180);saved.swordYaw=Math.clamp(saved.swordYaw,-180,180);saved.recordingMode=Math.clamp(saved.recordingMode,0,2);
 if(saved.soundVolumes==null||saved.soundVolumes.length!=6)saved.soundVolumes=new int[]{65,80,75,75,75,75};
 for(int i=0;i<6;i++)saved.soundVolumes[i]=Math.max(0,Math.min(100,saved.soundVolumes[i]));
 saved.glowRange=Math.max(16,Math.min(128,saved.glowRange));
 saved.worldParticleCount=Math.max(16,Math.min(128,saved.worldParticleCount));saved.worldParticleStyle=Math.floorMod(saved.worldParticleStyle,4);
 saved.nearRows=Math.max(3,Math.min(12,saved.nearRows));saved.nearRange=Math.max(16,Math.min(256,saved.nearRange)); saved.motionBlurStrength=Math.max(0,Math.min(100,saved.motionBlurStrength)); if(saved.nickname==null)saved.nickname="IcePlayer";
 saved.targetFps=Math.clamp(saved.targetFps,30,144);saved.optimizationDistance=Math.clamp(saved.optimizationDistance,2,32);
 saved.crosshairSize=Math.clamp(saved.crosshairSize,1,12);saved.crosshairGap=Math.clamp(saved.crosshairGap,0,9);
 saved.weatherMode=Math.clamp(saved.weatherMode,0,1);saved.killStyle=Math.floorMod(saved.killStyle,2);
 saved.plusTheme=Math.floorMod(saved.plusTheme,3);saved.plusBadge=Math.floorMod(saved.plusBadge,3);
 saved.wingStyle=Math.floorMod(saved.wingStyle,5);saved.headStyle=Math.floorMod(saved.headStyle,HolidayCosmetics.HEAD_COUNT);
 saved.hudScale=Float.isFinite(saved.hudScale)?Math.clamp(saved.hudScale,.35f,2f):1f;
 saved.positions.entrySet().removeIf(e->e.getKey()==null||e.getValue()==null||e.getValue().length<2||Math.abs((long)e.getValue()[0])>16384||Math.abs((long)e.getValue()[1])>16384);
 saved.scales.entrySet().removeIf(e->e.getKey()==null||e.getValue()==null||!Float.isFinite(e.getValue()));
 if(saved.discordApplicationId==null)saved.discordApplicationId="";
 if(saved.discordImageKey==null)saved.discordImageKey="icevisuals";
 return saved; }
    public static IceSettings load() {
        try {
            Files.createDirectories(FILE.getParent());
            if (Files.exists(FILE)) {
                if(Files.size(FILE)>1_048_576L)throw new java.io.IOException("Config too large");
                IceSettings saved = JSON.fromJson(Files.readString(FILE), IceSettings.class);
                if (saved != null) return normalize(saved);
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("IceVisuals").warn("Unable to read config", e);
        }
        IceSettings settings = new IceSettings();
        try { Files.createDirectories(FILE.getParent()); if(!Files.exists(FILE))ConfigFiles.write(FILE, JSON.toJson(settings)); }
        catch(Exception e){LoggerFactory.getLogger("IceVisuals").warn("Unable to create config",e);}
        return settings;
    }
    // Runtime-only guest settings; never overwrite the real config.
    private transient boolean lockedRuntime;
    static IceSettings locked(IceSettings stored) {
        IceSettings s = new IceSettings();
        s.lockedRuntime=true;
        s.adaptiveFps=false; s.watermark=false; s.fullGamma=false; s.autoAnalysis=false; s.chunkOptimizer=false;
        s.keybindHud=false; s.handAnimations=false; s.trails=false; s.cosmeticCrown=false; s.cosmeticWings=false;
        s.smallOffhand=false; s.noFire=false; s.killEffect=false; s.totemEffect=false; s.optimization=false;
        s.crosshairEditor=false; s.memoryManager=false; s.maceHelper=false; s.damagerHelper=false;
        s.damageNumbers=false; s.hitParticles=false; s.criticalEffect=false; s.autumn=false; s.weather=false;
        s.blockOverlay=false; s.hitboxHelpers=false; s.pvpSave=false; s.customSky=false; s.music=false;
        s.trajectories=false; s.armor=false; s.target=false; s.cooldown=false; s.snow=false; s.fakeName=false;
        s.updateNotifications=false;s.recordingEnabled=false;
        // Keep voluntary service preferences, not any other module or HUD transform.
        s.communityEnabled=stored.communityEnabled; s.discordRpc=stored.discordRpc;
        s.discordApplicationId=stored.discordApplicationId; s.discordImageKey=stored.discordImageKey;
        return s;
    }
    public void save() {
        if(lockedRuntime || !PlusAccess.linked()) return;
        try {
            Files.createDirectories(FILE.getParent());
            ConfigFiles.write(FILE, JSON.toJson(this));
        } catch (Exception e) {
            LoggerFactory.getLogger("IceVisuals").warn("Unable to save config", e);
        }
    }
}
