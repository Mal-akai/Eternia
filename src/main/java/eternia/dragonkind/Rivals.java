package eternia.dragonkind;
import java.util.*;

// The dragon remembers encounters, not the current position of absent players.
final class Rivals {
    record Record(UUID id,int wounds,int victories,long seen,long site,String realm){}
    final Map<UUID,Record> book=new LinkedHashMap<>();
    Record get(UUID id,long now){
        Record r=book.get(id);
        return r!=null&&now>=r.seen&&now-r.seen<168000?r:null;
    }
    void encounter(UUID id,long now,long site,String realm,boolean victory){
        Record r=get(id,now);
        int wounds=r==null?0:r.wounds, wins=r==null?0:r.victories;
        if(victory)wins++;
        else if(r==null||now-r.seen>=200||wounds==0)wounds++;
        book.remove(id);
        book.put(id,new Record(id,Math.min(6,wounds),Math.min(6,wins),now,site,realm));
        if(book.size()>4)book.remove(book.keySet().iterator().next());
    }
    double bonus(UUID id,long now){
        Record r=get(id,now);return r==null?0:Math.min(16,r.wounds*4+r.victories*2);
    }
}
