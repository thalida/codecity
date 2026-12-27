"""The neon pack: which buildings, labels and palettes. gen.py turns this into the pack's files."""
import os,re
class Ints(list): pass
HERE=os.path.dirname(os.path.abspath(__file__)); MORE={'night':True}; AROUND=2; AGES=(0,10)
# a block's label says what it is; each palette says what that becomes
ACC=['magenta','orange','lime','yellow','light_blue','red','white']; GL=['light_blue','yellow','orange','magenta','lime','pink','gray','purple']
BY={'cyan_concrete':'wall color','cyan_stained_glass':'window','sea_lantern':'white light','ochre_froglight':'warm light','verdant_froglight':'green light','pearlescent_froglight':'pink light','light':'shine','shroomlight':'ground light',
 'light_gray_concrete':'panel','gray_concrete':'frame','black_concrete':'dark panel','polished_deepslate':'stone','deepslate_tiles':'base','smooth_stone':'ledge','dark_prismarine':'board',
 'waxed_copper_block':'copper joint','waxed_cut_copper':'copper trim','waxed_exposed_cut_copper':'copper trim','waxed_oxidized_cut_copper':'green copper','waxed_lightning_rod':'pipe','waxed_copper_bulb':'copper lamp','waxed_copper_grate':'copper grate',
 'iron_trapdoor':'grille','iron_bars':'bars','waxed_copper_trapdoor':'vent','warped_trapdoor':'shade','campfire':'smoke','redstone_torch':'beacon','redstone_block':'beacon block',
 'azalea_leaves':'plants','flowering_azalea_leaves':'plants','azalea':'pot plants','potted_azalea_bush':'potted plant','potted_flowering_azalea_bush':'potted plant',
 'moss_block':'moss ground','warped_nylium':'glow ground','warped_fungus':'glow plants','warped_roots':'glow plants','crimson_fungus':'glow plants','nether_sprouts':'glow plants','barrel':'crate','bamboo_planks':'pallet','water':'pool','lantern':'lamp','soul_lantern':'lamp','lever':'switch','end_rod':'light tube','blast_furnace':'machine','warped_fence_gate':'gate'}
BY.update({c+'_concrete':c+' paint' for c in ACC}); BY.update({c+'_stained_glass':c.replace('_',' ')+' glass' for c in GL}); BY.update({c+'_wall_banner':'cloth' for c in('magenta','yellow','light_blue')})
BY={k:v.replace('_',' ') for k,v in BY.items()}
def base(v):
    n=v.split('[')[0]
    for t in('_slab','_stairs','_wall'):
        if n.endswith(t) and n[:-len(t)] in BY: return n[:-len(t)]
    return n
C=lambda *a:list(a)
SOLID={'magenta':'magenta_terracotta','orange':'orange_terracotta','lime':'lime_terracotta','yellow':'yellow_terracotta','light_blue':'light_blue_terracotta','red':'red_terracotta','white':'light_gray_concrete'}
ST,CS,TI='polished_deepslate','cobbled_deepslate','deepslate_tiles'
R={'white light':{50:C(('sea_lantern',50),('light_gray_concrete',50)),100:C(('sea_lantern',8),('gray_concrete',92))},
 'warm light':{50:C(('ochre_froglight',48),('gray_concrete',52)),100:C(('ochre_froglight',8),('gray_concrete',92))},
 'green light':{50:C(('verdant_froglight',48),('gray_concrete',52)),100:C(('verdant_froglight',8),('gray_concrete',92))},
 'pink light':{50:C(('pearlescent_froglight',48),('gray_concrete',52)),100:C(('pearlescent_froglight',8),('gray_concrete',92))},
 'ground light':{100:['mud']},'shine':{50:C(('light',50),('air',50)),100:C(('light',5),('air',95))},
 'panel':{50:C(('light_gray_concrete',60),('light_gray_terracotta',15),('andesite',25)),100:C(('andesite',45),('tuff',35),('cobblestone',20))},
 'frame':{50:C(('gray_concrete',80),('tuff',20)),100:C(('gray_concrete',50),('tuff',28),(CS,17),('air',5))},
 'dark panel':{100:C(('black_concrete',80),('gray_concrete',20))},
 'stone':{50:C((ST,65),(CS,35)),100:C((ST,15),(CS,85))},
 'base':{50:C((TI,65),('cracked_deepslate_tiles',35)),100:C((TI,15),('cracked_deepslate_tiles',35),(CS,30),('moss_block',20))},
 'ledge':{50:C(('smooth_stone',65),('andesite',35)),100:C(('smooth_stone',8),('andesite',28),('cobblestone',26),('mossy_cobblestone',22),('air',16))},
 'board':{50:C(('dark_prismarine',78),('moss_block',22)),100:C(('dark_prismarine',22),('moss_block',45),('coarse_dirt',33))},
 'copper joint':{50:C(('waxed_copper_block',20),('waxed_exposed_copper',45),('waxed_weathered_copper',35)),100:C(('waxed_weathered_copper',30),('waxed_oxidized_copper',70))},
 'copper trim':{0:['waxed_cut_copper'],50:C(('waxed_cut_copper',20),('waxed_exposed_cut_copper',40),('waxed_weathered_cut_copper',40)),100:C(('waxed_weathered_cut_copper',15),('waxed_oxidized_cut_copper',85))},
 'pipe':{50:C(('waxed_lightning_rod',25),('waxed_exposed_lightning_rod',35),('waxed_weathered_lightning_rod',40)),100:['waxed_oxidized_lightning_rod']},
 'copper lamp':{50:C(('waxed_copper_bulb',30),('waxed_weathered_copper_bulb',70)),100:['waxed_oxidized_copper_grate']},
 'copper grate':{50:['waxed_exposed_copper_grate'],100:['waxed_oxidized_copper_grate']},
 'grille':{50:C(('iron_trapdoor',85),('air',15)),100:C(('iron_trapdoor',50),('air',50))},'bars':{50:C(('iron_bars',85),('air',15)),100:C(('iron_bars',50),('air',50))},
 'vent':{50:C(('waxed_exposed_copper_trapdoor',50),('waxed_weathered_copper_trapdoor',50)),100:C(('waxed_oxidized_copper_trapdoor',60),('air',40))},'shade':{50:C(('warped_trapdoor',75),('air',25)),100:C(('warped_trapdoor',35),('air',65))},
 'smoke':{50:['air']},'beacon':{100:['air']},'beacon block':{100:['red_terracotta']},
 'plants':{50:C(('azalea_leaves',55),('pale_oak_leaves',45)),100:C(('azalea_leaves',30),('pale_oak_leaves',30),('mangrove_roots',20),('air',20))},
 'pot plants':{50:['dead_bush'],100:['air']},'potted plant':{50:['potted_fern'],100:['potted_dead_bush']},
 'moss ground':{50:C(('moss_block',70),('coarse_dirt',30)),100:C(('moss_block',40),('podzol',25),('coarse_dirt',35))},'glow ground':{50:C(('warped_nylium',60),('coarse_dirt',40)),100:['coarse_dirt']},
 'glow plants':{100:C(('fern',40),('short_grass',30),('dead_bush',30))},'crate':{100:C(('barrel',40),('spruce_planks',25),('air',35))},'pallet':{50:['spruce_planks'],100:['dark_oak_planks']},
 'pool':{100:['mud']},'lamp':{100:['air']},'switch':{100:['air']},'gate':{100:C(('warped_fence_gate',50),('air',50))},'road':{50:C(('gray_concrete',72),('tuff',28)),100:C(('gray_concrete',30),('tuff',30),('gravel' if 0 else 'coarse_dirt',22),('moss_block',18))},'path':{50:C(('smooth_stone',60),('andesite',25),('mossy_cobblestone',15)),100:C(('andesite',30),('cobblestone',25),('mossy_cobblestone',25),('coarse_dirt',20))},'light tube':{100:['waxed_weathered_lightning_rod']},'machine':{100:['dispenser']},'cloth':{100:['air']},'green copper':{100:C(('waxed_oxidized_cut_copper',66),('air',34))}}
for c in ACC: R[c.replace('_',' ')+' paint']={50:C((c+'_concrete',70),(SOLID[c],30)),100:C((c+'_concrete',20),(SOLID[c],55),('gray_terracotta' if c!='white' else 'andesite',25))}
for c in GL: R[c.replace('_',' ')+' glass']={50:C((c+'_stained_glass',70),('gray_stained_glass',30)) if c!='gray' else ['gray_stained_glass'],100:C(('gray_stained_glass',45),('iron_bars',20),('air',35))}
R['hologram']={100:['air']}  # light with no power left is gone, not dark glass
HOLO={'light_blue_stained_glass','magenta_stained_glass','lime_stained_glass'}
LABELS=[k for k in R]
HUES=['red','orange','yellow','green','lime','cyan','light_blue','blue','purple','magenta','pink']
def marks(B,yard=False):
    """Every block's label."""
    L={k:l for k,v in B.items() if (l:=BY.get(base(v))) and (l in R or l in('wall color','window'))}
    if yard: L={k:'hologram' if base(B[k]) in HOLO else l for k,l in L.items()}
    if yard: L={k:{'frame':'road','ledge':'path'}.get(l,l) if k[1]==0 else l for k,l in L.items()}  # paving cracks and grows over, but never leaves a hole
    print('  labels',len(L)); return L
FIRST={'gray_stained_glass':1,'iron_bars':2,'air':99}
def g(src,often=1,most=None,yard=False):
    G=eval(open(f'pk/{src}.grow').read()); d={'floors':Ints(G['floors'])} if G['floors'] else {}
    for k,a in(('across','x'),('back','z'),('up','y')):
        if G[a]: d[k]=Ints(v for s in sorted(G[a]) for v in s)
    if most: d['most floors']=most
    if yard: d['yard']=True
    if often!=1: d['frequency']=often
    return d
if all(os.path.exists(f'pk/{n}.grow') for n in('plant_tall','racks','yg')):
    BUILDINGS={'machine_room':('shop',g('shop',most=2)),'plant':('plant',g('plant',most=8)),'plant_tall':('plant_tall',g('plant_tall',most=14)),'crates':('crates',g('crates',most=9)),'crates_even':('crates_even',g('crates_even',most=8)),
     'branch':('branch',g('branch',most=14)),'screen':('screen',g('screen',most=20)),'racks':('racks',g('racks')),'racks_slim':('racks_slim',g('racks_slim')),
     'board_yard':('yn',g('yn',yard='yn')),'loading_yard':('ym',g('ym',yard='ym')),'garden_yard':('yg',g('yg',yard='yg'))}
def like(**rows): return {'patch':3,'blocks':{**{k:dict(v) for k,v in R.items() if v},**{k.replace('_',' '):v for k,v in rows.items()}},'walls':{c:{50:C((c+'_concrete',74),(c+'_terracotta',26)),100:C((c+'_concrete',48),(c+'_terracotta',22),('waxed_weathered_copper_grate',7),('air',23))} for c in HUES},'windows':{c:{0:[c+'_stained_glass'],50:C((c+'_stained_glass',66),('gray_stained_glass',34)),100:C((c+'_stained_glass',22),('gray_stained_glass',28),('air',50))} for c in HUES}}
COOL={'magenta paint':'light blue paint','orange paint':'lime paint','red paint':'white paint','yellow paint':'white paint','magenta glass':'light blue glass','pink glass':'lime glass','orange glass':'lime glass','yellow glass':'light blue glass','pink light':'white light','warm light':'green light'}
def cool(k,to):
    """One label taking on another's blocks, new and old."""
    new=next(b for b,l in BY.items() if l==to); return {0:[new],**R[to]}
CYAN={0:['cyan_stained_glass'],50:C(('cyan_stained_glass',70),('gray_stained_glass',30)),100:R['light blue glass'][100]}
VERDIGRIS={0:['waxed_oxidized_cut_copper'],50:C(('waxed_oxidized_cut_copper',70),('dark_prismarine',30)),100:C(('waxed_oxidized_cut_copper',40),('dark_prismarine',60))}  # it paves yards too, so it never falls away
PALETTES={'Chrome':like(),'Glacier':like(purple_glass=CYAN,copper_trim=VERDIGRIS,vent={0:['waxed_oxidized_copper_trapdoor'],100:C(('waxed_oxidized_copper_trapdoor',60),('air',40))},**{k.replace(' ','_'):cool(k,to) for k,to in COOL.items()})}
