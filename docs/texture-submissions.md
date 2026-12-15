# Texture submissions

Textures, models and fixes that community artists have sent in on Discord, and
where each one stands. One row per zip. When Jacob passes on more Discord
messages, add rows here.

Zips go in `C:\Users\Jacob\Modding\texture-submissions\`, next to this repo and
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
| 1 | New utility blocks | New | `new utility blocks.zip` | received | Artist says block definitions are not included. The mod already has 14 `*_utility_block` blocks. |
| 2 | Maester tools | New | `tham maester tools.zip` | received | |
| 3 | Red wood door and red wood shutter | New | `red wood door.zip` | received | |
| 4 | Peach basket and peach crate | New | `peaches.zip` | received | |
| 5 | Powdered snow | Unclear | `powder_snow.zip` | received | New block, or a retexture of vanilla powder snow? |
| 6 | Silver tin bricks and gold crate | New | `metal variants.zip` | received | Artist says block definitions are not included. `silver_tin_crate` and `iron_crate` already exist. |
| 7 | Bookshelf Library | Fix | `bookshelf_library.zip` | done, unreleased | Committed on `fabric-1.21.1`. The new tiles for side1 and side2 are identical, so two of the three random looks now share a middle tile. Ask the artist if that was meant. |
| 8 | Reinforced oak fence, vine fences and grapevine fences: 9 PNGs replacing outdated plank textures | Fix | `Fence Fixes.zip` | done, unreleased | Committed on `fabric-1.21.1`. All 9 textures replaced. |

## Tobi (last messages posted 2026-12-11)

The pasted text has no name above rows 9 to 13. They are listed under Tobi
because Tobi's messages follow directly; confirm before crediting.

| # | What it is | Type | Zip | Status | Check first |
|---|---|---|---|---|---|
| 9 | Wall-mounted deer skull (small and large), wolf skull, boar skull and antler sconces; bear, night cat and lion pelts | New | `wall_skull&pelts_v2 (1).zip` | received | |
| 10 | Fallen leaves: oak, weirwood, birch and jungle, each normal, dense, dead and autumn | New | `fallen_leaves_.zip` | received | `fallen_leaves` and `fallen_weirwood_leaves` already exist and must keep their names and states. |
| 11 | Firewood edge blocks: horizontal "top" and vertical "side" | New | `firewood_edges.zip` | received | |
| 12 | Missing Westerlands banners | New | `westerlands_banners.zip` | done | Already in 2.7.6: all 27 banners match the files in the mod byte for byte. Nothing to add. |
| 13 | Banners with errors from the last update | Fix | `banner_fixes.zip` | question | 15 of 16 banners committed on `fabric-1.21.1`. The 16th, `baseborn`, matches `frey_bastard_banner`, which was removed on 2026-11-18. Ask Jacob whether to bring it back, and under which name. |
| 14 | Cadaver being prepared, laying down (Citadel). Hanging and decomposed versions may follow. | New | `cadavar.zip` | received | |
| 15 | Big pot (rotatable) and/or a decorative small pot with 4 block states | New | `Long_Vase_deco.zip` | received | The message lists two pots and two zips (15 and 16) without saying which is which. `long_vase` and `small_ceramic_jar` already exist. |
| 16 | The other pot from row 15 | New | `Round.Vase.zip` | received | See row 15. |
| 17 | Buckets: empty, water full, water half, hay, poop, milk | New | `bucket.zip` | received | |
| 18 | Wattle fence variants with a 3D model that behave like a fence | New | `watlle_fence_update.zip` | received | Unfinished: artist says corner block states still need work. Existing wattle fences are a different block type, so add these as new blocks. |
| 19 | Citadel organ jars: empty, eye, heart, brain, fetus | New | `organ_jar.zip` | received | |
| 20 | 3D plate, empty and full | Update | `3d_plate.zip` | received | Existing block `wooden_plate`; keep its `empty` and `food` states. |
| 21 | 3D pewter, empty and full | Update | `3d_pewter.zip` | received | Probably existing block `pewter_plate`; keep its `empty` and `food` states. |
| 22 | 3D iron grate: corner, side, top and edge | New | `iron grates.zip` | received | Zip also has rusted and disintegrating textures. Decide whether those become blocks too. |
