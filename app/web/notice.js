const messages={
  check:'Verificando cartilla…',one:'¡Falta una bolita!',two:'¡Faltan dos bolitas!',
  three:'¡Faltan tres bolitas!',more:'Todavía faltan números',winner:'¡BINGO!'
}

// Decorative ticket only. The host keeps the real card and its QR.
function ticket(won,scan){
  const cells=Array.from({length:25},(_,i)=>{
    const x=i%5*28,y=Math.floor(i/5)*28
    const marked=won||(!scan&&![0,4,7,11,18,22,24].includes(i))
    return `<rect x="${x}" y="${y}" width="25" height="25" rx="5" fill="${won?'#fff4ae':'white'}"/>
      ${marked?`<circle cx="${x+12.5}" cy="${y+12.5}" r="9" fill="${won?'#ed8414':'#3979e8'}"/>`:''}`
  }).join('')
  return `<rect x="-10" y="-42" width="157" height="189" rx="14" fill="${won?'#ffcd37':'#80dfff'}" stroke="white" stroke-width="4"/>
    <text x="71" y="-10" text-anchor="middle" fill="#171552" font-size="26" letter-spacing="6">BINGO</text>${cells}`
}
const scanner=`<g transform="translate(131 118)">${ticket(false,true)}</g>
  <path d="M76 94V47H123 M277 47H324V94 M76 245V292H123 M277 292H324V245" stroke="#ffdc63" fill="none" stroke-width="10" stroke-linecap="round"/>
  <rect class="beam" x="68" y="58" width="264" height="9" rx="5" fill="#56ffe1"/>`

function mascot(won){
  const eye=`<ellipse rx="13" ry="20" fill="#20154a"/><circle cx="-4" cy="-8" r="5" fill="white"/>`
  return `<defs><radialGradient id="shell" cx=".35" cy=".25" r=".76">
    <stop stop-color="#fffbc4"/><stop offset=".6" stop-color="#ffcf32"/><stop offset=".9" stop-color="#ff9214"/><stop offset="1" stop-color="#e96722"/>
    </radialGradient></defs>
    <circle cx="200" cy="140" r="124" fill="url(#shell)" stroke="#ffed96" stroke-width="5"/>
    <ellipse cx="133" cy="61" rx="27" ry="9" transform="rotate(-36 133 61)" fill="white" opacity=".72"/>
    <g transform="translate(200 ${won?114:136})">
      <g transform="translate(-46)">${eye}</g><g transform="translate(46)">${eye}</g>
      <path d="${won?'M-68 -30 Q-53 -49 -33 -38 M33 -38 Q53 -49 68 -30':'M-66 -25 Q-41 -27 -32 -42 M32 -42 Q41 -27 66 -25'}" stroke="#68311b" stroke-width="8" fill="none" stroke-linecap="round"/>
      <g fill="#ff7351"><ellipse cx="-76" cy="25" rx="18" ry="9"/><ellipse cx="76" cy="25" rx="18" ry="9"/></g>
      ${won?`<path d="M-37 22Q0 31 37 22C33 86 -33 86 -37 22" fill="#361639"/>
        <path d="M-23 54Q0 35 23 54Q0 79 -23 54" fill="#ff6471"/>`:
        `<path d="M-22 48Q0 24 22 48" stroke="#361639" stroke-width="8" stroke-linecap="round" fill="none"/>
        <path class="tear" d="M-55 16Q-78 46 -55 48Q-32 46 -55 16" fill="#59ceff" stroke="white" stroke-width="2"/>`}
    </g>
    <g transform="translate(146 239) scale(.78) rotate(${won?-7:7} 68 50)">${ticket(won,false)}
      <g fill="#fff" stroke="#c8ceff" stroke-width="4">
        <rect x="-38" y="6" width="49" height="64" rx="22"/><rect x="126" y="6" width="49" height="64" rx="22"/>
      </g>
    </g>`
}

export function showNotice(node,event){
  node.hidden=!Object.prototype.hasOwnProperty.call(messages,event)
  if(node.hidden){node.replaceChildren();return}
  const won=event==='winner',scan=event==='check'
  node.className=won?'win':scan?'scan':'miss'
  const confetti=won?Array.from({length:38},(_,i)=>
    `<i style="left:${(i*37)%100}%;animation-delay:-${i*.37}s;background:${['#ffce31','#ff7982','#6efcdf','#fff'][i%4]}"></i>`).join(''):''
  node.innerHTML=`${confetti}<svg aria-hidden="true" viewBox="0 0 400 370">${scan?scanner:mascot(won)}</svg>
    <strong>${messages[event]}</strong>`
}
