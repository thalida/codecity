"""What wear looks like in every style: what falls, what gathers, and what worn roads and mossy walls are made of."""

import re

from streets import lanterns

DIMS={# What glows white right behind the glass is gray and then black, one window after another. A patch is as big as most windows.
    'window light':{'patch':4,'all':True,'new':['pearlescent_froglight'],'worn':[('light_gray_concrete',30),('gray_concrete',70)],'gone':['black_concrete']},
    'cobweb':{'patch':3,'new':['air'],'worn':['cobweb']},
    'creeping bush':{'new':['air'],'worn':[('azalea_leaves',80),('spruce_leaves',20)]},
    # A lamp nobody said anything else about.
    'old lamp':lanterns(),
    'bush tips':{'new':['air'],'worn':[('azalea_leaves',70),('spruce_leaves',15),('air',15)]}}
# The light that goes best with each color of glass. A pack can say otherwise in its palettes' own 'lights'.
LIT={'ochre':('orange','yellow'),'verdant':('lime','green','cyan'),'pearlescent':('red','light_blue','blue','purple','magenta','pink')}
LIGHTS={c:{'new':[f'{kind}_froglight']} for kind,colors in LIT.items() for c in colors}
# The file's own wall, mossy beside a bush. Its color always shows through, and it falls apart like the rest of the wall.
OVERGROWN={'new':['wall color'],'grown':[('wall color',58),('mossy_cobblestone',4),('mossy_stone_bricks',5),('moss_block',33)],'gone':['air']}
MOSSY=75  # how much of a block with moss over it is green
# What can fall from a building, street or gate. How much does is the mod's setting, and what holds the rest up isn't here.
FALLS=re.compile(r'(worn )?roof$|dome$|roof edge$|trim$|panel$|ledge$|slats$|corner stone$|copper (trim|joint)$|green copper$|gold$|metal$|finial$|mast$|board frame$|rail$|grille$|vent$|bars$|shutters$|crate$|barrel$|jar$|board shelf$|chimney pot$|shade$|hay$|hedge$|planting$|plants$|pot plants$|hanging flower$|curb$|bracket$|carved stone$|gate( (?!glass|lamp|light|window|iron)|$)')
CRUMBLES=re.compile(r'(road|edge|path|lane|tiles|floor|gem middle)\b')
# What a worn road is made of, besides its own worn paving: bare earth, and moss wherever the style has any.
EARTH,GREEN_ROAD=18,40
# Where moss, bushes and cobwebs can be. How many of those places have some on a ruin is the mod's setting.
WEBS=5.5  # places for a cobweb among every 100 against the outside, so a bigger building gets more
DOWN,UP=.24,.36  # how much of the roof edge and of the ground beside the walls a bush can creep from
GREEN,BAND=.47,12  # how much of every wall can be overgrown, in each stretch so many blocks high
FAR=(3,11)  # how far one growth gets
WEB_ROOM,THIN=.7,.5  # how full a bunch of cobwebs is, and the tip of a bush
CLUMP=4  # how many blocks across a clump of bushes or a bunch of cobwebs is
CLIMBS,HANGS,TIPS=5,7,3  # the most a bush climbs and hangs, and which part of it, one in so many, is thick
LEAVES,THICK=.55,.25  # how much of a growth has leaves over its moss, and how much of it thick ones
# How hard it is for growth to go level, up and down: one from the ground, and one that comes down from a ledge.
RISING,FALLING={0:.9,1:1.3,-1:.9},{0:1.2,1:3,-1:.7}
DRY=.6  # how much harder it gets where the wall is dry, next to how uneven that is
NOOK=2  # how much sooner a corner or a ledge gets a cobweb
BUSH='minecraft:azalea_leaves[persistent=true]'  # what a bush is drawn in, before its palette
SHORTEST,CLEAR=(1,2),3  # the least a bush climbs and hangs, and how far over the street hanging ones stop
