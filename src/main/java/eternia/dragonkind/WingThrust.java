package eternia.dragonkind;
/** Pure flight math. Speeds in blocks/tick. Never brakes an existing fast dive. */
final class WingThrust {
    static WingRig.P swim(WingRig.P velocity,WingRig.P direction){
        if(!Double.isFinite(velocity.len())||!Double.isFinite(direction.len())||direction.len()<1e-8||velocity.len()>=1.35)return velocity;
        var next=velocity.mul(.83).add(direction.unit().mul(.53));
        return next.len()>1.35?next.unit().mul(1.35):next;
    }
    static final int PERIOD=10;
    static final double CAP=2.4, IMPULSE=.24;
    static WingRig.P apply(WingRig.P velocity,WingRig.P direction){
        return apply(velocity,direction,"inferno");
    }
    static WingRig.P apply(WingRig.P velocity,WingRig.P direction,String affinity){
        double speed=velocity.len();
        if(!Double.isFinite(speed)||!Double.isFinite(direction.len())||direction.len()<1e-8||speed>=CAP)return velocity;
        double impulse=switch(affinity){case "tempest"->.29;case "earth"->.20;case "light"->.27;case "lightning"->.31;case "thunder"->.26;case "water"->.23;case "acid"->.22;case "psychic"->.25;case "poison"->.23;default->IMPULSE;};
        WingRig.P aim=direction.unit();
        if(affinity.equals("glacial")&&aim.y()>0)aim=new WingRig.P(aim.x(),aim.y()*1.25,aim.z()).unit();
        if(affinity.equals("withered"))impulse*=1.10;
        WingRig.P next=velocity.add(aim.mul(impulse));
        return next.len()>CAP?next.unit().mul(CAP):next;
    }
}
