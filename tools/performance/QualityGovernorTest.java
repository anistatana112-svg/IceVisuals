package dev.icevisuals;
public final class QualityGovernorTest {
 private static void check(int actual,int expected){if(actual!=expected)throw new AssertionError("Expected tier "+expected+" but got "+actual);}
 public static void main(String[] args){
  var g=new QualityGovernor();
  check(g.update(40,0,60),0);check(g.update(60,0,60),0); // transient slowdown
  for(int i=0;i<6;i++)check(g.update(40,.15,60),(i+1)/2);
  for(int i=0;i<11;i++)check(g.update(60,0,60),3);
  check(g.update(60,0,60),2);
  for(int i=0;i<24;i++)g.update(60,0,60);
  check(g.level(),0);
  for(int i=0;i<30;i++)check(g.update(30,0,30),0); // intentionally capped FPS
  g.update(60,.2,60);check(g.update(60,.2,60),1); // frame spikes even with good average
  g.reset();g.update(40,0,60);g.pause();check(g.update(40,0,60),0);
  System.out.println("Adaptive FPS governor: pressure, recovery, cap, stutter and pause tests passed");
 }
}
