"""yard.py : three neon yards, each a whole plot. y 0 is the ground; every thing stands inside one stretch with a gap round it,
so a building takes away only what it reaches."""
import hashlib,sys
from nkit import WALL,EDGE,LIT,GOLD,LIME,PINK,st,sl,td
W=[6,5,4,3,1]; D=[5,4,3,1]; SIDE=4; NEAR=6  # stretches that repeat, the strip along each side, the strip along street and back
LEAF,BLOOM='azalea_leaves[persistent=true]','flowering_azalea_leaves[persistent=true]'
roll=lambda *a:int(hashlib.md5(repr(a).encode()).hexdigest(),16)
def box(p,x0,x1,y0,y1,z0,z1,v): [p(x,y,z,v) for x in range(x0,x1+1) for y in range(y0,y1+1) for z in range(z0,z1+1)]
# ---- things, back left corner at x,z; each says how much room it needs
def chip(p,x,z,k): # 5x4: a black chip on two rows of pins, its light on top
    box(p,x,x+4,1,1,z,z,sl('smooth_stone')); box(p,x,x+4,1,1,z+3,z+3,sl('smooth_stone')); box(p,x,x+4,1,1,z+1,z+2,'black_concrete'); p(x+1,1,z+2,[LIME,PINK,GOLD][k%3]); p(x+3,2,z+1,sl('polished_deepslate'))
def chip_small(p,x,z,k): # 3x3
    box(p,x,x+2,1,1,z,z,sl('smooth_stone')); box(p,x,x+2,1,1,z+2,z+2,sl('smooth_stone')); box(p,x,x+2,1,1,z+1,z+1,'black_concrete'); p(x+1,1,z+1,[GOLD,LIME,PINK][k%3])
def caps(p,x,z,k): # 3x1: a battery with its charge in lit bars
    box(p,x,x+2,1,1,z,z,'polished_deepslate')
    for u in range(3): p(x+u,2,z,LIME if u<=k%3 else 'black_concrete'); p(x+u,3,z,sl('smooth_stone'))
def resistor(p,x,z,k): # 5x1: a sand colored bar with a color band, on two wires
    p(x,1,z,'waxed_lightning_rod[facing=west]'); p(x+4,1,z,'waxed_lightning_rod[facing=east]')
    for u,v in((1,'smooth_sandstone'),(2,['magenta_concrete','orange_concrete','light_blue_concrete'][k%3]),(3,'smooth_sandstone')): p(x+u,1,z,v)
def sink(p,x,z,k): # 3x3: a cooling unit, its fan under a grille
    box(p,x,x+2,1,1,z,z+2,'smooth_stone'); box(p,x,x+2,2,2,z,z+2,sl('smooth_stone')); p(x+1,1,z+1,'black_concrete'); p(x+1,2,z+1,td('iron','south','bottom','false'))
    p(x+1,1,z+2,'dispenser[facing=south]')
def coil(p,x,z,k): p(x,1,z,'waxed_copper_block'); p(x,2,z,'waxed_copper_bulb[lit=true]'); p(x,3,z,sl('polished_deepslate'))
def lamp(p,x,z,k): # 1x1
    p(x,1,z,'polished_deepslate'); box(p,x,x,2,3,z,z,'polished_deepslate_wall'); p(x,4,z,[LIT,GOLD,PINK,LIME][k%4]); p(x,5,z,sl('polished_deepslate'))
def bollard(p,x,z,k): p(x,1,z,'polished_deepslate_wall'); p(x,2,z,[LIME,LIT][k%2])
def bin_(p,x,z,k): p(x,1,z,'cauldron')
def packages(p,x,z,k): # 3x3: one kind of box in a square stack, strapped to a pallet
    a=['orange_concrete','barrel[facing=up]','light_blue_concrete'][k%3]; box(p,x,x+2,1,1,z,z+2,'bamboo_planks'); box(p,x,x+2,2,2,z,z+2,a); box(p,x,x+2,3,3,z,z+1,a); box(p,x+1,x+1,2,2,z,z+2,'white_concrete'); box(p,x+1,x+1,3,3,z,z+1,'white_concrete')
def van(p,x,z,k): # 5x3: a small truck, its cab and lights toward the right
    c=['orange_concrete','light_blue_concrete','magenta_concrete'][k%3]
    for u in range(5): box(p,x+u,x+u,1,1,z,z+2,'black_concrete' if u in(1,3) else sl('polished_deepslate','top'))
    box(p,x,x+2,2,3,z,z+2,'white_concrete'); box(p,x,x+2,3,3,z,z+2,c); box(p,x,x+2,4,4,z,z+2,sl('smooth_stone'))
    box(p,x+3,x+4,2,2,z,z+2,c); box(p,x+3,x+3,3,3,z,z+2,'black_concrete'); box(p,x+3,x+3,4,4,z,z+2,sl('smooth_stone')); p(x+4,2,z,LIT); p(x+4,2,z+2,LIT)
def stack(p,x,z,k): # 2x2
    box(p,x,x+1,1,1,z,z+1,'barrel[facing=up]'); box(p,x,x+k%2,2,2,z,z,'barrel[facing=up]')
def minivan(p,x,z,k): # 3x2: a small delivery van, nose to the right
    c=['orange_concrete','light_blue_concrete','magenta_concrete'][k%3]
    for v in(z,z+1): p(x,1,v,'black_concrete'); p(x+1,1,v,sl('polished_deepslate','top')); p(x+2,1,v,'black_concrete'); box(p,x,x+1,2,3,v,v,'white_concrete'); p(x,2,v,c); p(x+1,2,v,c); p(x+2,2,v,c); p(x+2,3,v,'gray_stained_glass'); box(p,x,x+2,4,4,v,v,sl('smooth_stone'))
def container(p,x,z,k): # 5x3: ribbed, doors at one end
    c=['orange_concrete','magenta_concrete','light_blue_concrete'][k%3]
    for u in range(5): box(p,x+u,x+u,1,2,z,z+2,c if u%2 else c.replace('concrete','terracotta'))
    box(p,x,x+4,3,3,z,z+2,sl('smooth_stone'))
def lifter(p,x,z,k): # 5x2: a small forklift with a package on its forks
    box(p,x+1,x+2,1,1,z,z+1,'yellow_concrete'); box(p,x+1,x+1,2,2,z,z+1,'black_concrete'); p(x+2,2,z,st('polished_deepslate','west')); p(x+2,2,z+1,st('polished_deepslate','west'))
    box(p,x+3,x+3,1,3,z,z+1,'iron_bars[north=true,south=true]'); box(p,x+4,x+4,1,1,z,z+1,sl('smooth_stone')); p(x,1,z,'polished_deepslate'); p(x,1,z+1,'polished_deepslate'); p(x+1,3,z,sl('polished_deepslate')); p(x+1,3,z+1,sl('polished_deepslate')); p(x,2,z,'redstone_torch')
def charger(p,x,z,k): # 1x1: a post that charges a machine
    p(x,1,z,'white_concrete'); p(x,2,z,'black_concrete'); p(x,3,z,[LIME,LIT][k%2])
def vending(p,x,z,k): # 2x1
    for u,l in((0,PINK),(1,LIT)): box(p,x+u,x+u,1,1,z,z,'light_blue_concrete' if k%2 else 'magenta_concrete'); p(x+u,2,z,l); p(x+u,3,z,sl('smooth_stone'))
def planter(p,x,z,k,w=3,d=2): # a stone box of plants, a lit edge toward the street
    for u in range(w):
        for v in range(d): p(x+u,1,z+v,'polished_deepslate' if (u+v)%2 or v<d-1 else [LIME,PINK,LIT][k%3]); p(x+u,2,z+v,BLOOM if roll(x,z,u,v)%4==0 else LEAF)
def planter_wide(p,x,z,k): planter(p,x,z,k,5,2)
def planter_one(p,x,z,k): p(x,1,z,'polished_deepslate'); p(x,2,z,BLOOM if k%2 else LEAF)
def glowbed(p,x,z,k): # 4x3: moss in a low rim, glowing caps and flowers in it
    for u in range(4):
        for v in range(3): p(x+u,0,z+v,'warped_nylium'); (u+v)%2==0 and p(x+u,1,z+v,['warped_fungus','warped_roots','crimson_fungus','nether_sprouts'][(u*2+v+k)%4])
    p(x+1,0,z+1,'shroomlight'); p(x+3,0,z+1,'shroomlight')
def pool(p,x,z,k): # 4x4: water over light, in a stone rim
    for u in range(4):
        for v in range(4):
            if u in(0,3) or v in(0,3): p(x+u,0,z+v,'polished_deepslate')
            else: p(x+u,-1,z+v,LIT); p(x+u,0,z+v,'water')
def holo(p,x,z,k): # 3x3: a window of colored light over a plate, its title bar in another color
    g=['light_blue_stained_glass','magenta_stained_glass','lime_stained_glass'][k%3]; box(p,x,x+2,1,1,z,z+2,sl('polished_deepslate')); p(x+1,1,z+1,LIT); p(x+1,2,z+1,g)
    t=['magenta_stained_glass','lime_stained_glass','light_blue_stained_glass'][k%3]; box(p,x,x+2,3,5,z+1,z+1,g); box(p,x,x+2,6,6,z+1,z+1,t); p(x+1,4,z+1,t); p(x,4,z+1,t)
def bench(p,x,z,k): # 3x1
    for u in range(3): p(x+u,1,z,st('smooth_quartz' if 0 else 'polished_deepslate','north'))
def crates_row(p,x,z,k,n): # boxes and barrels waiting along the rail, some stacked
    if k%3==1 and n>2:  # by turns with a narrow container
        c=['orange','magenta','light_blue'][k//3%3]
        for v in range(n): box(p,x,x,1,2,z+v,z+v,c+('_concrete' if v%2 else '_terracotta')); p(x,3,z+v,sl('smooth_stone'))
        return
    if k%3==2 and n>2:  # and with chargers, a cable box between them
        for v in range(n): charger(p,x,z+v,k//3) if v%2==0 else p(x,1,z+v,'smooth_stone')
        return
    for v in range(n): p(x,1,z+v,['barrel[facing=up]','orange_concrete','white_concrete','light_blue_concrete'][(v+k)%4]); (v+k)%3==0 and p(x,2,z+v,'barrel[facing=south]')
def battery_row(p,x,z,k,n): # a long battery, its charge in lit bars
    if k%2:  # by turns with coils on a board edge
        for v in range(n): coil(p,x,z+v,k) if v%2==0 else p(x,1,z+v,sl('polished_deepslate'))
        return
    for v in range(n): p(x,1,z+v,'polished_deepslate'); p(x,2,z+v,LIME if v<=k%3 else 'black_concrete'); p(x,3,z+v,sl('smooth_stone'))
def planter_row(p,x,z,k,n):
    for v in range(n): p(x,1,z+v,'polished_deepslate' if v!=1 else [LIME,PINK,LIT][k%3]); p(x,2,z+v,BLOOM if (v+k)%3==0 else LEAF)
SIZE={chip:(5,4),chip_small:(3,3),caps:(3,1),resistor:(5,1),sink:(3,3),coil:(1,1),lamp:(1,1),bollard:(1,1),bin_:(1,1),packages:(3,3),stack:(2,2),container:(5,3),lifter:(5,2),van:(5,3),minivan:(3,2),charger:(1,1),vending:(2,1),planter:(3,2),planter_wide:(5,2),planter_one:(1,1),glowbed:(4,3),pool:(4,4),holo:(3,3),bench:(3,1)}
def rail(p,x,z,post,lit,hedge=False):
    """Bars between dark posts. Only the corners carry a light, so the gate and the building stay the brightest."""
    if hedge and not post: p(x,1,z,BLOOM if roll(x,z)%5==0 else LEAF)
    elif post: p(x,1,z,'polished_deepslate'); p(x,2,z,'polished_deepslate_wall'); p(x,3,z,GOLD if lit else 'polished_deepslate_slab[type=bottom]')
    else: p(x,1,z,'polished_deepslate_slab[type=bottom]' if 0 else 'polished_deepslate_wall') if 0 else p(x,1,z,'iron_bars')
def yard(name,ground,things,front,gatecolor,tube,row,hedge=False,open_=False):
    B={}; P={}; now=[None,0]  # the piece being drawn, and how many there are
    def p(x,y,z,v):
        if v is None: B.pop((x,y,z),None)
        else: B[x,y,z]=v
        if now[0]: P[x,y,z]=now[0]
    def add(thing,*at): now[1]+=1; now[0]=now[1]; thing(p,*at); now[0]=None
    x=SIDE; xs=[]
    for s in 'LR':
        for w in(W if s=='L' else W[::-1]): xs.append((x,w)); x+=w  # small things beside the gate, so the door stays in view
        if s=='L': gx=x+3; x+=7
    X=x+SIDE; z=NEAR; zs=[]
    for s in 'BF':
        for d in D: zs.append((z,d)); z+=d
        if s=='B': z+=1
    Z=z+NEAR
    for x in range(X):
        for z in range(Z): p(x,0,z,ground(x,z,X,Z,gx,xs,zs))
    def fit(pool,w,d,k):
        """The biggest things that leave a free column and row, taken in turn."""
        ok=sorted((f for f in pool if SIZE[f][0]<=w-1+(w==1) and SIZE[f][1]<=d-1+(d==1)),key=lambda f:-SIZE[f][0]*SIZE[f][1])
        return ok[k%min(len(ok),3)] if ok else None
    k=0
    turned=lambda x,y,z,v:p(z,y,x,v)
    for i,(x,w) in enumerate(xs):  # every other stretch along the back is only one deep, for buildings that leave no more
        if i%2==0 and w>2: now[1]+=1; now[0]=now[1]; row(turned,1,x,i,min(w-1,4)); now[0]=None
    for i,(x,w) in enumerate(xs):
        for z,d,q in[(z,d,things) for z,d in zs]+[(Z-4,3,front)]+[(1,3,[t for t in things if t not in(van,minivan)])]*(i%2 or w<3):  # nothing parks tight against the back wall
            k+=1
            if open_ and q is not front and w<4 and (i+k)%2: continue  # room to drive between what is parked
            f=fit(q,w,d if q is things else 4,k)
            if f:
                a,c=SIZE[f]; at=x+(w-1-a)//2+(w==1)*0; add(f,max(x,at),z+max(0,(3-c)//2 if d==3 and z in(1,Z-4) else 0),k)
                # what room is left in a stretch takes something small, a step away
                if w-1-a>=2 and w>3: g=fit(things,2,2,k+1); g and all((x+w-2+i,1,z+j) not in B for i in(-1,0) for j in(-1,0,1)) and add(g,x+w-2,z,k+1)
    # along both sides a row one block wide against the rail: a building always leaves that much free
    for x in(1,X-2):
        for i,(z,d) in enumerate(zs):
            if d>2: add(row,x,z,i+x,min(d-1,3))
    # rail with a post in every stretch, and lamps at the corners
    px={x+w//2 for x,w in xs if w>2}|{0,X-1}; pz={z+d//2 for z,d in zs if d>2}|{0,Z-1}
    for x in range(X):
        if abs(x-gx)>3: rail(p,x,Z-1,x in px,x in(0,X-1),hedge)
        rail(p,x,0,x in px,hedge,hedge)
    for z in range(Z):
        for x in(0,X-1): rail(p,x,z,z in pz,z==Z-1 or hedge,hedge)
    # the way in: a frame of light over the path
    for u in(gx-3,gx+3): box(p,u,u,1,5,Z-1,Z-1,'gray_concrete')
    for u in(gx-2,gx+2): box(p,u,u,1,4,Z-1,Z-1,tube)
    box(p,gx-3,gx+3,5,5,Z-1,Z-1,gatecolor); box(p,gx-2,gx+2,6,6,Z-1,Z-1,sl('polished_deepslate')); box(p,gx-1,gx+1,4,4,Z-1,Z-1,sl('smooth_stone','top'))
    for u in(gx-1,gx+1): p(u,1,Z-1,'warped_fence_gate[facing=south,open=true]')  # what the mod lines up with the front door
    lo=min(y for _,y,_ in B); late=lambda v:any(t in v for t in('bars','wall','torch','fungus','roots','sprouts','chain','rod','trapdoor'))
    import neon; import os; os.makedirs('pk',exist_ok=True)
    open(f'pk/{name}.run','w').write(''.join(f'{x} {y-lo} {z} minecraft:{v}\n' for (x,y,z),v in sorted(B.items(),key=lambda e:(late(e[1]),e[0][1]))))
    open(f'pk/{name}.marks','w').write(''.join(f'{x} {y-lo} {z} {l}\n' for (x,y,z),l in neon.marks(B,yard=True).items()))
    open(f'pk/{name}.pieces','w').write(''.join(f'{x} {y-lo} {z} {n}\n' for (x,y,z),n in P.items() if (x,y,z) in B))
    open(f'pk/{name}.grow','w').write(repr({'x':[(a,a+w-1) for a,w in xs],'z':[(a,a+w-1) for a,w in zs],'y':[],'floors':[],'below':1-lo})+'\n'); print(name,X,'x',Z,'gate at',gx,len(B))
# ---- the grounds
def board(x,z,X,Z,gx,xs,zs):
    if z==Z-1: return 'waxed_copper_block' if (x-gx)%2 else 'black_concrete'  # the row of contacts along the street
    if x in(0,X-1) or z==0: return 'black_concrete'
    if abs(x-gx)<=1 and z>=Z//2: return 'polished_deepslate' if x!=gx else LIT if z%3==0 else 'lime_concrete'
    lines={a+w-1 for a,w in xs if w>2}; rows={a+d-1 for a,d in zs if d>2}|{4,Z-5}
    if x in lines and z in rows: return GOLD if (x+z)%3==0 else 'waxed_copper_block'
    return 'waxed_cut_copper' if x in lines or z in rows or x in(1,X-2) else 'dark_prismarine'
def bays(x,z,X,Z,gx,xs,zs):
    if x in(0,X-1) or z in(0,Z-1): return 'yellow_concrete' if (x+z)//2%2 else 'black_concrete'
    if abs(x-gx)<=2 and z>=Z//2: return 'white_concrete' if abs(x-gx)==2 else 'gray_concrete' if (z//2)%2 or x!=gx else 'yellow_concrete'
    lines={a+w-1 for a,w in xs if w>3}
    if x in lines and (z>=Z-5 or z<=4): return 'yellow_concrete'
    if z in(4,Z-5): return 'yellow_concrete'
    return 'light_gray_concrete' if (x in lines) else 'gray_concrete'
def garden(x,z,X,Z,gx,xs,zs):
    if x in(0,X-1) or z in(0,Z-1): return 'polished_deepslate'
    if abs(x-gx)<=1 and z>=Z//2: return 'smooth_stone' if x!=gx else PINK if z%4==0 else 'magenta_concrete'
    lines={a+w-1 for a,w in xs if w>2}; rows={a+d-1 for a,d in zs if d>2}|{4,Z-5}
    return 'smooth_stone' if x in lines or z in rows or x in(1,X-2) else 'warped_nylium' if (x//3+z//2)%4==0 else 'moss_block'
if __name__=='__main__':
    yard('yn',board,[chip,chip_small,sink,caps,resistor,coil,bollard,stack],[chip_small,resistor,caps,sink,lamp,vending],WALL,LIME,battery_row)
    yard('ym',bays,[van,container,lifter,minivan,packages,stack,charger,bin_],[minivan,packages,stack,lamp],WALL,GOLD,crates_row,open_=True)
    yard('yg',garden,[pool,glowbed,holo,planter_wide,planter,planter_one,bollard,bench],[planter_wide,holo,planter,bench,lamp],WALL,PINK,planter_row,hedge=True)
