// Lista enlazada, Cola, Pila y BST propias
class N{constructor(d){this.d=d;this.s=null}}
class Lista{constructor(){this.h=this.t=null;this.n=0}add(d){const x=new N(d);this.t?this.t.s=x:this.h=x;this.t=x;this.n++}arr(){const a=[];for(let p=this.h;p;p=p.s)a.push(p.d);return a}}
class Cola{constructor(){this.h=this.t=null;this.n=0}enq(d){const x=new N(d);this.t?this.t.s=x:this.h=x;this.t=x;this.n++}deq(){const x=this.h;if(!x)return null;this.h=x.s;if(!this.h)this.t=null;this.n--;return x.d}}
class Pila{constructor(){this.t=null;this.n=0}push(d){const x=new N(d);x.s=this.t;this.t=x;this.n++}pop(){const x=this.t;if(!x)return null;this.t=x.s;this.n--;return x.d}top(k){const a=[];for(let p=this.t;p&&a.length<k;p=p.s)a.push(p.d);return a}}
class BST{constructor(){this.r=null;this.n=0}
ins(k,d){const x={k,d,l:null,r:null};this.n++;if(!this.r){this.r=x;return}let p=this.r;for(;;){if(k<p.k){if(!p.l){p.l=x;return}p=p.l}else{if(!p.r){p.r=x;return}p=p.r}}}
find(k){let p=this.r,c=0;while(p){c++;if(k===p.k)return[p,c];p=k<p.k?p.l:p.r}return[null,c]}
height(){if(!this.r)return 0;const q=new Cola;q.enq([this.r,1]);let H=0,e;while(e=q.deq()){H=Math.max(H,e[1]);if(e[0].l)q.enq([e[0].l,e[1]+1]);if(e[0].r)q.enq([e[0].r,e[1]+1])}return H}
/* recorridos iterativos: in, pre, post, niv */
rec(t){const o=[],st=new Pila;let x;
if(t=='pre'){if(this.r)st.push(this.r);while(x=st.pop()){o.push(x.k);if(x.r)st.push(x.r);if(x.l)st.push(x.l)}}
else if(t=='in'){let p=this.r;while(p||st.n){while(p){st.push(p);p=p.l}x=st.pop();o.push(x.k);p=x.r}}
else if(t=='post'){const s2=new Pila;if(this.r)st.push(this.r);while(x=st.pop()){s2.push(x);if(x.l)st.push(x.l);if(x.r)st.push(x.r)}while(x=s2.pop())o.push(x.k)}
else{const q=new Cola;if(this.r)q.enq(this.r);while(x=q.deq()){o.push(x.k);if(x.l)q.enq(x.l);if(x.r)q.enq(x.r)}}
return o}}
