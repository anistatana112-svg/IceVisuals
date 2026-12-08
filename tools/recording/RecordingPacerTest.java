package dev.icevisuals;
public final class RecordingPacerTest {
 public static void main(String[] args){
  if(RecordingPacer.rate(0,40)!=20||RecordingPacer.rate(0,144)!=60||RecordingPacer.rate(2,144)!=144)throw new AssertionError("profiles");
  RecordingPacer p=new RecordingPacer(60);long t=1_000_000_000L;p.launched(t);
  if(p.ready(t+10_000_000)||!p.ready(t+17_000_000))throw new AssertionError("pacing");
  p.cost(8_000_000);p.launched(t+=20_000_000);if(p.ready(t+20_000_000)||!p.ready(t+40_000_000))throw new AssertionError("overload backoff");
  if(RecordingPacer.slot(t,t+100_000_000,60)!=6)throw new AssertionError("timeline");
  RecordingPacer jitter=new RecordingPacer(60);long base=1_000_000_000L;jitter.launched(base);jitter.launched(base+17_000_000L);
  if(!jitter.ready(base+33_400_000L))throw new AssertionError("Clock phase lost after jitter");
  System.out.println("Recording pacing and timeline test passed");
 }
}
