"""nkit.py : what every Aetherpunk building is drawn with. Front is +z; a Side draws on one wall as if you stood in front of it."""
import sys,os,re
HERE=os.path.dirname(os.path.abspath(__file__))+'/'; sys.path.append(HERE+'../shared')
from kit import B,st,sl,td,log
WALL='cyan_concrete'; FR='gray_concrete'; EDGE='polished_deepslate'; BASE='deepslate_tiles'; SIGN='black_concrete'
PANE='light_blue_stained_glass'; DARK='gray_stained_glass'; CU='waxed_cut_copper'; PIPE='waxed_copper_block'; BOX='smooth_stone'; LIT='sea_lantern'
HOLO='magenta_stained_glass'; CRYSTAL='amethyst_block'; TIP='amethyst_cluster[facing=up]'; VINE='cave_vines_plant[berries=true]'
PINK='pearlescent_froglight'; GOLD='ochre_froglight'; LIME='verdant_froglight'
class Side:
    """u runs left to right as seen from outside, o is how far out of the frame's plane."""
    def __init__(s,b,way,plane,a,z):
        s.b,s.way,s.plane,s.a,s.z=b,way,plane,a,z; s.n=z-a+1
        s.f={'out':way,'in':dict(south='north',north='south',east='west',west='east')[way]}
        r={'south':'east','north':'west','east':'north','west':'south'}[way]; s.f['right']=r; s.f['left']={'east':'west','west':'east','north':'south','south':'north'}[r]
    def at(s,u,y,o):
        if s.way=='south': return s.a+u,y,s.plane+o
        if s.way=='north': return s.z-u,y,s.plane-o
        if s.way=='east': return s.plane+o,y,s.z-u
        return s.plane-o,y,s.a+u
    def p(s,u,y,o,v):
        if v:
            for k,w in s.f.items(): v=v.replace(f'facing={k}',f'facing={w}')
            v=v.replace('axis=across','axis='+('x' if s.way in('south','north') else 'z')).replace('axis=out','axis='+('z' if s.way in('south','north') else 'x'))
        s.b.p(*s.at(u,y,o),v)
    def box(s,u0,u1,y0,y1,o0,o1,v):
        for u in range(u0,u1+1):
            for y in range(y0,y1+1):
                for o in range(o0,o1+1): s.p(u,y,o,v)
    def seat(s,u0,u1,y0,y1):
        """Where the wall stands back, what hangs on it needs something to hang from."""
        for u in range(u0,u1+1):
            for y in range(y0,y1+1):
                if s.at(u,y,0) not in s.b.d: s.p(u,y,0,FR)
    def cooler(s,u,y):
        """A gray fan box on a bracket."""
        s.seat(u,u+1,y,y); s.box(u,u+1,y,y,1,1,BOX); s.box(u,u+1,y,y,2,2,td('iron','out','bottom','true')); s.box(u,u+1,y-1,y-1,1,1,td('iron','in','top','false'))
    def pipe(s,u,y0,y1):
        s.box(u,u,y0,y1,1,1,'waxed_lightning_rod[facing=up]')
        for y in range(y0+1,y1+1,3): s.p(u,y,1,PIPE)
    def glass(s,u0,u1,y0,y1,pane=PANE,lit=True):
        """A window one behind the wall panel, with a light over it."""
        s.box(u0,u1,y0,y1,-1,-1,pane)
        if lit: s.box(u0,u1,y1+1,y1+1,-1,-1,LIT); s.box(u0,u1,y1+1,y1+1,0,0,td('iron','out','top','false'))
    # ---- things hung on walls; each one stays away when something is already there
    def free(s,u0,u1,y0,y1,o1,o0=1):
        ok=all(s.at(u,y,o) not in s.b.d for u in range(u0,u1+1) for y in range(y0,y1+1) for o in range(o0,o1+1))
        if not ok: print('  no room',s.way,(u0,u1,y0,y1))
        return ok
    def fan(s,u,y):
        """A round vent five wide: a ring of stairs, dark behind, blades across it."""
        if not s.free(u,u+4,y,y+4,1): return
        D='polished_deepslate'
        s.box(u+1,u+3,y+1,y+3,0,0,BK); s.box(u+1,u+3,y+1,y+3,1,1,td('iron','out','bottom','true')); s.p(u+2,y+2,1,'lodestone')
        s.box(u+1,u+3,y,y,1,1,sl(D)); s.box(u+1,u+3,y+4,y+4,1,1,sl(D,'top'))
        for q in(1,2,3): s.p(u,y+q,1,D+'_wall[up=true]'); s.p(u+4,y+q,1,D+'_wall[up=true]')
        s.p(u,y,1,st(D,'right','top')); s.p(u+4,y,1,st(D,'left','top')); s.p(u,y+4,1,st(D,'right')); s.p(u+4,y+4,1,st(D,'left'))
    def duct(s,u,y0,y1,v='waxed_exposed_cut_copper'):
        """A square copper duct up the wall, strapped every third block, bent into the wall at the top."""
        if not s.free(u,u,y0,y1+1,1): return
        s.box(u,u,y0,y1,1,1,v)
        for y in range(y0+1,y1,3): s.p(u,y,2,td('iron','out','bottom','true'))
        s.p(u,y1+1,1,'waxed_exposed_cut_copper_stairs[facing=in,half=bottom]')
    def balcony(s,u0,u1,y,w='smooth_stone',rail='iron_bars',door=True):
        """A slab with a rail, a lit door behind and something left out on it."""
        if not s.free(u0,u1,y,y+1,2): return
        s.box(u0,u1,y,y,1,2,sl(w,'top'))
        for u in range(u0,u1+1): s.p(u,y+1,2,rail)
        s.p(u0,y+1,1,rail); s.p(u1,y+1,1,rail)
        if door: m=(u0+u1)//2; s.box(m,m+1,y+1,y+2,0,0,'yellow_stained_glass'); s.box(m,m+1,y+1,y+2,-1,-1,GOLD); s.p(u0+1,y+1,1,'potted_azalea_bush'); s.p(u1-1,y+1,1,TIP)
    def flag(s,u,y0,y1,c,l):
        """A tall sign standing out from the wall, lit shapes on both faces."""
        if not s.free(u,u,y0,y1,4): return
        s.box(u,u,y0,y1,2,4,BK)
        for y in range(y0+1,y1): s.p(u,y,3,l if (y-y0)%4 else c)
        s.box(u,u,y0,y0,2,4,c); s.box(u,u,y1,y1,2,4,c); s.p(u,y0+1,1,FR); s.p(u,y1-1,1,FR)
    def tube(s,u0,u1,y,v):
        """A line of light along the wall under a dark ledge."""
        s.box(u0,u1,y,y,0,0,v); s.box(u0,u1,y+1,y+1,1,1,sl('polished_deepslate'))
    def vents(s,u0,u1,y):
        """Two rows of grates, as in the robot shop's front."""
        if not s.free(u0,u1,y,y+1,1): return
        for u in range(u0,u1+1): s.p(u,y,1,td('waxed_copper','out','bottom','true')); s.p(u,y+1,1,td('iron','out','bottom','true'))
    def panel(s,u,y):
        """A meter cupboard with its levers and a lamp."""
        if not s.free(u,u+1,y,y+1,1): return
        s.seat(u,u+1,y,y); s.p(u,y,1,'blast_furnace[facing=out,lit=true]'); s.p(u+1,y,1,'lodestone'); s.p(u,y+1,1,'smooth_stone'); s.p(u+1,y+1,1,'observer[facing=in]')
        s.p(u,y+1,2,'lever[face=wall,facing=out,powered=true]')
    def climb(s,u,y0,y1,o,reach=2):
        """A vine of crystal climbing the wall, with a light at every floor and leaves of hologram by turns to either side."""
        for y in range(y0,y1+1):
            r=y%4; s.p(u,y,o,PINK if r==0 else CRYSTAL); way=1 if r<2 else -1
            for i in range(1,reach+1):
                if r%2==0 or i==reach and reach>1: s.p(u+way*i,y,o,HOLO)
    def field(s,a,z,y,k,o=0):
        """One floor of a tall glass field between two ribs, so a field can have any number of floors: k 0 is its foot, where the
        crystals grow on the sill, 1 plain glass, 2 its pointed top under a wall. o is how far out the glass stands."""
        mid=(a+z)/2
        if s.way=='north':  # a back is calm: plain wall between the ribs, and a slit a floor where there is room for one
            s.box(a,z,y,y+3,o,o,WALL); return z-a>1 and glass(s,(a+z)//2,(a+z+1)//2,y+1,y+2,o)
        glass(s,a,z,y,y+3,o)
        if k: s.box(a,z,y,y,o,o,EDGE)  # the edge of the floor, as you would see it through the glass
        if k==0:
            s.box(a,z,y,y,o,o+1,EDGE)
            for u in range(a,z+1): (u-a)%2==0 and (u!=mid or z-a<4) and s.p(u,y+1,o+1,TIP)
        if k==2:
            s.box(a,z,y+3,y+3,o+1,o+1,WALL)
            for u in range(a,z+1):
                if z-a<2: s.p(u,y+2,o+1,st(EDGE,'left' if u==a else 'right','top') if z>a else EDGE); continue
                # how far the edge has come down here. With a middle block, a slab closes the arch level with the steps beside it
                edge=y+2-int(min(2,abs(u-mid) if (z-a)%2 else max(0,abs(u-mid)-1)))
                s.box(u,u,edge+1,y+3,o+1,o+1,WALL); s.p(u,edge,o+1,sl(EDGE,'top') if u==mid else st(EDGE,'left' if u<mid else 'right','top'))
        if z-a>=4:  # the bar in the middle, from the sill right up into the arch
            top=y+3 if k<2 else y+1; s.box(int(mid),int(mid),y+(k==0),top,o+1,o+1,EDGE+'_wall')
            if k==2 and (z-a)%2==0: s.p(int(mid),y+2,o+1,EDGE)
    def tall(s,a,z,y0,y1,ends=(),o=0):
        """Glass all the way up between two ribs. It has one foot and one point, and both again where it `ends`, so windows next
        to each other line up and any floor between can repeat."""
        for y in range(y0,y1,4): s.field(a,z,y,0 if y in(y0,*ends) else 2 if y+4 in(y1,*ends) else 1,o)
    def jewel(s,u,y,o,r=2):
        """One big glowing diamond in a dark rim, r blocks from its middle to its points."""
        for c in range(int(u)-r-1,int(u)+r+3):  # u may be halfway between two columns
            for j in range(-r-1,r+2):
                far=int(abs(c-u))+abs(j)
                if far<=r+1: s.box(c,c,y+j,y+j,1,o,EDGE if far==r+1 else CRYSTAL if far else PINK)
def glass(s,u0,u1,y0,y1,o=0):
    """Glass in the file's color over a white wall with hidden light between, so the color stays true."""
    s.box(u0,u1,y0,y1,o,o,'cyan_stained_glass'); s.box(u0,u1,y0,y1,o-1,o-1,'light[level=15]'); s.box(u0,u1,y0,y1,o-2,o-2,'white_concrete')
def spikes(b,x,y,z,*highs):
    """A clump of crystals growing up from one spot: one of each height, in the middle and then around it."""
    for (i,j),h in zip(((0,0),(1,0),(0,1),(-1,0),(0,-1)),highs):
        if h: b.box(x+i,y,z+j,x+i,y+h-2,z+j,CRYSTAL) if h>1 else None; b.p(x+i,y+h-1,z+j,TIP)
def crystal(b,x,y,z,r):
    """A crystal standing inside its own hologram, a point up and a point down."""
    for j in range(2*r+1):
        wide=r-abs(j-r)
        for dx in range(-wide,wide+1):
            for dz in range(-wide,wide+1):
                if abs(dx)+abs(dz)==wide: b.p(x+dx,y+j,z+dz,HOLO)
        b.p(x,y+j,z,CRYSTAL)
    b.p(x,y+2*r+1,z,TIP)
BK='black_concrete'
GLOW=re.compile(r'froglight|sea_lantern|(cyan|lime|magenta|orange|pink|yellow|light_blue|purple|red|white)_(concrete|stained_glass)$')
def glow(b,every=3,room=1):
    """Signs and lit windows shine on what's around them: light with no lamp to see, in the air in front of them.
    The file color is a wall, so it only counts where it isn't one."""
    solid=lambda k: k in b.d and not b.d[k].startswith('light['); n=0
    lit=sorted(k for k,v in b.d.items() if GLOW.search(v) and v!=WALL)
    top=max(k[1] for k in b.d)+3; X0,X1=min(k[0] for k in b.d)-room,max(k[0] for k in b.d)+room; Z0,Z1=min(k[2] for k in b.d)-room,max(k[2] for k in b.d)+room
    # only the air you can reach from outside: a light inside a wall would shine through nothing
    out={(X0,top,Z0)}; todo=[(X0,top,Z0)]  # the row above the roof is always open
    while todo:
        x,y,z=todo.pop()
        for c in((x+1,y,z),(x-1,y,z),(x,y+1,z),(x,y-1,z),(x,y,z+1),(x,y,z-1)):
            if X0<=c[0]<=X1 and 0<=c[1]<=top and Z0<=c[2]<=Z1 and c not in out and not solid(c): out.add(c); todo.append(c)
    for x,y,z in lit:
        for c in((x,y,z+1),(x,y,z-1),(x+1,y,z),(x-1,y,z)):
            if c in out and c not in b.d and sum(c)%every==0 and c[1]%every==0: b.d[c]='light[level=15]'; n+=1
    print('  lights in the air',n)
def write(b,name,spans=None,floors=(0,)):
    """The review game's file, on a bare paved plot."""
    glow(b); lo=[min(k[i] for k in b.d) for i in range(3)]; hi=[max(k[i] for k in b.d) for i in range(3)]; W=max(hi[0]-lo[0],hi[2]-lo[2])+7
    dx=W//2-(hi[0]+lo[0]+1)//2; dz=W//2-(hi[2]+lo[2]+1)//2; d={(x+dx,y,z+dz):v for (x,y,z),v in b.d.items()}
    for x in range(W):
        for z in range(W): d.setdefault((x,-1,z),'gray_concrete_powder' if 0 else 'stone')
    late=lambda v:any(t in v for t in('trapdoor','lantern','door','rod','carpet','banner','chain','plate','wall[','bars','button','candle','torch'))
    open(f'../plots/{name}.txt','w').write(f'{W} {hi[1]+3} {W}\n'+''.join(f'{x-W//2} {y+1} {z-W//2} minecraft:{v}\n' for (x,y,z),v in sorted(d.items(),key=lambda e:(late(e[1]) and 'sea' not in e[1],e[0][1]))))
    print(name,[hi[i]-lo[i]+1 for i in range(3)],len(b.d))
def way_in(s,m,o,h,kind,door_at=None):
    """The street door, a different one for each building: what stands beside it, what shines over it, and the door itself."""
    side,top,door={'copper':(['waxed_copper_bulb[lit=true]','waxed_copper_grate','waxed_copper_bulb[lit=true]'],'waxed_exposed_cut_copper','waxed_exposed_copper_door'),
        'crate':(['orange_concrete','white_concrete','orange_concrete'],GOLD,'birch_door'),
        'works':([EDGE]*3,GOLD,'iron_door'),
        'glass':(['light_blue_stained_glass']*3,LIT,'waxed_oxidized_copper_door')}[kind]
    door_at=o-1 if door_at is None else door_at
    for u in(m-1,m+1):
        for y in range(1,h+1): s.p(u,y,o,side[(y-1)%3])
        if kind=='glass': s.box(u,u,1,h,o-1,o-1,LIT)
    s.box(m,m,3,h,o,o,top)
    for y,half in((1,'lower'),(2,'upper')):
        s.b.d.pop(s.at(m,y,o),None); s.p(m,y,door_at,f'{door}[facing=in,half={half},hinge=left]')
    s.p(m,3,door_at,EDGE)

def wide_in(s,m,o,h,glow,door_at=None,deep=0):
    """The street door of a big building: two leaves in a lit frame, a lamp over them, steps as wide as the frame."""
    door_at=o-1 if door_at is None else door_at
    s.box(m-4,m+3,1,h,0,deep,WALL); s.box(m-3,m+2,1,h,0,deep,glow); s.box(m-1,m,1,2,0,deep,None)
    for u in(m-2,m+1): s.box(u,u,1,h,0,o,EDGE)
    s.box(m-1,m,3,h,0,o,GOLD); s.box(m-1,m,3,3,door_at,door_at,EDGE); s.box(m-1,m,0,0,door_at,o,EDGE)
    for u,hinge in((m-1,'left'),(m,'right')):
        for y,half in((1,'lower'),(2,'upper')): s.p(u,y,door_at,f'iron_door[facing=in,half={half},hinge={hinge}]')
    s.box(m-3,m+2,0,0,o+1,o+1,st(EDGE,'in'))
