// Mèo chuyển động từ atlas: khung hình + hoà trộn mượt (crossfade) + nảy nhẹ theo phím. Không có vòng lặp vẽ -> gần 0% CPU khi nghỉ.
function AtlasEngine(C){
 const M=ATLAS_META,S=ATLAS_SCALE,BASE=196,CX=100,rnd=(a,b)=>a+Math.random()*(b-a),clamp=(v,a,b)=>Math.max(a,Math.min(b,v));
 let g=null,imgs={},cur=null,sheet='',st='idle',seq=0,ii=0,idir=1,ki=0,tp=0,mi=1,pi=0,lx=.5,vx=0,lastKey=0,lastMouse=0,lastMi=0,lastPet='';
 const timers={},keyT=[],bsT=[],TY=[0,1,2,3,4,3,2,1];
 const T=(k,fn,ms)=>{clearTimeout(timers[k]);timers[k]=setTimeout(()=>{timers[k]=0;fn()},ms)};
 const stop=k=>{clearTimeout(timers[k]);timers[k]=0};
 function build(sh){if(g&&sheet===sh)return;if(g)g.remove();sheet=sh;cur=null;imgs={};
  g=C.el('g',{},C.svg);C.svg.insertBefore(g,C.fx);g.style.transformBox='view-box';g.style.transformOrigin=CX+'px '+BASE+'px';g.style.animation='breath 4.5s steps(9) infinite';
  const SW=ATLAS_SHEET[0],SH=ATLAS_SHEET[1];
  for(const n in M){imgs[n]=M[n].map((f,k)=>{const w=f[0]*S,h=f[1]*S;
   const v=C.el('svg',{x:CX-f[2]*S,y:BASE-h,width:w,height:h,viewBox:`${f[3]} ${f[4]} ${f[0]} ${f[1]}`,overflow:'hidden'},g);
   v.style.opacity=0;v.style.transition='opacity .1s linear';C.el('image',{href:sh,x:0,y:0,width:SW,height:SH},v);return v})}}
 function show(n,k,fade=.1){const e=imgs[n][Math.min(k,imgs[n].length-1)];if(e===cur)return;
  if(cur){cur.style.transitionDuration=fade+'s';cur.style.opacity=0}e.style.transitionDuration=fade+'s';e.style.opacity=1;cur=e}
 function bob(right,k=1){g.animate([{transform:'rotate(0deg) scale(1,1)'},{transform:`rotate(${right?1.6*k:-1.6*k}deg) scale(${1+.02*k},${1-.03*k})`},{transform:'rotate(0deg) scale(1,1)'}],{duration:150,easing:'ease-out'})}
 function interrupt(){seq++;['idle','blink','seq','typeEnd','mouseEnd','petEnd'].forEach(stop)}
 function play(n,order,ms,done,fade=.1){const id=++seq;st='anim';let i=0;const step=()=>{if(id!==seq)return;show(n,order[i],fade);i++;
  timers.seq=setTimeout(()=>{if(id!==seq)return;if(i<order.length)step();else done&&done()},ms)};step()}
 function idle(){st='idle';show('idle',ii,.5);T('idle',idleStep,rnd(1100,1900));if(!timers.blink)T('blink',blink,rnd(3200,6500));if(!timers.ev)T('ev',event,rnd(12000,22000))}
 function idleStep(){if(st!=='idle')return;ii+=idir;if(ii>=5){ii=5;idir=-1}if(ii<=0){ii=0;idir=1}show('idle',ii,.7);T('idle',idleStep,rnd(1100,1900))}
 function blink(){if(st!=='idle'){T('blink',blink,2500);return}play('blink',[0,1,2,3],70,()=>{show('idle',ii,.15);st='idle';T('idle',idleStep,rnd(900,1500));T('blink',blink,rnd(3200,6500))},.05)}
 function event(){if(st!=='idle'){T('ev',event,4000);return}const r=Math.random(),back=()=>{show('idle',ii,.5);st='idle';T('idle',idleStep,1200);T('ev',event,rnd(12000,22000))};
  if(r<.4)play('look',[0,0,1,1,2,2,1,1,0],330,back,.3);
  else if(r<.65)play('tilt',[0,1,2,2,2,1,0],300,back,.3);
  else if(r<.8)play('turn',[0,1,2,3,3,3,2,1,0],260,back,.3);
  else if(r<.95)play('stretch',[0,0,1,2,3,3,2,1],300,back,.35);
  else play('play',[0,1,2,3,3,2,1,0],240,back,.25)}
 function sleep(){interrupt();st='sleep';show('sleep',0,1.2);const o=[0,1,2,3,2,1];let i=0;const loop=()=>{if(st!=='sleep')return;show('sleep',o[++i%o.length],1.4);T('seq',loop,2200)};T('seq',loop,2200)}
 function touch(){T('sleep',sleep,40000)}
 function wakeThen(fn){if(st==='sleep'){interrupt();play('wake',[0,1,2,3],170,()=>{show('idle',ii,.3);st='idle';fn()},.14)}else fn()}
 function restKb(){st='rest';show('typing',0,.4);T('typeEnd',()=>idle(),2200)}
 function typeKey(label,right){touch();wakeThen(()=>{const now=Date.now();lastKey=now;keyT.push(now);while(keyT[0]<now-1200)keyT.shift();interrupt();
  const bs=label==='Backspace';if(bs){bsT.push(now);while(bsT[0]<now-1500)bsT.shift()}
  if(bs&&bsT.length>=4)show('sad',Math.min(2,bsT.length-4),.15);
  else if(label==='Return')show('surprised',1,.06);
  else if(keyT.length>=9){ki=(ki+1)%5;show('kbwalk',ki,.08)}
  else{tp=(tp+1)%TY.length;show('typing',TY[tp],.05)}
  st='typing';bob(right);if(C.cfg().fly)C.fly(label.length===1?label:'✦',CX+(Math.random()<.5?-1:1)*rnd(40,62),158);
  T('typeEnd',restKb,1300)})}
 function pet(kind){if(st!=='pet'||lastPet!==kind){interrupt();st='pet';lastPet=kind;pi=0;const n=kind==='tail'?'tilt':'pawup',o=[0,1,2,1];
   const loop=()=>{if(st!=='pet')return;show(n,o[pi++%o.length],.15);T('seq',loop,300)};loop()}
  C.heart();T('petEnd',()=>{show('idle',ii,.4);idle()},1200)}
 function mouse(nx,ny){touch();const head=nx>.3&&nx<.7&&ny>.15&&ny<.5,body=nx>.25&&nx<.75&&ny>=.5&&ny<.95,tail=nx>=.7&&nx<.95&&ny>.55&&ny<.95;
  const now=Date.now();vx=vx*.6+(nx-lx)*.4;lx=nx;
  if(head||body||tail){wakeThen(()=>pet(tail&&!head?'tail':'head'));return}
  if(now-lastKey<1500)return;
  wakeThen(()=>{if(st==='pet'||st==='anim')return;const dist=Math.hypot(nx-.5,ny-.5);
   if(dist<.95){if(st!=='cursor'){interrupt();st='cursor'}show('cursor',dist<.7?3:dist<.8?2:dist<.9?1:0,.12);T('mouseEnd',()=>{show('idle',ii,.4);idle()},1500);return}
   if(st!=='mouse'){interrupt();st='mouse';show('mouse',mi,.15)}
   const t=clamp(Math.round(1.5+vx*45),0,3);if(t!==mi&&now-lastMi>110){mi+=Math.sign(t-mi);lastMi=now;show('mouse',mi,.09)}
   T('mouseEnd',()=>{show('idle',ii,.5);idle()},1400)})}
 function click(){touch();if(Date.now()-lastMouse>1800||st==='sleep'||st==='typing')return;interrupt();
  play('click',[0,1,2,3],80,()=>{st='mouse';show('mouse',mi,.1);T('mouseEnd',()=>{show('idle',ii,.4);idle()},1200)},.04)}
 return{start(sh){build(sh);g.style.display='';touch();interrupt();idle()},
  stop(){if(!g)return;g.style.display='none';interrupt();stop('sleep')},
  typeKey,mouse,click:()=>{lastMouse=Date.now();click()}}
}
