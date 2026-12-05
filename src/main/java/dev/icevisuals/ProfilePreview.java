package dev.icevisuals;

import com.mojang.authlib.GameProfile;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.SkinTextures;

final class ProfilePreview {
    private static GameProfile cachedProfile;
    private static Supplier<SkinTextures> skin;

    static String name(MinecraftClient m){return m.getSession().getUsername();}

    static void draw(DrawContext c,MinecraftClient m,int x,int y,int size){
        if(m.player!=null&&m.getNetworkHandler()!=null){
            var entry=m.getNetworkHandler().getPlayerListEntry(m.player.getUuid());
            if(entry!=null){PlayerSkinDrawer.draw(c,entry.getSkinTextures(),x,y,size);return;}
        }
        var profile=m.getGameProfile();
        if(profile!=null){
            if(!profile.equals(cachedProfile)||skin==null){
                cachedProfile=profile;
                skin=m.getSkinProvider().supplySkinTextures(profile,true);
            }
            PlayerSkinDrawer.draw(c,skin.get(),x,y,size);
        }else{
            PlayerSkinDrawer.draw(c,DefaultSkinHelper.getSteve(),x,y,size);
        }
    }
}
