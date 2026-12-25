// Each game: init(), moves(state) -> [{p:[taps], s:nextState}], score(state) for player 0.
// Pieces: positive = player 0 (orange), negative = player 1 (blue). To add a game, add an entry.
const sg=v=>Math.sign(v), side=t=>t?-1:1;
const DIAG=[[1,1],[1,-1],[-1,1],[-1,-1]], ORTH=[[1,0],[-1,0],[0,1],[0,-1]];
const KN=[[1,2],[2,1],[-1,2],[-2,1],[1,-2],[2,-1],[-1,-2],[-2,-1]];
const at=(n,i,d,k)=>{const r=(i/n|0)+d[0]*k,c=i%n+d[1]*k;return r<0||c<0||r>=n||c>=n?-1:r*n+c};

const dammen={name:'Dammen',n:10,depth:4,
 init:()=>({t:0,b:[...Array(100)].map((_,i)=>((i/10|0)+i%10)%2?(i<40?-1:i>=60?1:0):0)}),
 moves(s){const me=side(s.t);let caps=[],quiet=[],best=0;
  const done=(from,path,to,taken)=>{const b=s.b.slice(),v=b[from];b[from]=0;taken.forEach(x=>b[x]=0);
   b[to]=Math.abs(v)==1&&(to/10|0)==(s.t?9:0)?v*2:v;return{p:path,s:{t:1-s.t,b}}};
  s.b.forEach((v,from)=>{if(sg(v)!=me)return;const king=Math.abs(v)==2;
   const jump=(i,path,taken)=>{let more=false;for(const d of DIAG){let k=1,j=at(10,i,d,k);
     while(king&&j>=0&&(!s.b[j]||j==from))j=at(10,i,d,++k);
     if(j<0||sg(s.b[j])!=-me||taken.includes(j))continue;
     for(let l=k+1,to=at(10,i,d,l);to>=0&&(!s.b[to]||to==from);to=at(10,i,d,++l)){
      more=true;jump(to,[...path,to],[...taken,j]);if(!king)break}}
    if(!more&&taken.length&&taken.length>=best){if(taken.length>best){best=taken.length;caps=[]}caps.push(done(from,path,i,taken))}};
   jump(from,[from],[]);
   for(const d of DIAG){if(!king&&d[0]!=-me)continue;
    for(let k=1,to=at(10,from,d,1);to>=0&&!s.b[to];to=at(10,from,d,++k)){quiet.push(done(from,[from,to],to,[]));if(!king)break}}});
  return best?caps:quiet},
 score:s=>s.b.reduce((a,v)=>a+sg(v)*[0,10,30][Math.abs(v)],0)};

// Chess: 1 pawn 2 knight 3 bishop 4 rook 5 queen 6 king
function attacked(b,i,by){const is=(j,...t)=>j>=0&&sg(b[j])==by&&t.includes(Math.abs(b[j]));
 if([-1,1].some(c=>is(at(8,i,[by,c],1),1))||KN.some(d=>is(at(8,i,d,1),2)))return true;
 return [...ORTH,...DIAG].some((d,n)=>{if(is(at(8,i,d,1),6))return true;
  let k=1,j=at(8,i,d,1);while(j>=0&&!b[j])j=at(8,i,d,++k);return is(j,n<4?4:3,5)})}
const schaken={name:'Schaken',n:8,depth:3,
 init(){const r=[4,2,3,5,6,3,2,4];return{t:0,ep:-1,moved:[],b:[...r.map(x=>-x),...Array(8).fill(-1),...Array(32).fill(0),...Array(8).fill(1),...r]}},
 check:s=>attacked(s.b,s.b.indexOf(6*side(s.t)),-side(s.t)),
 moves(s){const me=side(s.t),out=[];
  const add=(f,to,fx,ep=-1)=>{const b=s.b.slice();b[to]=b[f];b[f]=0;if(fx)fx(b);
   if(Math.abs(b[to])==1&&(to<8||to>55))b[to]=5*me;
   if(!attacked(b,b.indexOf(6*me),-me))out.push({p:[f,to],s:{t:1-s.t,ep,moved:[...s.moved,f,to],b}})};
  s.b.forEach((v,f)=>{if(sg(v)!=me)return;const a=Math.abs(v);
   if(a==1){const one=f-8*me;if(!s.b[one]){add(f,one);if((f/8|0)==(me>0?6:1)&&!s.b[one-8*me])add(f,one-8*me,null,one)}
    for(const c of[-1,1]){const to=at(8,f,[-me,c],1);if(to<0)continue;
     if(sg(s.b[to])==-me)add(f,to);else if(to==s.ep)add(f,to,b=>b[to+8*me]=0)}return}
   for(const d of a==2?KN:a==3?DIAG:a==4?ORTH:[...ORTH,...DIAG])
    for(let k=1,to=at(8,f,d,1);to>=0&&sg(s.b[to])!=me;to=at(8,f,d,++k)){add(f,to);if(s.b[to]||a==2||a==6)break}
   if(a==6&&f==(me>0?60:4)&&!s.moved.includes(f)&&!attacked(s.b,f,-me))for(const[dir,len]of[[1,3],[-1,4]]){
    const rook=f+dir*len;
    if(s.b[rook]==4*me&&!s.moved.includes(rook)&&[...Array(len-1)].every((_,k)=>!s.b[f+dir*(k+1)])&&!attacked(s.b,f+dir,-me))
     add(f,f+2*dir,b=>{b[f+dir]=b[rook];b[rook]=0})}});
  return out},
 score:s=>s.b.reduce((a,v,i)=>a+sg(v)*([0,100,300,320,500,900,0][Math.abs(v)]+(v?12-2*(Math.abs(3.5-(i/8|0))+Math.abs(3.5-i%8)):0)),0)};

const PT=[0,3,6,8,10,12,16,17,18,21,22,23,25,26,27,30,31,32,36,38,40,42,45,48]; // on 7x7
const MILLS='0,1,2 3,4,5 6,7,8 9,10,11 12,13,14 15,16,17 18,19,20 21,22,23 0,9,21 3,10,18 6,11,15 1,4,7 16,19,22 8,12,17 5,13,20 2,14,23'.split(' ').map(m=>m.split(',').map(i=>PT[i]));
const ADJ={};MILLS.forEach(([a,b,c])=>[[a,b],[b,c]].forEach(([x,y])=>{(ADJ[x]??=[]).push(y);(ADJ[y]??=[]).push(x)}));
const inMill=(b,i)=>MILLS.some(m=>m.includes(i)&&m.every(j=>b[j]==b[i]));
const dokuz={name:'Dokuz Taş',n:7,depth:4,
 init:()=>({t:0,hand:[9,9],b:Array(49).fill(0)}),
 moves(s){const me=side(s.t),out=[],mine=PT.filter(i=>s.b[i]==me),empty=PT.filter(i=>!s.b[i]),placing=s.hand[s.t]>0;
  if(!placing&&mine.length<3)return out;
  const add=(f,to)=>{const b=s.b.slice(),hand=s.hand.slice();if(f<0)hand[s.t]--;else b[f]=0;b[to]=me;
   const path=f<0?[to]:[f,to],nx={t:1-s.t,hand,b};
   const foe=PT.filter(i=>b[i]==-me),free=foe.filter(i=>!inMill(b,i));
   if(inMill(b,to)&&foe.length)for(const x of free.length?free:foe){const c=b.slice();c[x]=0;out.push({p:[...path,x],s:{...nx,b:c}})}
   else out.push({p:path,s:nx})};
  if(placing)empty.forEach(to=>add(-1,to));
  else mine.forEach(f=>(mine.length==3?empty:ADJ[f].filter(j=>!s.b[j])).forEach(to=>add(f,to)));
  return out},
 score:s=>PT.reduce((a,i)=>a+10*s.b[i],0)+10*(s.hand[0]-s.hand[1])};
const GAMES={dammen,schaken,dokuz};
