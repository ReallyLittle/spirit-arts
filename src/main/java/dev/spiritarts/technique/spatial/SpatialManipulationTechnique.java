package dev.spiritarts.technique.spatial;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.technique.InnateTechnique;
import dev.spiritarts.technique.TechniqueManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Starter technique: bend space to push, pull and hold the world at bay. */
public class SpatialManipulationTechnique extends InnateTechnique {
    public SpatialManipulationTechnique() {
        super(SpiritArts.id("spatial_manipulation"),
                new RepulseAbility(),
                new AttractAbility(),
                new InfinityBarrierAbility());
    }

    @Override
    public boolean activateUltimate(ServerPlayerEntity caster) {
        // Step 3 wires this to RealityDomeManager + the Sensory Void Dome.
        TechniqueManager.actionBar(caster, Text.translatable("message.spiritarts.dome_unavailable"), Formatting.GRAY);
        return false;
    }
}
