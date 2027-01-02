#!/usr/bin/env python3
"""Check that every file the generated and hand-made assets point at exists.

usage: check_assets.py <repo root> [<minecraft client jar>]

It looks at the westerosblocks namespace in common/src/main/resources and
common/src/generated/resources together, the way the game sees them:
  - every blockstate names models that exist,
  - every model's parent exists,
  - every texture a model names exists as a .png,
  - every item definition names a model that exists.
Names in the minecraft namespace are checked against the client jar when one is given,
and skipped otherwise. Exit code 1 when anything is missing.
"""
import json
import os
import sys
import zipfile

ROOTS = ["common/src/main/resources", "common/src/generated/resources"]
BUILTIN = {"minecraft:builtin/generated", "minecraft:builtin/entity", "minecraft:block/block"}


def norm(name):
    return name if ":" in name else "minecraft:" + name


def main():
    repo = sys.argv[1]
    files = set()
    for root in ROOTS:
        base = os.path.join(repo, root, "assets")
        for folder, _, names in os.walk(base):
            for n in names:
                files.add(os.path.relpath(os.path.join(folder, n), base).replace(os.sep, "/"))
    vanilla = None
    if len(sys.argv) > 2:
        with zipfile.ZipFile(sys.argv[2]) as jar:
            vanilla = {n[len("assets/"):] for n in jar.namelist() if n.startswith("assets/")}

    def exists(kind, ident, ext):
        ns, path = norm(ident).split(":", 1)
        rel = f"{ns}/{kind}/{path}{ext}"
        if ns == "minecraft" and rel not in files:
            return vanilla is None or rel in vanilla
        return rel in files

    def read(rel):
        for root in ROOTS:
            path = os.path.join(repo, root, "assets", rel)
            if os.path.exists(path):
                with open(path, encoding="utf-8") as f:
                    return json.load(f)

    problems = []
    counts = {"blockstates": 0, "models": 0, "items": 0}

    def models_in(node):
        if isinstance(node, dict):
            if isinstance(node.get("model"), str):
                yield node["model"]
            for value in node.values():
                yield from models_in(value)
        elif isinstance(node, list):
            for value in node:
                yield from models_in(value)

    for rel in sorted(files):
        if not rel.startswith("westerosblocks/") or not rel.endswith(".json"):
            continue
        part = rel.split("/")[1]
        if part in ("blockstates", "items"):
            counts[part] += 1
            for model in set(models_in(read(rel))):
                if not exists("models", model, ".json"):
                    problems.append(f"{rel}: model {model} does not exist")
        elif part == "models":
            counts["models"] += 1
            data = read(rel)
            parent = data.get("parent")
            if parent and norm(parent) not in BUILTIN and not exists("models", parent, ".json"):
                problems.append(f"{rel}: parent {parent} does not exist")
            for key, texture in (data.get("textures") or {}).items():
                if texture.startswith("#"):
                    continue
                if not exists("textures", texture, ".png"):
                    problems.append(f"{rel}: texture {texture} ({key}) does not exist")

    print(f"{counts['blockstates']} blockstates, {counts['models']} models, {counts['items']} item definitions checked"
          + ("" if vanilla is not None else " (minecraft names not checked)") + f": {len(problems)} problems")
    for line in problems[:int(os.environ.get("SHOW", "25"))]:
        print("  " + line)
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
