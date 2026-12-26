from arch2 import *
"""Adds slices to a finished design, copied from others, and remembers which parts repeat."""
class Spans(dict):
    pass
def spans(b):
    if not hasattr(b,'spans'): b.spans={'x':[],'y':[],'z':[]}
    return b.spans
def splice(b,Rs,ax,at,src,keep=()):
    """Slices src[i] (numbered as before) are copied to at+i; whatever was at or past `at` moves up."""
    i='xyz'.index(ax); n=len(src); S=spans(b)
    def grow(d,copy=True):
        out={}
        for k,v in d.items():
            q=list(k); q[i]+=n*(k[i]>=at); out[tuple(q)]=v
        if copy:
            for j,s in enumerate(src):
                for k,v in d.items():
                    if k[i]==s: q=list(k); q[i]=at+j; out[tuple(q)]=v
        return out
    new=grow(b.d); b.d.clear(); b.d.update(new)
    if hasattr(b,'old'): b.old=grow(b.old,False)
    if hasattr(b,'flush'): b.flush=set(grow({k:1 for k in b.flush}))
    for R in Rs:
        if hasattr(R,'wet'): R.wet=set(grow({k:1 for k in R.wet},False))
        if ax=='y':
            up=lambda y:y+n*(y>=at)
            for k,(t,c,e,d) in list(R.col.items()): R.col[k]=(up(t),{up(y):v for y,v in c.items()},e,d)
            for k in getattr(R,'seen',{}): R.seen[k]=up(R.seen[k])
            continue
        for name in('col','seen'):
            d=getattr(R,name,None)
            if d is None: continue
            f=grow({(k[0],0,k[1]):v for k,v in d.items()},R not in keep); d.clear(); d.update({(k[0],k[2]):v for k,v in f.items()})
    S[ax]=[tuple(v+n*(v>=at) for v in s) for s in S[ax]]
    if ax=='y' and hasattr(b,'floors'): b.floors=[f+n*(f>=at) for f in b.floors]
def wipe(b,x0,x1,y0,y1,z0,z1,only=None):
    for k in [k for k in b.d if x0<=k[0]<=x1 and y0<=k[1]<=y1 and z0<=k[2]<=z1 and (only is None or only(b.d[k]))]: del b.d[k]
def lights(x0,w,kind):
    """Which columns between two posts are glass and which hold shutters, always with the same left over on both sides."""
    a,z=x0+1,x0+w-1; n=z-a+1; odd=n%2
    g={'win':1 if odd else 2,'wide':3 if odd else 2}.get(kind,0)
    if not g: return (),()
    first=a+(n-g)//2; return tuple(range(first,first+g)),(first-1,first+g)
def panel(b,x0,w,y,front,back,kind,rear,glass,shut,boxes=None):
    """One timber floor of a stretch of wall, the fill one block behind the posts, a window in it or curved corners."""
    if w>7 and 'wide' not in(kind,rear):  # a stretch this long gets a post in the middle
        for x,k,r in((x0,kind,rear),(x0+w//2,'plain' if kind=='win' else kind,'plain' if rear=='win' else rear)): panel(b,x,w//2 if x==x0 else w-w//2,y,front,back,k,r,glass,shut)
        return
    x1=x0+w-1; m=x0+w//2
    for z,o,i,f,k in((front,front+1,front-1,'south',kind),(back,back-1,back+1,'north',rear)):
        for q in range(y,y+3):
            for x in range(x0,x0+w): b.p(x,q,z,LOG if x==x0 else None); b.p(x,q,i,WALL); b.p(x,q,o,None)
        if k=='plain': bend(b,f,z,y+2,x0+1,x1)
        for u in lights(x0,w,k)[0]:
            for q in(y,y+1): b.p(u,q,i,glass)
        for u in lights(x0,w,k)[1]:
            for q in(y,y+1): b.p(u,q,z,td(shut,f))
def inside(b,x0,x1,draw):
    """Draws, and takes back whatever landed outside these columns."""
    was={k:v for k,v in b.d.items() if not x0<=k[0]<=x1}; draw()
    out=[k for k in b.d if not x0<=k[0]<=x1 and (k not in was or b.d[k]!=was[k])]; assert not out,('does not fit its section',out[:4])
    b.d.update(was)
def save(b,name):
    """Which parts repeat and where floors start, counted like the written blocks."""
    mn=[min(k[i] for k in b.d) for i in range(3)]; S=spans(b)
    open(name+'.grow','w').write(repr({**{a:[(p-mn[i],q-mn[i]) for p,q in S[a]] for i,a in enumerate('xyz')},'floors':[f-mn[1] for f in getattr(b,'floors',[])],'below':-mn[1]})+'\n')
