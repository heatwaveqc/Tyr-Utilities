#!/usr/bin/env python3
"""Exact, non-executing provider download/ABI check; no game or full pack assembly."""
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
import tomllib
from urllib.parse import urlparse
import zipfile

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/io/github/heatwaveqc/tyr/utilities"
RES = ROOT / "src/main/resources"
LOCK = ROOT / "providers/compatibility-lock.json"

def require(value, message):
    if not value:
        raise ValueError(message)

def read_lock():
    doc = json.loads(LOCK.read_text(encoding="utf-8"))
    require(doc["schema"] == 1 and re.fullmatch("[0-9a-f]{40}", doc["source"]["commit"]), "Invalid lock provenance")
    pins = doc["providers"]
    require(len({p["filename"] for p in pins}) == len(pins) == len({p["slug"] for p in pins}), "Duplicate provider")
    for pin in pins:
        name = pin["filename"]
        require(Path(name).name == name and name.endswith(".jar"), "Invalid provider filename")
        sizes = {"sha1": 40, "sha256": 64, "sha512": 128}
        require(pin["algorithm"] in sizes and re.fullmatch("[0-9a-f]{" + str(sizes[pin["algorithm"]]) + "}", pin["digest"]), "Invalid digest")
        require(re.fullmatch("[0-9a-f]{40}", pin["sourceBlob"]), "Missing source pin identity")
    return pins

def validate_jar(path, pin):
    with path.open("rb") as stream:
        actual = hashlib.file_digest(stream, pin["algorithm"]).hexdigest()
    require(actual == pin["digest"] and zipfile.is_zipfile(path), "Provider bytes changed: " + path.name)
    for algorithm, digest in pin.get("publisherHashes", {}).items():
        require(algorithm in {"sha1", "sha256", "sha512"}, "Unsupported publisher digest")
        with path.open("rb") as stream:
            require(hashlib.file_digest(stream, algorithm).hexdigest() == digest, "Publisher digest mismatch: " + path.name)

def fetch(pin, dest):
    path = dest / pin["filename"]
    if path.is_file():
        validate_jar(path, pin)
    else:
        tmp = path.with_suffix(".jar.part")
        try:
            for url in pin["urls"]:
                parsed = urlparse(url)
                github_asset = pin["slug"] == "q-shop" and url == "https://github.com/QLNPLUS/Q-shop/releases/download/v1.8.5-neoforge-1.21.1/qshop-neoforge-1.21.1-1.8.5.jar"
                require(parsed.scheme == "https" and (parsed.hostname in {"cdn.modrinth.com", "mediafilez.forgecdn.net", "edge.forgecdn.net"} or github_asset), "Unreviewed origin")
                proc = subprocess.run(["curl", "--fail", "--location", "--proto", "=https", "--proto-redir", "=https", "--connect-timeout", "20", "--max-time", "120", "--silent", "--show-error", "--output", str(tmp), url])
                if proc.returncode:
                    tmp.unlink(missing_ok=True)
                    continue
                validate_jar(tmp, pin)
                tmp.replace(path)
                break
            require(path.is_file(), "Cannot obtain reviewed provider " + pin["filename"])
        finally:
            tmp.unlink(missing_ok=True)
    print("PASS exact provider pin", path.name, pin["algorithm"], pin["digest"], flush=True)

def loader_versions(path):
    with zipfile.ZipFile(path) as jar:
        metadata = next((n for n in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml") if n in jar.namelist()), None)
        require(metadata, "Missing native loader metadata: " + path.name)
        doc = tomllib.loads(jar.read(metadata).decode("utf-8-sig"))
        manifest = jar.read("META-INF/MANIFEST.MF").decode("utf-8", errors="replace") if "META-INF/MANIFEST.MF" in jar.namelist() else ""
        unfolded = re.sub(r"\r?\n ", "", manifest)
        jar_version = re.search(r"(?mi)^Implementation-Version:\s*([^\r\n]+)", unfolded)
        versions = {}
        for mod in doc["mods"]:
            version = mod["version"]
            if version == "${file.jarVersion}":
                require(jar_version, "Missing Implementation-Version for " + path.name)
                version = jar_version.group(1).strip()
            require("${" not in version, "Unresolved version: " + path.name)
            versions[mod["modId"]] = version
        return versions

# Original donor ABI assertions adapted to standalone provider paths.
TARGETS = {
    "goety": {
        "com.Polarice3.Goety.common.blocks.entities.SoulAbsorberBlockEntity": ["canPlaceItemThroughFace(", "getRecipes(", "placeItem("],
        "com.Polarice3.Goety.common.blocks.entities.ModBlockEntities": ["SOUL_ABSORBER"],
    },
    "malum": {
        "com.sammy.malum.common.data.component.pouch.MalumPouchContentsComponent$Mutable": ["tryInsert(net.minecraft.world.item.ItemStack)", "tryTransfer(net.minecraft.world.inventory.Slot, net.minecraft.world.entity.player.Player)"],
    },
    "occultism": {
        "com.klikli_dev.occultism.common.container.satchel.StorageSatchelSlot": ["mayPlace(net.minecraft.world.item.ItemStack)"],
        "com.klikli_dev.occultism.common.entity.spirit.demonicpartner.DemonicPartner": ["mobInteract(net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand)"],
    },
    "botania-revived": {
        "velrondevs.botania.common.item.ItemBackedInventory": ["extends net.minecraft.world.SimpleContainer", "private final net.minecraft.world.item.ItemStack stack;", "setChanged()"],
    },
    "extra-botany-revived": {
        "velrondevs.extrabotany.client.gui.handbag.MiniHandbagMenu": ["MiniHandbagMenu(int, net.minecraft.world.entity.player.Inventory, net.minecraft.world.item.ItemStack)", "quickMoveStack(net.minecraft.world.entity.player.Player, int)", "private static final int BAG_START = 4;", "private static final int BAG_END = 28;", "net/minecraft/world/inventory/Slot", "MiniHandbagItem.getInventory"],
    },
    "irons-spells-n-spellbooks": {
        "io.redspace.ironsspellbooks.block.alchemist_cauldron.AlchemistCauldronTile": ["tryExecuteRecipeInteractions(", "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;", "handleUse(", "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/ItemInteractionResult;"],
    },
    "neovitae": {
        "com.breakinblocks.neovitae.common.entity.mob.DaemoniumDolorisEntity": ["isForeman()", "descriptor: ()Z"],
    },
    "q-shop": {
        "com.qshop.shop.ShopJson": ["stackToBase64(", "stackFromBase64(", "REGISTRY_ACCESS", "Lnet/minecraft/core/RegistryAccess;"],
    },
    "apotheosis": {
        "dev.shadowsoffire.apotheosis.recipe.PotionCharmRecipe": ["findPotion(net.minecraft.world.item.crafting.CraftingInput)", "(Lnet/minecraft/world/item/crafting/CraftingInput;)Lnet/minecraft/world/item/alchemy/PotionContents;", "assemble(net.minecraft.world.item.crafting.CraftingInput, net.minecraft.core.HolderLookup$Provider)", "(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;", "PotionCharmItem.isValidPotion", "DataComponents.POTION_CONTENTS"],
        "dev.shadowsoffire.apotheosis.item.PotionCharmItem": ["getAllEffects", "isInstantenous", "setNoRepair", "POTION_CHARM_BLACKLIST", "isValidPotion(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion>)", "(Lnet/minecraft/core/Holder;)Z", "hasEffect(net.minecraft.world.item.ItemStack)", "getMaxDamage(net.minecraft.world.item.ItemStack)"],
    },
    "projecte": {
        "moze_intel.projecte.gameObjs.items.RepairTalisman": ["lambda$static$0(net.minecraft.world.item.ItemStack, java.lang.Void)", "(Lnet/minecraft/world/item/ItemStack;Ljava/lang/Void;)Z", "ItemHelper.isRepairableDamagedItem", "PECapabilities.MODE_CHANGER_ITEM_CAPABILITY"],
    },
    "evilcraft": {
        "org.cyclops.evilcraft.entity.monster.EntityVengeanceSpirit": ["canSustain(", "(Lnet/minecraft/world/entity/LivingEntity;)Z"],
        "org.cyclops.evilcraft.entity.monster.EntityVengeanceSpiritData": ["getRandomInnerEntity(", "(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/entity/EntityType;"],
        "org.cyclops.evilcraft.blockentity.tickaction.spiritfurnace.BoxCookTickAction": ["canTick(", "(Lorg/cyclops/evilcraft/blockentity/BlockEntitySpiritFurnace;Lnet/minecraft/world/item/ItemStack;II)Z"],
        "org.cyclops.evilcraft.blockentity.tickaction.spiritreanimator.ReanimateTickAction": ["canTick(", "(Lorg/cyclops/evilcraft/blockentity/BlockEntitySpiritReanimator;Lnet/minecraft/world/item/ItemStack;II)Z"],
        "org.cyclops.evilcraft.blockentity.BlockEntitySpiritFurnace": ["getEntity()", "()Lnet/minecraft/world/entity/Entity;"],
        "org.cyclops.evilcraft.blockentity.BlockEntitySpiritReanimator": ["getEntityType()", "()Lnet/minecraft/world/entity/EntityType;"],
    },
    "reliquary-reincarnations": {
        "reliquary.item.MobCharmRegistry": ["handleAddingFragmentDrops(", "(Lnet/neoforged/neoforge/event/entity/living/LivingDropsEvent;)V", "getCharmDefinitionFor(", "(Lnet/minecraft/world/entity/Entity;)Ljava/util/Optional;"],
        "reliquary.crafting.FragmentToSpawnEggRecipe": ["matches(", "(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", "assemble(", "(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"],
        "reliquary.crafting.FragmentRecipeHelper": ["getRegistryName("],
    },
}

def audit(pins, dest):
    versions = {}
    by_slug = {p["slug"]: dest / p["filename"] for p in pins}
    for pin in pins:
        if pin["slug"] not in TARGETS:
            continue
        actual = loader_versions(dest / pin["filename"])
        if pin["slug"] in {"botania-revived", "extra-botany-revived", "neovitae"}:
            with zipfile.ZipFile(dest / pin["filename"]) as jar:
                metadata = next(n for n in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml") if n in jar.namelist())
                doc = tomllib.loads(jar.read(metadata).decode("utf-8-sig"))
                print("NATIVE DEPENDENCIES", pin["slug"], json.dumps(doc.get("dependencies", {}), sort_keys=True, default=str), flush=True)
                if pin["slug"] == "neovitae":
                    print("FLASK RESOURCE CANDIDATES", json.dumps(sorted(n for n in jar.namelist() if "flask" in n.lower() and (n.endswith(".class") or n.endswith(".json")))), flush=True)
                if pin["slug"] == "botania-revived":
                    print("BOTANIA INVENTORY CANDIDATES", json.dumps(sorted(n for n in jar.namelist() if n.endswith(".class") and ("ItemBackedInventory" in n or "FlowerPouch" in n or "PetalPouch" in n))), flush=True)
        print("LOADER", pin["slug"], json.dumps(actual, sort_keys=True), flush=True)
        require(not (versions.keys() & actual.keys()), "Duplicate audited mod ID")
        versions.update(actual)
    seen = set()
    for config_path in sorted(RES.glob("tyr_utilities_*.mixins.json")):
        config = json.loads(config_path.read_text(encoding="utf-8"))
        plugin = JAVA / "compatgate" / (config["plugin"].split(".")[-1] + ".java")
        plugin_source = plugin.read_text(encoding="utf-8")
        entries = dict(re.findall(r'Map\.entry\("([^"]+)", Map\.of\(([^)]*)\)\)', plugin_source))
        names = set(config["mixins"])
        require(len(names) == len(config["mixins"]) and not names & seen and names == entries.keys(), "Missing or duplicate feature-local gate: " + config_path.name)
        seen.update(names)
        require(config["required"] and config["injectors"]["defaultRequire"] == 1, "Non-strict mixin config")
        require(config_path.name in (RES / "META-INF/neoforge.mods.toml").read_text(encoding="utf-8"), "Unregistered mixin configuration")
        for mixin, entry in entries.items():
            require((JAVA / "mixin" / (mixin + ".java")).is_file(), "Missing implementation: " + mixin)
            for mod_id, version in re.findall(r'"([^"]+)",\s*"([^"]+)"', entry):
                require(versions.get(mod_id) == version, f"Gate mismatch: {mixin} {mod_id} expected {version}, pinned loader reports {versions.get(mod_id)}")
    require(len(seen) == 19, "Incomplete compatibility hook inventory")
    require(versions.get("goety") == "3.2.3", "Goety native registration version drift")
    for slug, classes in TARGETS.items():
        for target, expected in classes.items():
            out = subprocess.run(["javap", "-classpath", str(by_slug[slug]), "-p", "-c", "-s", "-constants", target], check=True, capture_output=True, text=True, timeout=45).stdout
            for needle in expected:
                require(needle in out, f"Native ABI mismatch: {slug}!{target}: {needle}")
            print("PASS exact provider ABI", slug, target, flush=True)
    # Botania 3.0.1 introduces a native petal-only subclass. Do not replace
    # that override with an unrestricted base-container hook. Confirm the
    # new class and its slot-specific predicate in the exact locked artifact.
    with zipfile.ZipFile(by_slug["botania-revived"]) as jar:
        petal = [n for n in jar.namelist() if n.endswith("/PetalPouchItem$1.class")]
    require(len(petal) == 1, "Missing or ambiguous native Petal Pouch implementation")
    target = petal[0][:-6].replace("/", ".")
    out = subprocess.run(["javap", "-classpath", str(by_slug["botania-revived"]), "-p", "-c", "-s", target], check=True, capture_output=True, text=True, timeout=45).stdout
    for needle in ("extends velrondevs.botania.common.item.ItemBackedInventory", "canPlaceItem(int, net.minecraft.world.item.ItemStack)", "getItemForSlot"):
        require(needle in out, "Native Petal Pouch restriction changed: " + needle)
    print("PASS native Petal Pouch slot-specific override", target, flush=True)
    # Verify the three exact protected flask item resource identities remain.
    with zipfile.ZipFile(by_slug["neovitae"]) as jar:
        for item in ("alchemy_flask", "alchemy_flask_throwable", "alchemy_flask_lingering"):
            require("assets/neovitae/models/item/" + item + ".json" in jar.namelist(), "Missing protected flask resource: " + item)
    print("PASS three Neo Vitae flask resource identities (not runtime registry proof)", flush=True)
    print("PASS provider metadata, 19 unique optional/vanilla mixin registrations and exact native ABI; no game boot or transformation claimed", flush=True)

def main():
    require(len(sys.argv) == 3 and sys.argv[1] in {"compile", "audit"}, "usage: verify_compatibility_providers.py compile|audit DIR")
    mode, directory = sys.argv[1], Path(sys.argv[2])
    directory.mkdir(parents=True, exist_ok=True)
    pins = read_lock()
    selected = [p for p in pins if p["compile"] or mode == "audit"]
    with ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(lambda p: fetch(p, directory), selected))
    if mode == "audit":
        audit(pins, directory)

if __name__ == "__main__":
    main()
