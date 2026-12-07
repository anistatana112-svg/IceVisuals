package dev.icevisuals;

/** Pure hysteresis controller. One input per measured second of gameplay. */
final class QualityGovernor {
    private int level, bad, good;
    int level(){return level;}
    void reset(){level=bad=good=0;}
    void pause(){bad=good=0;}
    int update(double fps,double slowFraction,int goal){
        boolean overloaded=fps<goal*.86||slowFraction>=.12;
        if(overloaded){
            good=0;
            if(++bad>=2){level=Math.min(3,level+1);bad=0;}
        }else{
            bad=0;
            // Recovery deliberately takes longer than shedding work.
            if(fps>=goal*.96&&slowFraction<.035){
                if(++good>=12){level=Math.max(0,level-1);good=0;}
            }else good=0;
        }
        return level;
    }
}
