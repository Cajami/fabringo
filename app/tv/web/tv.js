import {initializeApp} from 'firebase/app'
import {getAuth, signInAnonymously, connectAuthEmulator} from 'firebase/auth'
import {getDatabase, ref, set, onValue, onDisconnect, remove, serverTimestamp, connectDatabaseEmulator} from 'firebase/database'
import {showNotice,inPattern} from './notice.js'
import {pellets,glassRadius,pose} from './urn.js'
import QRCode from 'qrcode'

const $=id=>document.getElementById(id)
const casting=document.body.hasAttribute('data-cast')
const channel='urn:x-cast:com.cajami.fabringo.pair'
let receiver,senderId
const app=initializeApp(FIREBASE_OPTIONS)
const auth=getAuth(app), db=getDatabase(app)
if(DEMO){
  connectAuthEmulator(auth,'http://127.0.0.1:9099',{disableWarnings:true})
  connectDatabaseEmulator(db,'127.0.0.1',9000)
}
const palette=['#ff7d83','#4ce5cf','#ffe364','#74baff','#df96ff']
const letter=n=>'BINGO'[Math.floor((n-1)/15)]
function element(parent,tag,content,color){
  const el=document.createElement(tag)
  if(content!=null) el.textContent=content
  if(color) el.style.setProperty('--c',color)
  $(parent).append(el)
  return el
}
;[[-4,9,15],[15,31,7],[3,64,10],[13,84,18],[77,4,11],[89,32,15],[78,62,7],[87,79,14]].forEach(([x,y,w],i)=>{
  const el=element('decor','i',null,palette[(i+1)%5])
  el.dataset.n=[16,5,37,64,53,8,28,42][i]
  el.style.cssText+=';left:'+x+'%;top:'+y+'%;width:'+w+'vmin;height:'+w+'vmin;font-size:'+w*.29+'vmin;transform:rotate('+(i%2?-24:22)+'deg)'
})
for(let i=1;i<46;i++){
  const el=element('decor','s','✦')
  el.style.cssText='left:'+i*37%99+'%;top:'+i*23%97+'%;font-size:'+(i%4+1)*.62+'vmin;opacity:.55;text-decoration:none'
}
const orbs=casting?[]:pellets.map(({color,radius})=>{
  const el=element('glass','i',null,color)
  el.className='orb'
  el.style.width=el.style.height=100*radius/glassRadius+'%'
  return el
})
function renderPose(t){
  pose(t,deg=>$('drum').style.transform='rotate('+deg+'deg)',(i,x,y)=>{
    const scale=50/pellets[i].radius
    orbs[i].style.transform='translate('+(x*scale-50)+'%,'+(y*scale-50)+'%)'
  })
}
let frame
function mix(active){
  cancelAnimationFrame(frame)
  const animate=active&&!matchMedia('(prefers-reduced-motion: reduce)').matches
  $('stage').classList.toggle('mixing',animate)
  if(casting)return
  renderPose(0)
  if(!animate)return
  const start=performance.now()
  function step(now){
    const t=Math.max(0,Math.min(1,(now-start)/1350))
    renderPose(t)
    if(t<1)frame=requestAnimationFrame(step)
    else $('stage').classList.remove('mixing')
  }
  frame=requestAnimationFrame(step)
}
const titles={Full:'Cartón lleno',Corners:'Cuatro esquinas',Plus:'Más (+)',Diamond:'Diamante relleno',O:'Letra O',H:'Letra H',X:'Letra X'}
let layoutKey='',historyKey=null
const cells=[]
function buildBoard(s,columns){
  $('pattern').replaceChildren()
  for(let i=0;i<25;i++){
    const x=i%5,on=inPattern(s.pattern,i)
    element('pattern','i').className=on?'on':''
    if(!s.filtered||on&&i!==12) columns.add(x)
  }
  $('name').textContent=titles[s.pattern]??'Columna '+s.pattern.slice(-1)
  $('board').replaceChildren()
  for(let i=0;i<5;i++){
    element('board','b','BINGO'[i],palette[i]).className='letter'+(columns.has(i)?'':' out')
    for(let j=1;j<=15;j++){
      const n=i*15+j
      cells[n]=element('board','b',n)
      if(!columns.has(i))cells[n].className='out'
    }
  }
}
let columns
function draw(s){
  const called=s.called.match(/../g)?.map(Number)??[],last=called[called.length-1]
  const key=s.pattern+':'+s.filtered
  if(layoutKey!==key){
    columns=new Set()
    buildBoard(s,columns)
    layoutKey=key
    historyKey=null
  }
  if(historyKey!==s.called){
    historyKey=s.called
    $('count').textContent=called.length+' de '+columns.size*15
    const marked=new Set(called)
    for(let n=1;n<=75;n++){
      const cell=cells[n]
      if(cell.className==='out')continue
      const style=n===last?'last':marked.has(n)?'called':''
      if(cell.className!==style)cell.className=style
    }
    $('history').replaceChildren()
    for(const n of called.slice(-6,-1).reverse()) element('history','span',letter(n)+n,palette[Math.floor((n-1)/15)])
    $('ball').innerHTML=last?'<div><small>'+letter(last)+'</small>'+last+'</div>':''
  }
  const mixing=s.event==='mix'
  $('urn').hidden=!!last&&!mixing
  mix(mixing)
  $('ball').hidden=!$('urn').hidden
  $('ball').classList.toggle('reveal',s.event==='ball')
  $('status').textContent=mixing?'Mezclando…':s.event==='paused'?'En pausa':!last?'Todo listo':s.event==='check'?'Verificando cartilla…':'Última bola'
  showNotice($('notice'),s,called)
  return last
}

let ctx,room,unsub,timer,expiry,request,voice,music,musicBuffer,gain,position=0,epoch=0,revision=0
let musicAt=0, desiredVolume=0, pendingCall=null, musicLoading=false
const idleLimit=30*60*1000
function activity(report=false){
  const current=room
  if(!current?.linked)return
  clearTimeout(expiry)
  current.deadline=Date.now()+idleLimit
  expiry=setTimeout(checkIdle,idleLimit)
  if(report){
    set(ref(db,current.keyPath+'/activeAt'),serverTimestamp()).catch(()=>{
      if(room===current)end()
    })
  }
}
function checkIdle(){
  if(!room?.linked)return
  clearTimeout(expiry)
  const remaining=room.deadline-Date.now()
  if(remaining<=0)return end()
  expiry=setTimeout(checkIdle,remaining)
}
document.addEventListener('visibilitychange',()=>{
  if(INSTALLED){
    if(document.hidden){
      end('Pantalla en pausa')
      ctx?.suspend().catch(()=>{})
    }else{
      ctx?.resume().catch(()=>{})
      start()
    }
    return
  }
  if(!document.hidden)checkIdle()
})
async function decode(url,signal){
  if(INSTALLED&&(LG||url!=='urn_mix.wav')){
    url=(DEMO?'http://127.0.0.1:5000/':'https://fabringo-55657.web.app/')+url
  }
  const res=await fetch(url,{signal})
  if(!res.ok) throw Error('audio')
  return ctx.decodeAudioData(await res.arrayBuffer())
}
function prepareAudio(){
  ctx=new AudioContext(casting?{latencyHint:'playback'}:{})
  gain=ctx.createGain()
  gain.connect(ctx.destination)
  ctx.onstatechange=updateSound
  if(casting||INSTALLED)ctx.resume().catch(()=>{})
}
let speaking=false
function balanceMusic(){
  if(!gain)return
  const level=desiredVolume/100
  // Keep the loop running and leave headroom for the voice, even at 100% music.
  const target=speaking?Math.min(.12,level*.5):level
  const param=gain.gain
  if(!music)param.value=target
  else param.setTargetAtTime(target,ctx.currentTime,speaking ? .012 : .12)
}
function musicLevel(level){
  desiredVolume=level
  if(!ctx){
    if(!level)return
    prepareAudio()
  }
  balanceMusic()
  if(level&&!musicBuffer&&!musicLoading){
    musicLoading=true
    decode('christmas.ogg').then(track=>{
      musicBuffer=track
      musicLevel(desiredVolume)
    }).catch(()=>console.warn('Música no disponible')).finally(()=>{musicLoading=false})
  }
  if(!level&&music){
    position=(ctx.currentTime-musicAt)%music.buffer.duration
    music.stop()
    music=null
  }
  if(level&&!music&&musicBuffer&&ctx.state==="running"){
    music=ctx.createBufferSource()
    music.buffer=musicBuffer
    music.loop=true
    music.connect(gain)
    musicAt=ctx.currentTime-position
    music.start(0,position)
  }
}
function stopVoice(){
  request?.abort()
  speaking=false
  voice?.stop()
  voice=null
  pendingCall=null
}
// Reuse one media element. Older Cast devices can keep the decoder
// allocated to the first video even after it has ended.
function castClip(url,signal,muted,rev){
  const video=url==='cast/mix.mp4'
  const media=$('player')
  const source=video?url:'cast/'+url.slice(0,-4)+'.m4a'
  const start=performance.now()
  let playing=0,waits=0
  return new Promise((resolve,reject)=>{
    const timeout=setTimeout(()=>finish(5),4000)
    let videoFrame,paintFrame,revealTimer,priming=false
    function clearReveal(){
      priming=false
      clearTimeout(revealTimer)
      cancelAnimationFrame(paintFrame)
      if(videoFrame!=null)media.cancelVideoFrameCallback?.(videoFrame)
      videoFrame=null
      media.classList.remove('priming')
    }
    function reveal(){
      if(!priming)return
      clearReveal()
      media.classList.add('running')
    }
    function showMix(){
      // Keep the opaque still over the decoder until a frame reaches the compositor.
      priming=true
      media.classList.add('priming')
      // Some Cast receivers lack video callbacks or suppress them under an overlay.
      revealTimer=setTimeout(reveal,200)
      if(media.requestVideoFrameCallback){
        videoFrame=media.requestVideoFrameCallback(()=>{
          videoFrame=null
          if(priming)paintFrame=requestAnimationFrame(reveal)
        })
      }
    }
    function finish(failure=0){
      clearTimeout(timeout)
      clearReveal()
      const error=media.error?.code||failure
      const quality=video&&media.getVideoPlaybackQuality?.()
      media.classList.remove('running')
      media.onended=media.onerror=media.onwaiting=media.onplaying=null
      signal.removeEventListener('abort',cancel)
      if(!signal.aborted){
        const stats={type:'playback',video:Number(video),waits,error,
          startupMs:playing?Math.round(playing-start):-1,
          elapsedMs:Math.round(performance.now()-start),durationMs:Math.round(media.duration*1000)||0,
          frames:quality?quality.totalVideoFrames:-1,
          dropped:quality?quality.droppedVideoFrames:-1}
        try{receiver.sendCustomMessage(channel,senderId,stats)}catch{}
      }
      if(error||signal.aborted)media.pause()
      // Reuse the same decoder and prepare the next mix while the board is idle.
      if(!video&&!error&&!signal.aborted){
        media.src='cast/mix.mp4'
        media.load()
      }
      if(error&&!signal.aborted)reject(Error('media'))
      else resolve()
    }
    function cancel(){
      media.pause()
      finish()
    }
    signal.addEventListener('abort',cancel,{once:true})
    media.onended=()=>finish()
    media.onerror=()=>finish(4)
    media.onplaying=()=>{
      clearTimeout(timeout)
      if(playing)return
      playing=performance.now()
      if(video){
        showMix()
        try{receiver.sendCustomMessage(channel,senderId,{type:'mixStarted',rev})}catch{}
      }
    }
    media.onwaiting=()=>{if(playing)waits++}
    media.muted=video&&muted
    if(media.getAttribute('src')!==source){
      media.src=source
      media.load()
    }else if(media.currentTime)media.currentTime=0
    media.play().catch(()=>{
      if(!signal.aborted&&media.onended)finish(6)
    })
  })
}
// Changing the Cast player's source can block rendering. Give the number or result
// a paint opportunity first, even when the previous video is already cached.
function presentAnnouncement(signal){
  return new Promise(resolve=>{
    let frame
    function done(){
      clearTimeout(limit)
      cancelAnimationFrame(frame)
      signal.removeEventListener('abort',done)
      resolve()
    }
    // Suspended WebViews may stop issuing animation frames.
    const limit=setTimeout(done,500)
    signal.addEventListener('abort',done,{once:true})
    frame=requestAnimationFrame(()=>{frame=requestAnimationFrame(done)})
  })
}
async function playVoice(url,state){
  const controller=new AbortController()
  request=controller
  speaking=state.event!=='mix'
  balanceMusic()
  try{
    await playClip(url,state,controller)
  }finally{
    if(request===controller){
      speaking=false
      balanceMusic()
    }
  }
}
async function playClip(url,state,controller){
  if(casting){
    if(state.event!=='mix')await presentAnnouncement(controller.signal)
    if(controller.signal.aborted)return
    return castClip(url,controller.signal,!state.urn,state.rev)
  }
  const buffer=await decode(url,controller.signal)
  if(controller.signal.aborted)return
  voice=ctx.createBufferSource()
  voice.buffer=buffer
  voice.connect(ctx.destination)
  await new Promise(resolve=>{voice.onended=resolve;voice.start()})
}
async function receive(s){
  if(!s||s.rev<=revision) return
  const current=room
  revision=s.rev
  activity()
  $('game').hidden=false
  $('welcome').hidden=true
  if(!$('game').contains(sound)){
    $('game').append(sound)
    if(!sound.hidden)sound.focus()
  }
  // Opening or cancelling the scanner preserves the call. A result replaces it.
  if(!pendingCall||!['check','sync'].includes(s.event))stopVoice()
  if(s.event!=='sample')$('waiting').hidden=s.event!=='waiting'
  const last=draw(s)
  const volume=last?s.music:0
  musicLevel(s.event==='winner'?0:volume)
  if(s.event==='waiting')position=0
  const n=s.event==='sample'?5:last
  let url
  const calling=s.event==='ball'||s.event==='sample'
  if(calling) url='calls/'+s.voice+'/'+String(n).padStart(2,'0')+'.ogg'
  if(s.event==='mix'){
    if(casting)url='cast/mix.mp4'
    else if(s.urn)url='urn_mix.wav'
  }
  if(['one','two','three','more','winner'].includes(s.event)) url='results/'+s.event+'.ogg'
  try{
    if(pendingCall){
      await pendingCall
      if(room!==current||revision!==s.rev)return
    }
    if(url&&(casting||ctx.state==='running')){
      const playback=playVoice(url,s)
      if(calling)pendingCall=playback
      try{await playback}
      finally{if(pendingCall===playback)pendingCall=null}
      if(room===current)activity(true)
    }
    if(room===current&&revision===s.rev){
      if(s.event==='winner')musicLevel(volume)
      // A newer scan may reach Firebase before the previous ack arrives.
      // The host times out if the latest revision remains unconfirmed.
      await set(ref(db,current.keyPath+'/ack'),s.rev).catch(error=>{
        if(error.code!=='PERMISSION_DENIED')throw error
      })
    }
  }catch{
    if(room===current&&revision===s.rev) end('No se pudo reproducir el audio. Vuelve a vincular la pantalla.')
  }
}
function end(message){
  mix(false)
  epoch++
  clearInterval(timer)
  clearTimeout(expiry)
  unsub?.()
  unsub=null
  const old=room
  room=null
  if(old) remove(old.node).catch(()=>{}).then(()=>onDisconnect(old.node).cancel()).catch(()=>{})
  revision=0
  stopVoice()
  if(gain)musicLevel(0)
  position=0
  $('game').hidden=true
  showNotice($('notice'),{})
  $('welcome').hidden=false
  $('welcome').className=''
  document.querySelector('.ticket').hidden=true
  document.querySelector('.hero').append(sound)
  $('code').textContent=''
  clearTimeout(connectTimeout)
  if(casting){
    $('hint').textContent=message||'Transmisión finalizada'
    receiver?.stop()
    return
  }
  if(!message)return start()
  $('hint').textContent=message
  $('hint').className=''
  $('start').hidden=false
  $('start').focus()
}
let connectTimeout
const sound=$('sound')
function updateSound(){
  sound.hidden=casting||ctx.state==='running'
  if(!sound.hidden&&$('start').hidden)sound.focus()
  musicLevel(desiredVolume)
}
sound.onclick=async()=>{
  sound.disabled=true
  activity(true)
  try{await ctx.resume()}catch{sound.textContent='Reintentar sonido'}
  finally{sound.disabled=false;updateSound()}
}
const alphabet='ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
async function showInvitation(code){
  await QRCode.toCanvas($('qr'),'FABRINGO-TV:'+code,{width:512,margin:4,color:{dark:'#101846'}})
  $('qr').removeAttribute('style')
  $('code').textContent=code.match(/.{4}/g).join(' ')
  $('welcome').className='pair'
  $('hint').textContent='En Fabringo, entra en Anfitrión y pulsa «Comenzar el bingo». Luego elige TV y escanea el código de esta pantalla.'
  document.querySelector('.ticket').hidden=false
}
async function start(){
  const attempt=++epoch
  $('start').hidden=true
  $('hint').className='busy'
  $('hint').textContent=casting?'Conectando con el anfitrión…':'Preparando el código…'
  connectTimeout=setTimeout(()=>end('La conexión tarda demasiado. Comprueba internet.'),casting?45000:20000)
  try{
    if(!casting&&!ctx){
      prepareAudio()
      updateSound()
    }
    await auth.authStateReady()
    const user=auth.currentUser??(await signInAnonymously(auth)).user
    if(epoch!==attempt)return
    const code=Array.from(crypto.getRandomValues(new Uint8Array(8)),v=>alphabet[v%32]).join('')
    const keyPath='tv1/'+code, node=ref(db,keyPath)
    room={node,keyPath}
    const deadline=Date.now()+300000
    await set(node,{display:user.uid,created:serverTimestamp()})
    if(epoch!==attempt)return
    await onDisconnect(node).remove()
    if(epoch!==attempt)return
    if(casting){
      room.invitation={code}
      receiver.sendCustomMessage(channel,senderId,room.invitation)
    }
    else await showInvitation(code)
    if(epoch!==attempt)return
    if(!casting){
      clearTimeout(connectTimeout)
      $('hint').className=''
    }
    function tick(){
      const left=Math.ceil((deadline-Date.now())/1000)
      if(left<=0)return end()
      $('timer').textContent='Se renueva en '+Math.floor(left/60)+':'+String(left%60).padStart(2,'0')
    }
    $('timer').className=''
    tick()
    timer=setInterval(tick,1000)
    unsub=onValue(node,snap=>{
      if(epoch!==attempt)return
      const data=snap.val()
      if(!data)return end()
      if(data.host){
        clearTimeout(connectTimeout)
        if(!room.linked){
          room.linked=true
          room.invitation=null
          activity(true)
        }
        clearInterval(timer)
        $('timer').className='busy'
        $('timer').textContent='Conectando con el anfitrión…'
        if(data.state)receive(data.state)
      }
    },()=>{if(epoch===attempt)end(revision?undefined:'Se cerró el enlace con el móvil.')})
  }catch{
    if(epoch===attempt)end('No se pudo iniciar el visor. Comprueba internet y la compatibilidad de audio del navegador.')
  }
}
$('start').onclick=start
$('exit').onclick=()=>end()
addEventListener('keydown',e=>{
  if(!sound.hidden&&$('start').hidden&&['Enter','OK','Select',' '].includes(e.key)&&document.activeElement!==$('exit')){
    e.preventDefault()
    sound.click()
  }
})
onValue(ref(db,'.info/connected'),s=>{if(!s.val()&&room)end('Se perdió la conexión. Vuelve a vincular la pantalla.')})
function launchReceiver(){
  const framework=window.cast?.framework
  if(!framework){
    $('hint').textContent='Abre esta pantalla desde el botón Chromecast de Fabringo.'
    return
  }
  receiver=framework.CastReceiverContext.getInstance()
  $('exit').hidden=true
  const options=new framework.CastReceiverOptions()
  options.disableIdleTimeout=true
  options.customNamespaces={[channel]:framework.system.MessageType.JSON}
  receiver.addCustomMessageListener(channel,event=>{
    if(!event.senderId||event.data?.type!=='pair')return
    if(senderId){
      if(senderId===event.senderId&&room?.invitation)receiver.sendCustomMessage(channel,senderId,room.invitation)
      return
    }
    senderId=event.senderId
    clearTimeout(connectTimeout)
    start()
  })
  receiver.addEventListener(framework.system.EventType.SENDER_DISCONNECTED,event=>{
    if(event.senderId===senderId)end()
  })
  connectTimeout=setTimeout(()=>end(),30000)
  receiver.start(options)
}
if(INSTALLED){
  window.receiverReady=true
  $('exit').hidden=true
  if(!document.hidden)start()
}else if(casting)launchReceiver()
else start()
