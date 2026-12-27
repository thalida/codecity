"""look.py HOUSE VIEW [/ VIEW ...]    each VIEW is any of: turn=0 far=30 up=8 aim=6 side=0 zoom=1 night=no
Stand anywhere outside the house and take photos. Prints each photo's path and the block in the middle of it.
  turn  which way round: 0 = street front, 90 = right side, 180 = back, 270 = left (any number between)
  far   how many blocks you stand from the middle of the house
  up    how high your eyes are above the ground (low to look up under things, high to look down on the roof)
  aim   how high the spot is that you look at;  side = how far left (-) or right (+) of the middle that spot is
  zoom  up to 1.6;  to see closer than that, come nearer with far;  night=yes for night
Example, two photos in one go (quicker):  look.py HOUSE turn=30 far=36 up=10 aim=9 / turn=0 far=16 up=3 aim=3 zoom=1.5"""
import atexit,json,math,os,signal,sys,time
S=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))+'/build/walk/'
if len(sys.argv)<2: sys.exit(__doc__)
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)));import views
H=json.load(open(S+'houses.json'));k=sys.argv[1]
if k not in H: sys.exit('no such house')
import games;R=games.pick(H[k][2],'night=yes' in ' '.join(sys.argv),f'build {games.S}plots/{H[k][0]}.txt {H[k][1]} 0')
n,B=views.load(H[k][0]);X=H[k][1];cell=lambda p: tuple(math.floor(v) for v in p);todo=[]
print(f'house is {n[0]} wide, {n[2]} deep, {n[1]} high')
for num,part in enumerate(' '.join(sys.argv[2:]).split('/')):
    o=dict(turn=0,far=30,up=8,aim=6,side=0,zoom=1,night='no');o.update(q.split('=') for q in part.split())
    f=lambda m: float(o[m]);t=math.radians(f('turn'))
    c=(math.sin(t)*f('far'),f('up')+1,math.cos(t)*f('far'));a=(math.cos(t)*f('side'),f('aim')+1,-math.sin(t)*f('side'))
    if cell(c) in B: print(part.strip(),': you would be standing inside a block, move back or up');continue
    L=math.dist(c,a);hit=None
    for i in range(1,int(L*20)+400):
        p=cell([c[j]+(a[j]-c[j])*i/(L*20) for j in range(3)])
        if p[1]<1: break
        if p in B: hit=(i/20,B[p]);break
    i=f"{k}-{int(time.time()*1000)}-{os.getpid()}-{num}"
    open(S+f'{R}/{i}.tmp','w').write(f"{18000 if o['night']=='yes' else 3500} {i} {X+c[0]:.3f} {c[1]:.3f} {c[2]:.3f} {X+a[0]:.3f} {a[1]:.3f} {a[2]:.3f} {max(31,min(90,50/f('zoom'))):.0f}\n");os.rename(S+f'{R}/{i}.tmp',S+f'{R}/{i}.req')
    todo.append((i,part.strip(),hit))
@atexit.register
def forget():
    """Takes back what the game hasn't got to, so it isn't kept busy for nobody."""
    for i,*_ in todo:
        if os.path.exists(q:=S+f'{R}/{i}.req'): os.remove(q)
signal.signal(signal.SIGTERM,lambda *_: sys.exit(1))
for i,part,hit in todo:
    for _ in range(2700):
        if not os.path.exists(S+f'{R}/{i}.req') and os.path.exists(S+f'pic/{i}.png'): break
        time.sleep(.2)
    else: sys.exit('the game did not answer')
    print(S+f'pic/{i}.png |',part,'| middle:',f"{hit[1].replace('minecraft:','')}, {hit[0]:.0f} blocks from you" if hit else 'ground or sky')
