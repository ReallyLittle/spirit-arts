package dev.spiritarts.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.spiritarts.SpiritArts;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Reads {@code data/<ns>/spiritarts/...} on server start and on {@code /reload}. */
public final class SpiritDataLoader implements SimpleSynchronousResourceReloadListener {
    private static final String ROOT = "spiritarts/";
    private static final Identifier BASICS = SpiritArts.id("spiritarts/basics.json");


    @Override
    public Identifier getFabricId() {
        return SpiritArts.id("definitions");
    }

    @Override
    public void reload(ResourceManager manager) {
        Map<Identifier, JsonElement> abilities = read(manager, "ability");
        Map<Identifier, JsonElement> techniques = read(manager, "technique");
        Map<Identifier, JsonElement> domes = read(manager, "dome");
        JsonElement basics = readOne(manager.getResource(BASICS));
        SpiritDefinitions defs = SpiritDefinitions.build(abilities, techniques, domes, basics, SpiritArts.LOGGER::error);
        SpiritDefinitions.set(defs);
        if (defs.techniques().isEmpty()) {
            SpiritArts.LOGGER.error("No Innate Techniques loaded: players can't pick one. Check the errors above, "
                    + "fix the datapack, then /reload.");
        }
        SpiritArts.LOGGER.info("Loaded {} techniques, {} abilities, {} domes",
                defs.techniques().size(), defs.abilities().size(), defs.domes().size());
    }

    private static Map<Identifier, JsonElement> read(ResourceManager manager, String folder) {
        String prefix = ROOT + folder;
        Map<Identifier, JsonElement> out = new HashMap<>();
        manager.findResources(prefix, path -> path.getPath().endsWith(".json")).forEach((file, resource) -> {
            String path = file.getPath();
            Identifier id = Identifier.of(file.getNamespace(),
                    path.substring(prefix.length() + 1, path.length() - ".json".length()));
            JsonElement json = readOne(Optional.of(resource));
            if (json == null) {
                SpiritArts.LOGGER.error("Skipping {} {}: not valid JSON", folder, id);
            } else {
                out.put(id, json);
            }
        });
        return out;
    }

    @Nullable
    private static JsonElement readOne(Optional<Resource> resource) {
        if (resource.isEmpty()) return null;
        try (Reader reader = resource.get().getReader()) {
            return JsonParser.parseReader(reader);
        } catch (Exception e) {
            return null;
        }
    }
}
