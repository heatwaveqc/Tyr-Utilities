package io.github.heatwaveqc.tyr.utilities.worldgen;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.ZipFile;

/** Original C3 router transformation; inputs are local exact publisher archives, never bundled data. */
public final class InfinityRouter {
    public static final String TARGET = "data/infinity_cave/worldgen/noise_settings/overworld.json";
    private static final int LOW=-64, HIGH=-48;
    private static final Set<String> FIELDS=Set.of("barrier","fluid_level_floodedness","fluid_level_spread","lava","temperature","vegetation","continents","erosion","depth","ridges","initial_density_without_jaggedness","final_density","vein_toggle","vein_ridged","vein_gap");
    private static final Set<String> SLUGS=Set.of("infinity-cave","tectonic","lithostitched","alexs-caves-continued","codxlib");
    private static final Set<String> OVERLAYS=Set.of("overlay.26_1","overlay.26_2","overlay.clifftree","overlay.terratonic","overlay.terratonic_26_2");
    private static final Set<String> EXCLUSIONS=Set.of("terralith","mr_clifftree","clifftree");
    private static final long MAX_JSON=16L*1024*1024;
    private InfinityRouter() {}

    static void require(boolean valid,String message) {
        if(!valid) throw new IllegalArgumentException("Infinity compatibility: "+message);
    }
    static JsonObject obj(Object... pairs) {
        JsonObject o=new JsonObject();
        for(int n=0;n<pairs.length;n+=2) {
            Object v=pairs[n+1]; String k=(String)pairs[n];
            if(v instanceof JsonElement j) o.add(k,j.deepCopy());
            else if(v instanceof Number x) o.addProperty(k,x);
            else if(v instanceof Boolean x) o.addProperty(k,x);
            else o.addProperty(k,(String)v);
        }
        return o;
    }
    static JsonObject choose(int lo,int hi,JsonElement inside,JsonElement outside) {
        return obj("type","minecraft:range_choice","input","minecraft:y","min_inclusive",lo,"max_exclusive",hi,"when_in_range",inside,"when_out_of_range",outside);
    }
    static JsonObject gradient(int start,int end) {
        return obj("type","minecraft:y_clamped_gradient","from_y",LOW,"to_y",HIGH,"from_value",start,"to_value",end);
    }
    static JsonObject pair(String op,JsonElement a,JsonElement b) {
        return obj("type","minecraft:"+op,"argument1",a,"argument2",b);
    }
    static JsonObject splice(JsonElement deep,JsonElement upper) {
        var blend=pair("add",pair("mul",gradient(1,0),deep),pair("mul",gradient(0,1),upper));
        return choose(-4096,LOW,deep,choose(LOW,HIGH,blend,upper));
    }
    static JsonObject makeSettings(JsonObject infinity,JsonObject tectonic) {
        require(infinity.get("noise").equals(obj("min_y",-128,"height",384,"size_horizontal",1,"size_vertical",2)) &&
                tectonic.get("noise").equals(obj("min_y",-64,"height",384,"size_horizontal",1,"size_vertical",2)),"unreviewed noise settings");
        var i=infinity.getAsJsonObject("noise_router"); var t=tectonic.getAsJsonObject("noise_router");
        var upperFields=new HashSet<>(FIELDS); upperFields.add("preliminary_surface_level");
        require(i.keySet().equals(FIELDS)&&t.keySet().equals(upperFields),"unreviewed router fields");
        for(String k:infinity.keySet())
            if(!Set.of("noise","noise_router","surface_rule").contains(k))
                require(Objects.equals(infinity.get(k),tectonic.get(k)),"unreviewed setting "+k);
        var result=infinity.deepCopy();
        result.getAsJsonObject("noise").addProperty("height",448);
        var router=new JsonObject();
        for(String k:new TreeSet<>(FIELDS)) router.add(k,splice(i.get(k),t.get(k)));
        result.add("noise_router",router);
        var ir=infinity.getAsJsonObject("surface_rule").getAsJsonArray("sequence");
        var tr=tectonic.getAsJsonObject("surface_rule").getAsJsonArray("sequence");
        require(ir.size()==7&&tr.size()==3&&ir.get(0).equals(tr.get(0)),"unreviewed surface rules");
        require(ir.get(0).getAsJsonObject().getAsJsonObject("if_true").get("true_at_and_below").equals(obj("above_bottom",0)),"bedrock floor must be bottom-relative");
        var cave=new JsonArray();
        for(int n=1;n<5;n++) {
            var rule=ir.get(n).getAsJsonObject(); var condition=rule.getAsJsonObject("if_true");
            require(condition.get("type").getAsString().equals("minecraft:biome"),"unreviewed cave material rule");
            for(var biome:condition.getAsJsonArray("biome_is"))
                require(biome.getAsString().startsWith("infinity_cave:"),"non-cave biome rule");
            cave.add(rule.deepCopy());
        }
        var below=obj("type","minecraft:not","invert",obj("type","minecraft:y_above","anchor",obj("absolute",HIGH),"surface_depth_multiplier",0,"add_stone_depth",false));
        var surface=new JsonArray();surface.add(tr.get(0).deepCopy());
        surface.add(obj("type","minecraft:condition","if_true",below,"then_run",obj("type","minecraft:sequence","sequence",cave)));
        for(int n=1;n<tr.size();n++) surface.add(tr.get(n).deepCopy());
        result.add("surface_rule",obj("type","minecraft:sequence","sequence",surface));
        return result;
    }
    /** Canonical semantic JSON: sorted keys, compact, decimal numbers without trailing zeroes. */
    public static String canonical(JsonElement value) {
        if(value.isJsonObject()) {
            var o=value.getAsJsonObject();var items=new ArrayList<String>();
            for(String k:new TreeSet<>(o.keySet())) items.add(new JsonPrimitive(k)+":"+canonical(o.get(k)));
            return "{"+String.join(",",items)+"}";
        }
        if(value.isJsonArray()) {
            var items=new ArrayList<String>();
            for(var v:value.getAsJsonArray()) items.add(canonical(v));
            return "["+String.join(",",items)+"]";
        }
        if(value.isJsonPrimitive()&&value.getAsJsonPrimitive().isNumber()) {
            var number=value.getAsBigDecimal().stripTrailingZeros();
            require(Math.abs((long)number.scale())<1000&&number.precision()<1000,"unbounded numeric value");
            return number.toPlainString();
        }
        return value.toString();
    }
    public static String digest(byte[] bytes,String algorithm) {
        try {return HexFormat.of().formatHex(MessageDigest.getInstance(algorithm).digest(bytes));}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    static void verify(Path path,String expected) throws IOException {
        require(Files.isRegularFile(path)&&!Files.isSymbolicLink(path),"missing/nonregular provider "+path.getFileName());
        require(expected.matches("[0-9a-f]{128}"),"invalid SHA512");
        try(var input=Files.newInputStream(path)) {
            var md=MessageDigest.getInstance("SHA-512"); var buffer=new byte[65536]; int n;
            while((n=input.read(buffer))!=-1) md.update(buffer,0,n);
            require(HexFormat.of().formatHex(md.digest()).equals(expected),"provider hash mismatch "+path.getFileName());
        } catch(NoSuchAlgorithmException e) {throw new IllegalStateException(e);}
    }
    static JsonObject read(ZipFile archive,String name) throws IOException {
        var entry=archive.getEntry(name);
        require(entry!=null&&entry.getSize()>=0&&entry.getSize()<=MAX_JSON,"missing or oversized JSON "+name);
        try(var in=archive.getInputStream(entry)) {
            var bytes=in.readNBytes((int)MAX_JSON+1);
            require(bytes.length<=MAX_JSON,"oversized JSON "+name);
            return JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
    /** The consumer supplies every exact provider path; loaded-file resolution is the adapter's responsibility. */
    public static byte[] generate(JsonObject contract,Map<String,Path> installed,Set<String> loadedIds) throws IOException {
        require(contract.get("schema").getAsInt()==1&&contract.get("minecraft").getAsString().equals("1.21.1")&&contract.get("neoforge").getAsString().equals("21.1.265"),"unsupported contract");
        require(contract.get("target").getAsString().equals(TARGET)&&contract.get("transition").equals(JsonParser.parseString("[-64,-48]")),"unreviewed target/transition");
        require(Collections.disjoint(loadedIds,EXCLUSIONS),"unsupported Tectonic conditional overlay provider");
        var rows=contract.getAsJsonArray("providers");var paths=new HashMap<String,Path>();
        for(var row:rows) {
            var p=row.getAsJsonObject();String slug=p.get("slug").getAsString(),name=p.get("filename").getAsString();
            require(Path.of(name).getFileName().toString().equals(name)&&!paths.containsKey(slug),"invalid provider row");
            Path file=installed.get(name);require(file!=null,"missing loaded provider "+name);
            verify(file,p.get("sha512").getAsString()); paths.put(slug,file);
        }
        require(paths.keySet().equals(SLUGS),"unreviewed provider set");
        JsonObject infinity,tectonic;
        try(var z=new ZipFile(paths.get("infinity-cave").toFile())) {
            infinity=read(z,"resourcepacks/infinity_cave/"+TARGET);
            var dim=read(z,"resourcepacks/infinity_cave/data/minecraft/dimension_type/overworld.json");
            require(dim.get("min_y").getAsInt()==-128&&dim.get("height").getAsInt()==448&&dim.get("logical_height").getAsInt()==448,"unexpected extended dimension");
        }
        try(var z=new ZipFile(paths.get("tectonic").toFile())) {
            String path="data/minecraft/worldgen/noise_settings/overworld.json";
            tectonic=read(z,"resourcepacks/tectonic/"+path);
            for(var e:z.stream().toList()) {
                String name=e.getName();
                if(name.startsWith("resourcepacks/tectonic/overlay.")&&name.endsWith("/"+path))
                    require(OVERLAYS.contains(name.split("/")[2]),"unreviewed Tectonic overlay "+name);
            }
        }
        JsonObject settings=makeSettings(infinity,tectonic);
        byte[] bytes=canonical(settings).getBytes(StandardCharsets.UTF_8);
        String expected=contract.get("expected_semantic_sha256").getAsString();
        require(expected.matches("[0-9a-f]{64}")&&digest(bytes,"SHA-256").equals(expected),"generated router semantic digest mismatch");
        // The canonical decimal expansion is a hash format only. Minecraft's
        // JSON reader rejects very long numeric tokens (e.g. Double.MAX_VALUE).
        // Preserve the original compact scientific notation of the provider data.
        return settings.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static String semanticDigest(byte[] json) {
        return digest(canonical(JsonParser.parseString(new String(json,StandardCharsets.UTF_8)))
            .getBytes(StandardCharsets.UTF_8),"SHA-256");
    }
}
