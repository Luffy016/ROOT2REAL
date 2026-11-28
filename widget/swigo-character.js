/* Approved ghost mascot renderer, extracted unchanged from ghost-character-preview-and-spec.html (E = 12 expressions, svg(key) = character). Do not edit. */
const INK='#3a3370',DK='#0f2f3a',LID='#F0F1FC',GR='#4fb283',GD='#F4B85B';
const sp=(x,y,s)=>`<path d="M${x} ${y-s} Q${x} ${y} ${x+s} ${y} Q${x} ${y} ${x} ${y+s} Q${x} ${y} ${x-s} ${y} Q${x} ${y} ${x} ${y-s}Z" fill="${GD}" stroke="${INK}" stroke-width="1"/>`;
const X={
 tear:`<path d="M101 128 Q96 138 101 143 Q106 138 101 128Z" fill="#8fe3ef" stroke="${INK}" stroke-width="1.2"/>`,
 sweat:`<path d="M128 66 Q122 76 128 81 Q134 76 128 66Z" fill="#8fe3ef" stroke="${INK}" stroke-width="1.2"/>`,
 zzz:`<text x="128" y="62" font-size="15" font-weight="700" fill="${INK}" font-family="system-ui,sans-serif">Z</text><text x="142" y="48" font-size="11" font-weight="700" fill="${INK}" font-family="system-ui,sans-serif">z</text>`,
 vein:`<path d="M112 56 Q117 58 115 63 M124 56 Q119 58 121 63 M112 70 Q117 68 115 65 M124 70 Q119 68 121 65" fill="none" stroke="#e0485a" stroke-width="2.4" stroke-linecap="round"/>`,
 shock:`<path d="M34 66 L26 58 M48 56 L45 45 M64 52 L66 41" stroke="${INK}" stroke-width="2.4" stroke-linecap="round"/>`,
 sparks:sp(30,60,7)+sp(134,50,9)+sp(150,88,5),
 spark1:sp(136,52,8)
};
// ry: eye height scale; lid:[outer,inner]; brow:[[angle,y] back eye,[angle,y] front eye]; blush; tail angle
const E={
idle:{n:'Idle',ry:1,brow:[[0,0],[0,0]],m:'M74 131 Q80 136 86 131',tail:0,dy:0,sc:1},
happy:{n:'Happy',ry:.92,brow:[[-8,-3],[-8,-3]],m:'M69 128 Q80 144 91 128Z',f:1,blush:.8,tail:-16,dy:-5,sc:1.03,x:'sparks'},
curious:{n:'Curious',ry:1.12,brow:[[0,0],[-6,-7]],m:'M78 131 Q80 138 82 131Z',f:1,px:2.5,tail:-8,dy:0,sc:1},
focused:{n:'Focused',ry:1,lid:[7,7],brow:[[8,2],[8,2]],m:'M73 133 L87 133',tail:-4,dy:0,sc:1},
sleepy:{n:'Sleepy',closed:'U',brow:[[-4,2],[-4,2]],m:'M77 132 Q80 136 83 132Z',f:1,tail:18,dy:8,sc:.97,x:'zzz'},
sad:{n:'Sad',ry:1.15,brow:[[-16,0],[-16,0]],m:'M73 137 Q80 129 87 137',tail:26,dy:9,sc:.96,x:'tear'},
disappointed:{n:'Disappointed',ry:1,lid:[9,5],brow:[[-5,2],[-5,2]],m:'M73 134 Q77 131 80 134 Q83 137 87 134',tail:22,dy:8,sc:.97,x:'sweat'},
angry:{n:'Angry',ry:1,lid:[3,10],brow:[[16,2],[16,2]],m:'M73 135 Q80 131 87 135',blush:.7,red:1,tail:-10,dy:0,sc:1,vib:1,x:'vein'},
furious:{n:'Furious',ry:1,lid:[2,14],brow:[[24,3],[24,3]],m:'M68 138 L73 131 L78 138 L83 131 L88 138',blush:.9,red:1,tail:-26,dy:-2,sc:1.08,vib:1,x:'vein'},
shocked:{n:'Shocked',ry:1.3,small:1,brow:[[0,-9],[0,-9]],m:'M77 130 Q77 125 80 125 Q83 125 83 130 Q83 137 80 137 Q77 137 77 130Z',f:1,tail:-28,dy:-3,sc:1.03,x:'shock'},
celebrate:{n:'Celebrate',closed:'N',brow:[[-8,-4],[-8,-4]],m:'M67 127 Q80 148 93 127Z',f:1,blush:.9,tail:-30,dy:-6,sc:1.05,spin:1,x:'sparks'},
proud:{n:'Proud',ry:.95,lid:[4,4],brow:[[-5,-2],[-5,-2]],m:'M71 130 Q80 140 89 130',blush:.6,tail:-14,dy:-4,sc:1.02,x:'spark1'}
};
let cur='idle',opt={sil:false,face:true,motion:true};
function svg(k){
 const e=E[k];
 const eye=(cx,cy,rx,left,bi)=>{
  const ry=rx*1.15*(e.ry||1),o=(e.lid||[0,0])[0],i=(e.lid||[0,0])[1],l=left?o:i,r=left?i:o,t=cy-ry-2,px=e.px||0,s=rx/12;
  let shape;
  if(e.closed==='U')shape=`<path d="M${cx-rx+1} ${cy-1} Q${cx} ${cy+7} ${cx+rx-1} ${cy-1}" fill="none" stroke="${DK}" stroke-width="3" stroke-linecap="round"/>`;
  else if(e.closed==='N')shape=`<path d="M${cx-rx+1} ${cy+3} Q${cx} ${cy-9} ${cx+rx-1} ${cy+3}" fill="none" stroke="${DK}" stroke-width="3" stroke-linecap="round"/>`;
  else{const ir=e.small?.55:.8;
   shape=`<ellipse cx="${cx}" cy="${cy}" rx="${rx}" ry="${ry}" fill="${DK}"/><ellipse cx="${cx+px}" cy="${cy+ry*.08}" rx="${rx*ir}" ry="${ry*ir}" fill="url(#gi)"/><ellipse cx="${cx+px}" cy="${cy+ry*.08}" rx="${rx*ir*.42}" ry="${ry*ir*.5}" fill="${DK}"/><circle cx="${cx+px+rx*.32}" cy="${cy-ry*.36}" r="${rx*.27}" fill="#fff"/><circle cx="${cx+px-rx*.3}" cy="${cy+ry*.42}" r="${rx*.12}" fill="#fff" opacity=".9"/>`;}
  const lid=(l||r)&&!e.closed?`<path d="M${cx-rx-3} ${t} L${cx+rx+3} ${t} L${cx+rx+3} ${t+r*s*1.2} L${cx-rx-3} ${t+l*s*1.2} Z" fill="${LID}"/>`:'';
  const [a,y]=e.brow[bi],by=cy-ry-8+y,rot=left?a:-a;
  const brow=`<path d="M${cx-7*s} ${by} Q${cx} ${by-3} ${cx+7*s} ${by}" fill="none" stroke="${INK}" stroke-width="2.4" stroke-linecap="round" transform="rotate(${rot} ${cx} ${by})"/>`;
  return shape+lid+brow;
 };
 const bl=e.blush==null?.4:e.blush,bc=e.red?'#ff6b6b':'#ff9ab5';
 const face=opt.face?`<ellipse cx="52" cy="118" rx="7" ry="4" fill="${bc}" opacity="${bl}"/><ellipse cx="108" cy="126" rx="8" ry="4.5" fill="${bc}" opacity="${bl}"/>`+eye(60,98,9,1,0)+eye(94,108,12.5,0,1)+`<path d="${e.m}" fill="${e.f?'#c8506b':'none'}" stroke="${DK}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>`:'';
 const body=`<g transform="translate(0 ${e.dy}) translate(95 100) scale(${e.sc}) translate(-95 -100)">
 <g transform="rotate(${e.tail} 125 90)"><path d="M120 56 C140 52 160 58 176 68 C188 74 200 80 210 88 C198 87 190 88 180 90 C192 94 198 100 202 108 C190 102 180 102 170 102 C178 108 182 114 184 122 C168 114 156 108 140 104 Z" fill="url(#gt)" stroke="${INK}" stroke-width="2" stroke-linejoin="round"/></g>
 <g transform="rotate(${e.tail*.6} 120 140)"><path d="M98 144 C112 150 128 160 152 170 C140 168 132 166 124 164 C130 170 134 176 136 182 C124 176 112 168 102 158Z" fill="url(#gt)" stroke="${INK}" stroke-width="2" stroke-linejoin="round"/></g>
 <path d="M40 104 C36 64 66 40 98 42 C128 44 146 66 146 98 C146 128 124 146 94 146 C62 146 42 132 40 104Z" fill="url(#gb)" stroke="${INK}" stroke-width="2.4"/>
 <path d="M64 54 C72 48 84 46 92 47" fill="none" stroke="#fff" stroke-width="5" stroke-linecap="round" opacity=".8"/>
 ${face}
 <path d="M72 144 Q92 156 112 144 Q104 154 92 156 Q80 154 72 144Z" fill="#5b4fb0" stroke="${INK}" stroke-width="1.6" stroke-linejoin="round"/>
 <circle cx="92" cy="152" r="5" fill="${GR}" stroke="${INK}" stroke-width="1.6"/><circle cx="90.5" cy="150.5" r="1.4" fill="#fff"/></g>`;
 const cls='ch'+(e.vib&&opt.motion?' vib':'')+(e.spin&&opt.motion?' spin':'');
 const defs=`<defs><radialGradient id="gb" cx="35%" cy="28%" r="85%"><stop offset="0" stop-color="#fff"/><stop offset=".6" stop-color="#EEF0FC"/><stop offset="1" stop-color="#D5DAF2"/></radialGradient><linearGradient id="gt" x1="0" x2="1"><stop offset="0" stop-color="#EEF0FC"/><stop offset="1" stop-color="#C9B8F0"/></linearGradient><radialGradient id="gi"><stop offset="0" stop-color="#8ff0e4"/><stop offset="1" stop-color="#1f9c9a"/></radialGradient></defs>`;
 return `<svg viewBox="15 25 205 170" width="100%" height="100%" xmlns="http://www.w3.org/2000/svg">${defs}<g class="${opt.motion?cls:''}">${body}<g class="ex">${opt.face&&e.x?X[e.x]:''}</g></g></svg>`;
}
