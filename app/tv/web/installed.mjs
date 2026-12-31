import {build} from 'esbuild'
import {copyFile,mkdir,readFile,writeFile} from 'node:fs/promises'
import {execFileSync} from 'node:child_process'

export async function buildInstalled(platform,main,options){
  const android=platform==='android'
  const out=android?'../android/build/receiver/assets':platform==='lg'?'../lg/build/app':'installed'
  const res=android?'../android/build/receiver/res/drawable-xhdpi':out
  await mkdir(out,{recursive:true})
  await mkdir(res,{recursive:true})
  await build({...options,outfile:out+'/tv.js'})
  const html=(await readFile('index.html','utf8')).replace('./tv.js','./boot.js')
    .replaceAll('alt="Fabringo"','alt="Fabringo TV"').replace('<title>Fabringo · Pantalla de TV</title>','<title>Fabringo TV</title>')
  await writeFile(out+'/index.html',html)
  for(const file of ['style.css','boot.js','fabri-miss.webp','fabri-win.webp'])
    await copyFile(file,out+'/'+file)
  await copyFile('../brand/logo.png',out+'/logo.png')
  if(platform!=='lg')await copyFile(main+'res/raw/urn_mix.wav',out+'/urn_mix.wav')
  if(platform==='installed')return
  function resize(source,target,width,height){
    execFileSync('ffmpeg',['-nostdin','-v','error','-y','-i',source,'-vf',
      'scale='+width+':'+height+':force_original_aspect_ratio=decrease,pad='+width+':'+height+':(ow-iw)/2:(oh-ih)/2:color=0x090f3a',
      res+'/'+target],{windowsHide:true})
  }
  const icon='../brand/icon.png'
  if(android){
    resize(icon,'icon.png',96,96)
    execFileSync('ffmpeg',['-nostdin','-v','error','-y','-i',out+'/logo.png',
      '-filter_complex','color=c=0x080d38:s=320x180,format=rgb24[bg];[0:v]scale=284:-1:flags=lanczos[logo];[bg][logo]overlay=(W-w)/2:(H-h)/2:format=rgb',
      '-frames:v','1',res+'/banner.png'],{windowsHide:true})
  }else{
    await copyFile('../lg/appinfo.json',out+'/appinfo.json')
    resize(icon,'icon.png',80,80)
    resize(icon,'largeIcon.png',130,130)
  }
}
