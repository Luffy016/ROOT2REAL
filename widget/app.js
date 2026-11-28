/* SWIGO widget prototype: local state only, no network. Uses E and svg() from swigo-character.js (approved ghost mascot) unchanged. */
const $=s=>document.querySelector(s),rnd=a=>a[Math.floor(Math.random()*a.length)];
const M=(label,expr,accent,nick,lines,extra={})=>({label,expr,accent,nick,lines,...extra});
const MOODS={
happy:M('Happy · Cool Boss','happy','#F4B85B',['Boss','Legend','Superstar'],[
 {mx:'Yatta! Look at you, {n}!',en:'Nice work! Look at you, {n}!',jp:'Yatta! Sugoi ne, {n}!'},
 {mx:'Ehehe~ That\'s my {n}!',en:'Hehe, that\'s my {n}!',jp:'Ehehe~ Ore no {n} da!'}],{shades:1}),
angry:M('Angry · Baka','angry','#ff8a5b',['Baka','Dummy'],[
 {mx:'BAKA! You know what needs to be done!',en:'Hey! You know what needs to be done!',jp:'BAKA! Yaru koto wakatteru deshou!'},
 {mx:'Mouuuu! Open your session!',en:'Ugh! Open your session!',jp:'Mouuuu! Session hiraite!'}]),
frustrated:M('Frustrated · Chaos','furious','#ff4455',['Idiot','You menace'],[
 {mx:'YOU ASSHOLE. DO YOUR SESSION, YOU MF.',en:'YOU ABSOLUTE IDIOT. DO YOUR SESSION.',jp:'BAKA BAKA BAKA! SESSION. IMA!',c:'YOU MENACE. DO YOUR SESSION. NOW.'},
 {mx:'BOSS. THE SESSION. NOW.',en:'{N}. THE SESSION. NOW.',jp:'BOSS. SESSION. IMA SUGU.'}]),
sleepy:M('Sleepy','sleepy','#6376C9',['Sleepyhead'],[
 {mx:'Oyasumi~ {n}, even stars need sleep.',en:'Good night~ {n}, even stars need sleep.',jp:'Oyasumi~ {n}, hoshi mo nemuru no yo.'}]),
focused:M('Focused','focused','#73D9DC',['Soldier','Champion'],[
 {mx:'Yoshi! No distractions.',en:'Alright! No distractions, {n}.',jp:'Yoshi! Shuuchuu da, {n}!'}]),
proud:M('Proud','proud','#F4B85B',['My genius','Big Boss'],[
 {mx:'Sugoi! I\'m genuinely proud of you.',en:'Amazing! I\'m genuinely proud of you, {n}.',jp:'Sugoi! Hontou ni hokorashii yo, {n}.'}],{parts:1}),
celebrating:M('Celebrating','celebrate','#F4B85B',['THE GOAT'],[
 {mx:'YATTA!!! WE DID IT!',en:'WE DID IT!!!',jp:'YATTA!!! YARIMASHITA!'}],{parts:1}),
comeback:M('Comeback','happy','#73D9DC',['Senpai','You little rascal'],[
 {mx:'OKAERIII, BOSS!',en:'WELCOME BACK, {n}!',jp:'OKAERI NASAI, {n}!'}],{parts:1}),
curious:M('Curious','curious','#6376C9',['Boss'],[
 {mx:'Nani?! What\'s this?',en:'Huh?! What\'s this?',jp:'Nani kore?! Nani nani?'}])
};
const PATS=[{mx:'Ehehe~ more pats, {n}!',en:'Hehe, more pats, {n}!',jp:'Ehehe~ moto moto, {n}!'},{mx:'Nyaa~ ...don\'t stop.',en:'Mmm... don\'t stop.',jp:'Nyaa~ yamenai de...'},{mx:'H-hey! ...okay, one more.',en:'H-hey! ...okay, one more.',jp:'Chotto! ...mou ikkai.'}];
E.pat={...E.happy,n:'Head pat',blush:1,x:'sparks'};
const S0=()=>({size:'medium',mood:'happy',inten:'chaotic',lang:'mx',prof:true,bg:'dark',pats:0,nick:'',line:null,text:'',temp:null,xp:340,streak:12,day:42,total:309,
 ms:[['Review OSI layers',1],['Subnetting drill',1],['Wireshark lab: capture a ping',1],['Learn TCP three-way handshake',0],['Write lab notes',0]]});
let S=S0(),tmr=null;const target=Date.now()+((8*24+5)*3600+12*60)*1000;
const STAR='<svg viewBox="0 0 14 14" width="12" height="12"><path d="M7 0 Q8 6 14 7 Q8 8 7 14 Q6 8 0 7 Q6 6 7 0Z" fill="#F4B85B" stroke="#3a3370" stroke-width=".8" stroke-linejoin="round"/></svg>';
function fmt(l,n){let t=l[S.lang]||l.mx;if(!S.prof&&l.c)t=l.c;t=t.replace('{n}',n).replace('{N}',n.toUpperCase());
 if(S.inten==='calm'){t=t.replace(/!+/g,'.');if(t===t.toUpperCase())t=t[0]+t.slice(1).toLowerCase()}
 else if(S.inten==='normal')t=t.replace(/!{2,}/g,'!');
 else t=t.replace(/[.!]+$/,'')+'!!';
 return t}
function pick(){const m=MOODS[S.mood];S.nick=rnd(m.nick);S.line=rnd(m.lines);S.text=fmt(S.line,S.nick)}
function refmt(){S.text=fmt(S.line,S.nick);if(S.temp&&S.temp.l)S.temp.text=fmt(S.temp.l,S.nick)}
function temp(key,l,ms){clearTimeout(tmr);S.temp={key,l,text:fmt(l,S.nick)};render();tmr=setTimeout(()=>{S.temp=null;render()},ms)}
function pat(){S.pats++;temp('pat',rnd(PATS),1800)}
function done(){return S.ms.filter(m=>m[1]).length}
function completeNext(){const m=S.ms.find(m=>!m[1]);if(!m){temp('celebrate',{mx:'ALL DONE! Nothing left, {n}!',en:'ALL DONE! Nothing left, {n}!',jp:'ZENBU OWATTA! {n}!'},2400);return}
 m[1]=1;S.xp+=20;temp('celebrate',{mx:'YATTA!!! WE DID IT!',en:'WE DID IT!!!',jp:'YATTA!!! YARIMASHITA!'},2400)}
function parts(){return'<div class="parts">'+Array.from({length:9},(_,i)=>`<span style="--x:${8+i*10}%;--d:${(i%5)*.25}s"></span>`).join('')+'</div>'}
const SHADES='<svg class="shade" viewBox="15 25 205 170"><g transform="translate(0 {dy}) translate(95 100) scale({sc}) translate(-95 -100)"><path d="M48 97 L37 91" stroke="#171B32" stroke-width="2.5" stroke-linecap="round"/><ellipse cx="60" cy="98" rx="12" ry="10.5" fill="#171B32" stroke="#73D9DC" stroke-width="1.5"/><ellipse cx="94" cy="108" rx="16" ry="13.5" fill="#171B32" stroke="#73D9DC" stroke-width="1.5"/><path d="M71 99 Q76 101 79 105" stroke="#171B32" stroke-width="2.6" fill="none" stroke-linecap="round"/><path d="M52 94 L58 91 M85 102 L92 98" stroke="#fff" stroke-width="2" opacity=".7" stroke-linecap="round"/></g></svg>';
function char(){const m=MOODS[S.mood],key=S.temp?S.temp.key:m.expr,sh=!S.temp&&m.shades,e=E[key];
 const po=S.temp?.55:S.mood==='sleepy'?.15:.3,pd=S.temp?'.5s':S.mood==='frustrated'?'.3s':S.mood==='sleepy'?'4s':'2.2s';
 const glow=`<svg class="shade" viewBox="15 25 205 170"><g transform="translate(0 ${e.dy}) translate(95 100) scale(${e.sc}) translate(-95 -100)"><circle class="pg" cx="92" cy="152" r="8" fill="${S.temp?'#8ff0e4':m.accent}" style="--po:${po};--pd:${pd};opacity:${po}"/></g></svg>`;
 return `<div class="char" data-pat>${svg(key)}${glow}${sh?SHADES.replace('{dy}',e.dy).replace('{sc}',e.sc):''}</div>${S.temp||m.parts?parts():''}`}
const pct=()=>Math.round(S.day/S.total*100),lvl=()=>1+Math.floor(S.xp/200),nxt=()=>{const m=S.ms.find(m=>!m[1]);return m?m[0]:'All missions complete'};
const bubble=()=>`<div class="bub">${S.temp?S.temp.text:S.text}</div>`;
function cd(){let s=Math.max(0,Math.floor((target-Date.now())/1000));const d=Math.floor(s/86400),h=Math.floor(s%86400/3600),m=Math.floor(s%3600/60),x=s%60;return`${String(d).padStart(2,'0')}d ${String(h).padStart(2,'0')}h ${String(m).padStart(2,'0')}m ${String(x).padStart(2,'0')}s`}
function widget(){const m=MOODS[S.mood],cls=`mood-${S.mood}`,st=`style="--ac:${m.accent}"`,day=String(S.day).padStart(3,'0');
 if(S.size==='small')return`<div class="w s ${cls}" ${st}><span class="chip sc">${STAR} ${S.streak}</span>${bubble()}${char()}</div>`;
 if(S.size==='medium')return`<div class="w m ${cls}" ${st}>${char()}<div class="col">${bubble()}<div class="kv"><span>Day <b>${day} / ${S.total}</b></span><span>${pct()}%</span></div><div class="bar"><i style="width:${pct()}%"></i></div><div class="kv"><span><b>${done()} / ${S.ms.length}</b> missions</span><span class="chip">${STAR} ${S.streak}</span><span>XP <b>${S.xp}</b></span></div><div class="nx">NEXT: <b>${nxt()}</b></div></div></div>`;
 return`<div class="w l ${cls}" ${st}><div class="hd"><div class="kv"><span>Day <b>${day} / ${S.total}</b></span></div><span class="chip">LV ${lvl()}</span><span class="chip">${STAR} ${S.streak} day streak</span></div>
 <div class="hero">${char()}${bubble()}</div><div class="bar"><i style="width:${pct()}%"></i></div>
 <div class="kv"><span>Missions <b>${done()} / ${S.ms.length}</b></span><span>XP <b>${S.xp%200} / 200</b></span></div><div class="bar"><i style="width:${S.xp%200/2}%"></i></div>
 <div class="ck">${S.ms.map((x,i)=>`<button data-m="${i}" class="${x[1]?'d':''}"><i></i>${x[0]}</button>`).join('')}</div>
 <div class="kv"><span>Next milestone <b>Day 50 · Networking Foundations</b></span></div><div class="kv"><span>Countdown</span><b class="cd">${cd()}</b></div>
 <div class="qa"><button data-qa="session">Start session</button><button data-qa="mission">Complete mission</button><button class="g" data-qa="pat">Pat</button></div></div>`}
function render(){
 $('#stage').className='stage '+S.bg;$('#stage').innerHTML=widget();
 $('#nick').textContent=S.nick;$('#pats').textContent=S.pats;$('#prev').textContent=S.temp?S.temp.text:S.text;
 document.querySelectorAll('#moods button').forEach(b=>b.classList.toggle('on',b.dataset.v===S.mood));
 document.querySelectorAll('#sizes button').forEach(b=>b.classList.toggle('on',b.dataset.v===S.size));
 document.querySelectorAll('#bgs button').forEach(b=>b.classList.toggle('on',b.dataset.v===S.bg));
 $('#prof').classList.toggle('on',S.prof)}
$('#moods').innerHTML=Object.keys(MOODS).map(k=>`<button data-v="${k}">${MOODS[k].label}</button>`).join('');
const seg=(id,fn)=>$(id).onclick=e=>{const v=e.target.dataset.v;if(v){fn(v);render()}};
seg('#moods',v=>{clearTimeout(tmr);S.temp=null;S.mood=v;pick()});seg('#sizes',v=>S.size=v);seg('#bgs',v=>S.bg=v);
$('#inten').onchange=e=>{S.inten=e.target.value;refmt();render()};$('#lang').onchange=e=>{S.lang=e.target.value;refmt();render()};
$('#prof').onclick=()=>{S.prof=!S.prof;refmt();render()};$('#newline').onclick=()=>{pick();render()};
$('#reset').onclick=()=>{clearTimeout(tmr);const k={size:S.size,bg:S.bg,inten:S.inten,lang:S.lang,prof:S.prof};S=Object.assign(S0(),k);pick();render()};
$('#stage').onclick=e=>{
 if(e.target.closest('[data-pat]'))return pat();
 const b=e.target.closest('[data-m]');if(b){const m=S.ms[b.dataset.m];if(!m[1]){m[1]=1;S.xp+=20;temp('celebrate',{mx:'YATTA!!! WE DID IT!',en:'WE DID IT!!!',jp:'YATTA!!! YARIMASHITA!'},2400)}return}
 const q=e.target.closest('[data-qa]');if(!q)return;
 if(q.dataset.qa==='pat')pat();else if(q.dataset.qa==='mission')completeNext();
 else{clearTimeout(tmr);S.temp=null;S.mood='focused';pick();render()}};
setInterval(()=>{const c=document.querySelector('.cd');if(c)c.textContent=cd()},1000);
$('#inten').value=S.inten;pick();render();
