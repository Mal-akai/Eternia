package eternia.dragonkind;

final class Cruise {
    static int height(String art,int age,int leg) {
        if((leg&3)==3)return 14;
        int base=switch(art){
            case "tempest","light","lightning","psychic" -> 48;
            case "water" -> 26;
            default -> 36;
        };
        return base+3*Math.clamp(age,0,4);
    }
    static int target(int ground,int canopy,int ceiling,int clearance,int height){
        return Math.min(ceiling-clearance-2,Math.max(ground,canopy)+height);
    }
}
