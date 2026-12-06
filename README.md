# BROMAX's Exofall

A Minecraft RPG mod (this branch: 1.20.1 Forge; the 1.21.1 NeoForge version is on branch `1.21.1-neoforge`). Huge procedurally generated meteors lie half-buried across the Overworld. Each one is a self-contained biome with its own stone, woods, plants, insect mobs, sub-structures, bosses and legendary gear.

Breaking through a meteor's crust takes the Crustbreaker, a pickaxe forged from late-game materials (a nether star, echo shards, netherite, a breeze rod). The gear inside starts around Netherite level and goes beyond it: four armour sets, four legendary weapons and six baubles, made at the 5x5 Shellrock Crafting Table from the drops of the bugs in the Warrens (dungeons under each meteor) and the four bosses.

Built for the late game of the **Sovereign 202** modpack, but it works on its own. Gear power can be scaled in the config (`gear.damageMultiplier`, `gear.armorMultiplier`).

**Status:** 1.1.0, first public release. Requires GeckoLib and Curios; Patchouli (Field Guide) and JEI (5x5 recipe pages) are optional. See [CHANGELOG.md](CHANGELOG.md).

## Credits
Inspired by **The Erebus** by vadis365 and team. Exofall is an original mod: no Erebus code, assets or names are used.

## Building
```bash
./gradlew build     # jar in build/libs/
./gradlew deploy    # build + copy into the "1.20.1testing1" CurseForge instance (-PdeployInstance=... to change)
```
Requires Java 17. Compiles against local copies of GeckoLib 4.8.5, Curios 5.14.1, JEI 15.75 and Patchouli 85
(1.20.1 Forge) in `libs/` as `geckolib-4.8.5.jar`, `curios-5.14.1.jar`, `jei-15.75.0.242.jar`, `patchouli-85.jar` (git-ignored).

## License
MIT. See [LICENSE](LICENSE).
