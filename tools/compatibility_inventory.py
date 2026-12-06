"""Fail-closed census of shipped mixin identities and exact provider gates.

This is registration/target-class coverage, not proof of native weaving.
The separate pinned javap assertions still verify the reviewed ABI contracts.
"""
from collections import Counter
import json
from pathlib import Path
import re
import tomllib

TOKEN = re.compile(r'//[^\n]*|/\*.*?\*/|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'', re.S)
MIXIN = re.compile(r'@\s*(?:org\.spongepowered\.asm\.mixin\.)?Mixin\b')
GATE_PACKAGE = "io.github.heatwaveqc.tyr.utilities.compatgate"
GATED_PACKAGE = "io.github.heatwaveqc.tyr.utilities.mixin"
WORLDGEN_PACKAGE = "io.github.heatwaveqc.tmm.worldgen.mixin"
BASE_PLUGIN = GATE_PACKAGE + ".ExactProviderMixinPlugin"


def require(value, message):
    if not value:
        raise ValueError(message)


def blank(value):
    return "".join("\n" if c == "\n" else " " for c in value)


def source_text(path):
    return TOKEN.sub(lambda m: blank(m[0]) if m[0].startswith(("//", "/*")) else m[0],
                     path.read_text(encoding="utf-8"))


def mask(source):
    return TOKEN.sub(lambda m: blank(m[0]), source)


def unique_json(pairs):
    result = {}
    for key, value in pairs:
        require(key not in result, "Duplicate JSON key: " + key)
        result[key] = value
    return result


def unique_names(values, what):
    counts = Counter(values)
    duplicates = sorted(key for key, count in counts.items() if count != 1)
    require(not duplicates, f"Duplicate {what}: {duplicates[:8]}")
    return set(counts)


def match_identities(expected, actual, what):
    missing = sorted(expected - actual)
    extra = sorted(actual - expected)
    require(not missing and not extra,
            f"{what}: missing={missing[:8]} unexpected={extra[:8]}")


def separated(body, pattern, what):
    """Consume the entire supported Java list, never a regex-matched subset."""
    body = body.strip()
    if not body:
        return []
    result = []
    while body:
        match = pattern.match(body)
        require(match, f"Unsupported {what}: {body[:120]}")
        result.append(match.groups())
        body = body[match.end():].lstrip()
        if not body:
            return result
        require(body.startswith(",") and body[1:].strip(), f"Malformed {what}: {body[:120]}")
        body = body[1:].lstrip()
    return result


ENTRY = re.compile(r'Map\.entry\s*\(\s*"([A-Za-z_$][\w$]*)"\s*,\s*Map\.of\s*\(([^()]*)\)\s*\)')
PAIR = re.compile(r'"([a-z][a-z0-9_]*)"\s*,\s*"([^"\\]+)"')


def gate_entries(source, plugin):
    package, simple = plugin.rsplit(".", 1)
    # Feature-local plugins have exactly one override; extra registration
    # paths or nonliteral policy expressions require reviewed support.
    pattern = (r'\s*package\s+' + re.escape(package) + r'\s*;\s*'
               r'import\s+java\.util\.Map\s*;\s*public\s+final\s+class\s+'
               + re.escape(simple) + r'\s+extends\s+ExactProviderMixinPlugin\s*\{\s*'
               r'@Override\s+protected\s+Map\s*<\s*String\s*,\s*Map\s*<\s*String\s*,\s*String\s*>\s*>\s*'
               r'requirements\s*\(\s*\)\s*\{\s*return\s+Map\.ofEntries\s*\((.*)\)\s*;\s*\}\s*\}\s*')
    match = re.fullmatch(pattern, source, re.S)
    require(match, "Unsupported feature-local gate declaration: " + plugin)
    rows = separated(match[1], ENTRY, plugin + " gate entries")
    require(rows, "Empty feature gate: " + plugin)
    unique_names([name for name, _ in rows], plugin + " gate")
    result = {}
    for name, pairs in rows:
        pairs = separated(pairs, PAIR, name + " provider requirements")
        unique_names([mod for mod, _ in pairs], name + " provider ID")
        require(all(version.strip() == version and version for _, version in pairs),
                "Invalid provider version: " + name)
        result[name] = dict(pairs)
    return result


def source_target(source, match, identity):
    tail = source[match.end():]
    # Current native targets are a single literal string or imported class.
    # Multiple targets, expressions and other selector forms are explicit
    # holds until their target ownership/evidence contract is implemented.
    expression = re.match(
        r'\s*\(\s*(?:(?:targets\s*=\s*"([^"\\]+)")|(?:(?:value\s*=\s*)?([\w.$]+)\.class))'
        r'\s*(?:,\s*remap\s*=\s*(?:true|false))?\s*\)', tail)
    require(expression, "Unsupported @Mixin target declaration: " + identity)
    if expression[1]:
        return expression[1]
    typed = expression[2]
    outer, _, suffix = typed.partition(".")
    imports = re.findall(r'(?m)^\s*import\s+([\w.]+)\s*;', source)
    matches = [name for name in imports if name.rsplit(".", 1)[-1] == outer]
    require(len(matches) == 1, "Missing or ambiguous typed mixin import: " + identity)
    return matches[0] + ("$" + suffix.replace(".", "$") if suffix else "")


def source_inventory(java):
    discovered = {}
    plugins = set()
    for path in sorted(java.rglob("*.java")):
        source = source_text(path)
        masked = mask(source)
        annotations = list(MIXIN.finditer(masked))
        is_plugin = re.search(r'\bextends\s+ExactProviderMixinPlugin\b', masked) is not None
        if not annotations and not is_plugin:
            continue
        identity = ".".join(path.relative_to(java).with_suffix("").parts)
        package, simple = identity.rsplit(".", 1)
        require(re.search(r'\bpackage\s+' + re.escape(package) + r'\s*;', masked)
                and re.search(r'\bclass\s+' + re.escape(simple) + r'\b', masked),
                "Source class/package identity mismatch: " + identity)
        if is_plugin:
            plugins.add(identity)
        if annotations:
            require(len(annotations) == 1, "Ambiguous mixin source declaration: " + identity)
            discovered[identity] = source_target(source, annotations[0], identity)
    require(discovered, "Empty source mixin inventory")
    return discovered, plugins


def verify_inventory(root, provider_versions, abi_targets):
    """Compare metadata, source, gates and existing native ABI targets."""
    java = root / "src/main/java"
    res = root / "src/main/resources"
    source, source_plugins = source_inventory(java)
    metadata = (res / "META-INF/neoforge.mods.toml").read_text(encoding="utf-8")
    metadata = metadata.replace("${mod_id}", "tyr_utilities")
    configs = [row["config"] for row in tomllib.loads(metadata)["mixins"]]
    require(configs, "Empty loader mixin configuration inventory")
    registered_configs = unique_names(configs, "loader mixin configuration")
    actual_configs = {path.relative_to(res).as_posix() for path in res.rglob("*.mixins.json")}
    match_identities(actual_configs, registered_configs, "Loader/config inventory mismatch")
    versions = {}
    for slug, mods in provider_versions.items():
        require(not versions.keys() & mods.keys(), "Duplicate audited provider mod ID: " + slug)
        versions.update(mods)
    ownership = {}
    for slug, targets in abi_targets.items():
        require(slug in provider_versions, "Missing native provider evidence: " + slug)
        for target in targets:
            require(target not in ownership, "Ambiguous audited target owner: " + target)
            ownership[target] = slug
    registered, plugins, gated = set(), set(), {}
    for filename in sorted(configs):
        require(Path(filename).name == filename, "Unsupported mixin config path: " + filename)
        config = json.loads((res / filename).read_text(encoding="utf-8"), object_pairs_hook=unique_json)
        require(config.get("required") is True and config["injectors"]["defaultRequire"] == 1,
                "Non-strict mixin configuration: " + filename)
        package = config["package"]
        members = []
        for side in ("mixins", "client", "server"):
            values = config.get(side, [])
            require(isinstance(values, list) and all(isinstance(v, str) and re.fullmatch(r'[A-Za-z_$][\w$]*', v) for v in values),
                    "Unsupported mixin member declaration: " + filename + ":" + side)
            members.extend(values)
        require(members, "Empty mixin configuration: " + filename)
        names = unique_names(members, filename + " mixin")
        identities = {package + "." + name for name in names}
        require(not registered & identities, "Duplicate mixin across configurations: " + filename)
        registered.update(identities)
        require(identities <= source.keys(), "Missing mixin implementation: " + ", ".join(sorted(identities - source.keys())[:8]))
        if package == WORLDGEN_PACKAGE:
            require("plugin" not in config and all(source[name].startswith("net.minecraft.") for name in identities),
                    "Unexpected ungated worldgen target: " + filename)
            continue
        require(package == GATED_PACKAGE, "Unsupported mixin package: " + package)
        plugin = config.get("plugin", "")
        require(plugin.startswith(GATE_PACKAGE + ".") and plugin in source_plugins and plugin not in plugins,
                "Missing, invalid or duplicate feature gate: " + filename)
        plugins.add(plugin)
        gates = gate_entries(source_text(java / (plugin.replace(".", "/") + ".java")), plugin)
        match_identities(names, gates.keys(), "Config/gate inventory mismatch: " + filename)
        for name, requirements in gates.items():
            identity = package + "." + name
            target = source[identity]
            for mod, version in requirements.items():
                require(versions.get(mod) == version,
                        f"Gate mismatch: {identity} {mod} expected {version}, pinned loader reports {versions.get(mod)}")
            if target.startswith("net.minecraft."):
                # Native-only members can intentionally have no provider gate.
                pass
            else:
                slug = ownership.get(target)
                require(slug is not None, f"No reviewed native target ABI: {identity} -> {target}")
                require(requirements.keys() & provider_versions[slug].keys(),
                        f"Missing target provider gate: {identity} -> {target}")
            gated[identity] = requirements
    match_identities(source.keys(), registered, "Source/registration inventory mismatch")
    match_identities(source_plugins, plugins, "Feature plugin registration mismatch")
    require(gated, "Empty gated compatibility mixin inventory")
    base = source_text(java / (BASE_PLUGIN.replace(".", "/") + ".java"))
    require(re.search(r'\bgetMixins\s*\(\s*\)\s*\{\s*return\s+null\s*;\s*\}', mask(base)),
            "Dynamic mixin plugin registration requires independent inventory")
    return gated
