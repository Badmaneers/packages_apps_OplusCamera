#!/usr/bin/env python3
"""Exact-context unified diff applier (avoids toybox patch fuzz misplacement)."""
import os
import re
import sys

def apply_patch(root: str, patch_path: str) -> None:
    with open(patch_path, "r", encoding="utf-8") as f:
        lines = f.read().splitlines(keepends=True)

    i = 0
    n = len(lines)
    while i < n:
        line = lines[i]
        if not line.startswith(("diff ", "--- ")):
            i += 1
            continue
        if line.startswith("diff "):
            i += 1
        rel_path = None
        while i < n and not lines[i].startswith("@@"):
            if lines[i].startswith("+++ "):
                raw = lines[i][4:].split("\t", 1)[0].strip()
                # strip leading directory component (-p1)
                parts = raw.split("/", 1)
                rel_path = parts[1] if len(parts) == 2 else raw
            i += 1
        if not rel_path:
            continue

        target = os.path.join(root, rel_path)
        print(f"patching {rel_path}")
        with open(target, "r", encoding="utf-8") as f:
            cur = f.read().splitlines(keepends=True)

        offset = 0
        while i < n and lines[i].startswith("@@"):
            m = re.match(r"^@@ -(\d+)(?:,(\d+))? \+(\d+)(?:,(\d+))? @@", lines[i])
            if not m:
                raise RuntimeError(f"Bad hunk header in {rel_path}: {lines[i]!r}")
            old_start = int(m.group(1)) - 1
            i += 1

            old_block = []
            new_block = []
            while i < n and not lines[i].startswith(("@@", "diff ", "--- ")):
                hl = lines[i]
                if hl.startswith("\\"):
                    i += 1
                    continue
                tag = hl[0] if hl else ""
                body = hl[1:] if hl else ""
                if tag == " ":
                    old_block.append(body)
                    new_block.append(body)
                elif tag == "-":
                    old_block.append(body)
                elif tag == "+":
                    new_block.append(body)
                else:
                    raise RuntimeError(f"Unexpected diff line in {rel_path}: {hl!r}")
                i += 1

            pos = old_start + offset
            # Exact match at expected line first
            if cur[pos:pos + len(old_block)] != old_block:
                matches = [
                    k for k in range(len(cur) - len(old_block) + 1)
                    if cur[k:k + len(old_block)] == old_block
                ]
                if len(matches) != 1:
                    raise RuntimeError(
                        f"Hunk in {rel_path} at line {old_start + 1} "
                        f"matched {len(matches)} locations (expected 1)"
                    )
                pos = matches[0]

            cur[pos:pos + len(old_block)] = new_block
            offset += len(new_block) - len(old_block)

        with open(target, "w", encoding="utf-8") as f:
            f.writelines(cur)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        print("usage: apply_patch.py <dir> <patch>", file=sys.stderr)
        sys.exit(2)
    apply_patch(sys.argv[1], sys.argv[2])
