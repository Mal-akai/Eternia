package eternia.dragonkind;

final class Roost {
    static double speed(double gap){
        return Math.min(.42,Math.max(0,gap*.22));
    }
    static double sleep(double value,boolean resting){
        return Math.clamp(value+(resting?1./32:-.14),0,1);
    }
    // Degrees adapted from the supplied Ice and Fire sleeping Tabula pose.
    static double curl(String bone){
        return switch(bone){
            case "tail1" -> -10.43;
            case "tail2" -> -15.65;
            case "tail3" -> -20.87;
            case "tail4" -> -23.48;
            case "tail5","tail6" -> -14;
            case "neck1" -> 12;
            case "neck2" -> 16;
            case "neck3" -> 26.09;
            case "head" -> 17.87;
            default -> 0;
        };
    }
}
