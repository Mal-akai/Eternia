const fs=require('fs'),assert=require('node:assert/strict'),{PNG}=require('pngjs')
const [body,blue]=['atlas','circuits'].map(name=>PNG.sync.read(fs.readFileSync('src/main/resources/assets/eternia/textures/gui/anatomy_'+name+'.png')))
const src=fs.readFileSync('src/main/java/eternia/artisans/AnatomyMap.java','utf8')
const runs=Buffer.from([...src.matchAll(/"([A-Za-z0-9+/=]+)"/g)].map(m=>m[1]).join(''),'base64'),map=[]
for(let i=0;i<runs.length;i+=2)map.push(...Array(runs[i]).fill(runs[i+1]))
assert.equal(map.length,112*144)
for(const s of [body,blue])assert.deepEqual([s.width,s.height],[1568,288])
const count=Array(7).fill(0),veins=count.slice()
for(let y=0;y<288;y++)for(let x=0;x<224;x++){
 const alpha=(s,f)=>s.data[4*(y*s.width+x+224*f)+3],a=alpha(body,0)
 assert.equal(a,alpha(blue,0))
 const code=map[(y>>1)*112+(x>>1)]
 let n=0
 for(let j=1;j<=6;j++){
  if(alpha(body,j)){count[j]++;n++}
  if(alpha(blue,j)){assert(alpha(body,j));veins[j]++}
  if(alpha(blue,j)>80)assert(code&8)
 }
 assert.equal(n,Number(a>0))
 if(a)assert(code&&y>0&&y<287&&x>0&&x<223)
}
for(let i=1;i<=6;i++)assert(count[i]>veins[i]&&veins[i]>50&&map.includes(i)&&map.includes(i+8))
console.log('Verified 64512 texture positions and 16128 UI cells',count,veins)
