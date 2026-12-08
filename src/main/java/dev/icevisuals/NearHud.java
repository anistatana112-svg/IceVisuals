package dev.icevisuals;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;

public final class NearHud {
    private static int page, pages=1;
    private static Object cachedWorld;private static int refresh;private static List<AbstractClientPlayerEntity> cached=List.of();
    static void tick(MinecraftClient m,IceSettings s){
        if(!s.nearHud||m.world==null||m.player==null){cached=List.of();cachedWorld=null;refresh=0;page=0;pages=1;return;}
        if(cachedWorld!=m.world){cachedWorld=m.world;refresh=0;page=0;pages=1;cached=List.of();}
        if(refresh++%4!=0)return;
        var list=new ArrayList<AbstractClientPlayerEntity>();
        for(var p:m.world.getPlayers())if(p!=m.player&&!p.isInvisible()&&!p.isSpectator()&&p.isAlive()&&p.squaredDistanceTo(m.player)<=s.nearRange*s.nearRange)list.add(p);
        list.sort(Comparator.comparingDouble(p->p.squaredDistanceTo(m.player)));cached=List.copyOf(list);
    }
    static final int WIDTH=180, ROW=20;
    public static boolean clickHud(double mx,double my){
        var m=MinecraftClient.getInstance();var s=IceVisualsClient.settings;
        if(s==null||!s.nearHud||!IceVisualsClient.modulesEnabled()||m.player==null||m.options.hudHidden)return false;
        int x=HudLayout.x("Near",m.getWindow().getScaledWidth()-WIDTH-8),y=HudLayout.y("Near",40);
        float scale=HudLayout.scale("Near");
        if(mx>=x&&mx<x+WIDTH*scale&&my>=y&&my<y+20*scale&&pages>1){page=(page+1)%pages;return true;}
        return false;
    }
    static int height(IceSettings s){return 22+s.nearRows*ROW;}
    static void render(DrawContext c,MinecraftClient m,IceSettings s){
        if(!s.nearHud||m.player==null||m.world==null)return;
        var players=cachedWorld==m.world?cached:List.<AbstractClientPlayerEntity>of();
        int x=HudLayout.x("Near",m.getWindow().getScaledWidth()-WIDTH-8),y=HudLayout.y("Near",40);
        pages=Math.max(1,(players.size()+s.nearRows-1)/s.nearRows);page=Math.floorMod(page,pages);int start=page*s.nearRows,n=Math.min(s.nearRows,players.size()-start);
        HudLayout.begin(c,"Near",x,y);try{
        IceUi.hud(c,x,y,WIDTH,22+Math.max(1,n)*ROW);
        c.drawText(m.textRenderer,"Near",x+7,y+6,IceUi.accent(),false);
        String count=players.size()+(pages>1?"  "+(page+1)+"/"+pages:"");
        c.drawText(m.textRenderer,count,x+WIDTH-7-m.textRenderer.getWidth(count),y+6,IceUi.MUTED,false);
        if(n==0)c.drawText(m.textRenderer,"Нет игроков рядом",x+7,y+22,IceUi.MUTED,false);
        for(int i=0;i<n;i++){
            var p=players.get(start+i);if(p.isRemoved()||p.isInvisible()||p.isSpectator()||!p.isAlive())continue;int yy=y+20+i*ROW;
            var entry=m.getNetworkHandler()==null?null:m.getNetworkHandler().getPlayerListEntry(p.getUuid());
            if(entry!=null)PlayerSkinDrawer.draw(c,entry.getSkinTextures(),x+6,yy,16);
            else PlayerSkinDrawer.draw(c,net.minecraft.client.util.DefaultSkinHelper.getSteve(),x+6,yy,16);
            String dist=Math.round(Math.sqrt(p.squaredDistanceTo(m.player)))+" м";
            int dw=m.textRenderer.getWidth(dist);
            c.drawText(m.textRenderer,m.textRenderer.trimToWidth(p.getName().getString(),WIDTH-57-dw),x+27,yy+4,IceUi.TEXT,false);
            c.drawText(m.textRenderer,dist,x+WIDTH-7-dw,yy+4,IceUi.MUTED,false);
            // Arrow is camera-relative: up means ahead, right means to the right.
            double rel=Math.atan2(p.getZ()-m.player.getZ(),p.getX()-m.player.getX())-Math.toRadians(m.player.getYaw()+90);
            int ax=x+WIDTH-21-dw,ay=yy+8;
            var matrices=c.getMatrices();matrices.pushMatrix();try{matrices.translate(ax,ay);matrices.rotate((float)rel);
            c.fill(-1,-5,1,5,IceUi.accent());c.fill(-4,-3,4,-1,IceUi.accent());c.fill(-3,-4,3,-3,IceUi.accent());c.fill(-2,-5,2,-4,IceUi.accent());
            }finally{matrices.popMatrix();}
        }
        }finally{HudLayout.end(c);}
    }
}
