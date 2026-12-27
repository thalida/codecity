"""The medieval pack: which buildings, labels and palettes. gen.py turns this into the pack's files."""
import os
class Ints(list): pass
LABELS=['frame','beams','roof edge','roof','worn roof','rafters','loose trim','loose beam','carved stone','roof boards','roof valley','stone foot','damp stone','stone','damp rubble','rubble','damp rubble steps','rubble steps','plants','overgrowth','climbing weeds','fallen stones','bars','moss','cobweb','boards','loose board','shutters','loose shutter','loose window','chimney fire','chimney hay','hedge','hedge foot','hedge top','fence','paving','path','path edge','worn ground','flowers','crops','light cloth','dark cloth','torn light cloth','torn dark cloth','potted flower','loose hay','pond','lily','water tub','garden wall','door','second door','fallen leaves','pumpkins','lawn','bed','tufts']
def g(src,often=1,most=None,yard=False):
    """A building whose repeats and floors come from its design."""
    G=eval(open(f'pk/{src}.grow').read()); d={'floors':Ints(G['floors'])} if G['floors'] else {}
    for k,a in(('across','x'),('back','z'),('up','y')):
        if G[a]: d[k]=Ints(v for s in sorted(G[a]) for v in s)
    if most: d['most floors']=most
    if often!=1: d['frequency']=often
    if yard: d['yard']=True
    return d
BUILDINGS={'hut':('o',g('o',most=3)),'cottage':('g',g('g')),'townhouse':('h',g('h',most=6)),'hall':('k',g('k',most=5)),
 'tower':('t',g('t')),'tall_tower':('u',g('u',most=14)),
 'great_tower':('w',g('w')),'manor':('l',g('l',most=7)),
 'stone_wall_yard':('ya',g('ya',yard='ya')),'hedge_yard':('yb',g('yb',yard='yb')),'fence_yard':('yc',g('yc',yard='yc'))}
AROUND=2; AGES=(90,100)  # which file ages use the pack
TL,BR,CD='deepslate_tiles','deepslate_bricks','cobbled_deepslate'; SB,MB,CB='stone_bricks','mossy_stone_bricks','cracked_stone_bricks'; CO,AN,MC='cobblestone','andesite','mossy_cobblestone'
COLORS=['red','orange','yellow','green','lime','cyan','light_blue','blue','purple','magenta','pink']
PALETTES={'Slate':{'patch':4,'blocks':{
 'frame':{0:['spruce_log'],50:[('spruce_log',60),('dark_oak_log',40)],100:[('dark_oak_log',65),('spruce_log',20),('stripped_dark_oak_log',15)]},
 'beams':{0:['dark_oak_planks']},
 'roof edge':{0:['spruce_planks'],50:[('spruce_planks',80),('dark_oak_planks',20)],100:[('dark_oak_planks',65),('spruce_planks',35)]},
 'roof':{0:[TL],50:[(TL,40),(BR,35),(CD,25)],100:[(TL,20),(BR,25),(CD,40),(MC,15)]},
 'worn roof':{0:[TL],50:[(TL,40),(BR,35),(CD,25)],100:[('air',75),(CD,25)]},
 'rafters':{0:[TL],50:[(TL,40),(BR,35),(CD,25)],100:[('dark_oak_planks',75),(CD,25)]},
 'loose trim':{100:['air']},'loose beam':{0:['dark_oak_planks'],100:['air']},'carved stone':{0:['chiseled_stone_bricks']},
 'roof boards':{0:['dark_oak_planks'],100:[('air',55),('dark_oak_planks',45)]},
 'roof valley':{0:[TL],50:[(BR,40),(CD,35),(MC,25)],100:[(BR,20),(CD,35),(MC,45)]},
 'stone foot':{0:[SB],50:[(SB,35),(MB,35),(MC,30)],100:[(CB,30),(MB,35),(MC,35)]},
 'damp stone':{0:[SB],50:[(SB,50),(MB,50)],100:[(CB,40),(MB,60)]},
 'stone':{0:[SB],50:[(SB,70),(CB,20),(MB,10)],100:[(SB,20),(CB,45),(MB,35)]},
 'damp rubble':{0:[(CO,70),(AN,30)],50:[(CO,35),(AN,20),(MC,45)],100:[(CO,15),(AN,10),(MC,75)]},
 'rubble':{0:[(CO,70),(AN,30)],50:[(CO,60),(AN,25),(MC,15)],100:[(CO,40),(AN,15),(MC,45)]},
 'damp rubble steps':{0:[(CO,70),(AN,30)],50:[(CO,35),(AN,20),(MC,45)],100:[(CO,15),(AN,10),(MC,75)]},
 'rubble steps':{0:[(CO,70),(AN,30)],50:[(CO,60),(AN,25),(MC,15)],100:[(CO,40),(AN,15),(MC,45)]},
 'plants':{0:['flowering_azalea_leaves'],50:[('azalea_leaves',65),('pale_oak_leaves',35)],100:[('pale_oak_leaves',60),('mangrove_roots',40)]},
 'overgrowth':{0:['air'],50:['azalea_leaves'],100:[('azalea_leaves',15),('pale_oak_leaves',55),('mangrove_roots',30)]},
 'climbing weeds':{0:['air'],100:[('azalea_leaves',15),('pale_oak_leaves',50),('mangrove_roots',35)]},
 'fallen stones':{0:['air'],100:[('cobbled_deepslate',50),('mossy_cobblestone',50)]},
 'bars':{100:[('iron_bars',45),('air',55)]},
 'moss':{0:['air'],50:['moss_carpet']},
 'cobweb':{0:['air'],50:['cobweb']},
 'boards':{0:['air'],50:['spruce_trapdoor'],100:[('spruce_trapdoor',50),('air',50)]},
 'loose board':{0:['air'],50:['spruce_trapdoor'],100:['air']},
 'shutters':{0:['spruce_trapdoor'],100:[('spruce_trapdoor',35),('air',65)]},
 'loose shutter':{0:['spruce_trapdoor'],50:['air']},
 'loose window':{50:['spruce_trapdoor'],100:[('spruce_trapdoor',40),('air',60)]},
 'chimney fire':{0:['campfire'],50:['air']},
 'chimney hay':{0:['hay_block'],50:['cobblestone']},
 'hedge':{0:[('azalea_leaves',85),('flowering_azalea_leaves',15)],50:[('azalea_leaves',60),('pale_oak_leaves',30),('air',10)],100:[('pale_oak_leaves',35),('mangrove_roots',25),('air',40)]},
 'hedge foot':{0:[('azalea_leaves',85),('flowering_azalea_leaves',15)],50:[('azalea_leaves',65),('pale_oak_leaves',35)],100:[('pale_oak_leaves',55),('mangrove_roots',45)]},
 'hedge top':{0:[('azalea_leaves',85),('flowering_azalea_leaves',15)],50:[('azalea_leaves',50),('pale_oak_leaves',25),('air',25)],100:[('air',80),('pale_oak_leaves',20)]},
 'fence':{0:['spruce_fence'],50:[('spruce_fence',80),('air',20)],100:[('spruce_fence',50),('air',50)]},
 'paving':{0:[('cobblestone',60),('andesite',40)],50:[('cobblestone',50),('andesite',25),('mossy_cobblestone',25)],100:[('cobblestone',30),('mossy_cobblestone',35),('coarse_dirt',35)]},
 'worn ground':{0:[('packed_mud',30),('rooted_dirt',70)],50:[('packed_mud',20),('grass_block',20),('rooted_dirt',35),('coarse_dirt',25)],100:[('podzol',40),('coarse_dirt',45),('mud',15)]},
 'path':{0:['dirt_path'],50:[('dirt_path',72),('grass_block',18),('podzol',10)],100:[('dirt_path',35),('podzol',40),('coarse_dirt',25)]},
 'path edge':{0:[('dirt_path',65),('grass_block',35)],50:[('dirt_path',40),('grass_block',60)],100:[('podzol',75),('coarse_dirt',25)]},
 'lawn':{0:['grass_block'],50:[('grass_block',72),('podzol',22),('coarse_dirt',6)],100:[('podzol',68),('coarse_dirt',18),('mud',14)]},
 'bed':{0:['podzol'],50:[('podzol',75),('coarse_dirt',25)],100:[('coarse_dirt',60),('podzol',40)]},
 'tufts':{50:[('short_grass',45),('short_dry_grass',35),('fern',20)],100:[('short_dry_grass',45),('tall_dry_grass',25),('dead_bush',30)]},
 'crops':{50:[('short_grass',40),('fern',15),('short_dry_grass',30),('dead_bush',15)],100:[('short_dry_grass',35),('dead_bush',25),('air',40)]},
 'flowers':{50:[('oxeye_daisy',15),('short_grass',40),('short_dry_grass',25),('dead_bush',20)],100:[('dead_bush',45),('short_dry_grass',30),('air',25)]},
 'fallen leaves':{0:['air'],50:[('air',50),('leaf_litter',50)],100:['leaf_litter']},
 'light cloth':{50:['light_gray_wool'],100:[('light_gray_wool',55),('gray_wool',45)]},
 'dark cloth':{100:[('brown_wool',60),('gray_wool',40)]},
 'torn light cloth':{50:['light_gray_wool'],100:[('air',65),('cobweb',15),('light_gray_wool',20)]},
 'torn dark cloth':{100:[('air',55),('brown_wool',45)]},
 'potted flower':{50:['potted_fern'],100:['potted_dead_bush']},
 'loose hay':{50:[('hay_block',60),('air',40)],100:['air']},
 'pond':{100:['mud']},'lily':{100:['air']},'water tub':{100:['cauldron']},
 'garden wall':{0:['cobblestone'],50:[('cobblestone',55),(MC,45)],100:[('cobblestone',20),(MC,50),('air',30)]},
 'door':{100:['dark_oak_door']},'second door':{50:['spruce_door'],100:['air']},
 'pumpkins':{50:[('pumpkin',50),('air',50)],100:[('air',55),('dead_bush',45)]}},
 # a ruin keeps its color, but the plaster drops off: bare clay and holes between the timbers
 'walls':{c:{100:[(c+'_wool',36),(c+'_terracotta',20),('mud_bricks',14),('air',30)]} for c in COLORS},
 'windows':{c:{100:['air']} for c in COLORS}}}

# The other two looks real medieval builds share: brick roofs over light timber, and wood shingles over mud brick. Only what differs from slate is said.
BK,MU,PM='bricks','mud_bricks','packed_mud'; SP,DO='spruce_planks','dark_oak_planks'
def like(name,**rows):
    P=PALETTES[name]; rows={k.replace('_',' '):v for k,v in rows.items()}
    return {'patch':P['patch'],'blocks':{k:dict(v) for k,v in {**P['blocks'],**rows}.items()},**{w:{c:dict(v) for c,v in P[w].items()} for w in('walls','windows')}}
PALETTES['Brick']=like('Slate',
 frame={0:['stripped_spruce_log'],50:[('stripped_spruce_log',55),('spruce_log',45)],100:[('spruce_log',60),('stripped_spruce_log',10),('dark_oak_log',30)]},
 beams={0:[SP],50:[(SP,75),(DO,25)],100:[(DO,65),(SP,35)]},
 loose_beam={0:[SP],100:['air']},
 roof={0:[BK],50:[(BK,65),('granite',20),(MU,15)],100:[(BK,25),('granite',20),(MU,35),(MC,20)]},
 worn_roof={0:[BK],50:[(BK,65),('granite',20),(MU,15)],100:[('air',75),(MU,25)]},
 rafters={0:[BK],50:[(BK,65),('granite',20),(MU,15)],100:[(DO,75),(MU,25)]},
 roof_valley={0:[BK],50:[(BK,40),(MU,35),(MC,25)],100:[(BK,15),(MU,40),(MC,45)]},
 fallen_stones={0:['air'],100:[(MU,60),(MC,40)]})
PALETTES['Timber']=like('Slate',
 frame={0:['dark_oak_log'],100:[('dark_oak_log',65),('stripped_dark_oak_log',35)]},
 roof_edge={0:[DO]},
 roof={0:[SP],50:[(SP,75),(DO,25)],100:[(SP,50),(DO,50)]},
 worn_roof={0:[SP],50:[(SP,60),(DO,40)],100:[('air',75),(DO,25)]},
 rafters={0:[SP],50:[(SP,60),(DO,40)],100:[(DO,100)]},
 roof_valley={0:[SP],50:[(SP,45),(DO,55)],100:[(SP,15),(DO,85)]},
 stone_foot={0:[MU],50:[(MU,65),(MC,35)],100:[(MU,45),(MC,55)]},
 damp_stone={0:[MU],50:[(MU,75),(MC,25)],100:[(MU,45),(MC,55)]},
 stone={0:[MU],50:[(MU,90),(MC,10)],100:[(MU,70),(MC,30)]},
 rubble={0:[(MU,70),(PM,30)],50:[(MU,60),(PM,25),(MC,15)],100:[(MU,50),(PM,10),(MC,40)]},
 damp_rubble={0:[(MU,70),(PM,30)],50:[(MU,45),(PM,20),(MC,35)],100:[(MU,30),(PM,10),(MC,60)]},
 rubble_steps={0:[MU],50:[(MU,85),(MC,15)],100:[(MU,60),(MC,40)]},
 damp_rubble_steps={0:[MU],50:[(MU,65),(MC,35)],100:[(MU,40),(MC,60)]},
 carved_stone={0:[DO]},
 bars={0:['dark_oak_fence'],100:[('dark_oak_fence',45),('air',55)]},
 fallen_stones={0:['air'],100:[(MU,50),(MC,50)]})
PALETTES['Timber']['patch']=2  # shingles are replaced a few at a time

# A spot rolls its number once for all ages, so a block has to keep its place in the list, newest first: then it only ever gets older.
WEAR=['pumpkin','flowering_azalea_leaves','azalea_leaves','wool','concrete','light_gray_wool','brown_wool','terracotta','stripped_spruce_log','spruce_log','spruce_planks','bricks','granite','dirt_path','packed_mud','grass_block','rooted_dirt','oxeye_daisy','fern','short_grass','hay_block','spruce_fence','spruce_trapdoor','oak_trapdoor','iron_bars','dark_oak_fence',
 TL,BR,SB,CO,AN,CD,CB,'dark_oak_log','dark_oak_planks','stripped_dark_oak_log',MB,MC,'gray_wool','podzol','coarse_dirt','mud','mud_bricks','leaf_litter','pale_oak_leaves','mangrove_roots','short_dry_grass','tall_dry_grass','dead_bush','cobweb','air']
def wear(v):
    n=v[0]
    if n in WEAR: return WEAR.index(n)
    return WEAR.index(n.rsplit('_',1)[1])
for P in PALETTES.values():
    for rows in [P['blocks'],*P['walls'].values(),*P['windows'].values()]:
        for ages in (rows.values() if rows is P['blocks'] else [rows]):
            for a,l in ages.items():
                if len(l)>1: ages[a]=sorted(l,key=wear)
