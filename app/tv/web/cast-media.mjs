import {execFile} from 'node:child_process'
import {promisify} from 'node:util'
import {mkdir,copyFile,readFile,readdir,rename} from 'node:fs/promises'
import {createHash} from 'node:crypto'
import {dirname} from 'node:path'
import {buildDrum} from './cast-drum.mjs'

const exec=promisify(execFile)
async function encode(args){
  const output=args.pop()
  await exec('ffmpeg',['-nostdin','-v','error','-y',...args,'-movflags','+faststart',output],{windowsHide:true})
}

// Only process the TV copies. Both codecs start from the same original recording.
const cache='../../../work/tv-voices'
const filter='volume=6dB,aresample=192000,alimiter=limit=0.82:attack=2:release=15:level=0:latency=1,aresample=48000'
const webCodec=['-c:a','libvorbis','-q:a','7']
async function truePeak(file){
  const {stderr}=await exec('ffmpeg',['-nostdin','-hide_banner','-nostats','-i',file,
    '-af','ebur128=peak=true:framelog=verbose','-f','null','-'],{windowsHide:true})
  const peak=Number(stderr.match(/Peak:\s*(-?[\d.]+) dBFS/)?.[1])
  if(!Number.isFinite(peak))throw Error('No se pudo medir '+file)
  return peak
}

async function convert(file){
  // The 32 kHz result clips produce higher AAC peaks at the call bitrate.
  const castCodec=['-c:a','aac','-profile:a','aac_low','-b:a',file.startsWith('dist/results/')?'192k':'128k']
  const hash=createHash('sha256').update(JSON.stringify([file,filter,webCodec,castCodec])).update(await readFile(file)).digest('hex')
  const target=file.replace('dist/','dist/cast/').replace(/\.ogg$/,'.m4a')
  const base=cache+'/'+hash
  await mkdir(dirname(target),{recursive:true})
  try{
    await copyFile(base+'.m4a',target)
    await copyFile(base+'.ogg',file)
    return
  }catch(error){if(error.code!=='ENOENT')throw error}
  // Lossy encoding can raise true peaks. Check both decoded outputs before caching.
  let trim=0
  for(let attempt=0;attempt<4;attempt++){
    await encode(['-i',file,'-filter_complex',filter+',volume='+trim+'dB,asplit=2[web][cast]',
      '-map','[web]','-map_metadata','-1',...webCodec,base+'.tmp.ogg',
      '-map','[cast]','-map_metadata','-1',...castCodec,target])
    const peak=Math.max(await truePeak(base+'.tmp.ogg'),await truePeak(target))
    if(peak<=-1.1){
      await rename(base+'.tmp.ogg',base+'.ogg')
      await copyFile(base+'.ogg',file)
      await copyFile(target,base+'.tmp')
      await rename(base+'.tmp',base+'.m4a')
      return
    }
    trim-=peak+1.4
  }
  throw Error('Picos demasiado altos en '+file)
}

export async function buildCastMedia(){
  await mkdir(cache,{recursive:true})
  const jobs=[]
  for(const folder of ['results',...(await readdir('dist/calls')).map(name=>'calls/'+name)]){
    for(const name of await readdir('dist/'+folder)){
      if(name.endsWith('.ogg'))jobs.push('dist/'+folder+'/'+name)
    }
  }
  async function worker(){
    while(jobs.length)await convert(jobs.pop())
  }
  await Promise.all([buildDrum(encode),worker(),worker(),worker()])
}
