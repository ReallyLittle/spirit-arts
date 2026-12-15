package dev.spiritarts.energy;

import dev.spiritarts.SpiritArts;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class SpiritAttachments {
    private SpiritAttachments() {}

    @SuppressWarnings("UnstableApiUsage")
    public static final AttachmentType<SpiritData> SPIRIT = AttachmentRegistry.create(
            SpiritArts.id("spirit"),
            builder -> builder
                    .persistent(SpiritData.CODEC)
                    .copyOnDeath()
                    .initializer(SpiritData::createDefault));

    public static void init() {
        // Forces class loading so the attachment is registered during mod init.
    }
}
