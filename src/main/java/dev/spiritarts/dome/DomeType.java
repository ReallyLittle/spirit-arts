package dev.spiritarts.dome;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.Identifier;

/** A kind of dome implemented in Java. Dome files pick a type with {@code "type"} and supply its {@code params}. */
public record DomeType<P>(Identifier id, MapCodec<P> paramsCodec, DomeBehavior<P> behavior) {}
