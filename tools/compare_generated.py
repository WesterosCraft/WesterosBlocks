#!/usr/bin/env python3
"""Compare generated assets with the ones WesterosBlocks 1.21.1 committed.

usage: compare_generated.py <1.21.1 src/main/generated> <this repo's common/src/generated/resources>

For every block that has a blockstate file in the new output it compares:
  - the blockstate file (variant keys are compared with their parts sorted),
  - every model under models/block/<block>/,
  - the item: 1.21.1 wrote models/item/<block>.json with a parent; Minecraft 26.1 wants
    items/<block>.json naming a model. The two must name the same model; when the item has
    a model of its own (models/item/<block>.json), that file must be identical.
Blocks with no blockstate in the new output are counted, not listed, so the tool is useful
while generators are still being written. Exit code 1 on any difference.
"""
import json
import os
import sys

NS = "assets/westerosblocks"


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def blockstate(path):
    data = load(path)
    if "variants" in data:
        data["variants"] = {",".join(sorted(k.split(","))): v for k, v in data["variants"].items()}
    return data


def models(root, block):
    out = {}
    base = os.path.join(root, NS, "models/block", block)
    for folder, _, files in os.walk(base):
        for name in files:
            full = os.path.join(folder, name)
            out[os.path.relpath(full, base)] = load(full)
    return out


def main():
    old, new = sys.argv[1], sys.argv[2]
    new_states = os.path.join(new, NS, "blockstates")
    blocks = sorted(f[:-5] for f in os.listdir(new_states))
    old_blocks = {f[:-5] for f in os.listdir(os.path.join(old, NS, "blockstates"))}
    problems = {}

    def note(block, text):
        problems.setdefault(block, []).append(text)

    for block in blocks:
        if block not in old_blocks:
            note(block, "not in the reference")
            continue
        if blockstate(os.path.join(old, NS, "blockstates", block + ".json")) != \
                blockstate(os.path.join(new_states, block + ".json")):
            note(block, "blockstate differs")
        old_models, new_models = models(old, block), models(new, block)
        for name in sorted(set(old_models) | set(new_models)):
            if name not in new_models:
                note(block, f"model {name} missing")
            elif name not in old_models:
                note(block, f"model {name} is extra")
            elif old_models[name] != new_models[name]:
                note(block, f"model {name} differs")
        old_item = os.path.join(old, NS, "models/item", block + ".json")
        new_item = os.path.join(new, NS, "items", block + ".json")
        if os.path.exists(old_item):
            parent = load(old_item).get("parent")
            if not os.path.exists(new_item):
                note(block, "item definition missing")
            elif load(new_item)["model"].get("model") == f"westerosblocks:item/{block}":
                own = os.path.join(new, NS, "models/item", block + ".json")
                if not os.path.exists(own) or load(own) != load(old_item):
                    note(block, "item model differs")
            elif parent is not None and load(new_item)["model"].get("model") != parent:
                note(block, f"item shows {load(new_item)['model'].get('model')}, reference {parent}")
            elif parent is None:
                note(block, "reference item is not a parented model; compare by hand")

    print(f"{len(blocks)} blocks generated, {len(problems)} differ from the reference, "
          f"{len(old_blocks - set(blocks))} not generated yet")
    for block in list(problems)[:15]:
        print(f"  {block}: " + "; ".join(problems[block][:4]))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
