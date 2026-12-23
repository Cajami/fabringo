const messages={
  check:'Verificando cartilla…',one:'¡Falta una bolita!',two:'¡Faltan dos bolitas!',
  three:'¡Faltan tres bolitas!',more:'Todavía faltan números',winner:'¡BINGO!'
}

const scanner=`<g transform="translate(131 118)">
  <rect x="-10" y="-42" width="157" height="189" rx="14" fill="#80dfff" stroke="white" stroke-width="4"/>
  <text x="71" y="-10" text-anchor="middle" fill="#171552" font-size="26" letter-spacing="6">BINGO</text>
  ${Array.from({length:25},(_,i)=>`<rect x="${i%5*28}" y="${Math.floor(i/5)*28}" width="25" height="25" rx="5" fill="white"/>`).join('')}</g>
  <path d="M76 94V47H123 M277 47H324V94 M76 245V292H123 M277 292H324V245" stroke="#ffdc63" fill="none" stroke-width="10" stroke-linecap="round"/>
  <rect class="beam" x="68" y="58" width="264" height="9" rx="5" fill="#56ffe1"/>`

export function inPattern(pattern,i){
  const x=i%5,y=Math.floor(i/5)
  if(pattern.startsWith('Column'))return pattern.slice(-1)==='BINGO'[x]
  return {Full:true,Corners:x%4===0&&y%4===0,Plus:x===2||y===2,Diamond:Math.abs(x-2)+Math.abs(y-2)<=2,
    O:x%4===0||y%4===0,H:x%4===0||y===2,X:x===y||x+y===4}[pattern]
}

function review({card,pattern},called){
  if(typeof card!=='string'||!/^\d{50}$/.test(card))return null
  const numbers=card.match(/../g).map(Number)
  if(new Set(numbers).size!==25||numbers.some((n,i)=>!(n===0&&i===12)&&Math.floor((n-1)/15)!==i%5))return null
  const missing=[]
  const cells=numbers.map((n,i)=>{
    const target=inPattern(pattern,i),marked=!n||called.includes(n)
    if(target&&!marked)missing.push(n)
    const classes=[marked?'marked':'open',target?'target':'',target&&pattern!=='Full'?'outline':'',n?'':'free'].join(' ')
    return `<span class="${classes}">${n||'★'}</span>`
  })
  const letters=[...'BINGO'].map(c=>`<b>${c}</b>`).join('')
  return {missing,html:`<div class="review-card">${letters}${cells.join('')}</div>`}
}

export function showNotice(node,s,called){
  const event=s.event
  node.hidden=!Object.prototype.hasOwnProperty.call(messages,event)
  if(node.hidden){node.replaceChildren();return}
  if(event==='check'){
    node.className='scan'
    node.innerHTML=`<svg aria-hidden="true" viewBox="0 0 400 370">${scanner}</svg><strong>${messages.check}</strong>`
    return
  }
  const won=event==='winner'
  // Earlier hosts send only the verdict. Never invent a card for those sessions.
  const result=review(s,called)
  const showCard=result&&(result.missing.length===0)===won
  const missing=showCard?result.missing:[]
  const title=missing.length>3?`¡Faltan ${missing.length} bolitas!`:missing.length?messages[['','one','two','three'][missing.length]]:messages[event]
  const detail=won?'¡Cartilla ganadora!':missing.length>4?'¡Seguimos jugando!':
    missing.map(n=>`<b>${'BINGO'[Math.floor((n-1)/15)]}${n}</b>`).join('')
  node.className=(won?'win':'miss')+(showCard?' review':' legacy')
  const confetti=won?Array.from({length:38},(_,i)=>
    `<i style="left:${(i*37)%100}%;animation-delay:-${i*.37}s;background:${['#ffce31','#ff7982','#6efcdf','#fff'][i%4]}"></i>`).join(''):''
  node.innerHTML=`${confetti}${showCard?result.html:''}
    <div class="verdict">
      <img src="./fabri-${won?'win':'miss'}.webp" alt="">
      <strong>${title}</strong><div class="pending">${detail}</div>
    </div>`
}
