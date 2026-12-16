# Texture submissions

Textures, models and fixes that community artists have sent in on Discord, and
where each one stands. One row per zip. When Jacob passes on more Discord
messages, add rows here.

Zips go in `C:\Users\Jacob\Modding\_work\assets\texture-submissions\`, next to this repo and
not inside it. Keep the file names as they are on Discord.

**Status values:** `waiting for zip`, `received` (zip is in the folder, not checked yet), `ready` (zip checked, nothing missing),
`question` (needs an answer from the artist or Jacob), `in progress`, `done`
(merged; add the version it shipped in), `declined`.

All 22 zips were received on 2026-12-14. "What it is" comes from the artist's message;
"Check first" comes from comparing that message with the repo on 2026-12-14.
Credit artists in `CONTRIBUTORS.md` when their work goes in.

## P00lsClosed (posted 2026-12-10)

| # | What it is | Type | Zip | Status | Check first |
|---|---|---|---|---|---|
| 1 | New utility blocks | New | `new utility blocks.zip` | done, unreleased | Artist says block definitions are not included. The mod already has 14 `*_utility_block` blocks. |
| 2 | Maester tools | New | `tham maester tools.zip` | done, unreleased | |
| 3 | Red wood door and red wood shutter | New | `red wood door.zip` | done, unreleased | |
| 4 | Peach basket and peach crate | New | `peaches.zip` | done, unreleased | |
| 5 | Powdered snow | Unclear | `powder_snow.zip` | done, unreleased | Jacob said yes on 2026-12-15. Replaces the vanilla powder snow texture and bucket icon in `assets/minecraft`. The zip's see-through model (inside faces showing) was left out: Jacob didn't want it (2026-12-15). |
| 6 | Silver tin bricks and gold crate | New | `metal variants.zip` | done, unreleased | Artist says block definitions are not included. `silver_tin_crate` and `iron_crate` already exist. |
| 7 | Bookshelf Library | Fix | `bookshelf_library.zip` | question | Committed on `fabric-1.21.1` for side1 only. The zip had the same tile for side1 and side2, which Jacob says was not intended, so side2 keeps its old tile. Ask P00lsClosed for the right side2 tile. |
| 8 | Reinforced oak fence, vine fences and grapevine fences: 9 PNGs replacing outdated plank textures | Fix | `Fence Fixes.zip` | done, unreleased | Committed on `fabric-1.21.1`. All 9 textures replaced. |

## Tobi (last messages posted 2026-12-11)

The pasted text has no name above rows 9 to 13. They are listed under Tobi
because Tobi's messages follow directly; confirm before crediting.

| # | What it is | Type | Zip | Status | Check first |
|---|---|---|---|---|---|
| 9 | Wall-mounted deer skull (small and large), wolf skull, boar skull and antler sconces; bear, night cat and lion pelts | New | `wall_skull&pelts_v2 (1).zip` | done, unreleased | |
| 10 | Fallen leaves: oak, weirwood, birch and jungle, each normal, dense, dead and autumn | New | `fallen_leaves_.zip` | question | `fallen_leaves` and `fallen_weirwood_leaves` already exist and must keep their names and states. |
| 11 | Firewood edge blocks: horizontal "top" and vertical "side" | New | `firewood_edges.zip` | done, unreleased | |
| 12 | Missing Westerlands banners | New | `westerlands_banners.zip` | done | Already in 2.7.6: all 27 banners match the files in the mod byte for byte. Nothing to add. |
| 13 | Banners with errors from the last update | Fix | `banner_fixes.zip` | done, unreleased | 15 banners committed on `fabric-1.21.1`. The 16th, `baseborn` (the Frey bastard banner), stays removed: Jacob decided on 2026-12-14. |
| 14 | Cadaver being prepared, laying down (Citadel). Hanging and decomposed versions may follow. | New | `cadavar.zip` | done, unreleased | |
| 15 | Big pot (rotatable) and/or a decorative small pot with 4 block states | New | `Long_Vase_deco.zip` | done, unreleased | The message lists two pots and two zips (15 and 16) without saying which is which. `long_vase` and `small_ceramic_jar` already exist. |
| 16 | The other pot from row 15 | New | `Round.Vase.zip` | done, unreleased | See row 15. |
| 17 | Buckets: empty, water full, water half, hay, poop, milk | New | `bucket.zip` | done, unreleased | |
| 18 | Wattle fence variants with a 3D model that behave like a fence | New | `watlle_fence_update.zip` | question | Unfinished: artist says corner block states still need work. Existing wattle fences are a different block type, so add these as new blocks. |
| 19 | Citadel organ jars: empty, eye, heart, brain, fetus | New | `organ_jar.zip` | done, unreleased | |
| 20 | 3D plate, empty and full | Update | `3d_plate.zip` | question | Existing block `wooden_plate`; keep its `empty` and `food` states. |
| 21 | 3D pewter, empty and full | Update | `3d_pewter.zip` | question | Probably existing block `pewter_plate`; keep its `empty` and `food` states. |
| 22 | 3D iron grate: corner, side, top and edge | New | `iron grates.zip` | done, unreleased | Zip also has rusted and disintegrating textures. Decide whether those become blocks too. |

## Files that would overwrite existing ones

Checked 2026-12-14 by comparing every file under `assets/westerosblocks/` in the zips with the repo and the generated assets. The fix zips (rows 7, 8, 13) only replace the textures they meant to. The zips for new blocks also carry existing model files, most likely reused as templates in Blockbench. Copying them in as they are would change blocks already placed on the server, so take only the new block's files and give its models new names.

| Zip | Existing files it would replace |
|---|---|
| `3d_pewter.zip` | `pewter_plate` models (meant, row 21) and 3 `plate/` textures, including the shared `plate/food` |
| `3d_plate.zip` | `wooden_plate` models (meant, row 20) and 2 `plate/` textures, including the shared `plate/food` |
| `bucket.zip` | Models of `skull`, `generic_head`, `wight_head`, `helmet`, `cabbage`, `purple_cabbage`, `axe_block`, `cleaver_block`, `dagger_block`, `pickaxe_block`, `pitchfork_block` |
| `cadavar.zip` | `skull` models |
| `fallen_leaves_.zip` | `skull` and `helmet` models |
| `firewood_edges.zip` | `piston_extension` and `sticky_piston_extension` models |
| `iron grates.zip` | `axe_block`, `cleaver_block`, `dagger_block`, `pickaxe_block`, `pitchfork_block` models |
| `organ_jar.zip` | Models of `glass_flagon`, `citadel_glass_candle_black/green`, `baelors_sphere_crone_yellow`, `baelors_sphere_father_green` |
| `wall_skull&pelts_v2 (1).zip` | `skull`, `helmet`, `purple_cabbage` and `ghostskin` models |
| `watlle_fence_update.zip` | `red_mushroom_1` to `_6` models, and the `wattle_fence_dark` and `wattle_fence_light` textures |

## Names that don't match

Checked 2026-12-14: every texture a zip's models name must exist in the zip or the mod. P00lsClosed's zips don't overwrite anything, but these names are off and must be fixed when the blocks are added:

- `metal variants.zip`: textures sit in `textures/crate_block/` and `textures/metal/`, but the models look in `block/crate_block/` and `block/metal/`. `silver_tin_brick_slab/top_v1.json` misspells the texture as `siver_tin_brick`.
- `peaches.zip`: textures sit in `textures/crate_block/`, but the models look in `block/crate_block/`.
- `tham maester tools.zip`: the texture folder is `maester tools` (with a space), but the models use `block/maester_tools/`. The models sit loose in `models/block/` instead of a `maester_tools/` folder.
- `red wood door.zip`: a model uses `block/wood/birch/red_top`, which doesn't exist; probably meant `wood/red/...`.
- `powder_snow.zip` replaces the vanilla powder snow (`assets/minecraft`). The mod has no powder snow files yet, so nothing is overwritten.
- These zips also include block states and simple models that the mod generates from `WesterosBlocks.json`. Add definitions instead, and keep only the hand-made models.

## Added 2026-12-15

Block names for each zip are in `CHANGELOG.md` under Unreleased. Only the new files went in: models were copied under the new block names in `models/block/custom/<name>/` and their textures moved to their own folders (`trophies/`, `citadel/`, `vases/`, `buckets/`, `iron_grate/`, `organ_jar/`, `firewood/`, `maester_tools/`). No existing model or texture was overwritten. The organ jar zip had two heart jars that differ only in the glass; one was added.

Waiting on Jacob: `3d_plate.zip` and `3d_pewter.zip` (change the existing plates), `watlle_fence_update.zip` (changes the existing wattle fences), and `fallen_leaves_.zip` (textures don't match the oak, weirwood, birch and jungle list).
