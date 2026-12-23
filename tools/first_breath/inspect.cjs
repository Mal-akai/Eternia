const list=require('./forge.cjs'),fs=require('fs'),{PNG}=require('pngjs'),{createCanvas,loadImage}=require('@napi-rs/canvas'),assert=require('node:assert/strict')
const c=createCanvas(1200,898),g=c.getContext('2d')
g.fillStyle='#151319';g.fillRect(0,0,c.width,c.height)
function label(s,x,y,size,color='#e6ca95'){g.textAlign='center';g.fillStyle=color;g.font='bold '+size+'px Georgia';g.fillText(s,x,y)}
label('E T E R N I A     /     S A C R E D   R E L I C S',600,43,23)
async function render(){
for(let [i,row] of list.entries()){
 let {root,held,id,icon,kind}=row
 let m=JSON.parse(fs.readFileSync(root+'models/item/'+held+'.json'))
 let e=m.elements
 let reached=new Set([e[0]])
 for(let a of reached)for(let b of e)if(!reached.has(b)){
 let lengths=a.from.map((l,i)=>Math.min(a.to[i],b.to[i])-Math.max(l,b.from[i]))
 if(lengths.every(n=>n>=0)&&lengths.filter(n=>n>0).length>=2)reached.add(b)
 }
 assert.equal(reached.size,e.length,id)
 let tex=PNG.sync.read(fs.readFileSync(root+'textures/item/'+held+'.png'))
 let img=await loadImage(root+'textures/item/'+icon+'.png')
 let def=JSON.parse(fs.readFileSync(root+'items/'+(kind==='scroll'?'scroll/':'')+id+'.json')).model
 assert(def.fallback.model.endsWith(':'+ 'item/'+held),id)
 let gui=def.cases[0].model.model.split(':item/')[1]
 assert(JSON.parse(fs.readFileSync(root+'models/item/'+gui+'.json')).textures.layer0.endsWith(':item/'+icon),id)
 for(let e of m.elements){
  assert(e.from.every((n,j)=>n>=-16&&n<e.to[j]&&e.to[j]<=32),id)
  assert(Object.values(e.faces).length===6&&Object.values(e.faces).every(f=>f.uv.every(n=>n>=0&&n<=16)))
 }
 if(i>=6&&i<62&&!['inferno_greatsword','glacial_scythe','earth_axe','tempest_spear','withered_dagger','light_pickaxe'].includes(id))continue
 const top=i<6,book=i>=62,index=top?i:book?i-62:['inferno_greatsword','glacial_scythe','earth_axe','tempest_spear','withered_dagger','light_pickaxe'].indexOf(id)
 let cx=(book?50:100)+index*(book?100:200),cy=top?226:book?769:548
 let project=([x,y,z])=>[x*.91+z*.41,-y+.18*z-.08*x]
 let polys=[]
 for(let e of m.elements){
 let pts=Array.from({length:8},(_,k)=>project(e.from.map((x,j)=>k&(1<<j)?e.to[j]:x)))
 let [u,v]=e.faces.south.uv.map(x=>x*8+3),off=(u+128*v)*4
 for(let [corners,factor] of [[[0,2,6,4],.58],[[2,3,7,6],1.2],[[4,5,7,6],1]]){
 let color=[...tex.data.slice(off,off+3)].map(n=>Math.min(255,Math.round(n*factor)))
 polys.push({pts:corners.map(i=>pts[i]),depth:e.to[2]*5-e.from[0]*.24+e.to[1]*.08,fill:'rgb('+color+')'})
 }
 }
 let p=polys.flatMap(x=>x.pts),range=[0,1].map(j=>[Math.min(...p.map(x=>x[j])),Math.max(...p.map(x=>x[j]))])
 let k=Math.min((book?66:164)/(range[0][1]-range[0][0]),(top?288:book?102:161)/(range[1][1]-range[1][0]))
 g.save();g.translate(cx,cy);g.scale(k,k);g.translate(...range.map(([a,b])=>-(a+b)/2))
 for(let poly of polys.sort((a,b)=>a.depth-b.depth)){g.beginPath();for(let pt of poly.pts)g.lineTo(...pt);g.closePath();g.fillStyle=poly.fill;g.fill();g.strokeStyle='#20151b55';g.lineWidth=.52/k;g.stroke()}
 g.restore()
 g.imageSmoothingEnabled=false
 if(top||book)g.drawImage(img,book?cx-24:cx+20,book?830:304,book?48:64,book?48:64)
 label(id.replaceAll('_',' ').toUpperCase(),cx,top?400:book?704:658,top?16:12)
}
label('D R A G O N K I N D     /     S I X   F O R G E S',600,445,17)
fs.writeFileSync(process.argv[2]||'/tmp/catalog.png',c.toBuffer('image/png'))
console.log(list.length,'models verified')
}
render().catch(e=>{console.error(e);process.exit(1)})
