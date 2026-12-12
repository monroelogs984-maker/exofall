# BROMAX's Exofall 1.2.0 (Minecraft 1.12.2, Forge)

First 1.12.2 Forge release: the content of 1.2.0 (all five meteors, bosses, Warrens, gear, pets, Field Guide).
Needs GeckoLib 3.0.31+ and Baubles for 1.12.2; JEI and Patchouli 1.0 are optional.

Differences from the 1.20.1/1.21.1 versions:
- Not in 1.12.2: boats and chest boats, stonecutter recipes (every shape still has a crafting recipe), fire-proof meteor gear, the Royal Grandhammer's no-sweep rule.
- Mobs use the vanilla spawn egg in their own colours instead of separate egg items.
- Things 1.12.2 doesn't have are swapped for the closest it does: diamond instead of netherite in the Crustbreaker recipe, eye of ender instead of echo shard, iron bars instead of chain, Warded Honeycomb and Moss Blocks instead of honeycomb and moss.
- The legendary weapons are 3D in hand and flat icons in inventories, the same as on 1.21.1.

# BROMAX's Exofall 1.2.0 (Minecraft 1.20.1, Forge)

First 1.20.1 Forge release: the full content of 1.2.0 for 1.21.1 NeoForge (all five meteors, bosses, Warrens, gear, pets, Field Guide).
Needs GeckoLib 4.4+ and Curios 5.4+ for 1.20.1; JEI and Patchouli are optional.

Differences from the 1.21.1 version:
- The Crustbreaker takes a blaze rod instead of a breeze rod (breeze rods don't exist in 1.20.1).
- Bug armour is worn in the pet's chest slot (1.20.1 has no body armour slot). It works the same.
- Polished Chitinstone and Chitinstone Bricks use plain tuff sounds (1.20.1 has no tuff bricks).

# BROMAX's Exofall 1.2.0 (Minecraft 1.21.1, NeoForge)

## The Colony Meteor
- A fifth meteor: an ant colony with red-clay spires, giant Capwood fungi, fungus gardens, a Warren with Brood Mound nests and a boss arena.
- **Scent trails:** a Scentrunner can mark you and run for help. Kill it, wash the scent off in water, or use the soldiers' pursuit against them.
- Six ants: Scentrunner, Gatehead, Mortar Mason, Cask Ant, Trapjaw and Burstling.
- **Boss: the Red Marshal** (mandible sweep, marching columns, burrowing eruptions that follow your scent).

## Gear and pets
- Marchplate armour (stronger with pets or players beside you), the Trapjaw Pincer (hold and release to leap back), the Mute Gland.
- Gatehead and Cask Ant pets (the Cask Ant carries 27 slots), Fungus Cake, Cask Nectar, Marchplate bug armour.

# BROMAX's Exofall 1.1.0 (Minecraft 1.21.1, NeoForge)

First public release (1.0.0 was an internal build). Balanced for late-game modpacks: an attrition mod where the meteors keep sending bugs until you're worn down.

**Requires:** GeckoLib 4.7+, Curios 9+. **Optional:** Patchouli (the Exofall Field Guide), JEI (5x5 recipe pages).

## Meteors
- Four kinds of huge meteor land half-buried in craters across the Overworld: **Swamp, Hive, Desert and Rainforest**.
- Each is sealed in blast-proof Shellrock that only the **Crustbreaker** can mine.
- Each has its own interior biome, alien woods (Stiltreed, Combwood, Ribwood, Veilpine) and plants that only grow on Glowmarl.

## Creatures
- 33 giant bugs that hunt each other and you. Every ambusher has a tell that gives it away.

## The Warrens
- Two-level dungeons under every meteor: mineshaft tunnels, rooms, spiral stairs and a vault.
- Entrance and nest huts on the surface.
- Four nest spawners that keep letting the meteor's bugs out.

## Bosses
- A sealed dome at every meteor's heart, opened with that meteor's sigil.
- Four bosses with telegraphed attacks and an intro cinematic: **Terror of the Bog, Waxen Queen, Dozen-legged Wrath and Apex Mantis**.

## Gear
- Shellrock Crafting Table with a 5x5 grid. It crafts normal recipes too.
- 4 armour sets with perks: **Mireweave, Crystallized Honey, Reinforced Carapace and Ancientstone**.
- 4 legendary weapons with on-hit effects: **Glasswing Scythe, Royal Grandhammer, Quadblade of the Sands and Serrated Longsword**.
- 6 baubles (Curios).
- Everything is crafted from Warren-bug drops and boss drops.

## Pets
- Tame eight of the bugs with treats. Tamed bugs are yours: +50% health, never despawn, can't hurt you.
- Right-click with an empty hand to switch between Follow, Stay and Wander. Following pets teleport to you when you get far away.
- **Fighters** join your fights: Glasswing (dive), Combwasp (poison), Shieldback (pulls monsters off you), Reedmantis and Bloommantis (double-damage first strike).
- **Helpers**: the Nursemaid heals you and your pets, the Mudgrub digs up swamp loot, the Gold-Encrusted Scarab senses ores and digs up gold.
- **Bug armour**: four sets made from the meteor armour materials, each with a small perk. Any pet wears any. Shears take it off.
- Breed two tamed adults of the same kind for a tamed baby.

## Balance
- Tuned for players in late-game gear (netherite-class armour and better): no bug kills you alone, but packs and nests wear you down. Bosses are 2-3 minute fights with telegraphed heavy hits.
- Every number can be scaled in the config (mob and boss health/damage multipliers, gear, perks, nests, pets).

## Also
- **Exofall Field Guide** (Patchouli): every mob, mechanic and recipe. Craft it from a book and flint.
- 17 advancements.
- Detailed config (`exofall-common.toml`): gear, weapon and armour perks, baubles, meteor mob and boss health/damage, nests, and every pet value. Changes apply without a restart. `exofall-client.toml`: boss cinematic and pet armour drawing.
