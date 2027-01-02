#!/usr/bin/env python3
"""Compare a block settings report from this mod with the one WesterosBlocks 1.21.1 wrote.

usage: compare_settings.py <reference block_settings.txt> <new report>

Blocks are compared line by line, per-state groups included. The class= name is ignored,
since every class was written new. Blocks missing from the new report are counted, not
listed, so the tool is useful while block types are still being written.
Exit code 1 if any block present in both reports differs.
"""
import re
import sys


def read(path):
    blocks, name = {}, None
    for line in open(path, encoding="utf-8"):
        line = line.rstrip("\n")
        if not line or line.startswith("#"):
            continue
        if line.startswith("  "):
            blocks[name].append(line)
        else:
            name = line.split(" ", 1)[0]
            blocks[name] = [re.sub(r" class=\S+", "", line)]
    return blocks


def main():
    old, new = read(sys.argv[1]), read(sys.argv[2])
    both = sorted(set(old) & set(new))
    different = [name for name in both if old[name] != new[name]]
    print(f"{len(both)} blocks in both reports, {len(different)} differ, "
          f"{len(set(old) - set(new))} only in the reference, {len(set(new) - set(old))} only in the new report")
    for name in different[:20]:
        print(f"\n{name}")
        for a, b in zip(old[name], new[name]):
            if a != b:
                fa, fb = a.split(" "), b.split(" ")
                print("  reference:", " ".join(x for x in fa if x not in fb))
                print("  new:      ", " ".join(x for x in fb if x not in fa))
        if len(old[name]) != len(new[name]):
            print(f"  state groups: reference {len(old[name]) - 1}, new {len(new[name]) - 1}")
    return 1 if different else 0


if __name__ == "__main__":
    sys.exit(main())
