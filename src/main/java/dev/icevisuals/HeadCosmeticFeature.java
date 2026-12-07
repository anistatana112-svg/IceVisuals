package dev.icevisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;

/** Attaches to the actual animated model part instead of approximating the neck from eye height. */
final class HeadCosmeticFeature extends FeatureRenderer<PlayerEntityRenderState,PlayerEntityModel> {
    HeadCosmeticFeature(FeatureRendererContext<PlayerEntityRenderState,PlayerEntityModel> context){super(context);}
    @Override public void render(MatrixStack matrices,OrderedRenderCommandQueue queue,int light,PlayerEntityRenderState state,float limbAngle,float limbDistance){
        var mc=MinecraftClient.getInstance();var settings=IceVisualsClient.settings;
        if(settings==null||!IceVisualsClient.modulesEnabled()||mc.world==null||mc.player==null||state.spectator)return;
        if(!(mc.world.getEntityById(state.id) instanceof PlayerEntity player)||player.isInvisible())return;
        int style;
        if(player==mc.player){if(!PlusAccess.active()||!settings.cosmeticCrown)return;style=settings.headStyle;}
        else {int radius=FrameBudget.cosmeticDistance();if(player.squaredDistanceTo(mc.player)>radius*radius)return;var remote=settings.communityEnabled?CommunityClient.cosmetic(player.getUuid()):null;if(remote==null||!remote.crown())return;style=remote.headStyle();}
        var mesh=CosmeticWorldRenderer.head(style);
        matrices.push();
        try{
            // Deferred vanilla rendering may not have posed the shared model yet.
            getContextModel().setAngles(state);
            getContextModel().head.applyTransform(matrices);
            // Vanilla head spans -8..0 pixels; outer skin is half a pixel taller.
            // Authored mesh brim starts at +0.17, so +0.355 places it on the top.
            matrices.translate(0,-.355f,0);
            matrices.scale(-1,-1,-1);
            queue.submitCustom(matrices,CosmeticWorldRenderer.SOLID,(entry,vertices)->{
                var mat=entry.getPositionMatrix();
                for(var face:mesh)for(int i=0;i<4;i++){int j=i*3;var p=face.points();vertices.vertex(mat,p[j],p[j+1],p[j+2]).color(face.color()|0xff000000);}
            });
        }finally{matrices.pop();}
    }
}
