// Tiles: 0..51 = colour*13+number-1, 52 = false joker (takes the okey's face value)
const okeyOf=ind=>(ind/13|0)*13+(ind%13+1)%13;
function winning(h,ok){
 const n=Array(52).fill(0);let w=0;
 for(const t of h)if(t==ok)w++;else n[t==52?ok:t]++;
 if(n.reduce((a,v)=>a+v%2,0)<=w)return true; // seven pairs
 const groups=(w)=>{
  let i=-1;for(let k=0;k<52&&i<0;k++){const t=(k%4)*13+(k/4|0);if(n[t])i=t}
  if(i<0)return w==0;
  const c=i/13|0,x=i%13;
  const tryGroup=g=>{const used=[];let j=w;
   for(const t of g){if(n[t]){n[t]--;used.push(t)}else j--}
   const r=j>=0&&used.includes(i)&&groups(j);used.forEach(t=>n[t]++);return r};
  for(let m=0;m<16;m++){const g=[0,1,2,3].filter(d=>m>>d&1).map(d=>d*13+x);if(g.length>2&&m>>c&1&&tryGroup(g))return true}
  for(let a=0;a<12;a++)for(let l=3;l<=5&&a+l<=14;l++)if(tryGroup([...Array(l)].map((_,p)=>c*13+(a+p)%13)))return true; // 12-13-1 allowed
  return false};
 return groups(w)}
// How useful tile i is within hand h, for the computer players
function worth(h,i,ok){const t=h[i]==52?ok:h[i];if(h[i]==ok)return 99;
 return h.reduce((a,u,j)=>{if(j==i||u==ok)return a;u=u==52?ok:u;if(u==t)return a+1;
  const d=Math.abs(u%13-t%13);return a+((u/13|0)==(t/13|0)?(d==1?4:d==2?2:0):d==0?3:0)},0)}
const weakest=(h,ok)=>h.reduce((b,_,i)=>worth(h,i,ok)<worth(h,b,ok)?i:b,0);

GAMES.okey={custom:true,init(){
 const d=[...Array(106)].map((_,i)=>i<104?i%52:52);
 for(let i=105;i;i--){const j=Math.random()*(i+1)|0;[d[i],d[j]]=[d[j],d[i]]}
 const ind=d.splice(d.findIndex(t=>t<52),1)[0];
 return{n:0,t:0,drawn:true,win:null,ind,hands:[0,1,2,3].map(p=>d.splice(0,p?14:15)),pile:[[],[],[],[]],stock:d}}};

let sel=-1,shown=-1;
const human=p=>p==0||(p==2&&(linked||!cpu));
function take(left){const from=left?S.pile[(S.t+3)%4]:S.stock;
 if(S.drawn||S.win!=null)return;
 if(!from.length){if(left)return;S.win=-1}else{S.hands[S.t].push(from.pop());S.drawn=true}
 S.n++;turn()}
function discard(i){if(!S.drawn||S.win!=null||i<0)return;
 const h=S.hands[S.t];S.pile[S.t].push(h.splice(i,1)[0]);
 if(winning(h,okeyOf(S.ind)))S.win=S.t;else{S.t=(S.t+1)%4;S.drawn=false}
 sel=-1;S.n++;turn()}
function computer(){const h=S.hands[S.t],ok=okeyOf(S.ind);
 if(!S.drawn){const p=S.pile[(S.t+3)%4],t=p[p.length-1];
  const all=[...h,t];return take(p.length>0&&worth(all,14,ok)>=6&&weakest(all,ok)!=14)}
 const fin=h.findIndex((_,i)=>winning(h.filter((_,j)=>j!=i),ok));
 discard(fin>=0?fin:weakest(h,ok))}

const COL=[['#000','●'],['#0072B2','▲'],['#E69F00','■'],['#CC79A7','◆']];
function tile(t,click,on){const e=document.createElement('button'),ok=okeyOf(S.ind);
 const [c,s]=t==52?['#009E73','☆']:COL[t/13|0];
 e.style.cssText=`color:${c};width:11.5vw;max-width:56px;padding:6px 0;margin:2px;font-weight:bold;background:#fff;border:3px solid ${on?'#009E73':'#fff'}`;
 e.innerHTML=t==null?'–':`${t==52?'':t%13+1}<br>${s}${t==ok?' ★':''}`;e.onclick=click;return e}
function okeyDraw(){const el=$('okey'),over=S.win!=null;el.innerHTML='';
 const me=linked?role*2:!cpu&&human(S.t)?S.t:0, mine=!over&&S.t==me;
 const text=x=>{const p=document.createElement('p');p.textContent=x;el.append(p)};
 const btn=(x,f)=>{const b=document.createElement('button');b.textContent=x;b.onclick=f;el.append(b)};
 $('msg').textContent=over?(S.win<0?'Draw: the stock is empty':`Player ${S.win+1} wins`):mine?(S.drawn?'Tap a tile, then Discard':'Draw or take a tile'):`Player ${S.t+1} is playing`;
 if(!linked&&!cpu&&!over){if(!human(S.t))return;if(shown!=S.t)return btn(`Pass to player ${S.t+1}. Tap to show tiles`,()=>{shown=S.t;sel=-1;okeyDraw()})}
 const left=S.pile[(me+3)%4];
 text(`Indicator, then left player's discard. Stock: ${S.stock.length}`);
 el.append(tile(S.ind),tile(left[left.length-1],()=>mine&&take(true)));
 text(`Your tiles (player ${me+1}). ★ is the okey. Tap two tiles to swap.`);
 const h=S.hands[over&&S.win>=0?S.win:me];
 h.forEach((t,i)=>el.append(tile(t,()=>{if(sel<0||sel==i)sel=sel==i?-1:i;else{[h[i],h[sel]]=[h[sel],h[i]];sel=-1}save();okeyDraw()},sel==i)));
 el.append(document.createElement('br'));
 if(mine){if(S.drawn)btn('Discard',()=>discard(sel));else{btn('Draw from stock',()=>take(false));btn('Take discard',()=>take(true))}}
 btn('Sort',()=>{h.sort((a,b)=>a-b);sel=-1;save();okeyDraw()})}
function okeyTurn(){okeyDraw();
 if(S.win==null&&!human(S.t)&&(!linked||role==0)){const s=S,n=S.n;setTimeout(()=>{if(S===s&&S.n==n&&key=='okey')computer()},600)}}
