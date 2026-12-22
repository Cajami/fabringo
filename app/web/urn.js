// One trajectory for the browser animation and the pre-rendered Cast frames.
export const tints=['#ff5578','#ffca50','#50cdff','#8ee15e','#b895ff']
export const glassRadius=.39
export const pellets=[
  [.24,.57],[.36,.49],[.47,.53],[.56,.48],[.69,.54],
  [.18,.66],[.29,.65],[.41,.63],[.52,.61],[.64,.65],[.76,.65],
  [.25,.74],[.36,.73],[.48,.74],[.59,.72],[.70,.75],
  [.33,.80],[.45,.82],[.56,.82],[.65,.80]
].map(([x,y],i)=>({
  x:x-.5,y:y-.45,radius:.049+i%3*.004,orbit:.12+i%5*.05,
  color:tints[(i+Math.floor(i/5))%5]
}))
export function pose(t,drum,ball){
  const angle=Math.PI*t,lift=Math.sin(angle)
  drum(10*Math.sin(9*angle)*lift*lift)
  pellets.forEach(({radius,x,y,orbit},i)=>{
    const phase=i*2.4+angle*(3+i%4)
    const dx=x*(1-lift)+orbit*lift*Math.cos(phase)
    const dy=y*(1-lift)+orbit*lift*Math.sin(phase)
    const scale=Math.min(1,(glassRadius-radius)/Math.hypot(dx,dy))
    ball(i,dx*scale,dy*scale)
  })
}
