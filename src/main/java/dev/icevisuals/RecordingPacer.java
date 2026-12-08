package dev.icevisuals;

/** Bounded independent capture clock; never changes the game's frame limiter. */
final class RecordingPacer {
    private long next, penalty;
    private final long interval;
    RecordingPacer(int fps){interval=1_000_000_000L/Math.max(1,fps);}
    static int rate(int mode,int gameFps){
        int fps=gameFps>0?gameFps:60;
        return switch(mode){case 1->fps>=45?30:fps>=25?20:15;case 2->Math.max(15,Math.min(240,fps));default->fps>=100?60:fps>=42?30:fps>=26?20:15;};
    }
    boolean ready(long now){return now>=next;}
    void launched(long now){long step=interval+penalty;next=next==0||now-next>=interval?now+step:next+step;}
    void cost(long nanos){
        if(nanos>3_000_000L)penalty=Math.min(200_000_000L,Math.max(interval,penalty+interval/2));
        else penalty=Math.max(0,penalty-interval/16);
    }
    static long slot(long start,long now,int fps){return Math.max(0,Math.round((now-start)/1e9*fps));}
}
