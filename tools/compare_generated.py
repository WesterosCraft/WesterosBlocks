#!/usr/bin/env python3
"""Compare generated assets with the ones WesterosBlocks 1.21.1 committed.

usage: compare_generated.py <1.21.1 src/main/generated> <this repo's common/src/generated/resources>

For every block that has a blockstate file in the new output it compares:
  - the blockstate file (variant keys are compared with their parts sorted; a turn of 0
    written out, such as "y": 0, counts the same as leaving it out),
  - every model under models/block/<block>/,
  - the item: 1.21.1 wrote models/item/<block>.json with a parent; Minecraft 26.1 wants
    items/<block>.json naming a model. The two must name the same model; when the item has
    a model of its own (models/item/<block>.json), that file must be identical.
It also compares the block tags (cut down to the blocks generated so far) and the English
names. Blocks with no blockstate in the new output are counted, not listed, so the tool is useful
while generators are still being written. Exit code 1 on any difference.
"""
import json
import os
import sys

NS = "assets/westerosblocks"


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def no_zero_turns(value):
    if isinstance(value, list):
        return [no_zero_turns(v) for v in value]
    if isinstance(value, dict):
        return {k: no_zero_turns(v) for k, v in value.items() if not (k in ("x", "y") and v == 0)}
    return value


def blockstate(path):
    data = load(path)
    if "variants" in data:
        data["variants"] = {",".join(sorted(k.split(","))): no_zero_turns(v)
                            for k, v in data["variants"].items()}
    if "multipart" in data:
        for part in data["multipart"]:
            part["apply"] = no_zero_turns(part["apply"])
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

    # Tags list only blocks that are generated so far; the reference, cut to those, must match.
    made = {"westerosblocks:" + b for b in blocks}
    for folder, _, files in os.walk(os.path.join(old, "data")):
        for name in files:
            if "/tags/block" not in folder.replace(os.sep, "/"):
                continue
            rel = os.path.relpath(os.path.join(folder, name), old)
            want = [v for v in load(os.path.join(old, rel))["values"] if isinstance(v, dict) or v in made]
            path = os.path.join(new, rel)
            have = load(path)["values"] if os.path.exists(path) else []
            if want != have:
                note(rel, f"tag differs ({len(want)} entries in the reference, {len(have)} here)")
    for folder, _, files in os.walk(os.path.join(new, "data")):
        for name in files:
            rel = os.path.relpath(os.path.join(folder, name), new)
            if not os.path.exists(os.path.join(old, rel)):
                note(rel, "tag is not in the reference")
    # Polytone modifiers, cut down the same way. A file whose blocks are all still to come is absent.
    poly = os.path.join(NS, "polytone")
    seen = set()
    for root in (old, new):
        for folder, _, files in os.walk(os.path.join(root, poly)):
            seen.update(os.path.relpath(os.path.join(folder, n), root) for n in files)
    for rel in sorted(seen):
        want = None
        if os.path.exists(os.path.join(old, rel)):
            want = load(os.path.join(old, rel))
            want["targets"] = [t for t in want["targets"] if not t.startswith("westerosblocks:") or t in made]
            if not want["targets"]:
                want = None
        have = load(os.path.join(new, rel)) if os.path.exists(os.path.join(new, rel)) else None
        if want != have:
            note(rel, "Polytone modifier differs")
    lang = "assets/westerosblocks/lang/en_us.json"
    if os.path.exists(os.path.join(new, lang)) and load(os.path.join(old, lang)) != load(os.path.join(new, lang)):
        note(lang, "names differ")

    print(f"{len(blocks)} blocks generated, {len(problems)} differ from the reference, "
          f"{len(old_blocks - set(blocks))} not generated yet")
    for block in list(problems)[:15]:
        print(f"  {block}: " + "; ".join(problems[block][:4]))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
