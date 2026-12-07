package dev.icevisuals;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalInt;

/** Temporal blending of world frames, before the HUD is rendered. */
public final class MotionBlur {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.of("icevisuals", "pipeline/motion_blur"))
        .withVertexShader(Identifier.of("icevisuals", "motion_blur"))
        .withFragmentShader(Identifier.of("icevisuals", "motion_blur"))
        .withSampler("CurrentFrame").withSampler("HistoryFrame")
        .withUniform("BlurSettings", UniformType.UNIFORM_BUFFER)
        .withVertexFormat(VertexFormats.POSITION, VertexFormat.DrawMode.TRIANGLES)
        .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
        .withDepthWrite(false).withCull(false).withoutBlend().build();

    private static SimpleFramebuffer history, output;
    private static GpuBuffer vertices, uniform;
    private static final ByteBuffer params = ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder());
    private static Object world, perspective;
    private static double lastX, lastY, lastZ;
    private static long lastFrame;
    private static boolean failed;

    private MotionBlur() {}

    private static boolean enabled(MinecraftClient mc) {
        var s = IceVisualsClient.settings;
        return s != null && IceVisualsClient.modulesEnabled() && s.motionBlur && FrameBudget.allowMotionBlur()
            && !GameRecorder.recording() && s.motionBlurStrength > 0 && mc.world != null && mc.player != null && mc.currentScreen == null;
    }

    public static void beforeFrame() {
        var mc = MinecraftClient.getInstance();
        if (!enabled(mc)) {
            close();
            failed = false;
        }
    }

    public static void render() {
        var mc = MinecraftClient.getInstance();
        if (!enabled(mc) || failed) return;
        try {
            var main = mc.getFramebuffer();
            int w = main.textureWidth, h = main.textureHeight;
            if (w <= 0 || h <= 0 || main.getColorAttachment() == null) return;
            var camera = mc.gameRenderer.getCamera();
            var pos = camera.getCameraPos();
            var view = mc.options.getPerspective();
            long now = System.nanoTime();
            boolean reset = history == null || history.textureWidth != w || history.textureHeight != h
                || world != mc.world || perspective != view || now-lastFrame > 250_000_000L
                || Math.hypot(Math.hypot(pos.x-lastX,pos.y-lastY),pos.z-lastZ) > 12;
            if (history == null || history.textureWidth != w || history.textureHeight != h) {
                close();
                history = new SimpleFramebuffer("IceVisuals history",w,h,false);
                output = new SimpleFramebuffer("IceVisuals blur output",w,h,false);
                var device = RenderSystem.getDevice();
                ByteBuffer triangle = ByteBuffer.allocateDirect(36).order(ByteOrder.nativeOrder());
                triangle.putFloat(-1).putFloat(-1).putFloat(0);
                triangle.putFloat(3).putFloat(-1).putFloat(0);
                triangle.putFloat(-1).putFloat(3).putFloat(0).flip();
                vertices = device.createBuffer(() -> "IceVisuals blur triangle",GpuBuffer.USAGE_VERTEX,triangle);
                uniform = device.createBuffer(() -> "IceVisuals blur parameters",GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,16);
            }
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            double dt = Math.max(1.0/240,Math.min(.1,(now-lastFrame)/1e9));
            world=mc.world; perspective=view; lastFrame=now;
            lastX=pos.x; lastY=pos.y; lastZ=pos.z;
            if (reset) {
                encoder.copyTextureToTexture(main.getColorAttachment(),history.getColorAttachment(),0,0,0,0,0,w,h);
                return;
            }

            float amount = (float)Math.pow(.85 * IceVisualsClient.settings.motionBlurStrength / 100.0, dt*60);
            params.clear();
            params.putFloat(amount).putFloat(0).putFloat(0).putFloat(0).flip();
            encoder.writeToBuffer(uniform.slice(),params);
            var sampler = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);
            try (var pass = encoder.createRenderPass(() -> "IceVisuals motion blur",output.getColorAttachmentView(),OptionalInt.empty())) {
                pass.setPipeline(PIPELINE);
                pass.bindTexture("CurrentFrame",main.getColorAttachmentView(),sampler);
                pass.bindTexture("HistoryFrame",history.getColorAttachmentView(),sampler);
                pass.setUniform("BlurSettings",uniform);
                pass.setVertexBuffer(0,vertices);
                pass.draw(0,3);
            }
            encoder.copyTextureToTexture(output.getColorAttachment(),main.getColorAttachment(),0,0,0,0,0,w,h);
            var old = history; history=output; output=old;
        } catch (RuntimeException e) {
            failed=true;
            LoggerFactory.getLogger("IceVisuals").warn("Motion blur unavailable on this renderer",e);
            close();
        }
    }

    private static void release(Runnable cleanup){if(cleanup!=null)try{cleanup.run();}catch(RuntimeException e){LoggerFactory.getLogger("IceVisuals").warn("Motion blur resource cleanup failed",e);}}

    public static void close() {
        var oldHistory=history;history=null;var oldOutput=output;output=null;
        var oldVertices=vertices;vertices=null;var oldUniform=uniform;uniform=null;
        // A failing graphics backend must not prevent release of other buffers or crash on shutdown.
        release(oldHistory==null?null:oldHistory::delete);
        release(oldOutput==null?null:oldOutput::delete);
        release(oldVertices==null?null:oldVertices::close);
        release(oldUniform==null?null:oldUniform::close);
        world=null; perspective=null; lastFrame=0;
    }
}
