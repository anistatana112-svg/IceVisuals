package dev.icevisuals;

/** Lifecycle of a single async readback; callers serialize transitions on the session lock. */
final class CaptureGate {
    static final int IDLE=0,GPU=1,ENCODE=2,FINISH=3;
    volatile int stage=IDLE;
    volatile boolean stopping;
    boolean waitFirst;
    int generation;
    long requestAt,stopAt;
    int begin(long now){
        if(stage!=IDLE||stopping&&!waitFirst)return 0;
        stage=GPU;requestAt=now;return ++generation;
    }
    boolean accept(int ticket){
        if(stage!=GPU||ticket!=generation)return false;
        stage=ENCODE;waitFirst=false;return true;
    }
    boolean reject(int ticket){
        if(stage!=GPU||ticket!=generation)return false;
        stage=IDLE;return true;
    }
    void stop(long now,boolean requireFirst){
        if(!stopping){stopping=true;stopAt=now;waitFirst=requireFirst&&stage==IDLE;}
        else if(!requireFirst)waitFirst=false;
    }
    void done(){if(stage==ENCODE)stage=IDLE;}
    boolean needsFinish(){return stopping&&stage==IDLE&&!waitFirst;}
    void abandon(){if(stage==GPU){stage=IDLE;generation++;}waitFirst=false;}
    void retry(){if(stage==GPU){stage=IDLE;generation++;}if(stopping)waitFirst=true;}
    boolean finish(){if(stage==FINISH)return false;stage=FINISH;waitFirst=false;return true;}
}
