# AGENTS.md

Guidance for AI coding agents working in this repository. Humans are welcome to
read it too. `CLAUDE.md` imports this file and adds only Claude Code specifics,
so put shared guidance here.

## What this is

WesterosBlocks is a Minecraft mod (mod id `westerosblocks`) that adds thousands
of decorative blocks for the WesterosCraft server. Blocks are data-driven: they
are declared in JSON and turned into blocks, block states, models, tags and lang
entries at startup and in datagen.

This branch (`fabric-1.21.1`) is a port of the upstream **Forge 1.18.2** mod to
**Fabric on Minecraft 1.21.1**.

- Stay on Minecraft 1.21.1. Do not bump `minecraft_version`, Yarn, Fabric API or
  Loom to a newer Minecraft line.
- Java 21, Yarn mappings (not Mojang mappings). Use Yarn names such as
  `BlockState`, `Identifier`, `VoxelShape`, `appendProperties`.
- Versions live in `gradle.properties`.

## Docs and links

Read these before changing behaviour:

- GitHub wiki: https://github.com/WesterosCraft/WesterosBlocks/wiki
  ([Block Definition File](https://github.com/WesterosCraft/WesterosBlocks/wiki/Block-Definition-File),
  [Custom Block Types](https://github.com/WesterosCraft/WesterosBlocks/wiki/Custom-Block-Types)).
  It was last edited in February 2025 and may predate this port; where it
  disagrees with `schemas/` and the code, the repo wins.
- Reference docs in this repo: [docs/polytone.md](docs/polytone.md),
  [docs/connected-textures.md](docs/connected-textures.md),
  [docs/azurelib.md](docs/azurelib.md) (see the sections below).
- Player page on WesterosCraft: https://westeroscraft.com/docs/modpack/westerosblocks
- Modrinth: https://modrinth.com/mod/westerosblocks. Its "Wiki" link
  (`westeroscraft.github.io/WesterosBlocks/`) returns 404.
- WesterosCraft modpack: https://modrinth.com/modpack/the-westeroscraft-modpack
- Upstream docs for the dependencies: Polytone
  https://github.com/MehVahdJukaar/polytone/wiki, Continuity
  https://github.com/PepperCode1/Continuity/wiki, AzureLib
  https://moddedmc.wiki/en/project/azurelib/latest/docs, Shield API
  https://github.com/FabricExtras/ShieldAPI
- Fabric docs for 1.21.1: https://docs.fabricmc.net/1.21.1/develop/

## Hard rule: existing worlds must load unchanged

Preserving the existing map comes first (Jacob's standing rule). Check every
change and every addition, including new blocks, textures, models, CTM,
Polytone files and tags, for anything that could change existing blocks'
blockstates or properties, change how blocks already placed on production
look, or break them. If there is any such risk, tell Jacob what it is and
wait for his okay before making the change.

The server has large builds made of these blocks. **Never change the registry
name, block state properties (names, values, defaults) or blockstates of an
existing block without a migration or compatibility path.** A change that
renames or drops a block or state value silently corrupts placed blocks.

Things that count as a change to an existing block:

- Renaming or removing a `blockName`, or changing a block set's name or its
  variant list (block sets expand into one block per variant, so this renames or
  removes many blocks at once; see `data/BlockSetExpander.java`).
- Changing `blockType`, `states` / `stateID`s, or options that add or remove
  properties (for example waterlogging, toggles, connection sides).
- Java changes to `appendProperties`, property declarations or default states in
  `block/custom/WC*Block.java` or `utils/ModProperties.java`.

Adding new blocks is fine. If a change could touch existing state lists, prove it
does not: dump every registered block's state list before and after and diff
them. Say in the PR how you checked.

The Debug World Index tool does that dump and diff. Before releasing WesterosBlocks,
run the debug-world-index diff against the last released version:
`Modding/_work/tools/debug-world-index/scripts/check-westerosblocks.ps1 -Jar <built jar>`
(bash: `check-westerosblocks.sh`). Exit code 2 means MAP RISK: bring every MAP RISK
and warning in its report to Jacob. See that folder's `AGENTS.md`.

`data/BlockCompatibilityValidator.java` enforces this at startup against
`src/main/resources/definitions/known_blocks.json`, the baseline from the last
release (now 2.8.1+mc1.21.1, refreshed in its release commit). It lists every block with all property values,
its default state and whether it has an item, plus every item, block entity and
entity id (`data/WorldIdManifest.java`). The game refuses to start if any of them
is gone, a property or value is removed or renamed, a default changes, or an
existing block gains a property. Never edit or regenerate the baseline to make
a failing check pass; a failure means an existing block changed, which needs
Jacob's okay and a migration.

- A property added to an existing block on purpose (Jacob's okay) goes in
  `definitions/known_blocks_changes.json` with the value placed blocks load as,
  which must equal the new default. Clear the list when the baseline is refreshed.
- A change to existing blocks' states (Jacob's okay) needs rules in
  `data/BlockStateRules.java`. The BlockStateConverter mod (bundled inside the WesterosBlocks
  jar, built from `Modding/BlockStateConverter`) applies them when the game reads saved
  blocks. The startup check accepts a changed block only when `verify` proves that
  every old state of it converts to a valid new state. Rules are append only: old
  worlds and schematics need them forever. `gradlew runGametest` loads every old
  state of every baseline block and every registered state in a real server; add
  `-DmapStates=<file>` to load a list of every state saved on a map
  (`Modding/_work/tests/block-state-migration/`). Chunks convert when they are
  loaded and are then saved in the new form.
- `runDatagen` writes the same manifest to
  `src/main/generated/reports/westerosblocks/known_blocks.json` (one line per
  block, not in the jar). Its diff shows every state change in a PR.
- `runDatagen` also writes two review reports next to it, also not in the jar:
  `block_definitions.json` (every definition after block sets expand, one line
  per block) and `block_settings.txt` (hardness, resistance, light, map color,
  sound, opacity, shapes and drops per block, states grouped by what differs).
  A refactor must leave both byte-identical. Outside new blocks, a diff in
  them shows which existing blocks changed, which falls under the hard rule.
- **At each release**, after `runDatagen` on the release commit, run
  `./gradlew updateKnownBlocks` and commit the refreshed baseline.

## Do not port

These upstream features were removed on purpose. Do not port them back or flag
them as missing:

- The `sound` block type (and its ~90 sound files).
- The `/ptime`, `/pweather` and `/nv` commands, their packets and mixins. They
  live in another mod now.

## Client mods the assets rely on

The modpack runs two client-side mods that this mod's resources are written
for. Both are only `suggests` in `fabric.mod.json` and are not Gradle
dependencies, so the dev client from `runClient` does not load them. Use the
versions for Minecraft 1.21.1 and read their docs before editing these files.

**Polytone** ([wiki](https://github.com/MehVahdJukaar/polytone/wiki)) is a
resource-pack extension mod.

- Files: `assets/*/polytone/` (`colormaps/`, `block_modifiers/`,
  `custom_particles/`, `fluid_modifiers/`). Block colormap modifiers are
  generated by `datagen/providers/ModPolytoneProvider.java` from each block's
  `colorMult`/`colorMults` (`ModDynmapProvider` writes the matching Dynmap tint
  list from the same data); particle emitters (`WCParticleEmitterBlock`) use the
  custom particles.
- Polytone lets block models use rotation angles vanilla rejects (vanilla only
  allows -45, -22.5, 0, 22.5 and 45). Models here use angles such as 135, 180,
  26.5 and -20 on purpose. Do not "fix" them to vanilla angles. Model errors
  about these angles in the dev client log appear only because Polytone is not
  loaded there; they are not bugs.
- Full reference, including where the wiki and the 1.21.1 code disagree:
  [docs/polytone.md](docs/polytone.md).

**WesterosContinuity** ([Modrinth](https://modrinth.com/mod/westeroscontinuity))
is a fork of Continuity that adds connected textures. Follow the
[Continuity Connected Textures Specification](https://github.com/PepperCode1/Continuity/wiki/Continuity-Connected-Textures-Specification),
which uses the OptiFine CTM `.properties` format.

- Files: `assets/*/optifine/ctm/**.properties` plus their tile PNGs (1,367
  `.properties` files; methods `ctm`, `ctm_compact`, `fixed`, `horizontal`,
  `vertical`, `horizontal+vertical`, `vertical+horizontal`, `repeat`,
  `random`). The fork adds `connect_to_tag` and `connect_to_states`.
- `scripts/ctm_to_continuity.py` converts the old upstream CTM format to this
  one.
- Without the mod, blocks show their base texture; that is expected in the dev
  client.
- Full reference (spec, the fork's `connect_to_tag` and `connect_to_states`,
  how this repo's files are laid out, known problems, and a checklist):
  [docs/connected-textures.md](docs/connected-textures.md).

## AzureLib (animated geo models)

**AzureLib** ([docs](https://moddedmc.wiki/en/project/azurelib/latest/docs))
renders Bedrock `.geo.json` models with optional animation. Unlike the two mods
above it is a required dependency (`modImplementation` and `depends`), so it
loads in `runClient` and servers need it too. Version: `azurelib_version` in
`gradle.properties`.

- Used for the big door (`WCBigDoorBlock*`, bones set in code) and the shield
  items (`ModShieldRenderer`). Files: `assets/westerosblocks/geo/`,
  `animations/`.
- Use it only for blocks or items that move or need a model a vanilla JSON
  model cannot express. Its free rotation angles apply only to its own geo
  models; vanilla block models get extra angles from Polytone instead.
- Full reference (what we use, the mirrored X axis, version differences, known
  problems, a checklist): [docs/azurelib.md](docs/azurelib.md).

## Build and run

```bash
./gradlew runDatagen   # generate blockstates, models, tags, lang into src/main/generated/
./gradlew runClient    # launch a dev client
./gradlew build        # jar in build/libs/
```

- Gradle must reach `maven.fabricmc.net` (Loom, Yarn, Fabric API). Sandboxes
  that block that host cannot build at all; say so instead of guessing whether
  code compiles.
- `src/main/generated/` (datagen output, about 30,600 files) is committed;
  only its `.cache/` is ignored. `build` does not depend on `runDatagen`.
  After changing definitions or exporters, run `runDatagen` and commit its
  output in the same commit, or the client and jar use stale assets. A second
  `runDatagen` must leave git clean.
- Review the `blockstates/` diff in every PR: a changed or removed variant key
  in an existing block's file is a change to that block (see the hard rule).
- There are no unit tests (`src/test` does not exist) and **no CI, by choice**.
  Do not add a CI workflow. Verify with `runDatagen` and `build`, and with
  `runClient` for visual or behavioral changes.

## Layout

```
src/main/resources/definitions/
  WesterosBlocks.json   # every block: {"blocks": [...], "blockSets": [...]} (~2 MB)
  block_tags.json       # extra tag membership
  color_maps.json       # biome/color tint maps
schemas/                # JSON Schemas for the definitions file (keep in sync)
src/main/java/com/westerosblocks/
  WesterosBlocks.java             # main entrypoint: load defs, validate, register
  WesterosBlocksClient.java       # client entrypoint: renderers and client setup
  WesterosBlocksDataGenerator.java# datagen entrypoint
  block/BlockTypes.java           # the one list of block types ("solid", "stair", ...)
  block/custom/WC*Block.java      # one class per type, each with a nested Factory
  block/ModBlocks.java            # registration from definitions
  block/BlockSettingsFactory.java # settings, sounds, map colors and shapes built from a definition
  data/                           # definition model, loaders, block-set expansion, resolver, validator
  datagen/providers/              # Fabric datagen providers (models, lang, tags, Polytone, Dynmap)
  datagen/custom/*Exporter.java   # per-type blockstate/model generation
src/main/resources/assets/westerosblocks/  # textures, hand-made models, sounds, geo
scripts/                # one-off Python tools (CTM to Continuity conversion)
```

Definitions load in one path: the loader reads the JSON and `BlockSetExpander`
turns each block set into raw definitions, then `data/BlockDefinitionResolver`
resolves every definition once (synthetic `base` state, inherited state
textures and geometry) and freezes its lists. The game, datagen and every
exporter read only resolved definitions and never change them; anything
Minecraft builds from a definition (settings, sounds, map colors, shapes) is
made in `block/BlockSettingsFactory.java`.

`definitions/WesterosBlocks.json` is the source of truth for blocks. Array order
is authoritative and drives creative-tab order. It is large: search it with
`grep` or a JSON tool rather than reading it whole.

## Texture layout

Textures are named in several systems at once (definitions, models, CTM,
Polytone, particles, Java), and none of them fails loudly on a bad name. Keep to
these rules, and run `python scripts/check_textures.py` after `runDatagen`
whenever you add, move, rename or delete a texture. It must report 0 errors;
known exceptions live in `scripts/check_textures_allow.txt` with a reason.
`--unused` lists textures nothing references.

- A mod block texture lives only at
  `assets/westerosblocks/textures/block/<path>.png`, and definitions name it
  as `<path>`.
- Its connected texture, if any, is
  `assets/westerosblocks/optifine/ctm/<path>.properties`, with tiles in
  `optifine/ctm/<path>/`. Renaming a texture means renaming and editing its
  `.properties` (`matchTiles`) too, or it silently stops connecting.
- Everything that changes how vanilla looks (the whole `minecraft` namespace:
  blockstates, models, textures, particles, CTM, the water modifier) lives in
  the built-in resource pack `src/main/resources/resourcepacks/vanilla_overrides/`,
  not in `assets/`. `WesterosBlocksClient` registers it as on by default;
  players can turn it off. The mod's own blocks must keep working with it
  off, so never put a file there that a `westerosblocks` block or item needs.
- `resourcepacks/world_height/` is a built-in data pack (Y 0 to 639), registered
  in `WesterosBlocks` as listed but off by default. Never enable it by default:
  it would switch on in existing worlds and delete every block below Y 0. Its
  `overworld.json` stays byte-identical to the servers' `custom_height` datapack.
- In the `vanilla_overrides` pack, `assets/minecraft/textures/` holds only files that replace a
  vanilla file of the same name. Textures made for vanilla blocks (ores,
  vines, ...) go under its `assets/westerosblocks/textures/block/vanilla/<block>/`;
  a model in its `assets/minecraft/models/` can name a `westerosblocks:`
  texture. `block/vanilla/grass` and `block/vanilla/fern` stay in the mod's
  `assets/` because mod blocks use them too.
- Polytone colormaps are named by id: `"colorMult": "westerosblocks:<name>"`
  for `assets/westerosblocks/polytone/colormaps/<name>.png`.
- Item icons for blocks with `customItemTexture: true` are found by name:
  `textures/item/<blockName>.png`.
- Animation sidecars are named `<texture>.png.mcmeta`.
- Don't keep `old/`, `unused`, `donotuse` or `noctm` copies; git history keeps
  old versions. Texture paths are client-only, so moving one never touches
  blockstates, but it can break CTM, Polytone or an outside resource pack.

## Strict loading

The definitions load strictly, and every problem stops startup and datagen:

- A key no field reads (a typo, or a key whose code was removed) is an error
  (`data/DefinitionKeyChecker.java`).
- A type-specific key on a type that doesn't read it, such as `stack` on a
  solid block or any `options` key, is an error
  (`data/DefinitionTypeChecker.java`). Each type lists the keys it reads with
  `.reads(...)` in `block/BlockTypes.java`; when a type starts reading a key,
  add it there.
- Datagen caches its output: if you restore a generated file by hand, delete it
  before the next `runDatagen`, or the stale copy stays.
- Keys that do nothing today but wait on a decision are listed in
  `DefinitionTypeChecker`'s `AWAITING_DECISION`. Remove an entry once it is wired up or deleted.

## Common tasks

**Add or change a block.** Edit `definitions/WesterosBlocks.json`, keeping it
valid against `schemas/westerosblocks.schema.json`. Textures go under
`assets/westerosblocks/textures/block/`. Then `runDatagen` and check the result
in `runClient`. Mind the hard rule above for existing blocks.

**Add a block type.** Add one entry in `block/BlockTypes.java` (id, factory,
tags, traits, and with `.reads(...)` the type-specific keys it reads), a `WC*Block` class with a `Factory` in `block/custom/`, an
exporter in `datagen/custom/` registered in `ModModelProvider`'s `EXPORTERS`
map (datagen fails if it is missing), and the type in
`schemas/block-definition.schema.json`.

**Port something from upstream.** Read the matching upstream 1.18.2 Forge code,
then reimplement it with Fabric API and Yarn names. Keep upstream behavior,
block names and state values identical so 1.18.2 worlds still load.

## Git and pull requests

- `WesterosCraft/WesterosBlocks` (the `origin` remote) is the only repo to use.
  `fabric-1.21.1` is the default branch and where work happens. The old
  `jacobgranberry/WesterosBlocks` fork is retired; do not push to it.
- Ask Jacob before pushing.
- Keep PRs focused; several refactors may be open at once, so avoid unrelated
  edits to shared files.
