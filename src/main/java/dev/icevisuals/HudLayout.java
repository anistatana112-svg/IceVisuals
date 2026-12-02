package dev.icevisuals;
public final class HudLayout {
 public static int x(String k,int d){int[] p=IceVisualsClient.settings.positions.get(k);return p==null?d:p[0];}
 public static int y(String k,int d){int[] p=IceVisualsClient.settings.positions.get(k);return p==null?d:p[1];}
 public static float scale(String k){return Math.max(.4f,Math.min(2f,IceVisualsClient.settings.scales.getOrDefault(k,1f)));}
 public static void begin(net.minecraft.client.gui.DrawContext c,String k,int x,int y){var m=c.getMatrices();m.pushMatrix();m.translate(x,y);m.scale(scale(k),scale(k));m.translate(-x,-y);}
 public static void end(net.minecraft.client.gui.DrawContext c){c.getMatrices().popMatrix();}
 public static void set(String k,int x,int y){IceVisualsClient.settings.positions.put(k,new int[]{x,y});}
}
