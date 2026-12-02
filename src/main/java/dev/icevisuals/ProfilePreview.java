package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
final class ProfilePreview {
 static String name(MinecraftClient m){return m.player==null?m.getSession().getUsername():m.player.getName().getString();}
 static void draw(DrawContext c,MinecraftClient m,int x,int y,int size){if(m.player!=null&&m.getNetworkHandler()!=null){var entry=m.getNetworkHandler().getPlayerListEntry(m.player.getUuid());if(entry!=null){PlayerSkinDrawer.draw(c,entry.getSkinTextures(),x,y,size);return;}}FrostShape.round(c,x,y,size,size,4,0xFF528CC4);FrostShape.snow(c,x+size/2,y+size/2);}
}
