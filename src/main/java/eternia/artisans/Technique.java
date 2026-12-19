package eternia.artisans;

final class Technique {
    static final String[] PICK={"Wood or gold","Stone","Iron","Diamond","Netherite"};
    static final int[] REQUIRED={0,1,2,3,3,4,4};
    static int advantage(int tier,int rank){return rank-REQUIRED[tier];}

    // Never pass a reward boundary. Extra chips count toward the same strike's accuracy.
    static int next(int tier,int step,int advantage){
        int group=Focus.group(tier);
        boolean first=step%group==0,even=(step/group)%2==0;
        int chips=switch(advantage){
            case 0 -> 1;
            case 1 -> first&&even?2:1;
            case 2 -> 2;
            case 3 -> even?3:2;
            case 4 -> 3;
            default -> throw new IllegalArgumentException("Pickaxe tier");
        };
        return Math.min(Focus.end(tier,step),step+chips);
    }
    static int flashes(int tier,int step,int advantage){
        int count=0;
        for(int i=step;i<Focus.end(tier,step);i=next(tier,i,advantage))count++;
        return count;
    }
    // The input timestamp is the age of the last frame displayed for this challenge.
    // Reject stale or impossible samples instead of moving a strike into a different zone.
    static boolean validFrame(int frame,long serverAge,int ping,boolean breath){
        if(frame<0||serverAge<0||serverAge>300000)return false;
        long jitter=800L+2*Math.clamp(ping,0,1500);
        return frame<=serverAge+(breath?jitter:100)&&serverAge-frame<=jitter;
    }
    static int strike(int tier,int seed,int frame,boolean fine,boolean lens){
        long time=Pockets.cutTime(frame,fine,lens);
        return Rules.quality(tier,Rules.target(seed),Rules.angle(tier,seed,time),lens);
    }
}
