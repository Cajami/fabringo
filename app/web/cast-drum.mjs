import {PNG} from 'pngjs'
import {writeFile,unlink} from 'node:fs/promises'
import {pellets,glassRadius,pose} from './urn.js'

// Render once during the build. Video and effect share one 1350 ms timeline.
const width=480,height=448,count=27
const gold=[255,200,46],blue=[60,104,220]
function frame(t){
  const image=new PNG({width,height})
  const pixels=image.data
  function paint(x,y,color,light=1,shine=0){
    const k=(y*width+x)*4
    for(let i=0;i<3;i++)pixels[k+i]=Math.min(255,Math.max(0,color[i]*light+shine))
    pixels[k+3]=255
  }
  function circle(cx,cy,r,color,glass=false){
    for(let y=Math.max(0,Math.floor(cy-r));y<Math.min(height,cy+r);y++){
      for(let x=Math.max(0,Math.floor(cx-r));x<Math.min(width,cx+r);x++){
        const a=(x-cx)/r,b=(y-cy)/r,d=a*a+b*b
        if(d>1)continue
        const glow=Math.max(0,1-6*((a+.35)**2+(b+.5)**2))**2
        paint(x,y,color,1-.32*d-.16*(a+b),glow*(glass?85:190))
      }
    }
  }
  function bar(cx,cy,w){
    for(let y=-13;y<=13;y++)for(let x=-w;x<=w;x++){
      if(Math.max(0,Math.abs(x)-w+13)**2+y*y<=169)paint(cx+x,cy+y,gold,1-y*.027,Math.max(0,90-17*Math.abs(y+7)))
    }
  }
  for(let k=0;k<pixels.length;k+=4)pixels.writeUInt32BE(0x101c56ff,k)
  const radius=174
  let cx,cy,sin,cos
  pose(t,deg=>{
    sin=Math.sin(deg*Math.PI/180)
    cos=Math.cos(deg*Math.PI/180)
    cx=240+167*sin
    cy=391-167*cos
    bar(Math.round(cx+180*sin),Math.round(cy-180*cos),61)
    circle(cx,cy,radius+9,gold)
    circle(cx,cy,radius,blue,true)
  },(i,x,y)=>{
    const ball=pellets[i],scale=radius/glassRadius
    const rgb=ball.color.slice(1).match(/../g).map(v=>parseInt(v,16))
    circle(cx+(x*cos-y*sin)*scale,cy+(x*sin+y*cos)*scale,ball.radius*scale,rgb)
  })
  bar(240,410,165)
  return image
}

export async function buildDrum(encode){
  const raw='dist/cast/drum.rgba'
  const frames=Array.from({length:count},(_,i)=>frame(i/(count-1)))
  await writeFile('dist/cast/rest.png',PNG.sync.write(frames[0]))
  await writeFile(raw,Buffer.concat(frames.map(f=>f.data)))
  try{
    await encode(['-f','rawvideo','-pix_fmt','rgba','-s',width+'x'+height,'-framerate','20','-i',raw,
      '-i','dist/urn_mix.wav','-c:v','libx264','-profile:v','baseline','-level:v','3.0',
      '-pix_fmt','yuv420p','-crf','17','-c:a','aac','-ar','48000','-b:a','96k','dist/cast/mix.mp4'])
  }finally{await unlink(raw)}
}
