package eternia.dragonkind;

final class LaunchCycle {
 static final int HOLD=40, COOLDOWN=120;
 static final double KICK=3.88;
 int charge,cooldown;
 boolean locked;
 boolean step(boolean held,boolean eligible){
  if(cooldown>0)cooldown--;
  if(!held)locked=false;
  if(!eligible||!held||locked||cooldown>0){charge=0;return false;}
  if(++charge<HOLD)return false;
  locked=true;cooldown=COOLDOWN;charge=0;return true;
 }
}
