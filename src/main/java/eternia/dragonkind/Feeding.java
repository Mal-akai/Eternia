package eternia.dragonkind;

final class Feeding {
    static float bite(float hp,float lost,boolean accepted,boolean killed){
        if(!accepted||lost<=0||!Float.isFinite(lost)||hp<=0)return 0;
        return Math.min(hp*.04f,lost*.40f)+(killed?hp*.02f:0);
    }
}
