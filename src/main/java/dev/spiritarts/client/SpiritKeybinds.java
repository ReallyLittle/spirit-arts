package dev.spiritarts.client;

import dev.spiritarts.network.AbilityInputPayload;
import dev.spiritarts.network.ReinforcePayload;
import dev.spiritarts.technique.AbilityInput;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class SpiritKeybinds {
    private SpiritKeybinds() {}

    public static final String CATEGORY = "category.spiritarts";
    public static KeyBinding REINFORCE;
    public static KeyBinding CYCLE_ABILITY;
    public static KeyBinding ACTIVATE_ABILITY;
    public static KeyBinding ULTIMATE;
    public static KeyBinding TECHNIQUE_SCREEN;
    public static KeyBinding ADAPTATIONS;

    private static boolean lastSentReinforce;

    static void register() {
        REINFORCE = register("reinforce", GLFW.GLFW_KEY_C);
        CYCLE_ABILITY = register("cycle_ability", GLFW.GLFW_KEY_R);
        ACTIVATE_ABILITY = register("activate_ability", GLFW.GLFW_KEY_V);
        ULTIMATE = register("ultimate", GLFW.GLFW_KEY_G);
        TECHNIQUE_SCREEN = register("technique_screen", GLFW.GLFW_KEY_J);
        ADAPTATIONS = register("adaptations", GLFW.GLFW_KEY_K);
    }

    private static KeyBinding register(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.spiritarts." + name, InputUtil.Type.KEYSYM, key, CATEGORY));
    }

    static void tick(MinecraftClient client) {
        if (client.player == null || !ClientPlayNetworking.canSend(ReinforcePayload.ID)) return;
        // isPressed() is false while a screen is open, so opening a menu releases the channel.
        boolean held = REINFORCE.isPressed();
        if (held != lastSentReinforce) {
            ClientPlayNetworking.send(new ReinforcePayload(held));
            lastSentReinforce = held;
        }
        while (CYCLE_ABILITY.wasPressed()) send(AbilityInput.CYCLE);
        while (ACTIVATE_ABILITY.wasPressed()) send(AbilityInput.ACTIVATE);
        while (ULTIMATE.wasPressed()) send(AbilityInput.ULTIMATE);
        while (ADAPTATIONS.wasPressed()) {
            if (dev.spiritarts.ability.vessel.Fingers.TECHNIQUE.equals(ClientSpiritState.techniqueId)) {
                net.minecraft.client.MinecraftClient.getInstance().setScreen(new dev.spiritarts.client.screen.FingerScreen());
            } else {
                ClientPlayNetworking.send(new dev.spiritarts.network.AdaptationRequestPayload(""));
            }
        }
    }

    private static void send(AbilityInput input) {
        ClientPlayNetworking.send(new AbilityInputPayload(input));
    }

    static void reset() {
        lastSentReinforce = false;
    }
}
