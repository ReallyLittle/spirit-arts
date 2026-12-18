package dev.spiritarts.client;

import dev.spiritarts.network.HintPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;

/** Shows a first-time hint as a vanilla popup in the top right, with live key names. */
public final class HintToasts {
    private HintToasts() {}

    private static final SystemToast.Type HINT = new SystemToast.Type(9000L);

    public static void show(MinecraftClient client, HintPayload p) {
        if (!ClientSettings.get().hintToasts) return;
        Text title = Text.translatable("hint.spiritarts." + p.id() + ".title");
        Text body = Text.translatable("hint.spiritarts." + p.id(),
                Text.keybind("key.spiritarts.activate_ability"), Text.keybind("key.spiritarts.cycle_ability"),
                Text.keybind("key.spiritarts.technique_screen"), Text.keybind("key.spiritarts.adaptations"),
                Text.keybind("key.spiritarts.ultimate"), Text.keybind("key.spiritarts.reinforce"));
        SystemToast toast = SystemToast.create(client, HINT, title, body);
        client.getToastManager().add(ClientSettings.get().rollMascot ? new HakariToast(toast) : toast);
    }
}
