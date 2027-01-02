#!/usr/bin/env python3
"""Validate Android translation keys and printf-style format placeholders."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "res"
BASE = ROOT / "values" / "strings.xml"
LOCALES = ("values-fr", "values-ht")
PLACEHOLDER = re.compile(r"%(?:\\d+\\$)?(?:\\.\\d+)?[a-zA-Z]")


def load(path: Path):
    root = ET.parse(path).getroot()
    result = {}
    for node in root.findall("string"):
        name = node.attrib.get("name")
        if not name:
            continue
        if name in result:
            raise ValueError(f"{path}: duplicate string key {name}")
        result[name] = "".join(node.itertext())
    return result


def placeholders(value: str):
    return sorted(PLACEHOLDER.findall(value.replace("%%", "")))


def main():
    base = load(BASE)
    failed = False
    for locale in LOCALES:
        path = ROOT / locale / "strings.xml"
        if not path.is_file():
            print(f"ERROR: missing {path}")
            failed = True
            continue
        translated = load(path)
        extras = sorted(set(translated) - set(base))
        if extras:
            print(f"ERROR: {locale} has unknown keys: {', '.join(extras)}")
            failed = True
        bad = []
        for key in sorted(set(base) & set(translated)):
            if placeholders(base[key]) != placeholders(translated[key]):
                bad.append(key)
        if bad:
            print(f"ERROR: {locale} placeholder mismatch: {', '.join(bad)}")
            failed = True
        missing = len(set(base) - set(translated))
        print(f"{locale}: {len(translated)}/{len(base)} keys translated; {missing} fall back to default")
    if failed:
        return 1
    print("Localization key and placeholder checks passed.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
