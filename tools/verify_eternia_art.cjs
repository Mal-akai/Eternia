// Run after generation from the repository root with pngjs 7 installed.
const fs=require('fs'),assert=require('assert/strict'),{PNG}=require('pngjs')
const root='src/main/resources/assets/'
const read=p=>JSON.parse(fs.readFileSync(root+p+'.json'))
const image=p=>PNG.sync.read(fs.readFileSync(root+p+'.png'))
const resolve=(key,folder)=>key.replace(':','/'+folder+'/')
const K='eternia_dragonkind',A='eternia_artisans',D='eternia_dungeons'
let unique=new Set(),held=0
function verifyIcon(key){
 const item=read(resolve(key,'models'))
 const png=image(resolve(item.textures.layer0,'textures'))
 assert.equal(png.width,16);assert.equal(png.height,16)
 const alpha=png.data.filter((_,i)=>i%4===3)
 assert(alpha.includes(0)&&alpha.includes(255))
 unique.add(png.data.toString('base64'))
}
for(let f of fs.readdirSync(root+K+'/items')){
 const m=read(K+'/items/'+f.slice(0,-5)).model
 const icon=m.cases?m.cases.find(c=>c.when==='gui').model:m
 assert.equal(icon.model,K+':item/icons/'+f.slice(0,-5))
 verifyIcon(icon.model)
 if(m.cases){read(resolve(m.fallback.model,'models'));held++}
}
assert.equal(unique.size,421)
console.log(unique.size,'unique icons and',held,'held models')
unique.clear()
for(const type of ['uncut','gem']){
 const entries=read(A+'/items/'+type).model.entries
 for(const e of entries)verifyIcon(e.model.model)
}
assert.equal(unique.size,70)
for(let f of ['handbook','miners_helmet','lapidary_glasses','rune_scroll','magic_ink','grimoire'])verifyIcon(A+':item/'+f)
let keys=0
for(let t of ['common','uncommon','rare','epic','legendary']){
 const m=read(D+'/items/dungeon_key_'+t).model
 for(let e of [...m.entries.map(entry=>entry.model),m.fallback]){
  const child=read(resolve(e.model,'models')),parent=read(resolve(child.parent,'models'))
  let textures={...parent.textures,...child.textures}
  for(let box of parent.elements){
   assert(box.from.every((x,i)=>x<box.to[i]))
   for(let f of Object.values(box.faces))assert(textures[f.texture.slice(1)])
  }
  for(let tex of Object.values(textures)){
   let id=resolve(tex,'textures'),png=image(id)
   if(png.height!==png.width){
    let meta=JSON.parse(fs.readFileSync(root+id+'.png.mcmeta')).animation
    assert(meta.frames.every(i=>i>=0&&i<png.height/png.width))
   }
  }
  keys++
 }
 for(let half of [0,1]){
  const p=D+'/textures/block/portal_'+t+'_'+half,im=image(p)
  assert.equal(im.height,64*32);assert.equal(im.width,32)
  assert.equal(JSON.parse(fs.readFileSync(root+p+'.png.mcmeta')).animation.frametime,2)
  for(let i=0;i<64;i++)assert(im.data.subarray(i*4096,(i+1)*4096).some((v,j)=>j%4===3&&v===255))
 }
}
assert.equal(keys,25)
console.log('Verified 70 cuts and rough stones, 6 workshop items, 25 key models and 640 portal frames')
