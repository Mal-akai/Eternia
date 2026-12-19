package eternia.dragonkind;

final class Pulse {
    static double damage(double contact){return .7+.3*contact;}
    static int delay(boolean suit,boolean lens){return (suit?100:160)-(lens?20:0);}
}
