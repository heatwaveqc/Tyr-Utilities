import json
from pathlib import Path
import tempfile
import unittest

from compatibility_inventory import GATE_PACKAGE, GATED_PACKAGE, verify_inventory


class CompatibilityInventoryTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.java = self.root / "src/main/java"
        self.res = self.root / "src/main/resources"
        (self.res / "META-INF").mkdir(parents=True)
        self.config = self.res / "tyr_utilities_test.mixins.json"
        self.meta = self.res / "META-INF/neoforge.mods.toml"
        self.meta.write_text('[[mixins]]\nconfig="tyr_utilities_test.mixins.json"\n')
        self.put(GATE_PACKAGE + ".ExactProviderMixinPlugin",
                 "public abstract class ExactProviderMixinPlugin { public List<String> getMixins() { return null; } }")
        self.mixin("First", "native.First")
        self.configure(["First"])
        self.gates('Map.entry("First", Map.of("native", "1"))')

    def put(self, identity, body):
        path = self.java / (identity.replace(".", "/") + ".java")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text("package " + identity.rsplit(".", 1)[0] + ";\n" + body)
        return path

    def mixin(self, name, target):
        return self.put(GATED_PACKAGE + "." + name,
                        '@Mixin(targets="' + target + '", remap=false) public class ' + name + " {}")

    def configure(self, members, client=()):
        self.config.write_text(json.dumps({"package": GATED_PACKAGE, "mixins": members,
            "client": list(client), "plugin": GATE_PACKAGE + ".FeatureMixinPlugin",
            "required": True, "injectors": {"defaultRequire": 1}}))

    def gates(self, entries):
        return self.put(GATE_PACKAGE + ".FeatureMixinPlugin",
            "import java.util.Map; public final class FeatureMixinPlugin extends ExactProviderMixinPlugin {"
            " @Override protected Map<String,Map<String,String>> requirements() { return Map.ofEntries("
            + entries + "); }}")

    def verify(self):
        return verify_inventory(self.root, {"provider": {"native": "1"}},
                                {"provider": {"native.First": [], "native.Second": []}})

    def test_extension_without_count_change(self):
        before = self.verify()
        self.put(GATED_PACKAGE + ".Second", 'import native.Second; @Mixin(Second.class) public class Second {}')
        self.configure(["First"], ["Second"])
        self.gates('Map.entry("First", Map.of("native", "1")), Map.entry("Second", Map.of("native", "1"))')
        self.assertEqual(set(before) | {GATED_PACKAGE + ".Second"}, set(self.verify()))

    def test_same_count_substitution_and_orphan_source(self):
        self.mixin("Second", "native.Second")
        self.configure(["Second"])
        self.gates('Map.entry("Second", Map.of("native", "1"))')
        with self.assertRaisesRegex(ValueError, "Source/registration inventory mismatch"):
            self.verify()

    def test_duplicate_config_and_gate(self):
        self.configure(["First"], ["First"])
        with self.assertRaisesRegex(ValueError, "Duplicate"):
            self.verify()
        self.configure(["First"])
        self.gates('Map.entry("First", Map.of("native", "1")), Map.entry("First", Map.of("native", "1"))')
        with self.assertRaisesRegex(ValueError, "Duplicate"):
            self.verify()

    def test_partial_gate_parse_and_duplicate_provider(self):
        for entries in ('Map.entry("First", Map.of("native", "1")), unsupported()',
                        'Map.entry("First", Map.of("native", "1", "native", "1"))'):
            self.gates(entries)
            with self.assertRaises(ValueError):
                self.verify()

    def test_unsupported_target_and_missing_native_evidence(self):
        self.mixin("First", "native.Unknown")
        with self.assertRaisesRegex(ValueError, "No reviewed native target ABI"):
            self.verify()
        self.put(GATED_PACKAGE + ".First", '@Mixin(targets=TARGET) public class First {}')
        with self.assertRaisesRegex(ValueError, "Unsupported @Mixin"):
            self.verify()

    def test_native_gate_required_and_exact_version(self):
        self.gates('Map.entry("First", Map.of())')
        with self.assertRaisesRegex(ValueError, "Missing target provider gate"):
            self.verify()
        self.gates('Map.entry("First", Map.of("native", "2"))')
        with self.assertRaisesRegex(ValueError, "Gate mismatch"):
            self.verify()

    def test_unregistered_config_and_dynamic_plugin(self):
        extra = self.res / "unregistered.mixins.json"
        extra.write_text(self.config.read_text())
        with self.assertRaisesRegex(ValueError, "Loader/config inventory mismatch"):
            self.verify()
        extra.unlink()
        self.put(GATE_PACKAGE + ".ExactProviderMixinPlugin",
                 'public abstract class ExactProviderMixinPlugin { public List<String> getMixins() { return List.of("Extra"); }}')
        with self.assertRaisesRegex(ValueError, "Dynamic mixin plugin"):
            self.verify()

    def test_comments_are_not_declarations(self):
        self.put(GATED_PACKAGE + ".Comment", '/* @Mixin(targets="native.Second") */ public class Comment {}')
        self.assertEqual({GATED_PACKAGE + ".First"}, self.verify().keys())
