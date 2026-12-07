package dev.icevisuals.mixin;
import dev.icevisuals.CustomSounds;
import net.minecraft.client.sound.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundSystem.class)
abstract class CustomSoundMixin {
    @Shadow @Final private Channel channel;
    @Shadow private boolean started;
    @Inject(method="<init>",at=@At("RETURN"),require=1)
    private void ice$bind(CallbackInfo ci){CustomSounds.bind(channel);}
    @Inject(method="play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;",at=@At("HEAD"),cancellable=true,require=1)
    private void ice$replace(SoundInstance sound,CallbackInfoReturnable<SoundSystem.PlayResult> cir){
        try{if(started&&CustomSounds.replace(sound))cir.setReturnValue(SoundSystem.PlayResult.STARTED);}catch(RuntimeException error){/* Leave normal Minecraft playback available. */}
    }
}
