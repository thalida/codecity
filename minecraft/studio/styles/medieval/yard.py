"""Three yards, each a whole plot: every block of the ground is drawn, and nothing is filled in by the game.
y 0 is street level here; the files are written one row up, since wells and ponds have a bottom."""
import hashlib
LX,LZ='spruce_log[axis=x]','spruce_log[axis=z]'; SOIL='farmland[moisture=7]'
FLOWER={'r':'poppy','o':'oxeye_daisy','u':'cornflower','n':'allium','y':'dandelion','i':'white_tulip','m':'azure_bluet'}
CROP={'1':'wheat[age=7]','2':'carrots[age=7]','3':'potatoes[age=7]','4':'beetroots[age=3]'}
AZ,FL='azalea_leaves[persistent=true]','flowering_azalea_leaves[persistent=true]'
def drift(seed,x,z,size):
    """A slow wave from 0 to 1 over the ground, so what follows it comes in patches."""
    at=lambda i,j:int(hashlib.md5(f'{seed}{i},{j}'.encode()).hexdigest(),16)%1000/1000
    i,j=int(x//size),int(z//size); a,b=(x/size-i),(z/size-j); a,b=a*a*(3-2*a),b*b*(3-2*b)
    return at(i,j)*(1-a)*(1-b)+at(i+1,j)*a*(1-b)+at(i,j+1)*(1-a)*b+at(i+1,j+1)*a*b
LOOSE='. ,f#%'  # grass and paths belong to nothing
def put(p,x,z,c):
    """One letter of a drawing, from the ground up."""
    bush=lambda y,v=AZ:p(x,y,z,v,'plants' if v==FL else 'hedge')
    if c in '. ': pass
    elif c==',': p(x,1,z,'short_grass','tufts')
    elif c=='f': p(x,1,z,'fern','tufts')
    elif c in FLOWER: p(x,0,z,'podzol','bed'); p(x,1,z,FLOWER[c],'flowers')
    elif c in CROP: p(x,0,z,SOIL); p(x,1,z,CROP[c],'crops')
    elif c=='5': p(x,0,z,'podzol','bed'); p(x,1,z,'pumpkin','pumpkins')
    elif c=='B': p(x,0,z,'podzol','bed'); bush(1)
    elif c=='F': p(x,0,z,'podzol','bed'); bush(1,FL)
    elif c=='D': p(x,0,z,'podzol','bed'); bush(1); bush(2)
    elif c=='V': p(x,0,z,'podzol','bed'); bush(1); bush(2,FL)
    elif c=='G': p(x,0,z,'podzol','bed'); bush(1); bush(2); bush(3)
    elif c=='L': p(x,1,z,LX)
    elif c=='I': p(x,1,z,LZ)
    elif c=='-': p(x,0,z,LX)
    elif c=='|': p(x,0,z,LZ)
    elif c=='O': p(x,1,z,'spruce_log[axis=y]')
    elif c=='C': p(x,1,z,'cobblestone','damp rubble')
    elif c=='S': p(x,0,z,'cobblestone','paving'); p(x,1,z,'cobblestone_slab[type=bottom]','damp rubble')
    elif c=='s': p(x,1,z,'spruce_slab[type=bottom]')
    elif c=='M': p(x,1,z,LX); p(x,2,z,LX)
    elif c=='N': p(x,1,z,LZ); p(x,2,z,LZ)
    elif c=='h': p(x,1,z,'hay_block[axis=x]','loose hay')
    elif c=='H': p(x,1,z,'hay_block[axis=z]'); p(x,2,z,'hay_block[axis=x]','loose hay')
    elif c=='a': p(x,1,z,'barrel[facing=up]')
    elif c=='A': p(x,1,z,'barrel[facing=south]'); p(x,2,z,'barrel[facing=up]')
    elif c=='k': p(x,1,z,'composter[level=6]')
    elif c=='W': p(x,1,z,'water_cauldron[level=3]','water tub')
    elif c=='#': p(x,0,z,'dirt_path','path')
    elif c=='%': p(x,0,z,'dirt_path','path edge')
    elif c in '~@': p(x,-1,z,'dirt'); p(x,0,z,'water','pond'); c=='@' and p(x,1,z,'lily_pad','lily')
    elif c=='e': p(x,1,z,'spruce_log[axis=y]'); p(x,2,z,'beehive[facing=south]')
    elif c=='j': p(x,0,z,'podzol','bed'); p(x,1,z,AZ,'hedge foot'); p(x,2,z,'spruce_fence')
    elif c=='z': p(x,1,z,'decorated_pot[facing=south]')
    elif c=='b': p(x,0,z,'podzol','bed'); p(x,1,z,'sweet_berry_bush[age=3]','crops')
    elif c=='T': p(x,1,z,'cobblestone_wall','damp rubble'); p(x,2,z,'spruce_fence'); p(x,3,z,'lantern[hanging=false]')
    elif c=='P': p(x,0,z,'dirt_path','path edge'); p(x,1,z,'spruce_fence'); p(x,2,z,'hay_block[axis=y]'); p(x,3,z,'carved_pumpkin[facing=south]'); [p(u,2,z,'spruce_fence') for u in(x-1,x+1)]
    else: raise ValueError(c)
# ---------- things that take more than one letter; x,z is their back left corner
def little_roof(p,x,y,z,w):
    """Three deep, its slope to the street: wood at both ends and along the ridge, slates between, like the big roofs."""
    for u in range(w):
        m,l=('spruce','roof edge') if u in(0,w-1) else ('deepslate_tile','roof')
        for v,f in((-1,'south'),(1,'north')): p(x+u,y,z+v,f'{m}_stairs[facing={f},half=bottom]',l)
        p(x+u,y,z,'spruce_planks','roof edge'); p(x+u,y+1,z,'spruce_slab[type=bottom]','roof edge')
def well(p,x,z):  # 5 wide, 3 deep: a stone ring round real water, two posts and a small roof
    for u in(1,2,3):
        for v in(0,1,2): p(x+u,0,z+v,'cobblestone','paving')
    p(x+2,-1,z+1,'cobblestone'); p(x+2,0,z+1,'water','pond')
    for u,v in((1,0),(3,0),(1,2),(3,2)): p(x+u,1,z+v,'cobblestone_slab[type=bottom]','damp rubble')
    for v,f in((0,'south'),(2,'north')): p(x+2,1,z+v,f'cobblestone_stairs[facing={f},half=bottom]','damp rubble')
    for u in(1,3): p(x+u,1,z+1,'cobblestone','damp rubble'); p(x+u,2,z+1,'spruce_fence'); p(x+u,3,z+1,'spruce_fence')
    little_roof(p,x,4,z+1,5)
    p(x+2,3,z+1,'lantern[hanging=true]')
def cart(p,x,z):  # 5 wide, 3 deep, tipped on its handles
    for u in(0,1,2): p(x+u,1,z+1,'spruce_slab[type=top]')
    for v,f in((0,'north'),(2,'south')): p(x+1,1,z+v,f'dark_oak_trapdoor[facing={f},half=bottom,open=true]')
    p(x,2,z+1,'barrel[facing=up]'); p(x+1,2,z+1,'hay_block[axis=x]'); p(x+2,2,z+1,'hay_block[axis=z]','loose hay'); p(x+1,3,z+1,'hay_block[axis=x]','loose hay')
    for u in(3,4): p(x+u,1,z+1,'spruce_fence_gate[facing=south,open=false]')
def stall(p,x,z):  # 5 wide, 4 deep: a counter to the street under a striped awning
    for u in(0,4):
        for v in(0,3):
            for y in(1,2,3): p(x+u,y,z+v,'spruce_fence')
    for u in(1,2,3): p(x+u,1,z+3,'barrel[facing=south]' if u!=2 else 'spruce_planks'); p(x+u,2,z+3,'spruce_slab[type=bottom]' if u==2 else 'potted_red_tulip' if u==1 else 'lantern[hanging=false]')
    p(x+1,2,z+3,'potted_red_tulip','potted flower')
    p(x+1,1,z,'barrel[facing=up]'); p(x+2,1,z,'pumpkin','pumpkins'); p(x+3,1,z,'hay_block[axis=x]','loose hay')
    for u in range(5):
        c='white_wool' if u%2 else 'brown_wool'
        for v in range(4): p(x+u,4,z+v,c,('torn ' if 0<u<4 and 0<v<3 else '')+('light cloth' if u%2 else 'dark cloth'))
def woodshed(p,x,z,w=5):  # logs in the dry under a sloping roof, open to the yard
    for u in range(w):
        p(x+u,3,z,'spruce_planks','roof edge'); p(x+u,3,z+1,'spruce_slab[type=top]','roof edge'); p(x+u,3,z+2,'spruce_slab[type=bottom]','roof edge')
        for y in(1,2): p(x+u,y,z,'spruce_log[axis=z]' if 0<u<w-1 else 'dark_oak_log[axis=y]')
    for u in(0,w-1):
        for y in(1,2): p(x+u,y,z+2,'spruce_fence')
    p(x+1,1,z+1,LZ); p(x+w-2,1,z+1,'barrel[facing=up]')
def arbor(p,x,z):  # 5 wide, 2 deep: a bench under leaves, open to the house
    for u in(0,4):
        for v in(0,1):
            for y in(1,2,3): p(x+u,y,z+v,'spruce_fence')
    for u in range(5):
        p(x+u,4,z,'spruce_slab[type=bottom]','beams'); p(x+u,4,z+1,AZ if u!=3 else FL,'hedge')
    [p(u,y,v,AZ,'hedge foot') for u,y,v in((x,3,z),(x+4,2,z+1),(x+4,3,z+1),(x+4,3,z))]
    for u in(1,2,3): p(x+u,1,z+1,'spruce_stairs[facing=south,half=bottom]')
def hives(p,x,z,w=3):  # a shelf of beehives under a small roof
    for u in range(w): p(x+u,1,z,'spruce_slab[type=top]' if 0<u<w-1 else 'spruce_log[axis=y]'); p(x+u,2,z,'beehive[facing=north]'); p(x+u,3,z,'spruce_slab[type=bottom]','roof edge')
def bench(p,x,z,w=2):
    for u in range(w): p(x+u,1,z,'spruce_stairs[facing=south,half=bottom]')
def coop(p,x,z):  # 4 wide, 3 deep: a hen house on legs, with a ramp
    for u in range(4):
        for v in(0,1): p(x+u,2,z+v,'spruce_planks'); p(x+u,1,z+v,'spruce_fence' if u in(0,3) else 'hay_block[axis=x]' if v==0 else 'air')
    for u in(1,2): p(x+u,2,z+1,'spruce_trapdoor[facing=south,half=bottom,open=true]')
    for u in range(4): p(x+u,3,z,'spruce_planks','roof edge'); p(x+u,3,z+1,'spruce_slab[type=bottom]','roof edge')
def awning(p,x,z,w=4):  # poles and a plank roof with leaves over it, things kept under it
    for u in(0,w-1):
        for v in(0,2):
            for y in(1,2): p(x+u,y,z+v,'spruce_fence')
    for u in range(w):
        for v in range(3): p(x+u,3,z+v,'spruce_planks' if u in(0,w-1) and v in(0,2) else 'spruce_slab[type=top]','roof edge')
    p(x,4,z,AZ,'hedge'); p(x+1,4,z,FL,'plants'); p(x,4,z+1,AZ,'hedge')
    p(x+1,1,z+1,'barrel[facing=up]'); p(x+1,1,z,'barrel[facing=south]'); p(x+1,2,z,'barrel[facing=up]'); p(x+2,1,z,'composter[level=4]'); p(x+2,1,z+1,'hay_block[axis=x]','loose hay')
FN=dict(well=well,cart=cart,stall=stall,woodshed=woodshed,arbor=arbor,hives=hives,bench=bench,coop=coop,awning=awning)

W=[6,5,4,3,1]; D=[5,4,3,1]; BORDER,LANE,NEAR=4,2,3; SIDE=4 # fence, a path two wide that still gets past a building filling its plot, and one row of plants
def yard(name,run,post,gate,paving,front,back,near,side,verge,wild):
    """front/back/near[side][i]: rows as seen with the house at the top of the front ones, then (thing, column, row)."""
    B={}; L={}; P={}; now=[None,0]  # the piece being drawn, and how many there are
    def p(x,y,z,v,l=None):
        L.pop((x,y,z),None); P.pop((x,y,z),None)
        if now[0]: P[x,y,z]=now[0]
        if v=='air': B.pop((x,y,z),None); return
        B[x,y,z]=v
        if l: L[x,y,z]=l
    x=SIDE; xs=[]
    for s in 'LR':
        for i,w in enumerate(W): xs.append((s,i,x,w)); x+=w
        if s=='L': gx=x+3; x+=7
    X=x+SIDE; z=1+BORDER+LANE+NEAR; zs=[]
    for s in 'BF':
        for i,d in enumerate(D): zs.append((s,i,z,d)); z+=d
        if s=='B': mid=z; z+=1
    Z=z+NEAR+LANE+BORDER+1
    for x in range(X):
        for z in range(Z): p(x,0,z,'grass_block','lawn')
    fb=Z-1-BORDER; fl=fb-LANE; fn=fl-NEAR; bb=1; bl=1+BORDER; bn=bl+LANE
    # the lane along the fronts and backs, and the way in
    ragged=lambda x,k:int(hashlib.md5(f'{name}{x}{k}'.encode()).hexdigest(),16)%3
    for at in(fl,bl):
        for x in range(2,X-2):
            for v in range(LANE): p(x,0,at+v,'dirt_path','path')
            if ragged(x,at)==0: p(x,0,at-1,'dirt_path','path edge')
    # and down both sides, so the way round the house joins up
    for z in range(bl,fl+LANE):
        for x in(1,2,X-3,X-2): p(x,0,z,'dirt_path','path')
    for z in range(mid,Z):
        for x in(gx-1,gx,gx+1): p(x,0,z,*paving)
        for x in(gx-2,gx+2):
            if ragged(x,z)==0: p(x,0,z,'dirt_path','path edge')
    def piece(thing,*at): now[1]+=1; now[0]=now[1]; thing(*at); now[0]=None
    def draw(scene,x,z,w,d):
        rows,*things=scene; rows=[q[:w] for q in rows[:d]] if d<3 or w<3 else rows; assert len(rows)<=d,(name,rows)
        for v,row in enumerate(rows):
            assert len(row)<=w,(name,row,w)
            for u,c in enumerate(row): c in LOOSE and put(p,x+u,z+v,c)
        left={(u,v):c for v,row in enumerate(rows) for u,c in enumerate(row) if c not in LOOSE}
        while left:  # one bed or heap: letters side by side
            bed=[min(left)]; add=lambda q:[put(p,x+u,z+v,left.pop((u,v))) for u,v in q]
            for u,v in bed: bed+=[c for c in((u+1,v),(u-1,v),(u,v+1),(u,v-1)) if c in left and c not in bed]
            piece(add,bed)
        for f,u,v,*a in things: piece(FN[f],p,x+u,z+v,*a)
    def small(k,n,x,z,w,d):
        """Little beds and piles with a step between them, so a building takes away only the ones it reaches."""
        across=[(0,w)] if w<4 else [(0,w//2),(w//2+1,w-w//2-1)]; deep=[(0,d)] if d<4 else [(0,2),(3,d-3)]
        for i,(u,wide) in enumerate(across):
            for j,(v,far) in enumerate(deep):
                f=PLOTS[(k+i*3+j*2+ord(name[1]))%len(PLOTS)]
                if f in(heap,chopping,hivepair) and (wide<3 or far<2): f=rows
                draw(([q[:wide] for q in f(wide,far,n+i+j,name)][:far],),x+u,z+v,wide,far)
    draw(MIDDLE,gx-3,bb,7,BORDER)
    for s,i,x,w in xs:
        draw(front[s][i],x,fb,w,BORDER); draw(back[s][i],x,bb,w,BORDER)
        for at,turn in((fn,1),(bn,-1)):  # one long bed along each lane, with a gap to step through at every stretch
            draw((lanebed(w,i+(s=='R')*2+(turn<0),name)[::turn],),x,at,w,NEAR)
    # the ground around the house is planted as well: whatever the house would stand on is left out whole
    for a,(s,i,x,w) in enumerate(xs):
        for b,(t,j,z,d) in enumerate(zs):
            if w>2 and d>2: small(a*3+b*5,a+b,x+(s=='R'),z+(t=='F'),w-1,d-1) if (w,d) not in BIG[name] else draw(BIG[name][w,d],x+(s=='R'),z+(t=='F'),w-1,d-1)
    for b,(t,j,z,d) in enumerate(zs):  # the strip behind the house, in line with the gate
        if t=='B' and d>2: small(b*5+1,b,gx-3,z,7,d-1)
    # one row of plants on the house side of each side path
    for s,i,z,d in zs+[('F',9,fn,NEAR)]:
        for x,k in((3,0),(X-4,1)):
            for v,c in enumerate(side[(i+k*2+(s=='F'))%len(side)][:d]): put(p,x,z+v,c)
    for x in(1,X-2):
        for z,c in((bb,'D'),(bb+1,'B'),(fb+3,'D'),(fb+2,'V'),(fb+1,'B')): put(p,x,z,c)
        put(p,2 if x==1 else X-3,fb+3,'B'); put(p,2 if x==1 else X-3,bb,'D')
    for v,(l,r) in enumerate(verge): put(p,gx-2,fb+v,l); put(p,gx+2,fb+v,r); put(p,gx-3,fb+v,l if l in 'BDV' else '.'); put(p,gx+3,fb+v,r if r in 'BDV' else '.')
    # the fence itself, with a post wherever a stretch ends
    px={x+w//2 for _,_,x,w in xs if w>2}|{0,X-1,gx-3,gx+3}; pz={z+d//2 for _,_,z,d in zs if d>2}|{0,Z-1,fb,bl}
    for x in range(X):
        if abs(x-gx)>=3: (post if x in px else run)(p,x,Z-1)
        (post if x in px else run)(p,x,0)
    for z in range(Z):
        for x in(0,X-1): (post if z in pz else run)(p,x,z)
    gate(p,gx,Z-1)
    # a step of open ground between one stretch and the next and beside the gate: what touches is taken away together
    def step(x,z):
        up=[B[x,y,z] for y in(1,2,3) if (x,y,z) in B and (x,1,z) in B]
        if up and not any(t in v for v in up for t in('log','planks','slab','stairs','fence','barrel','hay','cobble','brick','lantern','composter','cauldron','nest','hive','pumpkin','trapdoor')):
            for y in(1,2,3): p(x,y,z,'air')
            p(x,0,z,'grass_block','lawn')
    for r in(*range(bb,bl),*range(fb,fb+BORDER)):
        for _,_,x,w in xs:
            if w>1: step(x+w-1,r)
        for x in(gx-3,gx+3): step(x,r)
    for x in(1,2,3,X-2,X-3,X-4):
        for r in(bl-1,fb): step(x,r)
        for _,_,z,d in zs:
            if d>1: step(x,z+d-1)
    # tufts of grass on whatever lawn is left, away from things so they stay when a building cuts something off
    for x in range(1,X-1):
        for z in range(1,Z-1):
            if L.get((x,0,z))!='lawn' or (x,1,z) in B: continue
            if any((x+a,1,z+b) in B and L.get((x+a,1,z+b)) not in('tufts','fallen leaves') for a,b in((0,1),(1,0),(0,-1),(-1,0))): continue
            if int(hashlib.md5(f'{name}{x},{z}'.encode()).hexdigest(),16)%100<wild and not(SIDE<=x<X-SIDE and bn<=z<fl): p(x,1,z,'fern' if (x+z)%5==0 else 'short_grass','tufts')
            elif int(hashlib.md5(f'{name}{x}.{z}'.encode()).hexdigest(),16)%100<35: p(x,1,z,'leaf_litter[segment_amount=3]','fallen leaves')
    # trodden earth between the vegetable beds
    for x in range(SIDE,X-SIDE):
        for z in range(bn,fl):
            if L.get((x,0,z))=='lawn' and ((x,1,z) not in B or L.get((x,1,z)) in('tufts','fallen leaves')) and any(B.get((x+a,0,z+b))==SOIL for a,b in((0,1),(1,0),(0,-1),(-1,0))): p(x,1,z,'air'); p(x,0,z,'dirt_path','path edge')
    # and flowers standing one by one, in drifts of a kind, with worn earth between: a building takes only the ones under it
    for x in range(SIDE,X-SIDE):
        for z in range(bn,fl):
            if L.get((x,0,z))!='lawn' or (x,1,z) in B and L.get((x,1,z)) not in('tufts','fallen leaves'): continue
            worn=drift(name+'w',x,z,3.2)
            if worn>.68:
                p(x,1,z,'air'); p(x,0,z,'dirt_path','worn ground'); continue
            p(x,1,z,'air')
            if (x+z)%2 or worn>.62: continue
            if any((x+a,1,z+b) in B and L.get((x+a,1,z+b)) not in('tufts','fallen leaves') for a,b in((0,1),(1,0),(0,-1),(-1,0))): continue
            k=drift(name+'k',x,z,4.0); roll=int(hashlib.md5(f'{name}{x};{z}'.encode()).hexdigest(),16)%100
            if roll<88: p(x,1,z,*((FLOWER[KIND[name][0]],'flowers') if k<.4 else ('short_grass','tufts') if k<.5 else (FLOWER[KIND[name][1]],'flowers') if k<.6 else ('bush','tufts')))
    # in a bush more than one high only the top can die off, so nothing is left hanging
    tall=lambda c:'leaves' in B.get(c,'') and L.get(c) in('hedge','plants')
    for (x,y,z) in [c for c in B if tall(c)]:
        if tall((x,y+1,z)): L[x,y,z]='hedge foot'
        elif tall((x,y-1,z)) or L.get((x,y-1,z))=='hedge foot': L[x,y,z]='hedge top'
    # a path turns to plain dirt under a solid block, so it is drawn that way
    for (x,y,z),v in list(B.items()):
        if v=='dirt_path' and y==0 and any(t in B.get((x,1,z),'') for t in('log','planks','barrel','hay','composter','pumpkin','stone','leaves','slab[type=top')): p(x,0,z,'dirt')
    late=lambda v:any(t in v for t in('lantern','fence','wall','trapdoor','lily','tulip','grass]','fern'))
    order=sorted(B.items(),key=lambda e:(late(e[1]),e[0][1]))
    lo=min(y for _,y,_ in B)  # the files count from the lowest row
    open(f'pk/{name}.run','w').write(''.join(f'{x} {y-lo} {z} minecraft:{v}\n' for (x,y,z),v in order))
    open(f'pk/{name}.marks','w').write(''.join(f'{x} {y-lo} {z} {l}\n' for (x,y,z),l in L.items()))
    open(f'pk/{name}.pieces','w').write(''.join(f'{x} {y-lo} {z} {n}\n' for (x,y,z),n in P.items() if (x,y,z) in B))
    G={'x':[(a,a+w-1) for _,_,a,w in xs],'z':[(a,a+w-1) for _,_,a,w in zs],'y':[],'floors':[],'below':1-lo}
    open(f'pk/{name}.grow','w').write(repr(G)+'\n'); print(name,X,'x',Z,'gate at',gx,len(B),'blocks')
def gate_leaves(p,gx,z):
    """Both halves of the gate, swung back into the yard so the way in stays clear."""
    for x in(gx-2,gx+2): p(x,1,z,'spruce_fence_gate[facing=east,open=false]'); [p(x,y,z,'air') for y in(2,3)]
E1=([''],)
# behind the houses: full beds edge to edge, wood in the dry, a heap to rot. Shared by all three, in another order
VEG={6:(['------','|2233|','|2233|','------'],),5:(['-----','11111','11111','-----'],),4:(['----','|44|','|44|','----'],),3:(['Aa.','k.,','%%.'],),1:(['D','B'],)}
VEG2={6:(['......'],('woodshed',0,0,6)),5:(['11111','11P11','11111','-----'],),4:(['....'],('coop',0,0)),3:(['DVD','ohr','.,.'],),1:(['B','f'],)}
VEG3={6:(['555D5D','5B5555','------'],),5:(['DDBDD','WAaNN','.....'],),4:(['HHhk','h.%%'],),3:(['---','33|','33|','---'],),1:(['D','.'],)}
# pieces for the ground around the house, w by d, each a thing of its own with a gap around it
KIND={'ya':'onumi','yb':'unomi','yc':'yryor'}
def flowerbed(w,d,n,y): return [''.join('BF'[(u+n)%3==0] if v==0 else KIND[y][(v+n)%5] for u in range(w)) for v in range(d)]
def rows(w,d,n,y): return ['1234'[n%4]*w]*d
def corner(w,d,n,y): return ['DVB'[n%3]+'BF'[n%2]*(w-1) if v==0 else ('B'+KIND[y][n%5]*(w-2)+'.' if v==1 else 'B'+'.'*(w-1)) for v in range(d)]
def pumpkins(w,d,n,y): return [''.join('5' if (u*2+v+n)%4==0 else 'BF'[u%2] if (u+v+n)%2==0 else ',' for u in range(w)) for v in range(d)]
def heap(w,d,n,y): return ([['HHh','%h%'],['LLL','NN%'],['Aa%','%ka']][n%3])
def grass(w,d,n,y): return ['']
def lanebed(w,n,y):
    """Three rows from the house side to the lane: bushes at the back, then two of flowers or vegetables."""
    if w<3: return ['','','']
    a,c=KIND[y][n%5],KIND[y][(n+1)%5]; veg='1234'[n%4]
    return [''.join('BFBV'[(u//2+n)%4] if u%2==0 else '.' for u in range(w)),'',(veg if n%2 else ''.join((a,c)[u%2] for u in range(w-1)))*(w-1 if n%2 else 1)]
def beans(w,d,n,y): return ['j'*w if v%2==0 else '24'[n%2]*w for v in range(d)]
def hivepair(w,d,n,y): return [('e'+'.'*(w-2)+'e')[:w]]+[KIND[y][n%5]*w]*(d-1)
def chopping(w,d,n,y): return [['OLL','%%N'],['az.','%%M'],['bbb','bbb']][n%3]
PLOTS=[flowerbed,beans,corner,rows,hivepair,pumpkins,chopping,flowerbed,heap,rows]
# the largest spots hold something built
BIG={'ya':{(6,5):(['....','....','....',''],('arbor',0,1)),(5,4):(['....'],('coop',0,0))},
     'yb':{(6,5):(['....'],('woodshed',0,0,5)),(5,4):(['....','.kA.','....'],('hives',0,0,3))},
     'yc':{(6,5):(['.....'],('stall',0,0)),(6,4):(['.....'],('cart',0,0)),(5,4):(['....'],('awning',0,0,4))}}
MIDDLE=(['DB.VBBD','-------','2222444','2222444'],)  # behind the house, over the columns of the gate
# ---------- low stone wall, cobbled path: the flower garden, with the well
def pillar(p,x,z): p(x,1,z,'stone_bricks','stone foot'); p(x,2,z,'stone_brick_slab[type=bottom]','stone foot')
def stone_gate(p,gx,z):
    for x in(gx-2,gx+2):
        for y in(1,2,3): p(x,y,z,'stone_bricks','stone foot')
        p(x,4,z,'stone_brick_slab[type=bottom]','stone foot')
    for x,f in((gx-3,'east'),(gx+3,'west')): p(x,1,z,'stone_bricks','stone foot'); p(x,2,z,f'stone_brick_stairs[facing={f},half=bottom]','stone foot')
    for x,f in((gx-1,'west'),(gx+1,'east')): p(x,3,z,f'stone_brick_stairs[facing={f},half=top]','stone foot'); p(x,4,z,f'stone_brick_stairs[facing={"east" if f=="west" else "west"},half=bottom]','stone foot')
    p(gx,4,z,'stone_bricks','stone foot'); p(gx,5,z,'stone_brick_slab[type=bottom]','stone foot'); p(gx,3,z,'lantern[hanging=true]')
    gate_leaves(p,gx,z-1)
yard('ya',lambda p,x,z:p(x,1,z,'cobblestone_wall','garden wall'),pillar,stone_gate,('cobblestone','paving'),
 {'L':[(['oooooo','nnnnnn','rrBrrr','BDDBVB'],),(['SSSSS','SioiS','SnnnS','BVDBB'],),(['....'],('bench',1,1,2),('bench',1,1,2)),(['mm.','uuo','BuD','DBV'],),(['.','o','B','D'],)],
  'R':[(['......','B....B','V....D','D,ff,B'],('well',0,0)),(['mmmmm','uuuuu','rFrrB','DBBVD'],),(['SSSS','SrrS','SooS','BDVB'],),(['.T.','ini','nBn','DVB'],),(['.','n','F','B'],)]},
 {'L':[VEG[w] for w in W],'R':[VEG2[w] for w in W]},
 {'L':[(['.BVB..','.oioF.'],),(['.BF..','.ouo.'],),(['.nB.','.un.'],),(['.a.'],),E1],'R':[(['.Aa.B.','.k..i.'],),(['.FBB.','.rro.'],),(['.F..','.iB.'],),(['.h.'],),E1]},
 ['DB,.f','B.VB,','.fBDB'],[('.','.'),('o','m'),('F','B'),('B','D')],20)
# ---------- clipped hedge, earth path, a small roofed gate: the herb garden, with a trellis, hives and a pond
def hedge(p,x,z): p(x,0,z,'podzol','bed'); p(x,1,z,AZ,'hedge')
def hedge2(p,x,z): hedge(p,x,z); p(x,2,z,AZ,'hedge')
def roof_gate(p,gx,z):
    q=z-1
    for x in(gx-2,gx-3,gx+2,gx+3): hedge2(p,x,z)
    for x in(gx-2,gx+2):
        for y in(1,2,3): p(x,y,q,'spruce_log[axis=y]','frame')
    for x,f in((gx-1,'west'),(gx+1,'east')): p(x,3,q,f'dark_oak_stairs[facing={f},half=top]','beams')
    little_roof(p,gx-3,4,q,7); p(gx,3,q,'lantern[hanging=true]')
    for x in(gx-1,gx+1): p(x,1,q,"spruce_fence_gate[facing=south,open=true]")  # in line with the posts, so a building that fills its plot leaves it whole
yard('yb',hedge,hedge2,roof_gate,('dirt_path','path'),
 {'L':[(['nnunnu','nnunnu','oooBoo','BVBDDB'],),(['.....','.....','m...m','FBVBD'],('hives',1,1,3)),(['nnnn','uuuu','iiBi','VBDB'],),(['.S.','u@S','S~~','BDV'],),(['.','u','B','V'],)],
  'R':[(['f.SS..','S~~~S.','B~@~~S','DVBfSB'],),(['.....','.....','unonu','BVDBV'],('arbor',0,0)),(['oooo','nnnn','nnun','BDBV'],),(['.T.','mrm','rFr','BDB'],),(['.','m','B','D'],)]},
 {'L':[VEG2[w] for w in W],'R':[VEG3[w] for w in W]},
 {'L':[(['.BDB..','.nuuo.'],),(['.FB..','.nBu.'],),(['.im.','.mB.'],),(['.k.'],),E1],'R':[(['.unnu.','.uFBn.'],),(['.BBF.','.ooo.'],),(['.Wa.'],),(['.B.','.y.'],),E1]},
 ['B,FD.','DVB.f','f.BB,'],[('.','.'),('n','u'),('B','F'),('B','B')],26)
# ---------- timber fence on posts, earth path, a tall frame at the gate: the work yard, with a stall, a cart and hay
def frame_gate(p,gx,z):
    for x in(gx-2,gx+2):
        for y in(1,2,3): p(x,y,z,'dark_oak_log[axis=y]','frame')
    for x in range(gx-3,gx+4): p(x,4,z,'dark_oak_slab[type=bottom]' if abs(x-gx)==3 else LX,'beams' if abs(x-gx)==3 else 'frame')
    for x,f in((gx-1,'west'),(gx+1,'east')): p(x,3,z,f'dark_oak_stairs[facing={f},half=top]','beams')
    p(gx,3,z,'lantern[hanging=true]'); gate_leaves(p,gx,z-1)
def timber(p,x,z): p(x,1,z,'dark_oak_log[axis=y]','frame'); p(x,2,z,'dark_oak_slab[type=bottom]','beams')
yard('yc',lambda p,x,z:p(x,1,z,'spruce_fence','fence'),timber,frame_gate,('dirt_path','path'),
 {'L':[(['%%%%%%','%%%%%%','%%%%%%','DBrVBB'],('woodshed',0,0,6)),(['11111','11111','LLLLL','BrBVr'],),(['.%%.','%Aa%','%A%%','BVyD'],),(['%h%','hH%','BHD','yBV'],),(['%','y','B','D'],)],
  'R':[(['%%%%%%','%%%%%%','%%%%%%','%%%%%%'],('stall',0,0)),(['%%%%%','%%%%%','%%%%%','ByVBr'],('cart',0,0)),(['%%%%','%WA%','%%a%','DBVB'],),(['.T.','yry','ryF','BDV'],),(['%','%','B','B'],)]},
 {'L':[VEG3[w] for w in W],'R':[VEG[w] for w in W]},
 {'L':[(['.NNN..','.III..'],),E1,(['.h%.','.Hh.'],),(['.O.'],),E1],'R':[(['%%Aa%.','.%k%..'],),(['.NN%.'],),E1,(['.B.'],),E1]},
 ['BD,.F','V.BD.','fB.D,'],[('.','.'),('y','%'),('F','r'),('B','V')],16)
