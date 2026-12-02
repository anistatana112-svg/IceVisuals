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
 static void draw(DrawContext c,MinecraftClient m,int x,int y){String data=MediaStatus.cover;if(!data.equals(last)){last=data;if(ready)m.getTextureManager().destroyTexture(ID);ready=false;if(!data.isBlank())try{byte[] raw=java.util.Base64.getDecoder().decode(data);var decoded=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(raw));if(decoded==null)throw new java.io.IOException("Unsupported cover image");var resized=new java.awt.image.BufferedImage(128,128,java.awt.image.BufferedImage.TYPE_INT_ARGB);var graphics=resized.createGraphics();try{graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);graphics.drawImage(decoded,0,0,128,128,null);}finally{graphics.dispose();}var png=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(resized,"png",png);var image=NativeImage.read(new java.io.ByteArrayInputStream(png.toByteArray()));w=image.getWidth();h=image.getHeight();m.getTextureManager().registerTexture(ID,new NativeImageBackedTexture(()->"IceVisuals cover",image));ready=true;}catch(Exception e){org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Unable to decode album artwork",e);}}if(ready)c.drawTexture(RenderPipelines.GUI_TEXTURED,ID,x,y,0f,0f,38,38,w,h,w,h);else{FrostShape.round(c,x,y,38,38,5,0xFF294459);FrostShape.snow(c,x+19,y+19);}}
}
