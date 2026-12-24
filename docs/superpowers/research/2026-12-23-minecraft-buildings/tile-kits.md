# How other kits label and stack their pieces

Read on 2026-12-23, before settling the tile labels in the design (section 4.5).

| Kit                                                                                                                               | How pieces are described                                                                                                                                                               | What we use                                                         |
| --------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------- |
| [Minecraft jigsaw blocks](https://minecraft.wiki/w/Jigsaw_block) and [template pools](https://minecraft.wiki/w/Template_pool)     | Each connection has a `name` and a `target`, and pieces connect where they match. A pool lists pieces with a `weight` and names a `fallback` pool                                      | `base` and `top`, `weight`, a plain fallback tile                   |
| [The Lost Cities](https://mcjty.eu/docs/mods/lost-cities/asset_structure) (1.20.1 page)                                           | Data pack JSON. A building lists parts with tests such as `ground`, `top`, `floor` and `range`. A part is layers of letters, and a palette maps letters to blocks with random variants | Data pack files, drawings made of letters, `floor`, random variants |
| [Unreal shape grammar](https://dev.epicgames.com/documentation/en-us/unreal-engine/using-shape-grammar-with-pcg-in-unreal-engine) | Every module has a symbol, a size and whether it is scalable. A grammar can repeat to fill, pick by weight, or try choices in order                                                    | `height`, `width`, columns that may repeat                          |
| [CityEngine](https://doc.arcgis.com/en/cityengine/latest/tutorials/tutorial-9-advanced-shape-grammar.htm)                         | Splits a front into a ground floor and repeated upper floors. Each floor is told its index                                                                                             | `floor`, `span`                                                     |

Not confirmed: what Minecraft does when a pool has no fallback. The Lost Cities page describes an older version than the game we build for. We only borrow ideas, not files or code.

## Inside the game's own files

Read from the 26.4.1 game files on 2026-12-23.

- Structures are `.nbt` files under `data/minecraft/structure/`: a size, a list of blocks, and each block's position. This version names a block with `id` and `properties`, not the older `Name` and `Properties`.
- `bastion/units/stages/` is the closest match to our floors. `stage_0_0` to `stage_0_3` are four versions of one floor, 12 × 7 × 8. The jigsaw block in its top asks the `stage_1` pool for a piece whose name is `stage_1_bottom`, and so on up.
- `village/plains/houses` is a pool of whole saved houses, each with a `weight` and a `processors` list.
- `processor_list/mossify_20_percent` swaps one block for another at a set chance (`random_block_match`).
- Every one of these pieces has a fixed size. None of the pools can be told how wide or tall the result should be.
