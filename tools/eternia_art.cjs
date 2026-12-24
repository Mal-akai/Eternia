// Original 16px inventory sprites and material tiles. Run from root with Node and pngjs 7.
// Run after gear generators. Preserve the held meshes and all custom data dispatch.
const {PNG}=require('pngjs'), fs=require('fs'), path=require('path')
const root='src/main/resources/assets/', K='eternia_dragonkind', A='eternia_artisans', D='eternia_dungeons'
const read=p=>JSON.parse(fs.readFileSync(root+p)), write=(p,b)=>{
 fs.mkdirSync(path.dirname(root+p),{recursive:true}); fs.writeFileSync(root+p,b)
}
const json=(p,o)=>write(p,JSON.stringify(o)+'\n')
const rgb=h=>[0,2,4].map(i=>parseInt(h.slice(i,i+2),16))
const mix=(a,b,t)=>a.map((x,i)=>Math.round(x+(b[i]-x)*t))
const ink=rgb('261f29'), sun=rgb('fff0cb')
const ramp=h=>[mix(ink,rgb(h),.23),mix(ink,rgb(h),.52),mix(ink,rgb(h),.77),rgb(h),mix(rgb(h),sun,.38),mix(rgb(h),sun,.74)]
const steel='24212b 373441 504e5b 737687 a3a6ae e1ded4'.split(' ').map(rgb)
const brass='33212a 573833 895638 bd8244 e4b96d ffe5a0'.split(' ').map(rgb)
const stone='272631 34343f 42434c 52545b 67696b 85837d'.split(' ').map(rgb)
let im,pal
function start(h,w=16,height=w){
 im=new PNG({width:w,height}); im.data.fill(0)
 let c=ramp(h)
 pal=Object.fromEntries([...('012345abcdefABCDEF')].map((s,i)=>[s,[...steel,...brass,...c][i]]))
}
function dot(x,y,c){
 if(x<0||x>=im.width||y<0||y>=im.height)return
 const col=typeof c==='string'?pal[c]:c
 if(!col)throw Error('Bad swatch '+c)
 im.data.set([...col,255],4*(x+y*im.width))
}
function line(x,y,u,v,c){
 let n=Math.max(1,Math.abs(u-x),Math.abs(v-y))
 for(let i=0;i<=n;i++)dot(Math.round(x+(u-x)*i/n),Math.round(y+(v-y)*i/n),c)
}
function stamp(x,y,s){
 s.split('/').forEach((r,j)=>[...r].forEach((c,i)=>{if(c!=='.')dot(x+i,y+j,c)}))
}
function save(ns,id,outline=false){
 if(outline){
  const a=Buffer.from(im.data)
  for(let y=0;y<16;y++)for(let x=0;x<16;x++){
   if(!a[4*(16*y+x)+3]&&[[1,0],[-1,0],[0,1],[0,-1]].some(([u,v])=>x+u>=0&&x+u<16&&a[4*((y+v)*16+x+u)+3]))dot(x,y,ink)
  }
 }
 write(ns+'/textures/'+id+'.png',PNG.sync.write(im))
}
function model(ns,id,tex=id){
 json(ns+'/models/item/'+id+'.json',{parent:'minecraft:item/generated',textures:{layer0:ns+':item/'+tex}})
}
const colors={inferno:'d75030',glacial:'63bfdf',tempest:'42c4ae',earth:'a69352',light:'edc56a',withered:'9345b4',lightning:'f1cf47',thunder:'829dd4',water:'348eca',psychic:'de89cb',acid:'b1cf38',poison:'669754',dragon:'b45c41'}
// A single pixel alphabet per material: steel, brass, affinity.
const glyphs={
 scale:'.....54/...54ECB/.54EDDCB/4EDDCCBB/3DCCCCBA/2CCCBBBA/1CBBBBA/.1BBA/..1A',
 claw:'.......4E/...45EFDC/..4EDCBB/.3ECB/.3DB/2CB/2B/1',
 heart:'.b..c..b/.d.cd.dc/..cdcccb/.DEDCBDCB/EFEDDCDDCB/EDDCCDCBCB/DCCCCBBCBA/.DCBBBBBA/..CBABBA/...CABA/....BA',
 eye:'...2321/..4EEDCB/.4ED00DCB/3FED00DDCB/2EDD00DCCB/.2CD00CBA/..2CCCBA/...2111',
 blood:'....efed/....bccc/....4553/....3.42/...433322/..45EDCCB1/.45ECDDCCB1/.4EDCCDCCB1/.3DCCDCBBB1/.2CCCBBBBA1/..2BBBBAA1/...233321',
 wings:'4...........4/34.........43/2D4.......4D2/2CD4.....4DC2/1CCD4...4DCC1/1BCD35.53DCB1/1.BC24e42CB.1/...B2dFc2B/....2cDb2/.....1b1',
 brooch:'...efed/..ecbace/.ecDEDCbd/edCEFDCBce/dbDEDDCCbd/ccDCCCBBbc/.cbCCCbbc/..cdbcdb/...bdb',
 talisman:'d.......c/.d.....c/..d...c/...d.c/....e/...dec/..dECBc/.dEFDCBc/..dDCBc/...cCc/....b',
 lens:'......efdc/.....eFEECb/....dEEDDcb/...3cDDCcb/..43bCCCba/.e321bba/eec21a/cdec1/.cdb/..a',
 shield:'.e...e...d/.deeeddddd/.d43EEE32c/.d3EEFDC2c/.d32EDC12c/.d32DCB12c/.d32CB112c/..d2CB11c/..d2BB11c/...dAA1c/....cbc/.....b',
 shield_blocking:'..eedddccc/.e4433222c/.e4DECBB1c/.d3EDDCB1c/.d3DCBBB1c/.d2CCBBB1c/.c2BBBBB1c/..c2BBB1c/...c2B1c/....cbc',
 helmet:'..3443321/.433332221/3432DCB2121/3322EDB2111/2EED0c0DCB1/2B000d000A1/23.00c00.21/23...b...21/2.........1',
 chestplate:'453......432/344e....d322/23Deeddddc21/2DC345543CB1/.2C33FE32B1/.2332DC2211/.2322CB2111/.2D322221C1/.1ceeeddccb/...2ccbb1',
 leggings:'eeeddfedccc/d33cbdcb22c/24433332221/23D3222C221/23C21.2B221/23321.22211/3e321.2d221/2DC21.2CB11/23211.22111',
 boots:'.edcc...ddcb/.3DC2...3CB1/.3C21...2B11/.3221...2211/44321..33211/32221..32211/11111..11111',
 handbook:'.cddddddcc/dEeeeeeecb/dcdccccccb/dcdceefccb/dcdceDcceb/dcdcddcccb/dcdccccccb/dcddddddcb/d55554444b/b33333333b/cccccccccb',
 grimoire:'..edccccccd/.eEEDCCCBcc/.dDCdddCCBc/.dCdDEDdCBc/.dCdEFEcCBc/.dBCdDcCBBc/.dBBCcBBBBc/.cBBBAABBbc/.e44444443c/.b3333d322b/.cccccecccb/......d',
 miners_helmet:'....eeddc/...efeddcc/..efeedddcb/.deeedddeed/.cdddddEFFEc/.bbcccbEFFEc/.dcbbbbbEDc/effeeedddcccbb/ccbbbbbbbbbaa/...bbaaaabb',
 lapidary_glasses:'...ccccccccc/..d........b/.d.........b/eeed...cddcc/eFEDeedEEDCc/eEDCcbcdDCBc/dCCBb..cCCBb/.cbb....cbb',
 magic_ink:'...........5/.........554/........544/..efed.543/..cccb.43/..454333/.3EDD32/4EDCCB21/3DCCBB21/3CCBBB11/2BBBBBA1/.211111',
 rune_scroll:'..cddeeeeeed/.cffffffeedd/..eeeeeeedc/..eedcdeed/..eeedeeed/..dDEDDCCc/..ccFEcccb/..eeCDdeec/..eeeeeedc/.ceeeeeedb/deeeeeedcb/.cccccccb'
}
function glyph(name){
 const rows=glyphs[name].split('/')
 stamp((16-Math.max(...rows.map(r=>r.length)))>>1,(16-rows.length)>>1,glyphs[name])
}
function weapon(f){
 let end={dagger:11,shortsword:12,longsword:14,greatsword:14}[f]
 let grip=f==='dagger'?4:5
 line(1,14,10,5,'b');line(1,13,9,5,'c');stamp(1,13,'ed/db')
 if(end){
  for(let i=grip;i<=end;i++){
   let y=15-i
   dot(i,y,'3');dot(i,y-1,'5');dot(i+1,y,'2')
   if(i<end-1&&f!=='dagger'){dot(i-1,y-1,'4');dot(i,y,'C')}
   if(f==='greatsword'&&i<end-1){dot(i-1,y-2,'5');dot(i+1,y+1,'3');dot(i+1,y,'1');dot(i,y,'D')}
  }
  let w={dagger:1,shortsword:2,longsword:3,greatsword:3}[f]
  for(let j=-w;j<=w;j++){dot(grip+j-1,16-grip+j,'b');dot(grip+j-1,15-grip+j,'e')}
  stamp(grip-2,15-grip,'eDc/dCb')
  if(w===3){dot(grip-w,14-grip-w,'4');dot(grip+w,14-grip+w,'4')}
 }else if(f==='spear'){
  line(2,13,11,4,'d');stamp(9,1,'....45/...54C/..54C2/.54C2/4DC22/.c2')
 }else if(f==='axe')stamp(5,1,'..4..d/..343dc.4/.4DEeDC33/54DCdC123/43C2b.123/32B1...23/21......3')
 else if(f==='pickaxe')stamp(4,2,'..4333.d/54EED33c/...23DE32/....1cCD3/.......23/........3/........2')
 else if(f==='scythe'){
  line(1,14,13,2,'c');stamp(1,1,'......54433d/...544EDDCC33/..43CBB1122DC/.32B.......2C/32..........2/2')
 }else if(f==='sickle'){
  line(6,9,10,5,ink);stamp(4,2,'...544332/.54DCCC332/4DB....2C3/2.......C3/........B2/.......32/...edc32/..dcbb1')
 }else throw Error(f)
}
function dragon(id){
 const [aff,...parts]=id.split('_'), f=parts.join('_')
 start(colors[aff])
 if(f.endsWith('egg')){
  stamp(3,2,'....ED/...EFDC/..EEDCCB/.EEDCBBBC/.DCCBDCCB/ECBBCDDCBB/DDEDBCCBBB/CEDDCBBCCA/BCCBBCDCBA/.BBCCBBBA/..BAAAAB')
  let stage=['nest','hatchling','juvenile','adult','ancient','primordial'].indexOf(parts.at(-2))
  for(let i=0;i<stage;i++)stamp(5+i,8-(i%2),"e")
  if(stage>=4)stamp(4,9,"d..e..d/.dd.dd")
  if(stage===5)stamp(5,1,"e....e/de..ed/.deed")
  if(stage===0)stamp(2,10,'db...d....cd/.cdddcccdcc/..bbccbcbb')
  if(parts[0]==='male')stamp(8,2,'.e/dc')
  if(parts[0]==='female')stamp(6,2,'e./.d')
 }else{
  let base=f.replace(/^(light|heavy)_/,'')
  if(glyphs[base])glyph(base);else weapon(f)
  if(base==='helmet'){
   stamp(1,2,'..f/.e/.d/cd/.c');stamp(11,2,'f/.e/.d/.dc/.c')
  }
  if(f.startsWith('heavy_')){stamp(1,4,'54/33/22/1');stamp(13,4,'43/22/11/.1');if(base==="leggings"||base==="boots"){stamp(3,10,"ed");stamp(10,10,"ed")}else line(4,11,11,11,"d")}
  if(f.startsWith('light_')){stamp(2,4,'E/.D/..C');stamp(11,4,'..E/.D/C');if(base==="leggings"||base==="boots"){stamp(3,9,"Cc");stamp(10,9,"Cc")}else line(5,10,10,10,"c")}
 }
 const key='icons/'+id
 save(K,'item/'+key,true);model(K,key)
 const file=K+'/items/'+id+'.json',obj=read(file),m=obj.model
 const slot=m.type==='minecraft:select'?m.cases.find(i=>i.when==='gui').model:m
 if(slot.type!=='minecraft:model')throw Error(id)
 slot.model=K+':item/'+key;json(file,obj)
}
// Everything else Dragonkind is drawn by generate_dragonkind_art.py now; only the weapon icons are still made here.
for(const file of fs.readdirSync(root+K+'/items'))if(/_(shortsword|longsword|greatsword|dagger|axe|spear|scythe|pickaxe|sickle)\.json$/.test(file))dragon(file.slice(0,-5))
const tiers=['d2cbb5','51bb88','4baaca','a37bce','e3a13c','d44768','e798cd']
const names=['common','uncommon','rare','epic','legendary','mythic','transcendent']
const raw='.......F/......FEC/.....FEDCB/....FEDDCB/..3.FEDCBB/.4D3EDCCBA/3EC2EDCCB.3/2DC2DCCB.43/2CB3CCB3432/1BB2BB4332/.12233221/..1211'
function jewel(t,g){
 start(tiers[t])
 if(g<0)stamp(2,2,raw)
 else{
  // Each grade has its own silhouette, table size, facets and chips.
  const facets=[
   '..DEC/.DEDCB/EEDCBA/DCCB.B/BCB.2A/.BB21',
   '...ED/..EDCB/.FECCBA/EDCBCDCA/DCCABBBA/BCB.BBA/.BB.AA',
   '...FE/..EDDC/.EFDCCB/EDDCBBCB/DCCB.DCA/BCC.BBAA/.BA.BA/..AA',
   '..EEDDC/.FECCBBC/EDDCBBCCA/DDCDBCCBA/CCDB.CBA/.CBABBA/.BAABA/..AAA',
   '..EEEDDC/.FEDDCCCB/EDDEDDCCBA/EDDBBCCBBA/CDCBBBCBBA/CCBABCBCBA/.BAAACDCB/..BAAABA',
   '...FEEED/..EEDCCCB/.EDCCBBDCB/EDCCDDCCBBA/ECBDBCCCBBA/DCBBCCCBCBA/CBABBCDCDCA/.BAABCDDBA/..BAABBBA/...BAAAA',
   '...FEEED/...EDDCB/..EEDCCCB/.EDCDCCBCB/EDBCDCCBCBA/DCBDDDCCBBA/CBCCDCBBCCA/.BBCCBBCEB/..BACBCEA/...BADBA/....BAA/.....A',
   '....FEE/...EEDDC/..EEDDDCB/.EDBCDCBCB/EDBBDCCBCBA/DCBDDDCCBBA/CCBCCCBBCCA/.BBCBBBCDB/..BABBCDA/...BADCA/....BBA/.....A',
   '....FEEE/...EEEDDC/..EDDDCCCB/.EEDCBBCCCB/EDBCDDCCBCBA/EDBCDDCCBCBA/DCBBCDCCBBCA/CBBBCDCBBCDA/.BBCBCBBCDA/..BBCABCEB/...BAACDA/....BAAA'
  ]
  const rows=facets[g].split('/')
  stamp((16-Math.max(...rows.map(r=>r.length)))>>1,(16-rows.length)>>1,facets[g])
  if(g===8)stamp(3,2,'.F/FFF/.F')

 }
}
for(let t=0;t<7;t++){
 jewel(t,-1);save(A,'item/cuts/uncut_'+(t+1),true)
 for(let g=0;g<9;g++){jewel(t,g);save(A,'item/cuts/gem_'+(t*9+g+1),true)}
}
for(let i=0;i<=7;i++){
 start(tiers[i]||'78d7ce')
 stamp(1,4,'......E/....E..C/..C..EDC...D/....FEDDCC/..DEDCBDCCB.E/.CEEDCCDDCBBA/ECCBCCCBBCBBBA/.ABBBAABAAA')
 if(i===7)stamp(6,2,'.E/EFD/.E')
 save(A,'item/'+(i===7?'diamond':names[i]+'_mana_crystal')+'_dust',true)
}
for(let name of ['miners_helmet','lapidary_glasses','grimoire','handbook','rune_scroll','magic_ink']){
 start(({rune_scroll:'b54337',handbook:'944439',grimoire:'76599b',magic_ink:'674788'})[name]||'669ca5')
 glyph(name);save(A,'item/'+name,true);model(A,name)
}
function rock(){
 for(let y=0;y<16;y++)for(let x=0;x<16;x++){
  let u=(x+Math.floor(y/4)*3)%8,v=(y+Math.floor(u/4))%4
  let n=(Math.floor(x/3)+Math.floor(y/2)*7)%3===0?1:0
  dot(x,y,stone[(v===3&&u<6?1:v===0&&u<5?3:2)+n])
 }
}
function deposit(t,id,ns){
 start(tiers[t]);rock()
 stamp(0,1,'..21A......AB1/...1B1....1EDB/....1BA..1DCB1/.....AEDBCC1/....AEDCBA/...1DDCBBA1/..1ECC1..BC1/.1CB1.....ADC1/.AB.......1EDC1/..1.....21..CBA/......1DC1...1B1/.....AEDB.....A/....1DC1/....1A')
 save(ns,'block/'+id)
}
for(let i=0;i<7;i++)deposit(i,'vein_'+i,A)
deposit(2,'deposit',A)
start('6db8c4');rock()
stamp(1,1,'..431....1DC/.4ED32...1CB/.3DC21/..21....1EDB/.......1DCCB/.......1BAA/...EDC/...CBA.....43/..........3ED2/.3EDB.....2CB1/.2CB.......1')
save(D,'block/ore_node')
for(let block of [false,true]){
 start('8fc5d3')
 if(block)rock()
 stamp(1,1,'.......F/......FEC/.....FEDCB/....FEEDCB/..D.FEDDCB..E/.EDCFEDCCB.EDC/1EDCBEDCCBEDCB/1DCB2EDCBBEDCB/.DCB2DCBBCDCB/.2CB3CCB2CCB/.3422BB24321/432443333211/2123322111')
 save(D,'block/'+(block?'dungeon_crystal_node':'ore_crystal'))
}
start(tiers[2])
for(let y=0;y<16;y++)for(let x=0;x<16;x++){
 let r=Math.hypot(x-7.5,y-7.5)
 dot(x,y,r<2?'c':r<3?'a':r<6?stone[(y+x)%5===1?2:1]:r<7?'C':'0')
}
save(A,'block/obsidian_wheel')
for(let y=0;y<16;y++)stamp(0,y,'013CDEDCBCCD4321')
for(let y=1;y<16;y+=4)stamp(2,y,'2BCDCBBBBA21/1ABBCBAABB11')
save(A,'block/diamond_rim')
// Model children retain the live metal, accent and gem bindings.
const bows=['dormant','crypt','ossuary','webbed_depths','lush_grotto']
const crown=read(D+'/models/item/dungeon_key_crown.json')
function keyShape(b){
 let k=structuredClone(crown)
 k.elements=k.elements.slice(0,6)
 function box(x,y,w,h,mat='metal',depth=1){
  let e=structuredClone(crown.elements[0]);e.from=[x,y,8-depth];e.to=[x+w,y+h,8+depth]
  for(let f of Object.values(e.faces))f.texture='#'+mat
  k.elements.push(e)
 }
 let a='accent'
 box(6,9.7,4,1,a,1.1)
 if(b===1){
  box(5,11,6,3);box(6,14,4,1.4);box(7,10,2,1)
  for(let x of [3.5,11])box(x,11.5,1.5,2,a)
  for(let x of [5.4,9.1])box(x,11.6,1.5,1.4,'socket',1.12)
 }else if(b===2){
  for(let x of [5,9.5]){box(x,10,1.5,5);box(x-.45,14,2.4,1.6,a,1.1)}
  box(6.5,12,3,1,a)
 }else if(b===3){
  box(3,12,10,1);box(7.5,10,1,6)
  for(let x of [4,10])for(let y of [10,13.3])box(x,y,2,1.7,a,1.1)
  box(6,14.4,4,.7,a)
 }else{
  for(let x of [5,10])box(x,10,1,4)
  box(6,14,4,1,a)
  for(let x of [3.2,11]){box(x,12,1.8,2,a);box(x,13.5,1,1.8)}
  box(7.5,10,1,5.8)
 }
 box(7,b===1?13:11.5,2,2,'gem',1.4)
 if(b===1)k.textures={...k.textures,socket:D+':item/keys/socket'}
 json(D+'/models/item/bow_'+bows[b]+'.json',k)
}
start('352e32');for(let i=0;i<16;i++)line(0,i,15,i,'0')
save(D,'item/keys/socket')
for(let b=1;b<5;b++)keyShape(b)
for(let t=0;t<5;t++){
 for(let b=0;b<5;b++){
  const id=names[t]+'_'+bows[b]
  if(b){
   const file=D+'/models/item/dungeon_key_'+id+'.json',child=read(file)
   child.parent=D+':item/bow_'+bows[b];json(file,child)
  }
  for(let mat of ['accent','metal','gem']){
   let gem=mat==='gem',frames=gem&&b?4:1
   let color=gem?(b?tiers[t]:'777170'):mat==='metal'?['897769','779083','8298a4','877893','b68343'][t]:['bf915a','ca9f63','c1b398','cc9e5b','dfb457'][t]
   let r=ramp(color)
   start(color,16,16*frames)
   for(let f=0;f<frames;f++)for(let y=0;y<16;y++)for(let x=0;x<16;x++){
    let k=x+y<9?4:x+y<21?3:2
    if(x===0||y===0)k=4
    if(y===15||x===15)k=1
    if((x*5+y*3+b)%23===1)k--
    if(gem){
     k=x<y?2:3
     if(x+y<14)k++
     if(Math.abs(x-8)+Math.abs(y-8)<6)k=3
     if(Math.abs(x+y-6-4*f)<2)k=5
    }
    dot(x,y+16*f,r[k])
   }
   save(D,'item/keys/'+id+'_'+mat)
  }
 }
 // Sample both blocks from one continuous oval, with a periodic 64-frame phase.
 for(let half=0;half<2;half++){
  start(tiers[t],32,2048)
  for(let f=0;f<64;f++)for(let y=0;y<32;y++)for(let x=0;x<32;x++){
   let u=(x-15.5)/15.5,v=(y+32*half-31.5)/30
   let r=Math.hypot(u,v),a=Math.atan2(v,u),phase=f*Math.PI/32
   let dist=r+.016*Math.sin(6*a+phase)
   if(dist>1)continue
   let m=Math.sin(4*a+phase+9*r)+Math.cos(7*a-2*phase-5*r)
   let c=dist>.965?'B':dist>.92?'D':dist>.895?'F':dist>.81?'C':m>1.55?'C':m>0?'B':'A'
   if(r>.69&&r<.83&&Math.sin(24*a+phase)>.9)c='E'
   if(r<.67&&Math.sin(9*a+phase+5*r)>.97&&Math.cos(r*31-phase)>.93)c='E'
   dot(x,32*f+y,c)
  }
  save(D,'block/portal_'+names[t]+'_'+half)
 }
}
// Use the authored face assignments from the original rig builder without
// touching geometry or animation data. Every texel is drawn from scratch.
const {execFileSync}=require('child_process')
const rigs=JSON.parse(execFileSync('python3',['-B','-c',`
import sys,json
sys.path.insert(0,'tools')
from generate_dragon_models import build,PALETTES
print(json.dumps([PALETTES,{p[-1]:build(p[-1])[1] for p in PALETTES.values()}]))
`],{maxBuffer:4000000}))
for(let [name,p] of Object.entries(rigs[0])){
 const [hide,belly,plate,horn,mem,eye,mark]=p.slice(0,7).map(rgb)
 start(colors[name],512)
 const mats={hide,belly,plate,horn,crest:mix(plate,mark,.45),flank:mix(hide,plate,.5),muzzle:mix(hide,plate,.4),tooth:mix(horn,sun,.62),mouth:rgb('401e24'),nostril:ink,rib:mix(horn,plate,.75),membrane_inner:mem,membrane_outer:mem,eye:ink}
 for(const [x,y,w,h,m,face,flip,bone] of rigs[1][p[7]]){
  let base=mats[m]
  if(!base)throw Error(m)
  for(let j=0;j<h;j++)for(let i=0;i<w;i++){
   let s=flip?w-i-1:i, c=base
   const shade=face==='up'?.09:face==='down'?-.16:face==='south'?-.08:0
   let v=j/Math.max(1,h-1),u=s/Math.max(1,w-1)
   if(m.startsWith('membrane')){
    if(face==='down')v=1-v
    const inner=m.endsWith('inner')
    const edge=(inner?.54+.39*u+.15*Math.sin(Math.PI*u):.99-.69*u)-.12*Math.abs(Math.sin(3*Math.PI*u))
    if(v>edge||v<(inner?.34*Math.abs(u-.46):.14*Math.max(0,(u-.53)/.47)))continue
    const fold=(u*4+.35*v)%1
    c=fold<.09?mix(plate,mem,.3):fold<.22?mix(mem,mark,.24):fold>.72?mix(mem,plate,.34):mem
    if(edge-v<.07)c=mix(plate,mem,.32)
    else if(edge-v<.13)c=mix(mem,mark,.52)
   }else if(m==='eye'){
    c=ink
    if(j>0&&j<h-1&&s>0&&s<w-1)c=s===Math.floor(w/2)?ink:eye
    if(s===1&&j===1)c=sun
   }else if(['hide','flank','plate','muzzle'].includes(m)){
    const row=Math.floor(j/3),q=(s+2*(row%2))%5
    let edge=j%3===2&&q>0&&q<4||j%3===1&&q===0
    if(edge)c=mix(base,ink,.44)
    else if(j%3===0&&(q===1||q===2))c=mix(base,horn,.22)
    if(m==='flank'&&Math.abs(j-Math.floor(h/2))===Math.floor(s/3))c=mix(mark,base,.25)
    if(m==='plate'&&j===0)c=mix(horn,base,.73)
    if(m==='plate'&&j===h-1)c=mix(base,ink,.65)
   }else if(m==='belly'){
    let band=(j+Math.round(Math.abs(u-.5)*2))%4
    c=band===3?mix(base,hide,.46):band===0?mix(base,sun,.17):base
   }else if(['horn','crest','rib'].includes(m)){
    c=j===0?mix(base,sun,.28):s===0||j===h-1?mix(base,ink,.39):base
    if(m==='crest'&&j===0)c=mark
   }
   dot(x+i,y+j,m==='eye'?c:mix(c,shade>0?sun:ink,Math.abs(shade)))
  }
 }
 save('eternia','entity/dragonkind/'+name)
}
