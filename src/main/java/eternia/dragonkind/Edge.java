package eternia.dragonkind;
final class Edge {
    static double factor(String form,boolean free,int armor,double rangeSquared,double healthFraction,
                         double speedSquared,double facing){
        return switch(form){
            case "shortsword" -> free?1.18:1;
            case "axe" -> 1+Math.clamp(armor*.01,0,.30);
            case "spear" -> rangeSquared>9?1.30:rangeSquared<4?.75:1;
            case "scythe" -> healthFraction<.35?1.35:1;
            case "sickle" -> speedSquared>.0121?1.35:1;
            case "dagger" -> facing<-.5?1.65:1;
            default -> 1;
        };
    }
}
