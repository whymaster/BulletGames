// Ranks: 1 spy, 2 scout, 3 miner, 4..10, 11 mine, 12 flag. Positive orange, negative blue.
const LAKES=[42,43,52,53,46,47,56,57];
const ARMY=[12,1,...'11 11 11 11 11 11 2 2 2 2 2 2 2 2 3 3 3 3 3 4 4 4 4 5 5 5 5 6 6 6 6 7 7 7 8 8 9 10'.split(' ').map(Number)];
const NAME=r=>r==12?'⚑':r==11?'✹':r==1?'S':11-r;
const ICON={11:'<svg viewBox="0 0 20 20"><circle cx="9" cy="12" r="7"/><path d="M12 6l3-4 3 2" fill="none" stroke="currentColor" stroke-width="2"/></svg>',12:'<svg viewBox="0 0 20 20"><path d="M4 19V2l13 4-11 4v9z"/></svg>'};
const mix=a=>{for(let i=a.length-1;i>0;i--){const j=Math.random()*(i+1)|0;[a[i],a[j]]=[a[j],a[i]]}return a};
const army=()=>{const rest=mix(ARMY.slice(1));rest.splice(30+(Math.random()*10|0),0,12);return rest}; // flag on the back row
const fight=(a,d)=>d==12?1:d==11?(a==3?1:-1):a==1&&d==10?1:Math.sign(a-d); // 1 attacker wins, -1 loses, 0 both fall
const flags={name:'Flag Battle',n:10,
 init(){const blue=army().reverse(),b=Array(100).fill(0);army().forEach((r,i)=>b[60+i]=r);blue.forEach((r,i)=>b[i]=-r);
  return{t:0,setup:0,b,seen:Array(100).fill(false),last:''}},
 moves(s){const me=side(s.t),out=[];
  if(s.setup!=null){const own=[...s.b.keys()].filter(i=>sg(s.b[i])==me);
   for(const f of own)for(const to of own)if(f!=to){const b=s.b.slice();b[f]=s.b[to];b[to]=s.b[f];out.push({p:[f,to],s:{...s,b}})}
   return out}
  if(!s.b.includes(12*me))return out;
  s.b.forEach((v,f)=>{const a=Math.abs(v);if(sg(v)!=me||a>10)return;
   for(const d of ORTH)for(let k=1,to=at(10,f,d,1);to>=0&&!LAKES.includes(to)&&sg(s.b[to])!=me;to=at(10,f,d,++k)){
    const b=s.b.slice(),seen=s.seen.slice(),x=Math.abs(b[to]);let last='';b[f]=0;seen[f]=false;
    if(!x){b[to]=v;seen[to]=s.seen[f]}else{const r=fight(a,x);last=`Attack: ${NAME(a)} against ${NAME(x)}`;
     if(r>0)b[to]=v;else if(!r)b[to]=0;seen[to]=r!=0}
    out.push({p:[f,to],s:{t:1-s.t,setup:null,b,seen,last}});
    if(x||a!=2)break}});
  return out},
 ready:s=>s.setup==0&&!(cpu&&!linked)?{...s,setup:1,t:1}:{...s,setup:null,t:0},
 // The computer only uses ranks that have been revealed
 cpu(s){if(s.setup!=null)return flags.ready(s);const me=side(s.t);let top=-1e9,pick;
  for(const m of flags.moves(s)){const[f,to]=m.p,a=Math.abs(s.b[f]),x=s.b[to];
   let v=Math.random()*4+((to/10|0)-(f/10|0))*(s.t?1:-1);
   if(x)v+=s.seen[to]?fight(a,Math.abs(x))*20+2:a<6?6:-a;
   const danger=i=>ORTH.some(d=>{const j=at(10,i,d,1);return j>=0&&sg(s.b[j])==-me&&s.seen[j]&&Math.abs(s.b[j])<11&&fight(Math.abs(s.b[j]),a)>0});
   v+=(danger(f)-danger(to))*a*2;
   if(v>top){top=v;pick=m}}
  return pick.s}};
GAMES.flags=flags;
