package dev.icevisuals.mixin;
import dev.icevisuals.CustomSounds;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
abstract class CustomSoundMixin {
    @Inject(method="play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;",at=@At("HEAD"),cancellable=true)
    private void ice$replace(SoundInstance sound,CallbackInfoReturnable<SoundSystem.PlayResult> cir){
        try{if(CustomSounds.replace(sound))cir.setReturnValue(SoundSystem.PlayResult.STARTED);}catch(RuntimeException error){/* Leave normal Minecraft playback available. */}
    }
}
