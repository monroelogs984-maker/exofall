# Exofall 1.12.2 port notes

What differs from 1.20.1/1.21.1, and why. Branch `1.12.2-forge`.

## Not ported
- **Boats and chest boats** (5 woods): no recipes, no items.
- **Per-mob spawn egg items**: mobs use vanilla `minecraft:spawn_egg` with their colours.
- **Stonecutter recipes** (19): 1.12.2 has no stonecutter. Every chitinstone shape still has its crafting recipe.
- **Item fire resistance** on meteor gear, and the Royal Grandhammer's **no-sweep** rule.

## Stand-ins for 1.20 things 1.12.2 lacks
| 1.20 | 1.12.2 |
|---|---|
| Netherite pickaxe / ingot / scrap | Diamond pickaxe / diamond block / diamond (Crustbreaker recipe, vault loot) |
| Echo shard | Eye of ender |
| Enchanted golden apple | Notch apple (`golden_apple:1`) |
| Raw gold (Scarab digs) | Gold ore |
| Bone meal | `dye:15` |
| Chain (Lantern Moth Pendant) | Iron bars |
| Honey bottle (hive chests) | Sugar |
| Honeycomb (drops, recipes) | Warded Honeycomb Block |
| Moss block (rainforest chests) | Warded Moss Block |
| Mud, honey, moss blocks in worldgen | Warded stand-in blocks / palette (soul sand for mud, orange clay and glass for honey) |
| Campfire smoke (Bloodgnats flee it) | Fire and lit furnaces |

## Approximations
- **Mireweave / Mute Gland "harder to spot"**: 1.12.2's targeting event can't be cancelled, so the mob's target is cleared right after it picks one.
- **Full-set advancement**: 1.12.2 advancement triggers can't see worn armour; the game awards it every 2 s while a full set is worn.
- **Swimming mobs** (Divebell Beetle, Mire Leech): a swimmer navigator is swapped in while in water (1.12.2 has no amphibious navigation).
- **Bug armour on pets and glow masks**: drawn as extra passes over the GeckoLib 3 model.
- **Guide**: Patchouli 1.0 (optional). The guide recipe and advancement work only with Patchouli installed.

## Known worldgen notes
- A desert meteor can end up with no Warren entrance. The port now drops that Warren instead of sealing it. The same thing probably happens on 1.20.1/1.21.1.
- Craters can cut through vanilla villages.

## Tools
`tools/port_entities.sh` (entity conversion; don't rerun: the files have hand fixes since), `tools/data_1122.py`
(loot tables, recipes, advancements, Shellrock recipes), `tools/guide_1122.py` (Patchouli), `tools/registry_1122.txt`
(from `/exofall dump`). Dev commands: `/exofall loottest`, `/exofall table`, `/exofall dump`.
