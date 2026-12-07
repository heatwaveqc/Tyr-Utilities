package io.github.heatwaveqc.tyr.utilities.worldgen;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.*;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.validation.DirectoryValidator;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

public final class InfinityRouterTest {
    @TempDir Path temp;
    @Test void canonicalNumbersAndOrder() {
        assertEquals("{\"a\":[0,0.001,100],\"b\":true}",InfinityRouter.canonical(JsonParser.parseString("{\"b\":true,\"a\":[-0.0,1e-3,100.00]}")));
    }
    @Test void spliceRetainsBothInputs() {
        var a=new JsonPrimitive("infinity_cave:deep");var b=new JsonPrimitive("tectonic:upper");
        var r=InfinityRouter.splice(a,b);
        assertEquals(a,r.get("when_in_range"));
        assertEquals(-64,r.get("max_exclusive").getAsInt());
        var upper=r.getAsJsonObject("when_out_of_range");
        assertEquals(-48,upper.get("max_exclusive").getAsInt());assertEquals(b,upper.get("when_out_of_range"));
    }
    @Test void exactArchiveGuards() throws Exception {
        Path file=temp.resolve("fixture.jar");Files.writeString(file,"fixture");
        InfinityRouter.verify(file,InfinityRouter.digest(Files.readAllBytes(file),"SHA-512"));
        assertThrows(IllegalArgumentException.class,()->InfinityRouter.verify(file,"0".repeat(128)));
        assertThrows(IllegalArgumentException.class,()->InfinityRouter.verify(temp.resolve("missing.jar"),"0".repeat(128)));
    }
    @Test void nativeGeneratedPackPrecedence() throws Exception {
        String root=System.getProperty("tyr.infinity.audit");
        assumeTrue(root!=null,"Only the exact five-provider audit runs native generation");
        Path audit=Path.of(root);
        var contract=JsonParser.parseString(Files.readString(audit.resolve("runtime-contract.json"))).getAsJsonObject();
        var installed=new HashMap<String,Path>();
        for(var row:contract.getAsJsonArray("providers")) {
            String name=row.getAsJsonObject().get("filename").getAsString();installed.put(name,audit.resolve(name));
        }
        byte[] generated=InfinityRouter.generate(contract,installed,Set.of());
        String delivered=new String(generated,java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(Files.readString(audit.resolve("semantic-router.json")),InfinityRouter.canonical(JsonParser.parseString(delivered)));
        assertEquals(contract.get("expected_semantic_sha256").getAsString(),InfinityRouter.semanticDigest(generated));
        assertFalse(delivered.contains("17976931348623157"+"0".repeat(100)), "Do not deliver expanded maximum-double token");
        assertThrows(IllegalArgumentException.class,()->InfinityRouter.generate(contract,installed,Set.of("terralith")));
        assertThrows(IllegalArgumentException.class,()->InfinityRouter.generate(contract,Map.of(),Set.of()));
        var bad=contract.deepCopy();bad.addProperty("expected_semantic_sha256","0".repeat(64));
        assertThrows(IllegalArgumentException.class,()->InfinityRouter.generate(bad,installed,Set.of()));
        Path config=FMLPaths.CONFIGDIR.get().resolve(InfinityRouterPack.CONFIG);
        Files.createDirectories(config.getParent());
        // Isolated test only: never overwrite a real config.
        Files.writeString(config,contract.toString(),StandardOpenOption.CREATE_NEW);
        try {
            for(int attempt=0;attempt<2;attempt++) {
                var repo=ServerPacksSource.createPackRepository(temp,new DirectoryValidator(p->false));
                var loaded=new WorldLoader.PackConfig(repo,WorldDataConfiguration.DEFAULT,false,true).createResourceManager();
                try(var resources=loaded.getSecond()) {
                    assertTrue(loaded.getFirst().dataPacks().getEnabled().contains(InfinityRouterPack.ID));
                    var resource=resources.getResource(InfinityRouterPack.RESOURCE).orElseThrow();
                    assertEquals(InfinityRouterPack.ID,resource.sourcePackId());
                    try(var in=resource.open()){assertArrayEquals(generated,in.readAllBytes());}
                    var layers=RegistryLayer.createRegistryAccess();
                    var worldgen=RegistryDataLoader.load(resources,layers.getAccessForLoading(RegistryLayer.WORLDGEN),DataPackRegistriesHooks.getDataPackRegistries());
                    var registries=layers.replaceFrom(RegistryLayer.WORLDGEN,worldgen).compositeAccess();
                    var settings=registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS,ResourceLocation.fromNamespaceAndPath("infinity_cave","overworld"))).value();
                    assertEquals(-128,settings.noiseSettings().minY());assertEquals(448,settings.noiseSettings().height());
                    if(attempt==0) {
                        var preset=registries.lookupOrThrow(Registries.WORLD_PRESET)
                            .getOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL).value();
                        io.github.heatwaveqc.tmm.worldgen.NativeSafeSpawnControl.run(
                            preset.createWorldDimensions().overworld().getBiomeSource(),
                            registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(ResourceKey.create(
                                Registries.NOISE_SETTINGS,ResourceLocation.fromNamespaceAndPath("infinity_cave","overworld"))),
                            registries.lookupOrThrow(Registries.NOISE));
                    }
                }
            }
            System.out.println("INFINITY_NATIVE_ROUTER_PASS "+InfinityRouter.semanticDigest(generated));
        } finally { Files.delete(config); }
    }
}
