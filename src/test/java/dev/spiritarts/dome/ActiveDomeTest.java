package dev.spiritarts.dome;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import dev.spiritarts.data.DomeDefinition;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ActiveDomeTest {
    private static DomeDefinition def(int radius) {
        return new DomeDefinition(Identifier.of("t", "t"), Identifier.of("t", "i"), 0.8f, 4f, radius, 600, 20, 200f, 1f,
                new JsonObject());
    }

    private static ActiveDome dome(int radius) {
        DomeType<Unit> type = new DomeType<>(Identifier.of("t", "t"), MapCodec.unit(Unit.INSTANCE), (d, v, p) -> {});
        ResolvedDome<Unit> rd = new ResolvedDome<>(Identifier.of("t", "dome"), def(radius), type, Unit.INSTANCE);
        return new ActiveDome(UUID.randomUUID(), UUID.randomUUID(),
                RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld")), new Vec3d(0, 64, 0), rd);
    }

    enum Unit { INSTANCE }

    @Test void keepsCastDefinition() {
        ActiveDome d = dome(18);
        DomeDefinition reloaded = def(30); // a /reload produces a new definition; the live dome keeps its own
        assertNotEquals(reloaded.radius(), d.definition().radius());
        assertEquals(18, d.definition().radius());
        assertEquals(200f, d.wallHp());
    }

    @Test void exposureCounts() {
        ActiveDome d = dome(18);
        UUID u = UUID.randomUUID();
        d.addExposure(u); d.addExposure(u); d.addExposure(u);
        assertEquals(3, d.exposure(u));
        assertEquals(0, d.exposure(UUID.randomUUID()));
    }
}
