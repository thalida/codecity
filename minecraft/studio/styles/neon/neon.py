"""The neon pack: which buildings, labels and palettes. gen.py turns this into the pack's files."""
import os,re,sys
sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../shared')); from packing import EARLY,WORN,for_part; import boards,street
class Ints(list): pass
HERE=os.path.dirname(os.path.abspath(__file__)); MORE={'name':'Aetherpunk','icon':'minecraft:amethyst_shard','color':'#b57bff','night':True,'beside':4,'air':[
    {'particle': 'warped_spore', 'new': 0.3, 'old': 0},
    {'particle': 'glow', 'new': 0.06, 'old': 0},
    {'particle': 'crimson_spore', 'new': 0, 'old': 0.8},
    {'particle': '{"type":"dust","color":[0.4,0.08,0.08],"scale":0.9}', 'new': 0, 'old': 0.4},
],"light": "#b495ff", 'music':'music.overworld.lush_caves', "touch": [{"blocks": "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster", "sound": "block.amethyst_block.resonate", "loud": 0.35, "particle": "glow"}], "arrival": {"sound": "block.note_block.chime", "notes": [4, 11, 4, 11, 4, 11], "apart": 0.25, "fades": 0.65, "loud": 0.25}}; EDITS=12
# a block's label says what it is; each palette says what that becomes
ACC=['magenta','orange','lime','yellow','light_blue','red','white']; GL=['light_blue','yellow','orange','magenta','lime','pink','gray','purple']
BY={'cyan_concrete':'wall color','cyan_stained_glass':'window','sea_lantern':'white light','ochre_froglight':'warm light','verdant_froglight':'green light','pearlescent_froglight':'pink light','light':'shine',
 'light_gray_concrete':'panel','gray_concrete':'frame','black_concrete':'dark panel','polished_deepslate':'stone','deepslate_tiles':'base','smooth_stone':'ledge',
 'waxed_copper_block':'copper joint','waxed_cut_copper':'copper trim','waxed_exposed_cut_copper':'copper trim','waxed_oxidized_cut_copper':'green copper','waxed_lightning_rod':'pipe','waxed_copper_bulb':'copper lamp','waxed_copper_grate':'copper grate',
 'iron_trapdoor':'grille','iron_bars':'bars','waxed_copper_trapdoor':'vent','warped_trapdoor':'shade','campfire':'smoke','redstone_torch':'beacon','redstone_block':'beacon block',
 'azalea':'pot plants','potted_azalea_bush':'potted plant','potted_flowering_azalea_bush':'potted plant',
 'barrel':'crate','lantern':'lamp','soul_lantern':'lamp','lever':'switch','end_rod':'light tube','blast_furnace':'machine'}
BY.update({'magenta_stained_glass':'hologram','amethyst_block':'crystal','amethyst_cluster':'crystal tip','cave_vines_plant':'glow vines'})
BY.update({c+'_concrete':c+' paint' for c in ACC}); BY.update({c+'_wall_banner':'cloth' for c in('magenta','yellow','light_blue')})
BY={k:v.replace('_',' ') for k,v in BY.items()}
def base(v):
    n=v.split('[')[0]
    for t in('_slab','_stairs','_wall'):
        if n.endswith(t) and n[:-len(t)] in BY: return n[:-len(t)]
    return n
C=lambda *a:list(a)
SOLID={**WORN,'white':'light_gray_concrete'}
ST,CS,TI='polished_deepslate','cobbled_deepslate','deepslate_tiles'
R={**{k:street.ROWS[k] for k in('hologram','crystal','crystal tip','glow vines')},
 'white light':{50:C(('sea_lantern',50),('light_gray_concrete',50)),100:C(('sea_lantern',8),('gray_concrete',92))},
 'warm light':{50:C(('ochre_froglight',48),('gray_concrete',52)),100:C(('ochre_froglight',8),('gray_concrete',92))},
 'green light':{50:C(('verdant_froglight',48),('gray_concrete',52)),100:C(('verdant_froglight',8),('gray_concrete',92))},
 'pink light':{50:C(('pearlescent_froglight',48),('gray_concrete',52)),100:C(('pearlescent_froglight',8),('gray_concrete',92))},
 'shine':{50:C(('light',50),('air',50)),100:C(('light',5),('air',95))},
 'panel':{50:C(('light_gray_concrete',60),('light_gray_terracotta',15),('andesite',25)),100:C(('andesite',45),('tuff',35),('cobblestone',20))},
 'frame':{50:C(('gray_concrete',80),('tuff',20)),100:C(('gray_concrete',50),('tuff',28),(CS,17),('air',5))},
 'dark panel':{100:C(('black_concrete',80),('gray_concrete',20))},
 'stone':{0:['gray_concrete'],50:C(('gray_concrete',65),(CS,35)),100:C(('gray_concrete',15),(CS,85))},
 'base':{0:['black_concrete'],50:C(('black_concrete',65),('cracked_deepslate_tiles',35)),100:C(('black_concrete',15),('cracked_deepslate_tiles',35),(CS,50))},
 'ledge':{50:C(('smooth_stone',65),('andesite',35)),100:C(('smooth_stone',8),('andesite',38),('cobblestone',46),('air',8))},
 'copper joint':{0:['smooth_stone'],50:C(('smooth_stone',45),('andesite',55)),100:C(('andesite',55),('cobblestone',45))},
 'copper trim':{0:['gray_concrete'],50:C(('gray_concrete',70),('tuff',30)),100:C(('gray_concrete',30),('tuff',40),(CS,30))},
 'pipe':{50:C(('waxed_lightning_rod',45),('waxed_exposed_lightning_rod',55)),100:C(('waxed_exposed_lightning_rod',55),('waxed_weathered_lightning_rod',45))},
 'copper lamp':{50:C(('waxed_copper_bulb',45),('waxed_exposed_copper_bulb',55)),100:['waxed_exposed_copper_grate']},
 'copper grate':{50:['waxed_exposed_copper_grate'],100:['waxed_weathered_copper_grate']},
 'grille':{50:C(('iron_trapdoor',85),('air',15)),100:C(('iron_trapdoor',72),('air',28))},'bars':{50:C(('iron_bars',85),('air',15)),100:C(('iron_bars',75),('air',25))},
 'vent':{50:['waxed_exposed_copper_trapdoor'],100:C(('waxed_weathered_copper_trapdoor',60),('air',40))},'shade':{50:C(('warped_trapdoor',75),('air',25)),100:C(('warped_trapdoor',35),('air',65))},
 'smoke':{50:['air']},'beacon':{100:['air']},'beacon block':{0:['amethyst_block'],100:C(('amethyst_block',50),('tuff',50))},
 'pot plants':{50:['dead_bush'],100:['air']},'potted plant':{0:['potted_open_eyeblossom'],50:['potted_fern'],100:['potted_dead_bush']},
 'crate':{100:C(('barrel',40),('spruce_planks',25),('air',35))},
 'lamp':{100:['air']},'switch':{100:['air']},'light tube':{100:['waxed_weathered_lightning_rod']},'machine':{100:['dispenser']},'cloth':{100:['air']},'green copper':{100:C(('waxed_oxidized_cut_copper',70),('dark_prismarine',18),('air',12))}}
for c in ACC: R[c.replace('_',' ')+' paint']={50:C((c+'_concrete',70),(SOLID[c],30)),100:C((c+'_concrete',30),(SOLID[c],70))}
LABELS=[k for k in R]
HUES=['red','orange','yellow','green','lime','cyan','light_blue','blue','purple','magenta','pink']
def marks(B):
    """Every block's label."""
    L={k:l for k,v in B.items() if (l:=BY.get(base(v))) and (l in R or l in('wall color','window'))}
    print('  labels',len(L)); return L
FIRST={'gray_stained_glass':1,'iron_bars':2,'air':99}
def g(src,often=1,most=None):
    G=eval(open(f'pk/{src}.grow').read()); d={'floors':Ints(G['floors'])} if G['floors'] else {}
    for k,a in(('across','x'),('back','z'),('up','y')):
        if G[a]: d[k]=Ints(v for s in sorted(G[a]) for v in s)
    if most: d['most floors']=most
    if often!=1: d['frequency']=often
    return d
if all(os.path.exists(f'pk/{n}.grow') for n in('plant_tall','racks','pod','slope','rounded','blade','garden','hall')):
    # The big ones come up more often where both fit, so what is meant for small plots stays mostly there.
    big=lambda src,most=None: (src,g(src,3,most))
    BUILDINGS={'glow_garden':big('shop',2),'crystal_works':big('plant',8),'crystal_works_tall':big('plant_tall',14),'stacks':big('crates',9),'stacks_even':big('crates_even',8),
     'sky_bridges':big('branch',14),'vine_wall':big('screen',20),'towers':big('racks'),'towers_slim':big('racks_slim'),
     'pod':('pod',g('pod',most=3)),'glass_slope':('slope',g('slope',most=3)),'round_top':('rounded',g('rounded')),'blade':('blade',g('blade')),
     'hanging_garden':('garden',g('garden',most=12)),'fin_hall':('hall',g('hall',most=4))}
def like(**rows): return {'patch':3,'blocks':{**{k:dict(v) for k,v in R.items() if v},**{k.replace('_',' '):v for k,v in rows.items()}},'walls':{c:{50:C((c+'_concrete',70),(WORN[c],30)),100:C((c+'_concrete',30),(WORN[c],62),('air',8))} for c in HUES},'windows':{c:{0:[c+'_stained_glass'],100:C((c+'_stained_glass',86),('air',14))} for c in HUES}}
COOL={'magenta paint':'light blue paint','orange paint':'lime paint','red paint':'white paint','yellow paint':'white paint','pink light':'white light','warm light':'green light'}
def cool(k,to):
    """One label taking on another's blocks, new and old."""
    new=next(b for b,l in BY.items() if l==to); return {0:[new],**R[to]}
VERDIGRIS={0:['waxed_oxidized_cut_copper'],50:C(('waxed_oxidized_cut_copper',70),('dark_prismarine',30)),100:C(('waxed_oxidized_cut_copper',40),('dark_prismarine',60))}  # it paves yards too, so it never falls away
PALETTES={'Chrome':like(),'Glacier':like(copper_trim=VERDIGRIS,vent={0:['waxed_oxidized_copper_trapdoor'],100:C(('waxed_oxidized_copper_trapdoor',60),('air',40))},**{k.replace(' ','_'):cool(k,to) for k,to in COOL.items()})}
PALETTES={k:{**p,'part':(0,90)} for k,p in PALETTES.items()}
# Pale panels, lit in white: the city before the colors took over.
PALETTES['Early']=for_part(PALETTES['Glacier'],EARLY,
 panel={0:['smooth_quartz'],50:C(('smooth_quartz',62),('polished_diorite',38)),100:C(('smooth_quartz',20),('polished_diorite',38),('diorite',42))},
 warm_light=cool('warm light','white light'),green_light=cool('green light','white light'))
STREETS=street.PIECES | boards.PIECES; ROAD_LABELS=[*street.LABELS, *boards.ROWS]
for k,p in PALETTES.items(): p['blocks'].update({**street.rows(p['blocks']),**boards.ROWS,**street.PARTS.get(k,{})})

# The front is the side to find, so the others are plainer: what goes, what turns to plain wall, and smaller windows.
PLAIN = {
    "front": {"off": ("vent", "switch", "cloth", "shade", "light tube", "lamp", "potted plant", "pot plants"), "above": 6},
    "back": {"off": ("grille", "bars", "vent", "switch", "cloth", "light tube", "shade", "shine"), "flat": ("white paint",), "lines": ("pink light", "warm light", "green light", "copper trim"), "small": True, "fill": ("wall color", "stone", "dark panel")},
    "side": {"off": ("grille", "vent", "cloth", "switch", "shade")},
}
