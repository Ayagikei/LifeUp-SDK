import runpy
import unittest
from tempfile import TemporaryDirectory
from unittest.mock import patch
from pathlib import Path


source = Path(__file__).resolve().parents[1] / "scripts" / "extract-wiki-methods.py"
extractor = runpy.run_path(str(source))


class WikiMethodTest(unittest.TestCase):
    @unittest.skipUnless(extractor["DEFAULT_WIKI"].is_file(), "LifeUp-Wiki sibling checkout required")
    def test_bundled_methods_match_english_source(self):
        with TemporaryDirectory() as folder:
            out = Path(folder)
            with patch("sys.argv", ["extract-wiki-methods.py", "--out", folder]):
                extractor["main"]()
            current = extractor["DEFAULT_OUT"]
            self.assertEqual({p.name for p in (out / "methods").glob("*.md")},
                             {p.name for p in (current / "methods").glob("*.md")})
            for generated in out.rglob("*.md"):
                relative = generated.relative_to(out)
                self.assertEqual(generated.read_text(), (current / relative).read_text(), relative)

    def test_quoted_name_nested_section_and_next_group(self):
        entries = extractor["methods"]("""
### Record
**Method name:** add_pomodoro

**Description:** Add
#### Details
~~~
**Method:** fake
~~~
#### Edit
> Introduced in v1.94.0
> **Method name:** edit_pomodoro
**Description:** Edit

### ATM
Group note
#### Deposit
**Method name:** deposit
Amount
## Broadcasts
External
""")
        self.assertEqual(["add_pomodoro", "edit_pomodoro", "deposit"], [entry[0] for entry in entries])
        self.assertIn("#### Details", entries[0][2])
        self.assertNotIn("#### Edit", entries[0][2])
        self.assertEqual(("edit_pomodoro", "Edit", "**Description:** Edit"), entries[1])
        self.assertNotIn("Broadcasts", entries[2][2])

    def test_unknown_or_duplicate_sections_never_write_paths(self):
        for source in ("# No methods", "**Method:** ../bad\nabc", "**Method:** bad/../path\nunsafe",
                       "**Method:** toast\nabc\n**Method:** toast\ndef", "**Method:** toast\n~~~\nabc"):
            with self.subTest(source=source), self.assertRaises(ValueError):
                extractor["methods"](source)

    def test_skill_links_and_mcp_input_guidance_survive_regeneration(self):
        text = extractor["bundled_content"]("item", "See [Item Effects Structure](#4-item-effects-structure)")
        self.assertIn("item_structures", text)
        self.assertNotIn("](#", text)
        self.assertIn("loot_box/v2", text)
        self.assertIn("confirm=true", extractor["bundled_content"]("level_define", "Rules"))
