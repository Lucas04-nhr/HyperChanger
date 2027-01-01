"""Refresh the search-only catalog from the actual PageId dispatcher and UI text.

Run from any directory: python tools/update_settings_search_catalog.py
Use --check in verification to reject a stale catalog. This does not run app code.
"""
from pathlib import Path
import argparse
import json
import re

ROOT = Path(__file__).resolve().parents[1]
SOURCES = ROOT / 'app/src/main/java/top/lucas04/hyperchanger'
OUTPUT = ROOT / 'app/src/main/assets/settings-search.json'
DECL = re.compile(r'^(?:(?:private|internal|public|inline|suspend|tailrec|open|override)\s+)*(?:fun\s+(?:<[^>]+>\s+)?(\w+)\s*\(|(?:data\s+|enum\s+|sealed\s+)?class\s+|object\s+|(?:const\s+)?val\s+)', re.M)
LITERAL = r'"((?:\\.|[^"\\])*)"'
TEXT = re.compile(r'\btr\(\s*' + LITERAL + r'\s*,\s*' + LITERAL)
TITLE_CONTEXT = re.compile(r'(?:\btitle\s*=|\b(?:SharedViewArrowPreference|ArrowPreference|SwitchPreference|EditableSliderPreference|BasicComponent)\( )\s*$', re.X)

PAGE = r'PageId\.[A-Z0-9_]+'
ROUTE = re.compile(r'((?:' + PAGE + r'\s*,\s*)*' + PAGE + r')\s*->\s*(\w+)\(')
SECTION_BLOCK = re.compile(r'if \(section == PageId\.([A-Z0-9_]+)\)[^\n{]*\{')
# Settings of a page that live in a sheet or another file, where the helper rule below misses them.
EXTRA_OWNERS = {
    'SHADE': ['PowerMenuPreference'],
    'APP_ENTRIES': ['ModuleSearchSettingsPreference', 'SettingsModuleEntryIconPreference'],
    'MODULE_SAFETY': ['ModuleMasterSwitch', 'SafetySyncFeedback'],
    'ISLAND_EXPANDED_BACKGROUND': ['ExpandedIslandLiquidGlassControls'],
}
STRING = re.compile(r'"(?:\\.|[^"\\])*"')


def block_end(body, start):
    """Return the index after the brace block that opens at start, skipping braces in strings."""
    depth, index = 0, start
    while index < len(body):
        char = body[index]
        if char == '"':
            index = STRING.match(body, index).end()
            continue
        depth += (char == '{') - (char == '}')
        index += 1
        if depth == 0:
            return index
    raise ValueError('Unbalanced braces in a section block')


def section_body(body, page, siblings):
    """Drop what a page function shared by several PageIds shows only for its other pages."""
    if not siblings:
        return body
    kept, index = [], 0
    for match in SECTION_BLOCK.finditer(body):
        if match.start() < index or match[1] == page:
            continue
        kept.append(body[index:match.start()])
        index = block_end(body, match.end() - 1)
    kept.append(body[index:])
    # Titles are chosen in "PageId.X -> tr(...)" branches, one per line.
    return re.sub(r'PageId\.(?:' + '|'.join(sorted(siblings)) + r')\s*->[^\n]*', '', ''.join(kept))


def decode(value):
    # Kotlin's escaped dollar is not a JSON escape; interpolation is not indexed.
    value = json.loads('"' + value.replace('\\$', '$') + '"')
    return value if '$' not in value else None


def build_catalog():
    definitions = {}
    for source in sorted(SOURCES.rglob('*.kt')):
        content = source.read_text(encoding='utf-8')
        declarations = list(DECL.finditer(content))
        for index, declaration in enumerate(declarations):
            name = declaration.group(1)
            if name:
                end = declarations[index + 1].start() if index + 1 < len(declarations) else len(content)
                definitions.setdefault(name, []).append((source, content[declaration.start():end]))
    main = (SOURCES / 'MainActivity.kt').read_text(encoding='utf-8')
    dispatcher = main[main.index('private fun Detail('):main.index('private fun NotificationSimulationDialog(')]
    routes = []
    for match in ROUTE.finditer(dispatcher):
        pages = re.findall(r'PageId\.([A-Z0-9_]+)', match[1])
        routes += [(page, match[2], set(pages) - {page}) for page in pages]
    catalog = {}
    for page, function, siblings in routes:
        if function == 'LegalDocument':
            continue  # Each legal document already has a distinct explicit search entry.
        owners = definitions.get(function, [])
        if len(owners) != 1:
            raise ValueError(f'{page}: expected one UI owner for {function}, found {len(owners)}')
        source, body = owners[0]
        body = section_body(body, page, siblings)
        # Include named preference helpers in this UI owner, not arbitrary call-graph matches.
        helpers = set(re.findall(r'\b(\w+(?:Preference|Preferences|Sliders|Controls))\(', body))
        bodies = [body]
        for helper in sorted(helpers):
            candidates = definitions.get(helper, [])
            if len(candidates) == 1 and candidates[0][0] == source:
                bodies.append(candidates[0][1])
        for name in EXTRA_OWNERS.get(page, []):
            extra = definitions.get(name, [])
            if len(extra) != 1:
                raise ValueError(f'{page}: expected one definition of {name}, found {len(extra)}')
            bodies.append(extra[0][1])
        pairs = []
        for body in bodies:
            for match in TEXT.finditer(body):
                pair = [decode(match[1]), decode(match[2])]
                if not all(pair):
                    continue
                title = bool(TITLE_CONTEXT.search(body[max(0, match.start() - 100):match.start()]))
                existing = next((entry for entry in pairs if entry[:2] == pair), None)
                if existing is None:
                    pairs.append(pair + [title])
                elif title:
                    existing[2] = True
        if pairs:
            catalog[page] = pairs
    if ['伪装版本', '伪装版本', True] not in catalog.get('SYSTEM_UPDATE_SPOOF', []):
        raise ValueError('The version-spoof setting must be indexed under SYSTEM_UPDATE_SPOOF')
    return catalog


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    catalog = build_catalog()
    expected = json.dumps(catalog, ensure_ascii=False, indent=2) + '\n'
    if args.check:
        if not OUTPUT.exists() or OUTPUT.read_text(encoding='utf-8') != expected:
            raise SystemExit('Search catalog is stale. Run python tools/update_settings_search_catalog.py')
    else:
        OUTPUT.write_text(expected, encoding='utf-8')
    print(f'Search catalog: {len(catalog)} pages, {sum(map(len, catalog.values()))} UI text entries; ' + ('verified' if args.check else 'updated'))


if __name__ == '__main__':
    main()
