package dev.spiritarts.client.screen;

import dev.spiritarts.client.ClientSettings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.text.Text;

/** Spirit Arts' display settings, built from vanilla option widgets so it looks like Minecraft's own options. */
public final class SettingsScreen extends GameOptionsScreen {
    public SettingsScreen(Screen parent) {
        super(parent, MinecraftClient.getInstance().options, Text.translatable("screen.spiritarts.settings"));
    }

    private static SimpleOption<Double> percent(String key, double value, java.util.function.DoubleConsumer set) {
        return new SimpleOption<>("option.spiritarts." + key, SimpleOption.constantTooltip(Text.translatable("option.spiritarts." + key + ".tip")),
                (prefix, v) -> v == 0 ? Text.translatable("options.generic_value", prefix, Text.translatable("options.off"))
                        : Text.translatable("options.percent_value", prefix, (int) Math.round(v * 100)),
                SimpleOption.DoubleSliderCallbacks.INSTANCE, value, set::accept);
    }

    private static SimpleOption<Boolean> toggle(String key, boolean value, java.util.function.Consumer<Boolean> set) {
        return SimpleOption.ofBoolean("option.spiritarts." + key, SimpleOption.constantTooltip(Text.translatable("option.spiritarts." + key + ".tip")),
                value, set);
    }

    @Override
    protected void addOptions() {
        ClientSettings s = ClientSettings.get();
        body.addAll(
                percent("camera_shake", s.cameraShake, v -> s.cameraShake = v),
                percent("screen_flashes", s.screenFlashes, v -> s.screenFlashes = v),
                toggle("screen_warp", s.screenWarp, v -> s.screenWarp = v),
                toggle("hint_toasts", s.hintToasts, v -> s.hintToasts = v),
                toggle("roll_mascot", s.rollMascot, v -> s.rollMascot = v));
    }

    @Override
    public void removed() {
        ClientSettings.save();
    }
}
