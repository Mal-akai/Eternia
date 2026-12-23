// From repository root, node tools/first_breath/forge.cjs (pngjs and @napi-rs/canvas).
const fs=require('fs'),{PNG}=require('pngjs'),{createCanvas}=require('@napi-rs/canvas')
const path=require('path'),base='src/main/resources/assets/'
function put(file,data){fs.mkdirSync(path.dirname(file),{recursive:true});fs.writeFileSync(file,typeof data==='string'||Buffer.isBuffer(data)?data:JSON.stringify(data)+'\n')}
const palettes={
 iron:'27252a 454049 69616a 938b8a bfb8ac e9e4d4',gold:'382129 643e2a 986035 c28b42 e8b85f ffe6a0',
 wood:'22191d 39272a 5c3a32 86513d b57d54 e9ae72',ink:'191820 2b2932 423b46 5b5662 827682 bbb0aa',
 vellum:'412927 805336 b17a44 d9a75e f2ce8a fff0c1',
 inferno:'321a22 66242a 9f322c cb4630 f48143 ffce76',glacial:'1a2637 2e465e 467895 70a9bb b0d8d6 eaf6e8',
 light:'392739 694452 9d6b55 cd9d67 f3d896 fffff0',earth:'1e2624 334738 55704b 80a35c b9ce75 f2e8b1',
 tempest:'241b39 43315c 654997 956ac6 c7a0f0 f4dbff',withered:'1e1827 362037 613055 934876 d176a2 f9bdcb',
 lake:'171b30 28355a 3b5484 537eb9 8fbce2 d6ecff',tide:'14242a 21474b 24716b 40a597 80d6ae d6ffdd'}
for(let p in palettes)palettes[p]=palettes[p].split(' ').map(x=>'#'+x)
const relics={excalibur:'lake',balmung:'tempest',durandal:'light',fragarach:'tide',gae_bolg:'inferno',harpe:'withered'}
const seals={guard:'lake',strike:'inferno',step:'tide',sight:'tempest',spirit:'light',frost:'glacial',stone:'earth',shade:'withered',storm:'tempest',flame:'inferno',water:'lake',wind:'tide'}
const glyphs=['75552','12647','64312','25752','25722','52725','25755','34443','13642','25675','22772','71347']
let parts,gem,atlas
function box(x,y,w,h,d,p,t=3,z=0){
 const i=parts.length,tx=i%16*8,ty=Math.floor(i/16)*8
 if(i>=256)throw Error('atlas overflow')
 const pal=palettes[p]
 for(let v=0;v<8;v++)for(let u=0;u<8;u++){
  const tone=t+(u===0||v===0?1:u===7||v===7?-1:(u*19+v*7+i*13)%29===0?-1:0)
  const color=parseInt(pal[Math.max(0,Math.min(5,tone))].slice(1),16)
  atlas.data.writeUInt32BE(color*256+255,4*((ty+v)*128+tx+u))
 }
 const uv=[tx/8,ty/8,tx/8+1,ty/8+1]
 const faces=Object.fromEntries(['north','south','east','west','up','down'].map(f=>[f,{texture:'#metal',uv}]))
 const fix=n=>Math.round(n*1000)/1000
 parts.push({from:[8+x-w/2,8+y,8+z-d/2].map(fix),to:[8+x+w/2,8+y+h,8+z+d/2].map(fix),faces})
}
function pair(x,...args){for(let s of [-1,1])box(s*x,...args)}
function haft(bottom,top){
 box(0,bottom,1.14,top-bottom,1.12,'wood',2)
 for(let i=bottom+.4;i<top-.25;i+=.88)box(0,i,1.22,.23,1.2,'wood',3)
 for(let y of [bottom,top-.5])box(0,y,1.51,.5,1.4,'gold',3)
 box(0,bottom-.82,1.18,.82,1.15,gem,3)
 box(0,bottom-1.16,.72,.34,.82,'gold',4)
}
function jewel(y,k=1){
 box(0,y-k*.73,1.45*k,1.46*k,1.86,'gold',4)
 box(0,y-.47*k,.93*k,.94*k,1.97,gem,3)
 box(0,y-.18*k,.45*k,.55*k,2.01,gem,5)
}
function edge(x,y,w,h,d,m){
 const bevel=Math.min(.32,w*.24)
 box(x,y,w-bevel*2,h,d,m,3)
 for(let s of [-1,1])box(x+s*(w-bevel)/2,y,bevel,h,d*.46,m,s<0?5:4)
}
function blade(y,L,W,mode){
 const dark=['balmung','inferno','withered'].includes(mode)||['inferno','withered'].includes(gem)&&mode!=='gae_bolg'
 const metal=dark?'ink':mode==='gae_bolg'||gem==='glacial'?gem:'iron'
 let rows=mode==='gae_bolg'?[[.12,.62],[.12,1.5],[.12,1.16],[.31,.84],[.16,.61],[.1,.4],[.07,.19]]:
 mode==='balmung'?[[.12,1.14],[.08,.84],[.51,1],[.1,.83],[.08,.66],[.06,.44],[.05,.2]]:
 [[.09,1.12],[.58,1],[.13,.85],[.08,.68],[.06,.46],[.06,.23]]
 let a=y
 for(let [ratio,mul] of rows){
  let w=W*mul,h=L*ratio
  edge(0,a,w,h,.55,metal)
  if(mul>.5)box(0,a,w*.32,h,.63,dark?gem:metal,2)
  a+=h
 }
 box(0,y,W*.18,L*.48,.71,gem,3)
 for(let i=0;i<3;i++)box(0,y+.6+i*.79,W*.24,.28,.76,'gold',4)
 if(mode==='gae_bolg')for(let i=0;i<4;i++)pair(1.12+i*.21,y+1.85-i*.48,.4,.52,.38,gem,3)
}
function weapon(kind,id){
 let pole=['spear','scythe','pickaxe','axe','sickle'].includes(kind),Y=pole?(kind==='spear'?13:kind==='scythe'?16:kind==='sickle'?6:9):3
 haft(pole?-6:-3.4,Y)
 if(!pole){
 const [L,W]=({dagger:[7,1.64],shortsword:[11,1.82],greatsword:[20,3.08],longsword:[16,2.12],rapier:[17,1.04]})[kind]
 blade(Y+.4,L,W,id)
 let n=kind==='dagger'?2:kind==='greatsword'?6:4
 box(0,Y-.4,2.8,.8,1.36,'gold',3)
 for(let i=0;i<n;i++){
  const lift=id==='excalibur'?i*.46:id==='balmung'?i*.28:id==='durandal'?-i*.32:id==='fragarach'?Math.sin(i*1.45)*.68:(i>1?-.32*(i-1):0)
  pair(1.72+i*.64,Y-.36+lift,.64,.94,1.15,i===n-1?gem:'gold',i%2?3:4)
 }
 if(id==='excalibur')for(let i=0;i<3;i++)pair(1.34+i*.41,Y+.37+i*.55,.42,.68,.86,'gold',4)
 if(id==='durandal')for(let s of [-1,1]){box(3.63*s,Y-1.4,.5,1.95,1.28,'gold',4);box(3.63*s,Y+.55,.29,.46,.76,gem,4)}
 if(id==='fragarach')for(let i=0;i<7;i++)box(3.24-Math.pow(i/6,2)*2.55,Y-.65-i*.68,1.01,.72,.62,'gold',3)
 if(id==='balmung')for(let i=0;i<4;i++)pair(1.63+i*.29,Y+2.4+i*.57,.72,.61,.67,gem,3)
 if(id==='excalibur'||id==='durandal'||id==='balmung'){
  const ornate=id==='durandal'
  for(let i=0;i<5;i++){
   const w=ornate?.96-i*.14:.23+i*.13
   box(0,Y+3.7+i*.36,w,.36,.81,'gold',i%2+3)
   box(0,Y+6.94-i*.36,w,.36,.82,'gold',i%2+3)
  }
  box(0,Y+5.09,.41,.8,.88,gem,4)
  if(ornate)for(let i=0;i<5;i++)pair(.78,Y+1.2+i*1.08,.12,.82,.59,'gold',3)
 }
 jewel(Y,kind==='greatsword'?1.32:1)
 }else if(kind==='spear'){
 blade(Y,10,1.95,id==='gae_bolg'?id:'spear')
 box(0,Y-1,1.83,1.5,1.58,'gold',3);jewel(Y-.34)
 if(id==='gae_bolg')for(let i=0;i<6;i++)box(-1-i*.38,Y-1.18-i*.49,.51,.76,.35,'inferno',i%2+2)
 }else{
 box(0,Y-.56,1.65,1.67,1.36,'gold')
 if(kind==='axe'){
 for(let s of [-1,1])for(let i=0;i<6;i++){
 const h=2+i*.77
 box(s*(1.12+i*.6),Y+1-h*.68,.6,h,1.21-.13*i,i===5?'iron':i===4?gem:'ink',i===5?5:3)
 }
 }else{
 let sick=kind==='sickle',pick=kind==='pickaxe',n=pick?7:sick?11:16
 for(let s of pick?[-1,1]:[1])for(let i=0;i<n;i++){
  let t=i/(n-1),x=s*(1.17+.71*i),y=Y+Math.sin(t*Math.PI)*1.5-t*t*(pick?2:sick?5:6),h=Math.max((pick?1.4:2.5)*(1-t*.79),i===n-1?(sick||pick?1.07:.48):(pick?1.37:sick?1.52:1.24))
  box(x,y-h*.45,.71,h,.66,i<2?'gold':gem,2+(i%3===0?1:0))
  box(x,y-h*.45-.4,.71,.4,.32,'iron',5)
  if(!pick&&i>1&&i<9)box(x,y,.65,.24,.72,gem,4)
 }
 if(!pick)for(let i=0;i<4;i++)box(-1.11-i*.57,Y-.21+i*.26,.59,1.33-i*.27,.77,'gold',3)
 }
 jewel(Y+.22)
 }
}
function scroll(id){
 // A rolled parchment with actual stepped cross-section, rolled ends, tie and raised seal.
 box(0,-4.6,2.92,9.2,3.62,'vellum',4)
 pair(1.71,-4.6,.5,9.2,2.78,'vellum',3)
 pair(2.15,-4.6,.38,9.2,1.58,'vellum',2)
 for(let s of [-1,1]){
 let y=s>0?4.6:-5.1
 box(0,y,3.34,.5,3.78,'vellum',3);pair(1.94,y,.54,.5,2.9,'vellum',4)
 box(0,s>0?5.1:-5.42,2.68,.32,2.76,'wood',2)
 box(0,s>0?5.42:-5.9,1.52,.48,1.55,'gold',4)
 box(0,s>0?5.9:-6.14,.92,.24,.94,gem,3)
 box(0,s*3.86,3.04,.16,3.68,'gold',3)
 }
 box(0,-.66,4.92,1.32,3.92,gem,2)
 for(let i=0;i<2;i++)box(i?1:-.45,-3.34+i*.68,.68,2.68-i*.68,.18,gem,3,1.97)
 box(0,-1.54,2.44,3.08,4.22,'gold',4);box(0,-1.24,3.04,2.48,4.2,'gold',3)
 box(0,-1.16,2.28,2.32,4.42,gem,2)
 let glyph=glyphs[Object.keys(seals).indexOf(id)]
 for(let j=0;j<5;j++)for(let i=0;i<3;i++)if(glyph[j]&(4>>i))for(let s of [-1,1])box((i-1)*.46,.6-j*.4,.46,.4,.06,'vellum',5,s*2.23)
}
const list=[]
function build(ns,id,kind,tint,held,icon){
 parts=[];atlas=new PNG({width:128,height:128});gem=tint
 let paper=kind==='scroll'
 if(paper)scroll(id);else weapon(kind,id)
 const root=base+ns+'/',name=ns+':item/'+held
 const view=(rot,offset,s)=>({rotation:rot,translation:offset,scale:[s,s,s]})
 const display={gui:view([0,0,-36],[0,-2,0],.5),fixed:view([0,180,0],[0,paper?0:-3,0],paper?1:.52),ground:view([0,0,-35],[0,2,0],paper?.78:.42)}
 for(let s of [1,-1]){
 let hand=s>0?'righthand':'lefthand'
 display['thirdperson_'+hand]=view([0,90*s,0],[0,.5,.75],paper?.85:.82)
 display['firstperson_'+hand]=view([0,(paper?32:77)*s,-12],[0,paper?1:0,.5],paper?.86:.69)
 }
 put(root+'models/item/'+held+'.json',{textures:{metal:name,particle:name},display,elements:parts})
 put(root+'textures/item/'+held+'.png',PNG.sync.write(atlas))
 // Orthographic sprite from the front faces, lit on the left, with a single dark contour.
 const pixels=32,c=createCanvas(pixels,pixels),ctx=c.getContext('2d'),a=(paper?32:42)*Math.PI/180
 let project=(x,y)=>[(x-8)*Math.cos(a)+(y-8)*Math.sin(a),(x-8)*Math.sin(a)-(y-8)*Math.cos(a)]
 const pts=parts.flatMap(p=>[project(...p.from),project(...p.to),project(p.from[0],p.to[1]),project(p.to[0],p.from[1])])
 const min=[0,1].map(i=>Math.min(...pts.map(p=>p[i]))),max=[0,1].map(i=>Math.max(...pts.map(p=>p[i])))
 const k=28/Math.max(max[0]-min[0],max[1]-min[1])
 ctx.translate(16-(max[0]+min[0])*k/2,16-(max[1]+min[1])*k/2);ctx.rotate(a);ctx.scale(k,-k);ctx.translate(-8,-8)
 let sorted=parts.map((p,i)=>({...p,i})).sort((a,b)=>a.to[2]-b.to[2])
 for(let {from:f,to:t,i} of sorted){
 let [x,y]=f,w=t[0]-x,h=t[1]-y
 const col=(u,v)=>'#'+atlas.data.subarray(4*((Math.floor(i/16)*8+v)*128+i%16*8+u),4*((Math.floor(i/16)*8+v)*128+i%16*8+u)+3).toString('hex')
 ctx.fillStyle=col(3,3);ctx.fillRect(x-.06,y-.04,w+.12,h+.08)
 if(w*k>1.5){ctx.fillStyle=col(0,0);ctx.fillRect(x,y,Math.min(.65/k,w*.35),h)}
 }
 const rgba=ctx.getImageData(0,0,32,32).data,png=new PNG({width:32,height:32})
 for(let i=0;i<1024;i++){
 if(rgba[4*i+3]>65)png.data.set([...rgba.slice(4*i,4*i+3),255],4*i)
 else if([1,-1,32,-32].some(d=>rgba[4*(i+d)+3]>65))png.data.set([38,29,34,255],4*i)
 }
 put(root+'textures/item/'+icon+'.png',PNG.sync.write(png))
 if(paper){
 put(root+'models/item/'+icon+'.json',{parent:'minecraft:item/generated',textures:{layer0:ns+':item/'+icon}})
 const model=path=>({type:'minecraft:model',model:ns+':item/'+path})
 const def={model:{type:'minecraft:select',property:'minecraft:display_context',cases:[{when:'gui',model:model(icon)}],fallback:model(held)}}
 put(root+'items/scroll/'+id+'.json',def)
 if(id==='spirit')put(root+'items/skill_book.json',def)
 }
 list.push({id,kind,root,icon,held})
}
for(let [id,tint] of Object.entries(relics))build('eternia_relics',id,({balmung:'greatsword',fragarach:'rapier',harpe:'sickle',gae_bolg:'spear'})[id]||'longsword',tint,'arms/'+id,'icons/'+id)
for(let tint of ['inferno','glacial','earth','tempest','withered','light'])for(let kind of ['greatsword','longsword','shortsword','dagger','axe','scythe','spear','sickle','pickaxe']){
 let id=tint+'_'+kind
 build('eternia_dragonkind',id,kind,tint,'dragon_gear/'+id+'_held','icons/'+id)
}
for(let [id,tint] of [['adamantite_blade','tide'],['hihiirokane_blade','inferno']])build('eternia',id,'longsword',tint,'forging/'+id+'_held','forging/'+id)
for(let [id,tint] of Object.entries(seals))build('eternia',id,'scroll',tint,'scroll/'+id+'_held','scroll/'+id)
module.exports=list
