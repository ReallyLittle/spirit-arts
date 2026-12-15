package dev.spiritarts.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;

/** Codec helpers for raw JSON payloads inside definitions. */
public final class JsonCodecs {
    private JsonCodecs() {}

    public static final Codec<JsonElement> JSON_ELEMENT = Codec.PASSTHROUGH.xmap(
            d -> d.convert(JsonOps.INSTANCE).getValue(),
            json -> new Dynamic<>(JsonOps.INSTANCE, json));

    public static final Codec<JsonObject> JSON_OBJECT = JSON_ELEMENT.comapFlatMap(
            el -> el.isJsonObject() ? DataResult.success(el.getAsJsonObject())
                    : DataResult.error(() -> "Expected a JSON object, got " + el),
            obj -> obj);
}
