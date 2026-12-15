package dev.spiritarts.technique;

import dev.spiritarts.technique.spatial.SpatialManipulationTechnique;

/** Built-in techniques. */
public final class Techniques {
    private Techniques() {}

    public static final SpatialManipulationTechnique SPATIAL_MANIPULATION =
            TechniqueRegistry.register(new SpatialManipulationTechnique());

    public static void init() {}
}
