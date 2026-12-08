package dev.icevisuals;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class IceVisualsClient implements ClientModInitializer {
    public static final Identifier LOGO = Identifier.of("icevisuals", "textures/gui/logo.png");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final int LIGHT = 0xFFE1F6FF;
    private static final int ICE = 0xFF9CE8FF;

    public static IceSettings settings;
    public static UpdateChecker updates;
    private boolean rightShiftDown;
    private static IceSettings savedSettings;
    private static boolean modulesUnlocked;
    private static final java.util.Map<String,Long> errorLogAt=new java.util.HashMap<>();
    private static void safeModule(String name,Runnable action){
        try{action.run();}catch(RuntimeException e){
            long now=System.nanoTime();Long last=errorLogAt.get(name);
            if(last==null||now-last>=30_000_000_000L){errorLogAt.put(name,now);
                org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Module {} failed; other modules remain available",name,e);}
        }
    }
    public static boolean modulesEnabled(){return modulesUnlocked&&PlusAccess.linked();}

    @Override public void onInitializeClient() {
        savedSettings = IceSettings.load();
        settings = IceSettings.locked(savedSettings);
        org.slf4j.LoggerFactory.getLogger("IceVisuals").info("IceVisuals 1.2.14: browser authentication required");
        PlusAccess.init();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(m->PlusAccess.shutdownPlaytime());
        CosmeticWorldRenderer.init();
        TrailEffect.init();
        WorldParticles.init();
        BurstEffects.init();
        GameRecorder.init();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(OptimizationProfile::restore);
        updates = new UpdateChecker();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("icevisuals")
                .executes(c -> { open(IceVisualsScreen.Tab.VISUALS); return 1; })
                .then(ClientCommandManager.literal("update")
                    .executes(c -> { open(IceVisualsScreen.Tab.UPDATE); return 1; }))
                .then(ClientCommandManager.literal("check").executes(c -> {
                    if(modulesEnabled()) updates.check();
                    open(IceVisualsScreen.Tab.UPDATE);
                    return 1;
                })));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            PlusAccess.tick(client.player!=null&&client.world!=null);
            syncModuleAccess(client);
            handleMenuKey(client);
            safeModule("OptimizationProfile tick",()->OptimizationProfile.tick(client,settings));
            safeModule("NearHud tick",()->NearHud.tick(client,settings));
            safeModule("SkinSync tick",()->SkinSync.tick(client));
            safeModule("CommunityClient tick",()->CommunityClient.tick(client,settings));
            safeModule("ShoulderPets tick",()->ShoulderPets.tick(client));
            safeModule("KeybindHud tick",()->KeybindHud.tick(client,settings));
            safeModule("GameRecorder tick",()->GameRecorder.tick(client,settings));
            safeModule("TrailEffect tick",()->TrailEffect.tick(client,settings));
            safeModule("CombatEffects tick",()->CombatEffects.tick(client,settings));
            safeModule("BurstEffects tick",()->BurstEffects.tick(client,settings));
            safeModule("FallPreview tick",()->FallPreview.tick(client,settings));
            safeModule("WorldParticles tick",()->WorldParticles.tick(client,settings));
            safeModule("CustomSounds tick",()->CustomSounds.tick(settings));
            safeModule("DiscordPresence tick",()->DiscordPresence.tick(settings,client.player!=null));

        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.of("icevisuals", "watermark"), (context, tick) -> renderWatermark(context));
    }

    private static void syncModuleAccess(MinecraftClient client) {
        boolean allowed=PlusAccess.linked();
        if(allowed==modulesUnlocked) return;
        if(allowed){
            settings=savedSettings;
            modulesUnlocked=true;
            updates.check();
        }else{
            savedSettings=settings;
            settings=IceSettings.locked(savedSettings);
            modulesUnlocked=false;
            // Undo changes to vanilla settings and clear pending visual effects.
            safeModule("OptimizationProfile tick",()->OptimizationProfile.tick(client,settings));
        }
        org.slf4j.LoggerFactory.getLogger("IceVisuals").info("Modules {}",allowed?"unlocked":"locked; Community/RPC preferences preserved");
    }
    private void handleMenuKey(MinecraftClient client) {
        var screen=client.currentScreen;
        boolean modScreen=screen!=null&&screen.getClass().getName().startsWith("dev.icevisuals.");
        if(modScreen&&!PlusAccess.linked()&&!(screen instanceof LoginScreen)){
            client.setScreen(new LoginScreen(null,0));screen=client.currentScreen;
        }
        boolean down=GLFW.glfwGetKey(client.getWindow().getHandle(),GLFW.GLFW_KEY_RIGHT_SHIFT)==GLFW.GLFW_PRESS;
        boolean pressed=down&&!rightShiftDown;rightShiftDown=down;
        if(!pressed)return;
        if(screen instanceof LoginScreen login){login.close();return;}
        if(modScreen){client.setScreen(null);return;}
        if(screen==null||screen instanceof net.minecraft.client.gui.screen.TitleScreen){
            client.setScreen(PlusAccess.linked()?new ModuleScreen(screen):new LoginScreen(screen,0));
            org.slf4j.LoggerFactory.getLogger("IceVisuals").info("Right Shift: {}",PlusAccess.linked()?"authenticated menu":"login required");
        }
    }

    private static void open(IceVisualsScreen.Tab tab) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> {int t=tab==IceVisualsScreen.Tab.UPDATE?1:0;client.setScreen(PlusAccess.linked()?new ModuleScreen(null,t):new LoginScreen(null,t));});
    }

    private static void renderWatermark(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!modulesEnabled() || mc.player == null || mc.options.hudHidden) return;
        int sw = mc.getWindow().getScaledWidth();
        safeModule("GameRecorder HUD",()->GameRecorder.render(ctx,mc));
        safeModule("ExtraVisuals HUD",()->ExtraVisuals.render(ctx, mc, settings));
        safeModule("CombatEffects HUD",()->CombatEffects.render(ctx,mc,settings));
        safeModule("InventoryHud HUD",()->InventoryHud.render(ctx,mc,settings));
        safeModule("UtilityModules HUD",()->UtilityModules.render(ctx,mc,settings));
        safeModule("NewVisuals HUD",()->NewVisuals.render(ctx,mc,settings));
        safeModule("FallPreview HUD",()->FallPreview.render(ctx,mc,settings));
        safeModule("NearHud HUD",()->NearHud.render(ctx,mc,settings));
        safeModule("KeybindHud HUD",()->KeybindHud.render(ctx,mc,settings));
        if (settings.watermark) {
            String clock = LocalTime.now().format(CLOCK);
            int fps = mc.getCurrentFps();
            String ping = "?";
            if (mc.getNetworkHandler() != null) {
                var info = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (info != null) ping = Integer.toString(info.getLatency());
            }
            String label = PlusAccess.active() ? "IceVisuals Plus" : "IceVisuals Free";
            String stats = clock + "  |  " + fps + " FPS  |  " + ping + " ms";
            int width = 28 + mc.textRenderer.getWidth(label) + 10 + mc.textRenderer.getWidth(stats) + 14;
            int x = HudLayout.x("Watermark",(sw-width)/2), y = HudLayout.y("Watermark",7);
            HudLayout.begin(ctx,"Watermark",x,y);try{
            IceUi.hud(ctx,x,y,width,26);
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED,PlusAccess.active()?Identifier.of("icevisuals","textures/gui/plus.png"):LOGO,x+4,y+4,0f,0f,18,18,48,48,48,48);
            ctx.drawText(mc.textRenderer, label, x + 25, y + 9, IceUi.accent(), false);
            int sx = x + 25 + mc.textRenderer.getWidth(label) + 10;
            ctx.fill(sx - 5, y + 7, sx - 4, y + 19, 0xFF52718C);
            ctx.drawText(mc.textRenderer, stats, sx, y + 9, IceUi.TEXT, false);
            }finally{HudLayout.end(ctx);}
        }

        var release=updates.release();
        if (settings.updateNotifications && updates.state() == UpdateChecker.State.NEW_VERSION && release!=null) {
            String line1 = "Вышло обновление! Пора обновиться.";
            String line2 = "IceVisuals " + release.version() + "  —  /icevisuals update";
            int w = Math.max(mc.textRenderer.getWidth(line1), mc.textRenderer.getWidth(line2)) + 20;
            int x = sw - w - 9, y = settings.watermark ? 44 : 8;
            IceUi.hud(ctx,x,y,w,34);
            FrostShape.round(ctx,x+3,y+5,2,24,1,IceUi.accent());
            ctx.drawText(mc.textRenderer, line1, x + 9, y + 7, ICE, true);
            ctx.drawText(mc.textRenderer, line2, x + 9, y + 20, LIGHT, false);
        }
    }
}
