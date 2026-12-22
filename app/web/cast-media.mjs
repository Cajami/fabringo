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

// Reuse the output for unchanged sources across demo and production builds.
const cache='../../work/cast-aac'
async function convert(file){
  const hash=createHash('sha256').update('aac-lc-48k-v1').update(await readFile(file)).digest('hex')
  const target=file.replace('dist/','dist/cast/').replace(/\.ogg$/,'.m4a')
  const cached=cache+'/'+hash+'.m4a'
  await mkdir(dirname(target),{recursive:true})
  try{await copyFile(cached,target);return}catch(error){if(error.code!=='ENOENT')throw error}
  await encode(['-i',file,'-vn','-map_metadata','-1','-c:a','aac','-profile:a','aac_low',
    '-ac','1','-ar','48000','-b:a','96k',target])
  await copyFile(target,cached+'.tmp')
  await rename(cached+'.tmp',cached)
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
