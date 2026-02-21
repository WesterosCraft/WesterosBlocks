#!/usr/bin/env python3
"""
Migrate CTM files from optifine/ctm/ to textures/block/ (colocated with textures).

Moves all .properties files and their associated tile PNG directories from
  assets/westerosblocks/optifine/ctm/
to
  assets/westerosblocks/textures/block/

Rewrites matchTiles lines that use the full namespaced path
  matchTiles=westerosblocks:textures/block/<path>/<name>
to just the basename:
  matchTiles=<name>

Leaves matchTiles lines that are already relative (e.g., ./side/0, 26) untouched.

After migration, deletes the westerosblocks optifine/ctm/ directory entirely.
Does NOT touch assets/minecraft/optifine/ctm/.
"""

import os
import re
import shutil

ASSETS_ROOT = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "src", "main", "resources", "assets",
)
CTM_SRC = os.path.join(ASSETS_ROOT, "westerosblocks", "optifine", "ctm")
TEX_DST = os.path.join(ASSETS_ROOT, "westerosblocks", "textures", "block")

MATCH_TILES_PREFIX = "westerosblocks:textures/block/"


def rewrite_properties(src_path, dst_path):
    """Copy a .properties file, rewriting matchTiles if it has the full namespace prefix."""
    os.makedirs(os.path.dirname(dst_path), exist_ok=True)
    with open(src_path, "r") as f:
        lines = f.readlines()

    with open(dst_path, "w") as f:
        for line in lines:
            if line.startswith("matchTiles="):
                value = line[len("matchTiles="):].strip()
                if value.startswith(MATCH_TILES_PREFIX):
                    # Extract basename (last path component)
                    full_path = value[len(MATCH_TILES_PREFIX):]
                    basename = full_path.rsplit("/", 1)[-1]
                    f.write(f"matchTiles={basename}\n")
                else:
                    # Already relative — keep as-is
                    f.write(line)
            else:
                f.write(line)


def migrate():
    if not os.path.isdir(CTM_SRC):
        print(f"Source directory not found: {CTM_SRC}")
        return

    props_migrated = 0
    dirs_migrated = 0

    for dirpath, dirnames, filenames in os.walk(CTM_SRC):
        for filename in filenames:
            if not filename.endswith(".properties"):
                continue

            src_props = os.path.join(dirpath, filename)
            rel_path = os.path.relpath(src_props, CTM_SRC)
            dst_props = os.path.join(TEX_DST, rel_path)

            # Rewrite and copy the .properties file
            rewrite_properties(src_props, dst_props)
            props_migrated += 1

            # Copy the associated tile PNG directory (same name without .properties)
            tile_dir_name = filename[: -len(".properties")]
            src_tile_dir = os.path.join(dirpath, tile_dir_name)
            if os.path.isdir(src_tile_dir):
                dst_tile_dir = os.path.join(os.path.dirname(dst_props), tile_dir_name)
                if os.path.exists(dst_tile_dir):
                    shutil.rmtree(dst_tile_dir)
                shutil.copytree(src_tile_dir, dst_tile_dir)
                dirs_migrated += 1

    print(f"Migrated {props_migrated} .properties files")
    print(f"Migrated {dirs_migrated} tile PNG directories")

    # Delete the westerosblocks optifine/ctm/ directory
    shutil.rmtree(CTM_SRC)
    print(f"Deleted {CTM_SRC}")

    # Clean up empty parent directories (optifine/ if now empty)
    optifine_dir = os.path.dirname(CTM_SRC)
    if os.path.isdir(optifine_dir) and not os.listdir(optifine_dir):
        os.rmdir(optifine_dir)
        print(f"Removed empty directory: {optifine_dir}")


if __name__ == "__main__":
    migrate()
