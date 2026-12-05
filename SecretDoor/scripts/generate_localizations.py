#!/usr/bin/env python3
"""Writes Shared/Localizable.xcstrings from the Android app's translations.

The iPhone app offers the same languages as Android. Every iPhone text whose English wording is
also an Android string gets Android's translation; the others stay in English, as untranslated
strings do on Android.

Build the app first, so that Xcode lists the texts it uses (.stringsdata files), then run:
    scripts/generate_localizations.py <derived data folder>
"""
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

IOS = Path(__file__).resolve().parent.parent
RES = IOS.parent / "ui/src/main/res"
OUTPUT = IOS / "Shared/Localizable.xcstrings"

# iOS language code -> Android resource folder; the languages of Android's language picker.
LANGUAGES = {
    "af": "af-rZA", "be": "be-rBY", "bg": "bg-rBG", "ca": "ca-rES", "cs": "cs-rCZ",
    "da": "da-rDK", "de": "de-rDE", "el": "el-rGR", "en-GB": "en-rGB", "es": "es-rES",
    "et": "et-rEE", "eu": "eu-rES", "fa": "fa-rIR", "fi": "fi-rFI", "fr": "fr-rFR",
    "hi": "hi-rIN", "hr": "hr-rHR", "hu": "hu-rHU", "id": "in-rID", "it": "it-rIT",
    "he": "iw-rIL", "ja": "ja-rJP", "ko": "ko-rKR", "lv": "lv-rLV", "ml": "ml-rIN",
    "nb": "nb-rNO", "nl": "nl-rNL", "pl": "pl-rPL", "pt-BR": "pt-rBR", "pt-PT": "pt-rPT",
    "ro": "ro-rRO", "ru": "ru-rRU", "sk": "sk-rSK", "sr-Latn": "b+sr+Latn", "sv": "sv-rSE",
    "th": "th-rTH", "tr": "tr-rTR", "uk": "uk-rUA", "vi": "vi-rVN", "zh-Hans": "zh-rCN",
    "zh-Hant": "zh-rTW",
}

ANDROID_ARG = re.compile(r"%(?:(\d+)\$)?[sd]")
IOS_ARG = re.compile(r"%(?:\d+\$)?(lld|llu|ld|lu|d|@)")


def android_strings(folder):
    path = RES / folder / "strings.xml"
    result = {}
    for element in ET.parse(path).getroot().findall("string"):
        text = "".join(element.itertext()).strip()
        if len(text) > 1 and text.startswith('"') and text.endswith('"'):
            text = text[1:-1]
        text = re.sub(r"\\u([0-9a-fA-F]{4})", lambda m: chr(int(m.group(1), 16)), text)
        text = re.sub(r"\\(.)", lambda m: {"n": "\n", "t": "\t"}.get(m.group(1), m.group(1)), text)
        result[element.get("name")] = text
    return result


def normalized(text):
    text = IOS_ARG.sub("\0", ANDROID_ARG.sub("\0", text))
    return text.replace("’", "'").replace("…", "...")


def converted(translation, key):
    """The Android translation with the iPhone text's format arguments, or None if they differ."""
    kinds = IOS_ARG.findall(key)
    found = list(ANDROID_ARG.finditer(translation))
    if len(found) != len(kinds):
        return None
    if not kinds:
        return translation
    order = iter(range(1, len(kinds) + 1))

    def replace(match):
        index = int(match.group(1)) if match.group(1) else next(order)
        if index > len(kinds):
            raise ValueError(key)
        return f"%{index}${kinds[index - 1]}" if len(kinds) > 1 else f"%{kinds[0]}"

    translation = translation.replace("%%", "\0")
    # In a format string a literal percent sign has to be doubled.
    return ANDROID_ARG.sub(replace, translation).replace("\0", "%%")


def used_keys(derived_data):
    keys = set()
    for path in Path(derived_data).rglob("*.stringsdata"):
        data = json.loads(path.read_text())
        if str(IOS) not in data.get("source", ""):
            continue
        keys.update(entry["key"] for entry in data.get("tables", {}).get("Localizable", []))
    return sorted(key for key in keys if re.search(r"[A-Za-z]", IOS_ARG.sub("", key)))


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    keys = used_keys(sys.argv[1])
    if not keys:
        sys.exit("No texts found: build the app into that derived data folder first.")
    english = android_strings("values")
    exact, loose = {}, {}
    for name, text in english.items():
        exact.setdefault(normalized(text), []).append(name)
        loose.setdefault(normalized(text).lower(), []).append(name)
    translations = {code: android_strings("values-" + folder) for code, folder in LANGUAGES.items()}

    strings, matched = {}, 0
    for key in keys:
        names = exact.get(normalized(key)) or loose.get(normalized(key).lower()) or []
        localizations = {}
        for code, table in translations.items():
            for name in names:
                text = table.get(name)
                if not text or ("Bitwarden" in text and "Bitwarden" not in key):
                    continue
                value = converted(text, key)
                if value is None:
                    continue
                if code != "en-GB" and value == english[name]:
                    continue
                localizations[code] = {"stringUnit": {"state": "translated", "value": value}}
                break
        matched += bool(localizations)
        entry = {"extractionState": "manual"}
        if localizations:
            entry["localizations"] = localizations
        strings[key] = entry
    # Every language is listed at least once, so iOS offers all of them.
    anchor = strings.setdefault("Cancel", {"extractionState": "manual"}).setdefault("localizations", {})
    for code in LANGUAGES:
        anchor.setdefault(code, {"stringUnit": {"state": "translated", "value": "Cancel"}})

    OUTPUT.write_text(json.dumps(
        {"sourceLanguage": "en", "strings": strings, "version": "1.0"},
        ensure_ascii=False, indent=2, separators=(",", " : "), sort_keys=True,
    ) + "\n")
    print(f"{matched} of {len(keys)} texts have Android translations")
    for code in ("de", "fr", "es", "ja", "zh-Hans", "sr-Latn"):
        count = sum(code in entry.get("localizations", {}) for entry in strings.values())
        print(f"  {code}: {count}")


if __name__ == "__main__":
    main()
