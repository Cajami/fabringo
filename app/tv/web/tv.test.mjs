import {test} from 'node:test'
import assert from 'node:assert/strict'
import {chromium} from 'playwright-core'
import {initializeApp,deleteApp} from 'firebase/app'
import {getAuth,connectAuthEmulator,signInAnonymously,deleteUser} from 'firebase/auth'
import {getDatabase,connectDatabaseEmulator,set,ref,onValue,remove,serverTimestamp,goOffline} from 'firebase/database'
import {readFile} from 'node:fs/promises'
const live=process.env.TV_SMOKE==='live'
const card='02173248650520375169082300557011264157731429446075'
const xCalls=['02','65','20','57','14','75','26','51']
async function trackMusic(page){
  await page.addInitScript(()=>{
    const create=AudioContext.prototype.createGain
    AudioContext.prototype.createGain=function(){
      const node=create.call(this)
      window.musicGain=node.gain
      return node
    }
  })
}
const options=live?JSON.parse((await readFile('work/firebase-config.local.json','utf8')).replace(/^\uFEFF/,'')):
  {apiKey:'demo-only',projectId:'demo-fabringo',appId:'demo',databaseURL:'https://demo-fabringo.firebaseio.com'}
const site=live?'https://fabringo-55657.web.app/':'http://127.0.0.1:5000/'
async function checkBrand(page){
  assert.equal(await page.title(),'Fabringo TV')
  const logos=page.locator('#welcome img.logo, header img, #waiting img')
  assert.equal(await logos.count(),3)
  const url=new URL(await logos.first().getAttribute('src'),site)
  assert.equal(url.pathname,'/logo.png')
  assert.ok(await logos.evaluateAll((images,src)=>images.every(img=>
    img.src===src&&img.alt==='Fabringo TV'&&img.naturalWidth>0),url.href))
  const logo=await page.request.get(url.href)
  assert.ok((await logo.body()).equals(await readFile(new URL('../brand/logo.png',import.meta.url))))
  const icon=await page.request.get(await page.locator('link[rel=icon]').evaluate(el=>el.href))
  assert.equal(icon.headers()['content-type'],'image/png')
}
test('Receptor instalado: compatibilidad, QR, audio y salida al segundo plano',{skip:live,timeout:60000},async t=>{
  const browser=await chromium.launch({args:['--mute-audio','--autoplay-policy=no-user-gesture-required']})
  t.after(()=>browser.close())
  const page=await browser.newPage()
  const local=new URL('./installed/index.html',import.meta.url).href
  const old=await browser.newPage()
  await old.addInitScript(()=>{window.AudioContext=undefined})
  await old.goto(local)
  assert.match(await old.innerText('#hint'),/Actualiza/)
  await old.close()
  await page.goto(local)
  await page.waitForSelector('#code:visible',{timeout:20000})
  const code=(await page.innerText('#code')).replaceAll(' ','')
  const app=initializeApp(options,'installed')
  t.after(()=>deleteApp(app))
  const auth=getAuth(app),db=getDatabase(app)
  connectAuthEmulator(auth,'http://127.0.0.1:9099',{disableWarnings:true})
  connectDatabaseEmulator(db,'127.0.0.1',9000)
  const {user}=await signInAnonymously(auth)
  const path='tv1/'+code
  await set(ref(db,path+'/host'),user.uid)
  const ack=new Promise((resolve,reject)=>{
    const stop=onValue(ref(db,path+'/ack'),s=>{if(s.val()===1)resolve()},reject)
    t.after(stop)
  })
  await set(ref(db,path+'/state'),{rev:1,called:'03',pattern:'Full',urn:true,filtered:false,music:0,voice:'female',event:'ball',time:serverTimestamp()})
  await Promise.race([ack,page.waitForTimeout(12000).then(()=>assert.fail('El receptor no confirmó el canto'))])
  assert.ok(await page.isVisible('#game'))
  assert.ok(await page.isHidden('#exit'))
  await page.evaluate(()=>{
    Object.defineProperty(document,'hidden',{configurable:true,value:true})
    document.dispatchEvent(new Event('visibilitychange'))
  })
  assert.ok(await page.isHidden('#game'))
  await page.evaluate(()=>{
    delete document.hidden
    document.dispatchEvent(new Event('visibilitychange'))
  })
  await page.waitForSelector('#code:visible')
  assert.notEqual((await page.innerText('#code')).replaceAll(' ',''),code)
})
test('Cast simulado entrega una sola invitación privada y usa el tablero con audio',{timeout:150000},async t=>{
  // Isolate the receiver. Headless Chrome on Windows can hang on graceful
  // shutdown after repeated video/audio source changes with Web Audio active.
  const server=await chromium.launchServer({channel:'chrome',args:['--mute-audio','--autoplay-policy=no-user-gesture-required']})
  t.after(async()=>{
    const process=server.process()
    await Promise.race([server.kill(),new Promise(resolve=>setTimeout(resolve,5000))])
    assert.ok(process.exitCode!==null || process.signalCode!==null,'Chrome de Cast sigue abierto')
  })
  const browser=await chromium.connect(server.wsEndpoint())
  const page=await browser.newPage()
  await trackMusic(page)
  const cdp=await page.context().newCDPSession(page)
  await cdp.send('Emulation.setCPUThrottlingRate',{rate:4})
  const downloads=[]
  page.on('request',request=>downloads.push(new URL(request.url()).pathname))
  await page.route('https://www.gstatic.com/cast/sdk/libs/caf_receiver/v3/cast_receiver_framework.js',route=>route.fulfill({
    contentType:'application/javascript',body:`
    window.invites=[]
    window.cast={framework:{
      system:{MessageType:{JSON:'JSON'},EventType:{SENDER_DISCONNECTED:'disconnect'}},
      CastReceiverOptions:class{},
      CastReceiverContext:{getInstance:()=>({
        addCustomMessageListener(channel,callback){window.channel=channel;window.pair=callback},
        addEventListener(type,callback){window.disconnect=callback},
        sendCustomMessage(channel,sender,data){window.invites.push({channel,sender,data})},
        start(opts){
          if(!opts.disableIdleTimeout||opts.customNamespaces[window.channel]!=='JSON')throw Error('options')
          window.pair({senderId:'first',data:{type:'pair'}})
          window.pair({senderId:'other',data:{type:'pair'}})
        },
        stop(){window.stopped=true}
      })}
    }}`
  }))
  await page.goto(site+'cast/')
  await checkBrand(page)
  await page.waitForFunction(()=>window.invites?.length)
  const invitations=await page.evaluate(()=>window.invites)
  assert.equal(invitations.length,1)
  const [{channel,sender,data}]=invitations
  assert.equal(channel,'urn:x-cast:com.cajami.fabringo.pair')
  assert.equal(sender,'first')
  assert.equal(await page.isVisible('#qr'),false)
  assert.equal(await page.isVisible('#sound'),false)
  const app=initializeApp(options,'sender')
  const auth=getAuth(app),db=getDatabase(app)
  if(!live){
    connectAuthEmulator(auth,'http://127.0.0.1:9099',{disableWarnings:true})
    connectDatabaseEmulator(db,'127.0.0.1',9000)
  }
  const {user}=await signInAnonymously(auth)
  const path='tv1/'+data.code
  t.after(async()=>{
    goOffline(db)
    try{await deleteUser(user)}finally{await deleteApp(app)}
  })
  await set(ref(db,path+'/host'),user.uid)
  const initial={called:'',pattern:'Full',urn:true,filtered:false,music:0,voice:'female',time:serverTimestamp()}
  let ack=0
  const un=onValue(ref(db,path+'/ack'),s=>{ack=s.val()||0},()=>{})
  t.after(un)
  async function waitForAck(rev){
    for(let i=0;i<150&&ack!==rev;i++)await page.waitForTimeout(100)
    assert.equal(ack,rev)
  }
  await set(ref(db,path+'/state'),{...initial,rev:1,event:'sync'})
  await waitForAck(1)
  await page.evaluate(()=>{
    window.originalCell=document.querySelector('#board b')
    window.ballFrames=[]
    window.resultFrames=[]
    const player=document.querySelector('#player')
    const firstFrame=player.requestVideoFrameCallback.bind(player)
    player.requestVideoFrameCallback=callback=>{
      window.coveredAtStart=player.classList.contains('priming') &&
        getComputedStyle(player).visibility==='visible' &&
        getComputedStyle(document.querySelector('#rest')).visibility==='visible'
      return firstFrame(callback)
    }
    let presented=null,result=null
    function sample(){
      const ball=document.querySelector('#ball')
      const notice=document.querySelector('#notice')
      result=notice.offsetWidth ? notice.querySelector('strong')?.textContent : null
      const marked=document.querySelector('#board .last')
      presented=ball.offsetWidth && !document.querySelector('#rest').offsetWidth && marked &&
        ball.innerText.trim().endsWith(marked.innerText) ? marked.innerText : null
      requestAnimationFrame(sample)
    }
    requestAnimationFrame(sample)
    const load=HTMLMediaElement.prototype.load
    HTMLMediaElement.prototype.load=function(){
      if(this.src.includes('/cast/calls/'))window.ballFrames.push(presented)
      if(this.src.includes('/cast/results/'))window.resultFrames.push(result)
      return load.call(this)
    }
    const play=HTMLMediaElement.prototype.play
    HTMLMediaElement.prototype.play=function(){
      if(this!==document.querySelector('#player'))throw Error('Cast requiere un reproductor único')
      return play.call(this)
    }
  })
  const start=Date.now()
  await set(ref(db,path+'/state'),{...initial,rev:2,event:'mix'})
  await page.waitForSelector('.mixing #player.running')
  assert.equal(await page.evaluate(()=>window.coveredAtStart),true)
  assert.equal(await page.isVisible('#rest'),false)
  await waitForAck(2)
  assert.equal(await page.isVisible('#rest'),true)
  assert.equal(await page.isVisible('#player'),false)
  assert.ok(Date.now()-start>=1300)
  await set(ref(db,path+'/state'),{...initial,rev:3,called:'05',event:'ball'})
  await waitForAck(3)
  assert.deepEqual(await page.evaluate(()=>window.ballFrames),['5'])
  const events=await page.evaluate(()=>window.invites.slice(1).map(m=>m.data))
  assert.deepEqual(events[0],{type:'mixStarted',rev:2})
  const stats=events.filter(m=>m.type==='playback')
  assert.equal(stats.length,2)
  assert.equal(stats[0].video,1)
  assert.ok(stats[0].frames>10)
  assert.equal(stats[1].video,0)
  for(const clip of stats){
    assert.equal(clip.error,0)
    assert.ok(clip.startupMs>=0 && clip.elapsedMs>=clip.durationMs-150)
  }
  console.log('Cast simulado',stats)
  assert.ok(await page.evaluate(()=>window.originalCell===document.querySelector('#board b')))
  assert.equal(downloads.includes('/christmas.ogg'),false)
  assert.ok(downloads.includes('/cast/mix.mp4'))
  assert.ok(downloads.includes('/cast/calls/female/05.m4a'))
  assert.equal(downloads.includes('/urn_mix.wav'),false)
  assert.equal(await page.getAttribute('#player','src'),'cast/mix.mp4')
  // Older receivers have no frame callback. The cover must still lift.
  await page.evaluate(()=>{document.querySelector('#player').requestVideoFrameCallback=undefined})
  await set(ref(db,path+'/state'),{...initial,rev:4,event:'mix',called:'05',music:12,urn:false})
  await page.waitForSelector('.mixing #player.running')
  assert.equal(await page.isVisible('#rest'),false)
  await waitForAck(4)
  assert.ok(await page.evaluate(()=>document.querySelector('#player').muted))
  assert.equal(await page.isVisible('#rest'),true)
  assert.deepEqual(await page.evaluate(()=>window.invites.filter(m=>m.data.type==='mixStarted').map(m=>m.data.rev)),[2,4])
  await set(ref(db,path+'/state'),{...initial,rev:5,event:'ball',called:'0508',music:12})
  await page.waitForFunction(()=>Math.abs(window.musicGain.value-.06)<.001,null,{timeout:5000})
  await waitForAck(5)
  await page.waitForFunction(()=>Math.abs(window.musicGain.value-.12)<.001,null,{timeout:3000})
  assert.deepEqual(await page.evaluate(()=>window.ballFrames),['5','8'])
  assert.equal(await page.evaluate(()=>document.querySelector('#player').muted),false)
  assert.equal(await page.evaluate(()=>window.invites.at(-1).data.error),0)
  assert.match(await page.innerText('#ball'),/B\s*8/)
  let rev=5
  const results={one:'¡Falta una bolita!',two:'¡Faltan dos bolitas!',three:'¡Faltan tres bolitas!',more:'Todavía faltan números',winner:'¡BINGO!'}
  for(const [event,title] of Object.entries(results)){
    const count={one:1,two:2,three:3,more:5,winner:0}[event]
    const data=event==='one'?{called:'0508'}:{pattern:'X',card,called:xCalls.slice(0,8-count).join('')}
    await set(ref(db,path+'/state'),{...initial,rev:++rev,event,...data,music:12})
    await waitForAck(rev)
    assert.equal(await page.evaluate(()=>window.resultFrames.at(-1)),count===5?'¡Faltan 5 bolitas!':title)
    assert.equal(await page.locator('.review-card span').count(),event==='one'?0:25)
    if(count===5)assert.equal(await page.innerText('.pending'),'¡Seguimos jugando!')
    assert.ok(downloads.includes('/cast/results/'+event+'.m4a'))
    const clip=await page.evaluate(()=>window.invites.at(-1).data)
    console.log('Resultado Cast',event,clip.durationMs,clip.waits,clip.error)
    assert.equal(clip.type,'playback')
    assert.equal(clip.error,0)
    assert.ok(clip.durationMs>0 && clip.elapsedMs>=clip.durationMs-150)
  }
  await page.evaluate(()=>window.disconnect({senderId:'other'}))
  assert.equal(await page.isVisible('#game'),true)
  un()
  await page.evaluate(()=>window.disconnect({senderId:'first'}))
  assert.equal(await page.evaluate(()=>window.stopped),true)
})
test('TV con anfitrión, canto, verificación y desvinculación',{timeout:90000},async t=>{
  const app=initializeApp(options)
  const auth=getAuth(app), db=getDatabase(app)
  if(!live){
    connectAuthEmulator(auth,'http://127.0.0.1:9099',{disableWarnings:true})
    connectDatabaseEmulator(db,'127.0.0.1',9000)
  }
  t.after(()=>deleteApp(app))
  const browser=await chromium.launch({args:['--mute-audio','--autoplay-policy=document-user-activation-required']})
  t.after(()=>browser.close())
  const page=await browser.newPage({viewport:{width:1366,height:768}})
  await trackMusic(page)
  page.on('pageerror',e=>console.log('Browser error',e.name))
  await page.goto(live?'https://fabringo-55657.web.app/':'http://127.0.0.1:5000/')
  await checkBrand(page)
  await page.screenshot({path:'work/tv-start.png'})

  await page.waitForSelector('#code:visible',{timeout:20000}).catch(async e=>{console.log(await page.innerText('#hint'));throw e})
  assert.match(await page.innerText('#timer'),/Se renueva en [45]:\d\d/)
  if(!live){
    const previous=await page.innerText('#code')
    await page.evaluate(()=>{const now=Date.now;Date.now=()=>now()+301000})
    await page.waitForFunction(old=>document.querySelector('#code').textContent&&document.querySelector('#code').textContent!==old,previous)
    assert.match(await page.innerText('#timer'),/Se renueva en [45]:\d\d/)
  }
  if(!live){
    assert.ok(await page.isVisible('#sound'))
    await page.screenshot({path:'work/tv-audio.png'})
    await page.setViewportSize({width:360,height:640})
    assert.ok(await page.evaluate(()=>document.querySelector('#timer').getBoundingClientRect().bottom<=innerHeight))
    await page.setViewportSize({width:1366,height:768})
  }
  if(await page.isVisible('#sound')){
    await page.keyboard.press('Enter')
    await page.waitForSelector('#sound',{state:'hidden',timeout:3000})
  }
  const code=(await page.innerText('#code')).replaceAll(' ','')
  assert.match(code,/^[A-HJ-NP-Z2-9]{8}$/)
  assert.match(await page.innerText('#code'),/^\w{4} \w{4}$/)
  if(!live)await page.screenshot({path:'work/tv-link.png'})
  const {user}=await signInAnonymously(auth)
  const path='tv1/'+code
  await set(ref(db,path+'/host'),user.uid)
  const initial={rev:1,called:'031543625531',pattern:'Full',urn:true,filtered:false,music:14,voice:'female',event:'sync',time:serverTimestamp()}
  let ack=0
  const un=onValue(ref(db,path+'/ack'),s=>{ack=s.val()||0},()=>{ack=0})
  t.after(un)
  async function send(rev,event,called=initial.called,extra={}){
    await set(ref(db,path+'/state'),{...initial,rev,event,called,...extra})
    for(let i=0;i<140&&ack!==rev;i++)await page.waitForTimeout(100)
    assert.equal(ack,rev,event)
  }
  await send(1,'sync')
  assert.equal(await page.locator('#board b').count(),80)
  await page.screenshot({path:'work/tv-board.png'})
  const mixing=send(2,'mix')
  await page.waitForSelector('.mixing #glass',{timeout:5000})
  assert.equal(await page.locator('.orb').count(),20)
  const trajectory=page.evaluate(()=>new Promise(resolve=>{
    const points=[]
    const ball=document.querySelectorAll('.orb')[19]
    function sample(){
      if(!document.querySelector('.mixing'))return resolve(points)
      const m=new DOMMatrix(getComputedStyle(ball).transform)
      points.push([m.m41,m.m42])
      requestAnimationFrame(sample)
    }
    sample()
  }))
  await page.waitForTimeout(570)
  await page.screenshot({path:'work/tv-mix.png'})
  const points=await trajectory
  for(const axis of [0,1]){
    const positions=points.map(point=>point[axis])
    assert.ok(Math.max(...positions)-Math.min(...positions)>100)
  }
  await mixing
  // Observe the actual Web Audio sources, including any premature stop.
  await page.evaluate(()=>{
    window.playbacks=[]
    const start=AudioBufferSourceNode.prototype.start
    AudioBufferSourceNode.prototype.start=function(...args){
      if(this.loop){
        window.musicPlaying=true
        this.addEventListener('ended',()=>{window.musicPlaying=false})
      }
      if(!this.loop){
        const item={duration:this.buffer.duration,start:this.context.currentTime}
        window.playbacks.push(item)
        this.addEventListener('ended',()=>{item.end=this.context.currentTime})
      }
      return start.apply(this,args)
    }
  })
  const called=initial.called+'05'
  await set(ref(db,path+'/state'),{...initial,rev:3,event:'ball',called})
  await page.waitForFunction(()=>window.playbacks.length===1)
  assert.match(await page.innerText('#ball'),/B\s*5/)
  await set(ref(db,path+'/state'),{...initial,rev:4,event:'check',called})
  await page.waitForSelector('#notice .beam')
  await page.waitForFunction(()=>Math.abs(window.musicGain.value-.07)<.001,null,{timeout:2500})
  assert.equal(await page.evaluate(()=>window.playbacks[0].end),undefined)
  assert.equal(ack,2)
  await page.screenshot({path:'work/tv-scan.png'})
  const result=send(5,'two',called+xCalls.slice(0,6).join(''),{card,pattern:'X'})
  await page.waitForSelector('#notice .review-card')
  await result
  await page.waitForFunction(()=>Math.abs(window.musicGain.value-.14)<.001,null,{timeout:3000})
  const [call,review]=await page.evaluate(()=>window.playbacks)
  assert.ok(call.end-call.start<call.duration-.1)
  assert.ok(review.start<call.start+call.duration)
  assert.equal(await page.locator('.review-card .outline').count(),9)
  assert.deepEqual(await page.locator('.review-card .open.target').allTextContents(),['51','26'])
  assert.deepEqual(await page.locator('.pending b').allTextContents(),['G51','I26'])
  await page.screenshot({path:'work/tv-miss.png'})
  await send(6,'check',initial.called+'05')
  await send(7,'winner',called+xCalls.join(''),{card,pattern:'X'})
  await page.waitForSelector('#notice.win .review-card')
  assert.equal(await page.locator('.review-card .marked.target').count(),9)
  assert.equal(await page.locator('.review-card .open.target').count(),0)
  await page.screenshot({path:'work/tv-win.png'})
  assert.match(await page.innerText('#notice'),/BINGO/)
  await send(8,'waiting','')
  await page.waitForSelector('#waiting')
  assert.equal(await page.isVisible('#notice'),false)
  assert.equal(await page.locator('#history span').count(),0)
  await send(9,'sync','')
  assert.equal(await page.isVisible('#waiting'),false)
  assert.equal(await page.innerText('#count'),'0 de 75')
  await send(10,'ball','08')
  assert.match(await page.innerText('#ball'),/B\s*8/)
  if(!live){
    // Simulate a TV browser waking with delayed timers without waiting half an hour.
    async function advance(minutes){
      await page.evaluate(minutes=>{
        const now=Date.now
        Date.now=()=>now()+minutes*60000
        document.dispatchEvent(new Event('visibilitychange'))
      },minutes)
    }
    await send(11,'waiting','')
    await advance(29)
    assert.equal(await page.isVisible('#waiting'),true)
    await send(12,'sync','08')
    await page.waitForFunction(()=>window.musicPlaying)
    await advance(29)
    assert.equal(await page.isVisible('#game'),true,'new round resets idle time')
    // The background loop is still running and must not extend the link.
    await advance(1)
    await page.waitForSelector('#code:visible',{timeout:6000})
    for(let i=0;i<30&&ack!==0;i++)await page.waitForTimeout(100)
    assert.equal(ack,0)
  }else{
    await remove(ref(db,path))
  }
  un()
  await page.waitForSelector('#code:visible',{timeout:6000})
  assert.notEqual((await page.innerText('#code')).replaceAll(' ',''),code)
  await deleteUser(user)
})
