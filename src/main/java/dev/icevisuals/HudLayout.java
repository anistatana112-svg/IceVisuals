package dev.icevisuals;
public final class HudLayout {
 public static int x(String k,int d){int[] p=IceVisualsClient.settings.positions.get(k);return p==null?d:p[0];}
 public static int y(String k,int d){int[] p=IceVisualsClient.settings.positions.get(k);return p==null?d:p[1];}
 public static void set(String k,int x,int y){IceVisualsClient.settings.positions.put(k,new int[]{x,y});}
}
