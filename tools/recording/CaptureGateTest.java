package dev.icevisuals;
public final class CaptureGateTest {
    private static void check(boolean value,String name){if(!value)throw new AssertionError(name);}
    public static void main(String[] args){
        CaptureGate a=new CaptureGate();int ticket=a.begin(1);a.stop(2,true);
        check(!a.needsFinish(),"GPU readback must drain before finish");
        check(a.accept(ticket),"stop must accept in-flight first frame");
        check(!a.needsFinish(),"encode must finish before muxer closes");
        a.done();check(a.needsFinish()&&a.finish()&&!a.finish(),"finish once after encoding");
        CaptureGate b=new CaptureGate();b.stop(1,true);check(!b.needsFinish(),"quick stop waits for first frame");
        int first=b.begin(2);check(first>0&&b.accept(first),"first frame after quick stop");b.done();check(b.needsFinish(),"quick stop saves frame");
        CaptureGate c=new CaptureGate();int old=c.begin(1);c.retry();int next=c.begin(2);
        check(!c.accept(old)&&c.accept(next),"stale callback rejected without discarding retry");c.done();c.stop(3,false);check(c.needsFinish(),"successful retry saved");
        CaptureGate d=new CaptureGate();int pending=d.begin(1);d.stop(2,false);d.abandon();check(d.needsFinish()&&d.finish()&&!d.accept(pending),"late callback closed after timeout");
        CaptureGate e=new CaptureGate();int last=e.begin(1);check(e.accept(last),"accepted frame");e.stop(2,false);check(!e.needsFinish(),"wait for disk write");e.done();check(e.needsFinish(),"write drain");
        System.out.println("Capture lifecycle tests passed");
    }
}
