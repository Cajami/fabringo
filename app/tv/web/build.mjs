import {build} from 'esbuild'
import {readFile, writeFile, mkdir, copyFile, cp, rm} from 'node:fs/promises'
import {fileURLToPath} from 'node:url'
import {buildCastMedia} from './cast-media.mjs'
import {buildInstalled} from './installed.mjs'
process.chdir(fileURLToPath(new URL('.',import.meta.url)))
const demo=process.argv.includes('--demo')
const settings=demo ? {apiKey:'demo-only',projectId:'demo-fabringo',appId:'demo',databaseURL:'https://demo-fabringo.firebaseio.com'} :
  JSON.parse((await readFile('../../../work/firebase-config.local.json','utf8')).replace(/^\uFEFF/,''))
const {apiKey,projectId,appId,databaseURL}=settings
if(!apiKey || !appId || !databaseURL || !demo && projectId!=='fabringo-55657') throw Error('Falta configurar Firebase')
const main='../../mobile/android/src/main/'
const platform=['android','lg','installed'].find(name=>process.argv.includes('--'+name))
const define={FIREBASE_OPTIONS:JSON.stringify({apiKey,projectId,appId,databaseURL}),DEMO:JSON.stringify(demo),
  INSTALLED:JSON.stringify(!!platform),LG:JSON.stringify(platform==='lg')}
const options={absWorkingDir:process.cwd(),entryPoints:['tv.js'],bundle:true,minify:true,target:'es2020',define}
if(platform){
  await buildInstalled(platform,main,options)
}else{
  await buildHosting()
}

async function buildHosting(){
  await rm('dist',{recursive:true,force:true})
  await mkdir('dist')
  await build({...options,outfile:'dist/tv.js'})
  for(const f of ['index.html','style.css','fabri-miss.webp','fabri-win.webp']) await copyFile(f,'dist/'+f)
  await mkdir('dist/cast')
  const receiver=(await readFile('index.html','utf8'))
    .replace('<head>', '<head><base href="/">')
    .replace('<div id="urn"><div id="drum"><div id="glass"></div></div></div>', '<div id="urn"><video id="player" playsinline preload="auto" poster="cast/rest.png" src="cast/mix.mp4"></video><img id="rest" src="cast/rest.png" alt=""></div>')
    .replace('<script defer src="./tv.js">', '<script defer src="https://www.gstatic.com/cast/sdk/libs/caf_receiver/v3/cast_receiver_framework.js"></script>\n<script defer src="./tv.js">')
    .replace('<body>', '<body data-cast>')
    .replace('Preparando el código…','Conectando con el anfitrión…')
  await writeFile('dist/cast/index.html',receiver)
  await copyFile(main+'res/drawable-nodpi/fabringo_welcome_logo.png','dist/logo.png')
  for(const f of ['urn_mix.wav','christmas.ogg']) await copyFile(main+'res/raw/'+f,'dist/'+f)
  for(const f of ['calls','results']) await cp(main+'assets/'+f,'dist/'+f,{recursive:true,filter:path=>!path.endsWith('.txt')})
  await buildCastMedia()
}
