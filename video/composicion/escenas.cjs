const fs=require("fs"),put=(n,s)=>fs.writeFileSync(n,s);
const scenes=(()=>{const img=(n,c='')=>'<img class="'+c+'" src="assets/'+n+'" alt="'+n+'">', tv=n=>'<div class="frame tele">'+img('tv-'+n+'.png')+'</div>',phone=(n,w,y,h,extra='')=>'<div class="frame" style="width:'+(w+26)+'px;height:'+(h+26)+'px"><img src="assets/'+n+'.png" style="margin-top:-'+y+'px" alt="'+n+'">'+extra+'</div>',st=t=>'<div class="sticker">'+t+'</div>';
return [
['pregunta',0,'NOCHE DE BINGO','¿Qué número <em>salió?</em>',img('fabri-miss.webp','hero'),[[1.82,'¿Lo repites?']]],
['familia',3.32,'BINGO EN FAMILIA','¡Salió el <em>B14!</em>',img('Fabringo-B14.png','pic'),[[3.45,'Con Fabringo, toda la familia'],[5.6,'y tus amigos lo ven al instante.']]],
['anfitrion',7.95,'MODO ANFITRIÓN','<em>12</em> patrones',phone('host',690,116,707)+st('4 voces en español'),[[8,'¿Hoy te toca cantar?'],[9.6,'En modo Anfitrión, elige la figura'],[12,'y una de las cuatro voces.']]],
['ritmo',13.92,'TÚ DIRIGES EL SORTEO','A <em>tu ritmo</em>',phone('host',830,983,697),[[14,'Saca las bolitas una por una'],[16,'o elige cada cuántos segundos'],[17.95,'salen en automático.']]],
['web',19.85,'DESDE EL NAVEGADOR','Bingo en <em>pantalla</em>',tv('board')+st('Vincula con QR o código'),[[20.1,'Abre el navegador de tu Smart TV,'],[22.62,'tu computadora o tu laptop.']]],
['cast',25.68,'GOOGLE CAST','<em>Chromecast</em>',img('Fabringo-B14.png','pic')+'<div class="frame tele conexion">'+img('conexion.jpeg')+'</div>',[[25.95,'También puedes usar un Chromecast'],[28,'externo o el que viene integrado en tu tele.']]],
['jugador',30.78,'MODO JUGADOR','Hasta <em>10 cartillas</em>',phone('jugador',570,43,705),[[30.98,'En modo Jugador, crea hasta diez cartillas al azar.']]],
['papel',33.83,'CARTILLAS FÍSICAS','Escanea <em>el QR</em>',phone('004',678,110,708),[[34,'¿Tienes cartillas de papel?'],[35.55,'Usa el código QR.']]],
['editar',37.08,'ANTES DE MARCAR','Agrega o <em>elimina</em>',phone('eliminar',510,151,701),[[37.25,'Antes de marcar, puedes añadir cartillas'],[39.48,'o deslizar para borrar.']]],
['marcar',41.06,'MODO JUGADOR','<em>Un toque</em> y listo',phone('003',600,149,716,'<div class="ring" style="left:171px;top:193px"></div><div class="ring" style="left:171px;top:529px"></div>'),[[41.25,'Toca un número y se marca'],[43.04,'en todas tus cartillas a la vez.']]],
['validar',45.37,'VERIFICACIÓN POR QR','¿Cantaron <em>bingo?</em>',tv('miss')+tv('win'),[[45.6,'¿Alguien cantó bingo?'],[47.15,'El anfitrión lee el código'],[48.83,'y Fabri muestra el resultado en la tele.']]],
['cierre',51.91,'','', '<div class="end"><small>YA DISPONIBLE</small>'+img('fabringo_welcome_logo.png','logo')+'<p>¡Arma tu bingo!</p><img width="600" src="assets/badge-google-play.png" alt="Descárgalo en Google Play"><strong>Desarrollado por JavierSoft</strong></div>',[[53.36,'Fabringo ya está gratis para Android en Google Play.',56.72]]]
]})();
let bg='<div class="halo"></div>',hosts='',srt='',count=0;
function cue(a,b,s){const t=x=>new Date(Math.round(x*1000)).toISOString().slice(11,23).replace('.',',');srt+=++count+'\n'+t(a)+' --> '+t(b)+'\n'+s+'\n\n'}
cue(.4,1.81,'¿Qué número salió?')
for(let i=0;i<10;i++)bg+='<div class="spark" style="left:'+((i*313+51)%1050)+'px;top:'+((i*229+34)%1880)+'px"></div>';
[[14,-75,1420,'#ff3472'],[29,197,1610,'#ff8919'],[31,470,1495,'#1673ef'],[52,766,1660,'#04bf98'],[75,969,1330,'#b85afa']].forEach(([n,x,y,c])=>bg+='<div class="orb" style="left:'+x+'px;top:'+y+'px;--c:'+c+'"><b>'+n+'</b></div>');
scenes.forEach(([id,start,tag,title,art,caps],i)=>{
const end=scenes[i+1]?.[1]||60,d=+(end-start).toFixed(2);
hosts+='<div id="'+id+'" data-composition-id="'+id+'" data-composition-src="compositions/'+id+'.html" data-start="'+start+'" data-duration="'+d+'" data-track-index="1" data-width="1080" data-height="1920"></div>\n';
let html=i===11?art:'<div class="head"><small>'+tag+'</small><h1>'+title+'</h1></div><div class="art">'+art+'</div>';
let js='const tl=gsap.timeline({paused:true}),q=s=>"#'+id+' "+s;\n';
if(i===1)html='<div class="head" style="top:156px"><img width="380" src="assets/fabringo_welcome_logo.png" alt="Fabringo"></div><div class="art">'+art+'</div>';
if(i!==11){
if(i)js+='tl.from(q(".head"),{opacity:0,y:44,duration:.32,ease:"power3.out"},0);\n'
js+='tl.from(q(".art"),{scale:.83,y:50,opacity:'+(i?.5:1)+',duration:.48,ease:"back.out(1.4)"},0).to(q(".art"),{scale:1.04,duration:'+d+',ease:"none"},.48);\n'
}else{js+='tl.from(q(".logo"),{scale:.55,opacity:0,duration:.6,ease:"back.out"},0).from(q(".end p"),{opacity:0,y:30,duration:.35},.35).from(q(".end img:last-of-type"),{opacity:0,scale:.75,duration:.4},1.3).from(q("strong"),{opacity:0,y:35,duration:.4},4.8);\n';cue(52.08,53.3,'¡Arma tu bingo!')}
if(art.includes('sticker'))js+='tl.from(q(".sticker"),{opacity:0,scale:.6,duration:.38,ease:"back.out"},'+(i===2?3.72:2.35)+');\n';
if(i===8){
html=html.replace('</div></div>','<div class="deleted"><img src="assets/resultado.png" alt="Cartilla 3"></div><div class="swipe"></div></div></div>');
js+='tl.to(q(".swipe"),{x:-535,duration:.42,ease:"power2.inOut"},2.51);\n'
}
if(i===5)js+='tl.to(q(".conexion"),{opacity:0,scale:1.15,duration:.36},2.04).from(q(".pic"),{opacity:0,scale:.8,duration:.45},2.13);\n'
if(i===9)js+='tl.from(q(".ring"),{opacity:0,scale:1.8,stagger:.32,duration:.32,ease:"back.out"},.97);\n'
if(i===10){
html+='<div class="party">'+Array.from({length:38},(_,j)=>'<i class="burst" style="left:'+((j*131)%1080)+'px;top:-50px;background:'+['#ffce34','#ff60a0','#30dac9','#fff'][j%4]+'"></i>').join('')+'</div>';
js+='tl.from(q(".tele:last-child"),{opacity:0,y:40,scale:.8,duration:.44,ease:"back.out"},3.75).to(q(".tele:first-child"),{opacity:0,duration:.21},3.7).to(q(".burst"),{y:2050,rotation:630,duration:2.2,stagger:.018,ease:"power1.in"},3.52);\n'
}
caps.forEach(([a,s,b],k)=>{
b=b||caps[k+1]?.[0]||end-.05;cue(a,b,s);
html+='<div class="sub s'+k+'">'+s+'</div>';
js+='tl.from(q(".s'+k+'"),{opacity:0,y:13,duration:.12},'+(a-start).toFixed(2)+').set(q(".s'+k+'"),{opacity:0},'+(b-start).toFixed(2)+');\n'
});
if(i===11)cue(56.96,59.3,'Desarrollado por JavierSoft.')
put('compositions/'+id+'.html','<template>\n<section id="'+id+'" data-composition-id="'+id+'" data-width="1080" data-height="1920" data-layout-allow-overlap>'+html+'</section>\n<script>\n'+js+'tl.to({},{duration:'+d+'},0);window.__timelines["'+id+'"]=tl;\n</script></template>')
});
put('../Fabringo.srt',srt);
put('index.html','<!doctype html><html lang="es"><head><meta charset="utf-8"><title>Fabringo</title><link rel="stylesheet" href="style.css"><script src="assets/gsap.min.js"></script></head><body>\n<main id="fabringo" data-composition-id="fabringo" data-start="0" data-duration="60" data-width="1080" data-height="1920"><div data-layout-allow-overflow>'+bg+'</div>\n'+hosts+'<audio id="mix" class="clip" data-start="0" data-duration="60" data-track-index="3" src="assets/mezcla.wav"></audio></main>\n<script>const root=gsap.timeline({paused:true});root.to(".halo",{rotation:75,duration:60,ease:"none"},0).to(".orb",{y:-90,stagger:.32,duration:3.6,repeat:15,yoyo:true,ease:"sine.inOut"},0).to(".spark",{scale:.3,opacity:.25,stagger:.09,duration:1.4,repeat:40,yoyo:true},0);window.__timelines=window.__timelines||{};window.__timelines.fabringo=root;</script></body></html>')




