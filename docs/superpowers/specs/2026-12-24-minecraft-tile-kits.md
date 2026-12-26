# What is in a tile kit

**Replaced.** Tiles are gone: `minecraft/BUILD-SYSTEM.md` describes how packs work now.

A tile kit (a "pack") is one style of building. It is a folder of small saved builds, called
tiles, plus one list file. CodeCity picks tiles whose labels fit a file and puts them together.

Status: this describes the working prototype. It is not in the Minecraft mod yet.
Counts are from the medieval pack, the only one made so far.

## The names, biggest to smallest

| Name    | What it is                                                                   |
| ------- | ---------------------------------------------------------------------------- |
| Pack    | One style, for one of the five age sets                                      |
| Shape   | The building's outline                                                       |
| Part    | One block of a shape, such as "main", "wing" or "tower". The names are yours |
| Floor   | One storey of a part                                                         |
| Wall    | One side of a floor, made of a left tile, middle tiles and a right tile      |
| Tile    | One saved build                                                              |
| Label   | A word on a tile or block that says where it can go or what fills it         |
| Palette | The real blocks that fill the labels in, at new, worn and old                |

## What CodeCity decides, and what the pack decides

| CodeCity, from the file                    | The pack                                    |
| ------------------------------------------ | ------------------------------------------- |
| Width and number of floors, from file size | Everything about how it looks               |
| Which pack, from the file's age            | Shapes, walls, doors, roofs, chimneys, lots |
| File color, one of 16 Minecraft colors     | Which blocks each color becomes             |
| How worn it is, from the last edit         | Which blocks and tiles are new, worn or old |
| Share of windows that are lit              | What a lit or dark window is made of        |

## The tiles

A tile is saved like any Minecraft structure. Its bottom layer holds CodeCity blocks that carry
its labels. That layer is not built.

| Type           | What it is                                                        | Must have                                                                        | Medieval has |
| -------------- | ----------------------------------------------------------------- | -------------------------------------------------------------------------------- | ------------ |
| `ground`       | Walls of the lowest floor                                         | A left, a middle and a right that are 1 block wide, and a front tile with a door | 321          |
| `middle`       | Walls of every other floor, and walls under a roof's point        | A left, a middle and a right that are 1 block wide                               | 431          |
| `roof`         | Edges, slopes, tops, ends, roof windows, chimneys, holes          | A left edge, a middle and a right edge                                           | 226          |
| `shape`        | The outline, drawn small with Part blocks. One layer is one floor | At least one Part block                                                          | 13           |
| `inside floor` | The floor and ceiling lights, repeated on every storey            | A light                                                                          | 1            |
| `lot`          | Things that stand on an empty lot                                 |                                                                                  | 51           |
| `lot edge`     | The fence, wall or hedge round an empty lot, and its gate         |                                                                                  | 21           |

The count is high because worn and old versions, and each width, are saved as tiles of their own.

Lanterns, window boxes, plants, ledges and shutters are built inside a tile. They are not separate.

## Labels on a tile

They sit on the Tile block. Leave one out and the tile fits anywhere.

| Label     | What it says                                                     | Example                   |
| --------- | ---------------------------------------------------------------- | ------------------------- |
| `age`     | Which age set the pack is for                                    | `oldest`                  |
| `type`    | One of the seven types above                                     | `ground`                  |
| `spot`    | Where it goes in a row                                           | `left`, `middle`, `right` |
| `often`   | How often it is picked, 0 to 100. 0 means it only fills or joins | `50`                      |
| `wear`    | Only used at this wear. None means any                           | `new`, `worn`, `old`      |
| `door`    | It has a door, or for a lot edge, a gate                         | `true`                    |
| `sides`   | Which sides of the building it may be on                         | `front`                   |
| `used_on` | Which parts it may be used on, by name                           | `main`, `tower`           |
| `floors`  | Only for buildings with this many floors                         | from 2 to 5               |
| `levels`  | Only this far up the building, 0 is the bottom and 1 the top     | from 0.3                  |
| `storeys` | How many floors one tile covers                                  | `2`                       |
| `files`   | Only for these files                                             | `picture`, `data`         |

## Connectors: what may touch what

A Connector block sits on a tile's side. It carries two lists of words you choose:

- `is`: what this side is called.
- `joins`: the names it may touch. "any" touches everything.

Left and right Connectors join tiles in a row. Top and bottom Connectors join floors, and a wall's
top also names the roofs it can carry. Yard tiles use front and back too.

A wall tile's Connectors sit in the wall's own row. Rows in front of them stick out, however many
there are.

## Labels on a Part block, for shapes

| Label   | What it says                                                               |
| ------- | -------------------------------------------------------------------------- |
| `name`  | The part's name, matched by `used_on`                                      |
| `grows` | Which way it repeats to fill a bigger building: `width`, `depth`, `floors` |
| `ridge` | Which way the roof runs: `street` or `side`                                |
| `roof`  | Only roofs used on this name may go on it                                  |
| `door`  | The way in goes here                                                       |

## Blocks inside a tile

Ordinary Minecraft blocks are always built exactly as saved. Only these get filled in:

| CodeCity block                                           | What it becomes                                                 |
| -------------------------------------------------------- | --------------------------------------------------------------- |
| Labeled block, stairs, slab, wall, fence, door, trapdoor | The palette's block for that label                              |
| Fill `wall`                                              | The file's color                                                |
| Fill `window`                                            | The palette's window for that color                             |
| Fill `icon`                                              | The file type's small picture, by the front door                |
| Fill `picture`                                           | An image file's own picture                                     |
| Fill `chimney fire`, `chimney hay`                       | A campfire and the hay under it. It burns while a window is lit |

With Tile, Connector and Part, that is 11 CodeCity blocks.

## The list file

| Entry            | What it holds                                                                                                              |
| ---------------- | -------------------------------------------------------------------------------------------------------------------------- |
| `name`, `age`    | The pack's name and its age set                                                                                            |
| `labels`         | Every block label the pack uses. Medieval has `roof`, `roof edge`, `stone`, `rough stone`, `wood`, `beams`, `window light` |
| `walls`          | For each of the 16 file colors, the blocks at new, worn and old                                                            |
| `palettes`       | One or more color ways for a whole house. Medieval has 13                                                                  |
| `old decoration` | What grows on very old buildings, such as `cobweb`                                                                         |

Each palette has how `often` it is picked, `blocks` for every label, and `windows`: a row for each
file color, or one "any color" row. A row gives one or more blocks at new, worn and old, split
evenly or by percent. `instead` names a stand-in when a block has no stairs, slab or other form.

```json
"slate and spruce": {
  "often": 36,
  "blocks": {
    "beams": {
      "new": ["stripped_spruce_log"],
      "worn": [
        { "block": "stripped_spruce_log", "percent": 70 },
        { "block": "oak_log", "percent": 30 }
      ],
      "old": [
        { "block": "oak_log", "percent": 65 },
        { "block": "stripped_spruce_log", "percent": 35 }
      ]
    }
  }
}
```

## The smallest pack that works

1. One list file: labels, 16 wall colors and one palette.
2. A ground left, middle, right and front door.
3. A middle left, middle and right, for buildings with more than one floor.
4. A roof left edge, middle and right edge.
5. One inside floor with a light.

Without a shape, buildings are plain blocks.

## Asked for and not built yet

- Walls and roofs that follow any outline drawn with Part blocks.
- Shapes that stack: a base, middles and a top, joined by top and bottom Connectors.
