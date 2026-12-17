package dev.spiritarts.client;

import dev.spiritarts.client.screen.TechniqueScreen;
import net.minecraft.client.MinecraftClient;

/** Opens the technique screen: the picker when the server asks for it, the viewer on the J key. */
public final class TechniqueScreens {
    private TechniqueScreens() {}

    /** Set by the server's open-picker message; cleared once the synced technique is valid. */
    private static boolean pickerRequired;

    static void onOpen(MinecraftClient client, dev.spiritarts.network.OpenTechniqueScreenPayload payload) {
        boolean picker = payload.picker();
        if (picker) {
            ClientRoll.entries = payload.entries();
            ClientRoll.result = null;
            pickerRequired = true;
            client.setScreen(new TechniqueScreen(TechniqueScreen.Mode.PICKER));
        } else if (hasTechnique()) {
            client.setScreen(new TechniqueScreen(TechniqueScreen.Mode.VIEWER));
        }
    }

    static void tick(MinecraftClient client) {
        if (client.player == null) return;
        // Released by the server (technique set another way, or no techniques exist): close the picker.
        boolean nothingToPick = ClientDefinitions.techniques().isEmpty();
        if (pickerRequired && (hasTechnique() || nothingToPick)) pickerRequired = false;
        if (!pickerRequired && client.currentScreen instanceof TechniqueScreen screen
                && screen.mode() == TechniqueScreen.Mode.PICKER && !screen.isClosing()
                && (hasTechnique() || nothingToPick)) {
            screen.close();
        }
        // The picker can't be dismissed: if anything closes it (death screen, server menu), it comes back.
        if (pickerRequired && client.currentScreen == null) {
            client.setScreen(new TechniqueScreen(TechniqueScreen.Mode.PICKER));
        }
        while (SpiritKeybinds.TECHNIQUE_SCREEN.wasPressed()) {
            if (client.currentScreen == null && hasTechnique()) {
                client.setScreen(new TechniqueScreen(TechniqueScreen.Mode.VIEWER));
            }
        }
    }

    private static boolean hasTechnique() {
        return ClientDefinitions.technique(ClientSpiritState.techniqueId) != null;
    }

    static void reset() {
        pickerRequired = false;
    }
}
