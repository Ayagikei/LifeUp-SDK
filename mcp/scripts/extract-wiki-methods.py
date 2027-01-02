#!/usr/bin/env python3
"""Generate the method catalog and on-demand help from the English API reference."""

from __future__ import annotations

import argparse
import re
from pathlib import Path

MCP_ROOT = Path(__file__).resolve().parents[1]
DEFAULT_WIKI = MCP_ROOT.parent.parent / "LifeUp-Wiki/docs/en/guide/api.md"
DEFAULT_OUT = MCP_ROOT / "skills/lifeup-cloud/references"
METHOD = re.compile(r"^\s*(?:>\s*)?\*\*Method(?: name)?:\*\*\s*(.*)$")
NAME = re.compile(r"[a-z][a-z0-9_]*(?:/[a-z0-9_]+)*")


# Keep MCP-specific input rules out of raw URL examples in the public wiki.
NOTES = {
    "query": "Use `help method/query` for this API and `help query` for listing resources.",
    "level_define": "Writing `custom` or `levels` requires `confirm=true`. Pass `levels` as JSON text.",
    "achievement": "Set an emoji with `icon_uri=🏆`. In `conditions_json` use `related_id` even if reads return `relatedId`.",
    "deposit": "For withdrawals open `help withdraw`.",
    "add_item": "For edits open `help item`.",
    "item": "For loot box contents open `help loot_box` or `help loot_box/v2`.",
    "loot_box": "For `sub_amount` and deletion open `help loot_box/v2`.",
    "loot_box/v2": "To use owned items open `help use_item`.",
    "synthesis_formula": "Use the list, ingredients and products. Send both arrays on older connections. Only deletion needs `confirm=true`.",
    "placeholder": "For LifeUp event names and prerequisites open `help broadcasts`.",
    "random": "Pass nested LifeUp URLs as plain strings in `params`. MCP handles encoding.",
    "confirm_dialog": "Pass action URLs as plain strings in `params`. MCP handles encoding.",
}


def bundled_content(name: str, content: str) -> str:
    content = re.sub(r"\[([^\]\n]+)\]\(#[134]-item-[^)]+\)", r"\1 (`help item_structures`)", content)
    content = content.replace("[Purchase Limit Structure](#3-purchase-limit-structure)", "`help item_structures`")
    content = content.replace("[API reference](/guide/api-reference)", "`help query-index`")
    content = re.sub(r"^!\[\]\(_media/.*\)\s*", "", content, flags=re.M)
    if name == "placeholder":
        content = content.rstrip().removesuffix("---").rstrip()
    if name in NOTES:
        content = f"{content}\n\n{NOTES[name]}"
    return content


def methods(text: str) -> list[tuple[str, str, str]]:
    lines = text.splitlines()
    markers: dict[int, str] = {}
    headings: list[tuple[int, int]] = []
    fence = ""
    for i, line in enumerate(lines):
        if fence:
            if re.fullmatch(re.escape(fence[0]) + "{%d,}" % len(fence), line.strip()):
                fence = ""
            continue
        opening = re.match(r"^(`{3,}|~{3,})", line)
        if opening:
            fence = opening.group(1)
            continue
        heading = re.match(r"^(#{1,4})\s+", line)
        if heading:
            headings.append((i, len(heading.group(1))))
        match = METHOD.match(line)
        if match:
            name = match.group(1).strip()
            if not NAME.fullmatch(name) or name in markers.values():
                raise ValueError(f"Invalid or duplicate method on line {i + 1}: {name}")
            markers[i] = name
    if not markers:
        raise ValueError("No methods found")
    if fence:
        raise ValueError("Unclosed code block")

    entries = []
    positions = [*markers, len(lines)]
    for (start, name), stop in zip(markers.items(), positions[1:]):
        # A method can have numbered subsections of its own. Drop the next
        # method's heading and introductory note, including a sibling under ####.
        between = [(i, level) for i, level in headings if start < i < stop]
        boundary = next((i for i, level in between if level <= 2), stop)
        if stop < len(lines) and between:
            next_header, next_level = between[-1]
            boundary = min(boundary, next_header)
            if next_level == 4:
                # A new group (e.g. ATM) may introduce its first method.
                boundary = next((i for i, level in between if level == 3 and i < boundary), boundary)
        content = "\n".join(lines[start + 1:boundary]).strip()
        if not content:
            raise ValueError(f"Empty method: {name}")
        description = re.search(r"^\*\*Description:\*\*[ \t]*(.*)$", content, re.M)
        desc = description.group(1).strip() if description else ""
        entries.append((name, desc or name, content))
    return entries


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--wiki", type=Path, default=DEFAULT_WIKI)
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT)
    args = parser.parse_args()
    entries = methods(args.wiki.read_text(encoding="utf-8-sig"))
    directory = args.out / "methods"
    directory.mkdir(parents=True, exist_ok=True)
    index = [
        "# API index",
        "",
        "Catalog only. Do **not** read every method file.",
        "Open `help` with the method name for parameters. For `query` use `method/query`.",
        "Check `status.info.capabilities` before using new parameters.",
        "",
        "| method | purpose |",
        "| --- | --- |",
    ]
    for name, desc, content in entries:
        purpose = desc.replace("|", "\\|")
        index.append(f"| `{name}` | {purpose} |")
        path = directory / (name.replace("/", "-") + ".md")
        path.write_text(
            f"# {name}\n\n"
            f"Source: lifeup-wiki `docs/en/guide/api.md` (may lag).\n\n"
            f"**Method name:** {name}\n\n"
            f"{bundled_content(name, content)}\n",
            encoding="utf-8",
        )
    (args.out / "api-index.md").write_text("\n".join(index) + "\n", encoding="utf-8")
    print(f"wrote {len(entries)} methods")


if __name__ == "__main__":
    main()
