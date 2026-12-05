package dev.icevisuals;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

final class MenuInk {
    private static final Identifier ATLAS = Identifier.of("icevisuals", "textures/gui/drawn_menu.png");
    private static final String EXTRA = "—–…•×→";

    private static void quad(DrawContext c, int x, int y, int w, int h,
                             int u, int v, int sw, int sh, int color) {
        c.drawTexture(RenderPipelines.GUI_TEXTURED, ATLAS, x, y, (float)u, (float)v,
                w, h, sw, sh, 1024, 1024, color);
    }

    static void title(DrawContext c, int x, int y, int color) {
        quad(c, x,y,76,15,0,842,304,60,color);
    }

    static void toggle(DrawContext c, int x, int y, float amount, int track, int knob) {
        quad(c,x,y,25,13,0,920,100,52,track);
        quad(c,x+2+Math.round(amount*11),y+2,9,9,108,920,40,40,knob);
    }

    static void draw(DrawContext c, TextRenderer font, String text, int x, int y, int color, boolean shadow) {
        // Preserve Minecraft's layout widths and fall back for symbols outside the menu alphabet.
        for (int offset=0; offset<text.length();) {
            int cp=text.codePointAt(offset);
            String glyph=Character.toString(cp);
            offset+=Character.charCount(cp);
            int index=cp>=32 && cp<=126 ? cp-32 : cp>=0x400 && cp<=0x45f ? 95+cp-0x400 : -1;
            if(index<0 && EXTRA.indexOf(cp)>=0) index=191+EXTRA.indexOf(cp);
            int advance=font.getWidth(glyph);
            if(index<0) c.drawText(font,glyph,x,y,color,shadow);
            else if(cp!=32) quad(c,x,y-1,Math.max(1,advance+1),11,index%16*64,index/16*64,
                    52,50,color);
            x+=advance;
        }
    }
}
