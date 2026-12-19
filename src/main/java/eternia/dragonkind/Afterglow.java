package eternia.dragonkind;

/** One sprite batch per pulse. All coordinates are local block distances. */
final class Afterglow {
 interface Sink {void emit(double x,double y,double z,double size,int rgb,int alpha);}
 static int sprite(Signature art,double tick){
  int frame=Math.min(3,(int)tick/5);
  return switch(art){
   case PYRE,CLAP -> 9;
   case ARC,FAULT -> 10;
   case BLOOM,ETCH,ECLIPSE -> 11;
   case DAWN,WHITEOUT -> 16+frame;
   default -> 12+frame;
  };
 }
 static void draw(Signature art,int radius,double t,boolean reduced,Sink sink){
  if(t<0||t>=22||radius<=1)return;
  int count=reduced?6:18;
  int tint=switch(art){
   case PYRE->0xff7427;case WHITEOUT->0x8bedff;case FAULT->0xffbe62;
   case ARC->0xffea83;case DAWN->0xfff1ba;case MIRAGE->0xeb80ff;
   case ETCH->0xbaf151;case BLOOM->0x54db79;case ECLIPSE->0x9955ce;
   case CYCLONE->0x81ffcc;case CLAP->0xafa4ff;case UNDERTOW->0x59beff;
  };
  for(int i=0;i<count;i++){
   double u=(t-i%4)/19;
   if(u<=0||u>=1)continue;
   double phase=Math.PI*2*i/count, wave=Math.sin(Math.PI*u);
   double reach=Math.min(11,radius)*(.5+.5*Crest.seed(i));
   double a=phase,r=reach*u,y=.3+wave*2;
   switch(art){
    case PYRE,FAULT->{r=reach*Math.sqrt(u);y=.3+wave*(art==Signature.PYRE?5:2);}
    case WHITEOUT->{r=reach*(1-u);y=.2+u*u*4;a+=u;}
    case ARC,CLAP->{r=reach*(1-(1-u)*(1-u));y=.3+wave*(i%3);a+=.08*Math.sin(t*3+i);}
    case MIRAGE,DAWN->{a+=u*4;r=reach*.55;y=.3+4*u;}
    case CYCLONE,UNDERTOW->{a+=u*7;r=reach*(.25+.75*u);y=.3+3*(art==Signature.CYCLONE?u:1-u);}
    case ECLIPSE,ETCH,BLOOM->{a-=u*2;r=reach*(.3+.5*wave);y=.25+u*(1+i%4);}
   }
   sink.emit(r*Math.cos(a),y,r*Math.sin(a),(.15+.32*wave)*(radius<4?.55:1),tint,(int)(205*wave));
  }
 }
}
