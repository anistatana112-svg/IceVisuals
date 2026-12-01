package dev.icevisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
final class CoverArt {
 private static final Identifier ID=Identifier.of("icevisuals","media_cover");
 private static String last="";private static boolean ready;private static int w,h;
 static void draw(DrawContext c,MinecraftClient m,int x,int y){String data=MediaStatus.cover;if(!data.equals(last)){last=data;if(ready)m.getTextureManager().destroyTexture(ID);ready=false;if(!data.isBlank())try{var image=NativeImage.read(new java.io.ByteArrayInputStream(java.util.Base64.getDecoder().decode(data)));w=image.getWidth();h=image.getHeight();m.getTextureManager().registerTexture(ID,new NativeImageBackedTexture(()->"IceVisuals cover",image));ready=true;}catch(Exception ignored){}}if(ready)c.drawTexture(RenderPipelines.GUI_TEXTURED,ID,x,y,0f,0f,38,38,w,h,w,h);else{FrostShape.round(c,x,y,38,38,5,0xFF294459);FrostShape.snow(c,x+19,y+19);}}
}
