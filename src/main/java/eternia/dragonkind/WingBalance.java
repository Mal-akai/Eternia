package eternia.dragonkind;
final class WingBalance {
    static float taken(String affinity){
        return switch(affinity){case "earth"->.15f;case "glacial"->.25f;default->.5f;};
    }
    static float power(double attack,double maximum){
        return (float)Math.min(8_000_000,32_768+16*maximum+160*attack);
    }
}
