"""The neon pack: which buildings, labels and palettes. tools/write.py turns this into the pack's files."""
import os,sys
sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../shared')); from packing import EARLY,WORN,colored,for_part,grown; import boards,street; from streets import lanterns
MORE={'name':'Aetherpunk','icon':'minecraft:amethyst_shard','color':'#b57bff','night':True,'beside':4,'air':[
    {'particle': 'warped_spore', 'new': 0.3, 'old': 0},
    {'particle': 'glow', 'new': 0.06, 'old': 0},
    {'particle': 'crimson_spore', 'new': 0, 'old': 0.8},
    {'particle': '{"type":"dust","color":[0.4,0.08,0.08],"scale":0.9}', 'new': 0, 'old': 0.4},
],"light": "#b495ff", 'music':'music.overworld.lush_caves', "touch": [{"blocks": "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster", "sound": "block.amethyst_block.resonate", "loud": 0.35, "particle": "glow"}], "arrival": {"sound": "block.note_block.chime", "notes": [4, 11, 4, 11, 4, 11], "apart": 0.25, "fades": 0.65, "loud": 0.25}}; ERA=5
# a block's label says what it is; each palette says what that becomes
ACC=['magenta','orange','lime','yellow','light_blue','red','white']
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
CS='cobbled_deepslate'
R={**{k:street.ROWS[k] for k in('hologram','crystal','crystal tip','glow vines')},
 'white light':{'worn':['polished_deepslate']},
 'warm light':{'worn':['polished_deepslate']},
 'green light':{'worn':['polished_deepslate']},
 'pink light':{'worn':['polished_deepslate']},
 'shine':{'all': True, 'gone': ['air']},
 'panel':{'worn':C(('andesite',45),('tuff',35),('cobblestone',20))},
 'frame':{'new':['deepslate_tiles'],'worn':[('tuff',62),(CS,38)],'gone':['air']},
 'dark panel':{'worn':['gray_concrete']},
 'stone':{'new':['deepslate_tiles'],'worn':[CS]},
 'base':{'new':['polished_blackstone_bricks'],'worn':[('cracked_deepslate_tiles', 41), (CS, 59)]},
 'ledge':{'worn':[('andesite', 45), ('cobblestone', 55)]},
 'copper joint':{'new':['smooth_stone'],'worn':C(('andesite',55),('cobblestone',45))},
 'copper trim':{'new':['deepslate_tiles'],'worn':[('tuff', 57), (CS, 43)]},
 'pipe':{'worn':C(('waxed_exposed_lightning_rod',55),('waxed_weathered_lightning_rod',45))},
 'copper lamp':{'worn':['waxed_exposed_copper_grate']},
 'copper grate':{'worn':['waxed_weathered_copper_grate']},
 'grille':{'gone':['air']},'bars':{'gone':['air']},
 'vent':{'worn':['waxed_weathered_copper_trapdoor']},'shade':{'gone':['air']},
 'smoke':{'all': True, 'gone': ['air']},'beacon':{'all': True, 'gone': ['air']},'beacon block':{'new':['amethyst_block'],'worn':['tuff']},
 'pot plants':{'all': True, 'gone': ['air']},'potted plant':{'new':['potted_open_eyeblossom'],'worn':C(('potted_dead_bush',40),('flower_pot',60))},
 'crate':{'worn':['spruce_planks']},
 'lamp':lanterns(),'switch':{'all': True, 'gone': ['air']},'light tube':{'worn':['waxed_weathered_lightning_rod']},'machine':{'worn':['dispenser']},'cloth':{'all': True, 'gone': ['air']},'green copper':{'worn':['dark_prismarine']}}
for c in ACC: R[c.replace('_',' ')+' paint']={'worn':C((c+'_concrete',30),(SOLID[c],70))}
LABELS=[k for k in R]
def marks(B):
    """Every block's label."""
    L={k:l for k,v in B.items() if (l:=BY.get(base(v))) and (l in R or l in('wall color','window'))}
    print('  labels',len(L)); return L
if all(os.path.exists(f'pk/{n}.grow') for n in('plant_tall','racks','pod','slope','rounded','blade','garden','hall')):
    # The big ones come up more often where both fit, so what is meant for small plots stays mostly there.
    big=lambda src,most=None: (src,grown(src,3,most))
    BUILDINGS={'glow_garden':big('shop',2),'crystal_works':big('plant',8),'crystal_works_tall':big('plant_tall',14),'stacks':big('crates',9),'stacks_even':big('crates_even',8),
     'sky_bridges':big('branch',14),'vine_wall':big('screen',20),'towers':big('racks'),'towers_slim':big('racks_slim'),
     'pod':('pod',grown('pod',most=3)),'glass_slope':('slope',grown('slope',most=3)),'round_top':('rounded',grown('rounded')),'blade':('blade',grown('blade')),
     'hanging_garden':('garden',grown('garden',most=12)),'fin_hall':('hall',grown('hall',most=4))}
def like(**rows): return {'patch':3,'blocks':{**{k:dict(v) for k,v in R.items() if v},**{k.replace('_',' '):v for k,v in rows.items()}},**colored()}
COOL={'magenta paint':'light blue paint','orange paint':'lime paint','red paint':'white paint','yellow paint':'white paint','pink light':'white light','warm light':'green light'}
def cool(k,to):
    """One label taking on another's blocks, new and old."""
    new=next(b for b,l in BY.items() if l==to); return {'new':[new],**R[to]}
VERDIGRIS={'new':['waxed_oxidized_cut_copper'],'worn':['dark_prismarine']}  # it paves yards too, so it never falls away
PALETTES={'Chrome':like(),'Glacier':like(copper_trim=VERDIGRIS,vent={'new':['waxed_oxidized_copper_trapdoor']},**{k.replace(' ','_'):cool(k,to) for k,to in COOL.items()})}
PALETTES={k:{**p,'part':(0,90)} for k,p in PALETTES.items()}
# Pale panels, lit in white: the city before the colors took over.
PALETTES['Early']=for_part(PALETTES['Glacier'],EARLY,
 panel={'new':['smooth_quartz'],'worn':[('polished_diorite', 48), ('diorite', 52)]},
 warm_light=cool('warm light','white light'),green_light=cool('green light','white light'))
# What lies in the holes of an old road.
HOLES = "cobbled_deepslate_slab"
STREETS=street.PIECES | boards.PIECES; ROAD_LABELS=[*street.LABELS, *boards.ROWS]
for k,p in PALETTES.items(): p['blocks'].update({**street.rows(p['blocks']),**boards.ROWS,**street.PARTS.get(k,{})})

# The front is the side to find, so the others are plainer: what goes, what turns to plain wall, and smaller windows.
PLAIN = {
    "front": {"off": ("vent", "switch", "cloth", "shade", "light tube", "lamp", "potted plant", "pot plants"), "above": 6},
    "back": {"off": ("grille", "bars", "vent", "switch", "cloth", "light tube", "shade", "shine"), "flat": ("white paint",), "lines": ("pink light", "warm light", "green light", "copper trim"), "small": True, "fill": ("wall color", "stone", "dark panel")},
    "side": {"off": ("grille", "vent", "cloth", "switch", "shade")},
}
