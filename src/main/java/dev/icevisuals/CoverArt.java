package dev.icevisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import javax.imageio.ImageIO;

final class CoverArt {
    private static final Identifier ID=Identifier.of("icevisuals","media_cover");
    private static String last="";
    private static long retryTextureAt;
    private static boolean ready;
    private static final int SIZE=192;
    private static String rawLast="", pngLast="";

    // Decode and resample on the media worker, never during a HUD frame.
    static synchronized String prepare(String raw) {
        if(raw.isEmpty())return "";
        if(raw.equals(rawLast))return pngLast;
        rawLast=raw;
        pngLast="";
        try {
            byte[] bytes=Base64.getDecoder().decode(raw);
            try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
                var readers=ImageIO.getImageReaders(input);
                if(!readers.hasNext())return "";
                var reader=readers.next();
                BufferedImage decoded;
                try{
                    reader.setInput(input);
                    int w=reader.getWidth(0),h=reader.getHeight(0);
                    if(w<=0||h<=0||w>8192||h>8192)return "";
                    var params=reader.getDefaultReadParam();
                    int sample=Math.max(1,Math.min(w,h)/SIZE);
                    params.setSourceSubsampling(sample,sample,0,0);
                    decoded=reader.read(0,params);
                }finally{reader.dispose();}
                var result=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);
                var g=result.createGraphics();
                try {
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    int side=Math.min(decoded.getWidth(),decoded.getHeight());
                    int x=(decoded.getWidth()-side)/2,y=(decoded.getHeight()-side)/2;
                    g.drawImage(decoded,0,0,SIZE,SIZE,x,y,x+side,y+side,null);
                    // Smooth rounded corners cut into the artwork itself.
                    var mask=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);
                    var mg=mask.createGraphics();
                    try{
                        mg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                        mg.setColor(java.awt.Color.WHITE);
                        mg.fillRoundRect(0,0,SIZE,SIZE,40,40);
                    }finally{mg.dispose();}
                    g.setComposite(java.awt.AlphaComposite.DstIn);
                    g.drawImage(mask,0,0,null);
                }finally{g.dispose();}
                var png=new ByteArrayOutputStream();
                ImageIO.write(result,"png",png);
                pngLast=Base64.getEncoder().encodeToString(png.toByteArray());
            }
        }catch(Exception e){org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Artwork decoding failed",e);}
        return pngLast;
    }

    static void draw(DrawContext c,MinecraftClient m,int x,int y) {
        String data=MediaStatus.cover;
        if(!data.equals(last)&&System.currentTimeMillis()>=retryTextureAt){
            if(data.isBlank()){if(ready)m.getTextureManager().destroyTexture(ID);ready=false;last="";}
            else try{
                var image=NativeImage.read(new ByteArrayInputStream(Base64.getDecoder().decode(data)));
                m.getTextureManager().registerTexture(ID,new NativeImageBackedTexture(()->"IceVisuals cover",image));
                ready=true;last=data;retryTextureAt=0;
            }catch(Exception e){ready=false;retryTextureAt=System.currentTimeMillis()+1000;org.slf4j.LoggerFactory.getLogger("IceVisuals").warn("Artwork texture failed",e);}
        }
        if(ready)c.drawTexture(RenderPipelines.GUI_TEXTURED,ID,x,y,0f,0f,38,38,SIZE,SIZE,SIZE,SIZE);
        else{
            FrostShape.round(c,x,y,38,38,5,0xFF294459);
            IceUi.center(c,m.textRenderer,"♪",x,y,38,38,IceUi.MUTED);
        }
    }
}
