"""The medieval pack: which buildings, labels and palettes. tools/write.py turns this into the pack's files."""
import os,sys
sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../shared')); from packing import WORN,colored,grown,onward
LABELS=['frame','beams','roof edge','roof','worn roof','rafters','loose trim','loose beam','carved stone','roof valley','stone foot','damp stone','stone','damp rubble','rubble','damp rubble steps','rubble steps','plants','overgrowth','climbing weeds','fallen stones','bars','moss','cobweb','shutters','loose shutter','chimney fire','chimney collar','chimney hay','loose hay','pond','door','second door']
BUILDINGS={'hut':('o',grown('o',most=3)),'cottage':('g',grown('g')),'townhouse':('h',grown('h',most=6)),'hall':('k',grown('k',most=5)),
 'tower':('t',grown('t')),'tall_tower':('u',grown('u',most=14)),
 'great_tower':('w',grown('w')),'manor':('l',grown('l',most=7)),
 'bothy':('bothy',grown('bothy',most=3)),'loft':('loft',grown('loft',most=3)),'slim_house':('gable',grown('gable')),'turret_house':('turret',grown('turret')),'inn':('inn',grown('inn',most=12))}
import boards,street; from streets import overgrown
# What lies in the holes of an old road.
HOLES = "cobblestone_slab"
STREETS=street.PIECES | boards.PIECES
ROAD_LABELS=[*street.gem_rows('concrete_powder'),'gem middle','path','path edge','road','road edge','road middle','road moss','road leaves','plot ground','post foot','post','street lamp','door path','door lamp',*street.ROWS]+list(boards.ROWS)
ERA=1  # its place among the eras, oldest first
MORE={'icon':'minecraft:iron_sword','color':'#d98a3a','beside':4,'air':[
    {'particle': 'spore_blossom_air', 'worn': False},
    {'particle': 'crimson_spore', 'worn': True},
    {'particle': '{"type":"dust","color":[0.36,0.24,0.13],"scale":0.9}', 'worn': True},
],"light": "#ffab52", 'music':'music.overworld.old_growth_taiga', "touch": [{"blocks": "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster", "sound": "block.amethyst_block.chime", "particle": "happy_villager"}, {"blocks": "cave_vines, cave_vines_plant, glow_lichen", "sound": "block.note_block.harp", "particle": "glow"}],
 "arrival": {"sound": "block.note_block.harp", "notes": [-5, 0, 4, 7], "apart": 0.22, "fades": 0.85}}
TL,BR,CD='deepslate_tiles','deepslate_bricks','cobbled_deepslate'; SB,MB,CB='stone_bricks','mossy_stone_bricks','cracked_stone_bricks'; CO,AN,MC='cobblestone','andesite','mossy_cobblestone'
PALETTES={'Slate':{'patch':4,'blocks':{
 'frame':{'new':['spruce_log'],'worn':[('dark_oak_log', 81), ('stripped_dark_oak_log', 19)]},
 'beams':{'new':['dark_oak_planks'],'worn':['dark_oak_log']},
 'roof edge':{'new':['spruce_planks'],'worn':['dark_oak_planks']},
 'roof':{'new':[TL],'worn':[(BR, 31), (CD, 69)]},
 'worn roof':{'new':[TL],'worn':[CD]},
 'rafters':{'new':[TL],'worn':[('dark_oak_planks',75),(CD,25)]},
 'loose trim':{'all': True, 'gone': ['air']},'loose beam':{'new':['dark_oak_planks'],'all': True, 'gone': ['air']},'carved stone':{'new':['chiseled_stone_bricks'],'worn':[(CB, 56), (MB, 44)]},
 'roof valley':{'new':[TL],'worn':[(BR,25),(CD,75)]},
 'stone foot':{'new':[SB],'worn':[(CB,30),(MB,35),(MC,35)]},
 'damp stone':{'new':[SB],'worn':[(CB,40),(MB,60)]},
 'stone':{'new':[SB],'worn':[(CB, 56), (MB, 44)]},
 'damp rubble':{'new':[(CO,70),(AN,30)],'worn':[MC]},
 'rubble':{'new':[(CO,70),(AN,30)],'worn':[MC]},
 'damp rubble steps':{'new':[(CO,70),(AN,30)],'worn':[MC]},
 'rubble steps':{'new':[(CO,70),(AN,30)],'worn':[MC]},
 'plants':{'patch':3,'new':['flowering_azalea_leaves'],'worn':[('pale_oak_leaves', 57), ('mangrove_roots', 43)]},
 'overgrowth':{'new':['air'],'worn':[('azalea_leaves',15),('pale_oak_leaves',55),('mangrove_roots',30)]},
 'climbing weeds':{'new':['air'],'worn':[('azalea_leaves',15),('pale_oak_leaves',50),('mangrove_roots',35)]},
 'fallen stones':{'new':['air'],'worn':[('cobbled_deepslate',50),('mossy_cobblestone',50)]},
 'bars':{'worn':['iron_bars']},
 'moss':{'new':['air'],'worn':['moss_carpet']},
 'shutters':{'new':['spruce_trapdoor']},
 'loose shutter':{'new':['spruce_trapdoor'],'all': True, 'gone': ['air']},
 'chimney fire':{'new':['campfire'],'all': True, 'gone': ['air']},
 'chimney collar':{'new':['spruce_trapdoor'],'worn':['dark_oak_trapdoor']},
 'chimney hay':{'new':['hay_block'],'worn':['cobblestone']},
 'loose hay':{'all': True, 'gone': ['air']},
 'pond':{'worn':['mud']},
 'path':{'patch':3,'new':['dirt_path'],'worn':[('gravel',28),('coarse_dirt',42),('moss_block',30)]},
 'path edge':{'patch':2,'new':[('dirt_path',54),('grass_block',46)],'worn':['coarse_dirt']},
 'road':{'patch':3,'new':[(CO,73),(AN,27)],'worn':[('gravel',15),(MC,55),('moss_block',30)]},
 'road edge':{'patch':3,'new':[(SB,45),(CO,55)],'worn':[(CB, 38), (MB, 62)]},
 'road middle':{'patch':1,'new':[(SB,45),(CO,30),(AN,25)],'worn':[(CB, 36), (MC, 64)]},
 **overgrown(),
 'post foot':{'new':[CO],'worn':[MC]},
 'post':{'new':['spruce_fence'],'worn':['dark_oak_fence']},
 'door path':{'patch':1,'new':[(SB,60),(CO,40)],'worn':[(CB, 33), (MC, 67)]},
 'door':{'worn':['dark_oak_door']},'second door':{'all': True, 'gone': ['air']}},
 **colored()}}

# The other two looks real medieval builds share: brick roofs over light timber, and wood shingles over mud brick. Only what differs from slate is said.
BK,MU,PM='bricks','mud_bricks','packed_mud'; SP,DO='spruce_planks','dark_oak_planks'
def like(name,**rows):
    P=PALETTES[name]; rows={k.replace('_',' '):v for k,v in rows.items()}
    return {'patch':P['patch'],'blocks':{k:dict(v) for k,v in {**P['blocks'],**rows}.items()},**{w:{c:dict(v) for c,v in P[w].items()} for w in('walls','windows')}}
PALETTES['Brick']=like('Slate',
 frame={'new':['stripped_spruce_log'],'worn':[('spruce_log', 67), ('dark_oak_log', 33)]},
 beams={'new':[SP],'worn':[DO]},
 loose_beam={'new':[SP],'all': True, 'gone': ['air']},
 roof={'new':[BK],'worn':[('granite', 36), (MU, 64)]},
 worn_roof={'new':[BK],'worn':[MU]},
 rafters={'new':[BK],'worn':[(DO,75),(MU,25)]},
 roof_valley={'new':[BK],'worn':[MU]},
 fallen_stones={'new':['air'],'worn':[(MU,60),('granite',40)]})
PALETTES['Timber']=like('Slate',
 frame={'new':['dark_oak_log'],'worn':['stripped_dark_oak_log']},
 roof_edge={'new':[DO]},
 roof={'new':[SP],'worn':[DO]},
 worn_roof={'new':[SP],'worn':[DO]},
 rafters={'new':[SP],'worn':[(DO,100)]},
 roof_valley={'new':[SP],'worn':[DO]},
 stone_foot={'new':[MU],'worn':['granite']},
 damp_stone={'new':[MU],'worn':['granite']},
 stone={'new':[MU],'worn':['granite']},
 rubble={'new':[(MU,70),(PM,30)],'worn':['granite']},
 damp_rubble={'new':[(MU,70),(PM,30)],'worn':['granite']},
 rubble_steps={'new':[MU],'worn':['granite']},
 damp_rubble_steps={'new':[MU],'worn':['granite']},
 carved_stone={'new':[DO],'worn':['dark_oak_log']},
 fallen_stones={'new':['air'],'worn':[(MU,50),('granite',50)]})
PALETTES['Timber']['patch']=2  # shingles are replaced a few at a time
for P in PALETTES.values(): P['blocks'].update({**street.ROWS,**boards.ROWS})
# Victorian comes closer: brick from the ground up, smooth roads, and pale stone along the roof at last.
BRICKS={'new':[BK],'worn':[MU]}
PALE={'new':['polished_calcite'],'worn':[('calcite',49),('diorite',51)]}
PALETTES['Next']=onward({
 'curb':{'patch':2,'new':['stone_brick_slab'],'worn':['mossy_stone_brick_slab']},
 'carved stone':PALE,
 'gate foot':BRICKS,
 'road edge':{'patch':3,'new':['smooth_stone'],'worn':['cobblestone']},
 'damp stone':BRICKS,
 'stone':BRICKS,
 'road':{'patch':3,'new':['bricks'],'worn':['mud_bricks']},
 'roof edge':PALE})

# The front is the side to find, so the others are plainer: what goes, what turns to plain wall, and smaller windows.
PLAIN = {
    "back": {"off": ("shutters", "loose shutter", "plants", "overgrowth"), "posts": ("frame",), "small": True, "fill": ("wall color", "stone", "rubble", "damp stone", "damp rubble")},
    "side": {"off": ("shutters", "loose shutter", "plants")},
}
