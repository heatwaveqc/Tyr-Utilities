package io.github.heatwaveqc.tyr.utilities.worldgen;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** Registers a required in-memory server-data pack, before registry loading on either physical side. */
public final class InfinityRouterPack {
    public static final String CONFIG="tyr-infinity-compat.json";
    public static final String ID="tyr_utilities:infinity_router";
    public static final ResourceLocation RESOURCE=ResourceLocation.fromNamespaceAndPath("infinity_cave","worldgen/noise_settings/overworld.json");
    private static final byte[] META="{\"pack\":{\"pack_format\":48,\"description\":\"Locally generated Infinity Cave compatibility\"}}".getBytes(StandardCharsets.UTF_8);
    private InfinityRouterPack() {}

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if(event.getPackType()!=PackType.SERVER_DATA) return;
        // Resolve on each repository discovery, not the mod constructor or server-start event.
        event.addRepositorySource(consumer -> {
            Path config=FMLPaths.CONFIGDIR.get().resolve(CONFIG);
            if(!Files.exists(config,LinkOption.NOFOLLOW_LINKS)) return;
            try {
                InfinityRouter.require(Files.isRegularFile(config)&&!Files.isSymbolicLink(config)&&Files.size(config)<65536,"invalid config");
                var contract=JsonParser.parseString(Files.readString(config)).getAsJsonObject();
                if(!contract.get("enabled").getAsBoolean()) return;
                var files=new HashMap<String,Path>();var ids=new HashSet<String>();
                for(var info:ModList.get().getModFiles()) {
                    Path path=info.getFile().getFilePath();
                    if(Files.isRegularFile(path)) {
                        String name=path.getFileName().toString();
                        Path previous=files.putIfAbsent(name,path);
                        InfinityRouter.require(previous==null||previous.equals(path),"ambiguous loaded archive "+name);
                    }
                    for(var mod:info.getMods()) ids.add(mod.getModId());
                }
                byte[] router=InfinityRouter.generate(contract,files,ids);
                consumer.accept(createPack(router));
                org.slf4j.LoggerFactory.getLogger("Tyr/InfinityRouter").info("TYR_INFINITY_ROUTER_READY {}",InfinityRouter.digest(router,"SHA-256"));
            } catch(IOException|RuntimeException e) {
                throw new IllegalStateException("Enabled Infinity Cave compatibility failed before registry loading; verify exact provider pins and config",e);
            }
        });
    }

    static Pack createPack(byte[] bytes) {
        byte[] snapshot=bytes.clone();
        var location=new PackLocationInfo(ID,Component.literal("Tyr Infinity Cave compatibility"),PackSource.BUILT_IN,Optional.empty());
        var supplier=new Pack.ResourcesSupplier() {
            public PackResources openPrimary(PackLocationInfo info) {return new MemoryResources(info,snapshot);}
            public PackResources openFull(PackLocationInfo info,Pack.Metadata metadata) {return new MemoryResources(info,snapshot);}
        };
        var pack=Pack.readMetaAndCreate(location,supplier,PackType.SERVER_DATA,new PackSelectionConfig(true,Pack.Position.TOP,true));
        if(pack==null) throw new IllegalStateException("Generated Infinity Cave pack metadata rejected");
        return pack;
    }

    /** No generated upstream data is written to disk, even on reload. */
    private static final class MemoryResources extends AbstractPackResources {
        private final byte[] bytes;
        MemoryResources(PackLocationInfo location,byte[] bytes){super(location);this.bytes=bytes;}
        @Override public IoSupplier<InputStream> getRootResource(String... elements) {
            return elements.length==1&&elements[0].equals("pack.mcmeta") ? ()->new ByteArrayInputStream(META) : null;
        }
        @Override public IoSupplier<InputStream> getResource(PackType type,ResourceLocation id) {
            return type==PackType.SERVER_DATA&&id.equals(RESOURCE) ? ()->new ByteArrayInputStream(bytes) : null;
        }
        @Override public void listResources(PackType type,String namespace,String path,ResourceOutput output) {
            if(type==PackType.SERVER_DATA&&namespace.equals(RESOURCE.getNamespace())&&
                    (path.isEmpty()||RESOURCE.getPath().equals(path)||RESOURCE.getPath().startsWith(path+"/")))
                output.accept(RESOURCE,()->new ByteArrayInputStream(bytes));
        }
        @Override public Set<String> getNamespaces(PackType type) {
            return type==PackType.SERVER_DATA?Set.of(RESOURCE.getNamespace()):Set.of();
        }
        @Override public void close() {}
    }
}
