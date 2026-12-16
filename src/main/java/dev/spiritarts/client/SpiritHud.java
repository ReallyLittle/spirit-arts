package dev.spiritarts.client;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.client.hud.HudLayout;
import dev.spiritarts.client.hud.SePips;
import dev.spiritarts.network.ClientInfo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import dev.spiritarts.registry.ModEffects;

/**
 * Pixel-art HUD above the hunger bar: ten Spirit Energy pips, the three ability slots and the dome icon.
 * No text: everything is explained in the technique screen.
 */
public final class SpiritHud {
    private SpiritHud() {}

    private static final Identifier PIP_FULL = SpiritArts.id("hud/se_pip_full");
    private static final Identifier PIP_HALF = SpiritArts.id("hud/se_pip_half");
    private static final Identifier PIP_EMPTY = SpiritArts.id("hud/se_pip_empty");
    private static final Identifier SLOT = SpiritArts.id("hud/ability_slot");
    private static final Identifier SLOT_SELECTED = SpiritArts.id("hud/ability_slot_selected");
    private static final Identifier[] TOGGLE_FRAMES = {
            SpiritArts.id("hud/ability_toggle_frame_0"), SpiritArts.id("hud/ability_toggle_frame_1"),
            SpiritArts.id("hud/ability_toggle_frame_2"), SpiritArts.id("hud/ability_toggle_frame_3")};
    private static final Identifier DOME_READY = SpiritArts.id("hud/dome_ready");
    private static final Identifier DOME_BACKLASH = SpiritArts.id("hud/dome_backlash");
    private static final Identifier DOME_BURNOUT = SpiritArts.id("hud/dome_burnout");
    private static final int COOLDOWN_OVERLAY = 0x7FFFFFFF;

    static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden || player.isSpectator()) return;
        if (player.hasStatusEffect(ModEffects.OVERLOADED)) drawOverload(ctx, player.age);
        if (!ClientSpiritState.received) return;

        boolean statusBars = client.interactionManager != null && client.interactionManager.hasStatusBars();
        int mountRows = 0;
        if (player.getVehicle() instanceof LivingEntity mount) {
            int hearts = Math.min(30, (int) (mount.getMaxHealth() + 0.5f) / 2);
            mountRows = (hearts + 9) / 10;
        }
        boolean air = statusBars && (player.isSubmergedIn(FluidTags.WATER) || player.getAir() < player.getMaxAir());
        HudLayout.Layout l = HudLayout.compute(ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(),
                air, mountRows, !statusBars || mountRows > 0);

        drawPips(ctx, l, player.age);
        dev.spiritarts.client.hud.StrainBar.draw(ctx, l.pipsX(), l.pipsY() - 3, HudLayout.PIPS_W, player.age); // in the 4 px gap above the pips
        ClientInfo.Technique technique = ClientDefinitions.technique(ClientSpiritState.techniqueId);
        if (technique == null) return;
        drawSlots(ctx, l, technique, player.age);
        drawDome(ctx, l, player.age);
    }

    /** Sensory Void: white static and a pale wash over everything — too much to take in. */
    private static void drawOverload(DrawContext ctx, int age) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        ctx.fill(0, 0, w, h, 0x30DDE6FF);
        long seed = age * 0x9E3779B97F4A7C15L;
        for (int i = 0; i < 260; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int x = (int) ((seed >>> 33) % w), y = (int) ((seed >>> 13) % h);
            int a = 0x60 + (int) ((seed >>> 5) & 0x7F);
            ctx.fill(x, y, x + 1, y + 1, (a << 24) | 0xFFFFFF);
        }
    }

    private static void drawPips(DrawContext ctx, HudLayout.Layout l, int age) {
        SePips.Pip[] pips = SePips.states(ClientSpiritState.currentSe, ClientSpiritState.maxSe);
        boolean jackpot = MinecraftClient.getInstance().player != null
                && MinecraftClient.getInstance().player.hasStatusEffect(dev.spiritarts.registry.ModEffects.JACKPOT);
        for (int i = 0; i < pips.length; i++) {
            int x = l.pipsX() + HudLayout.PIPS_W - 9 - i * 8;
            int y = l.pipsY();
            // While reinforcing, every other pip bobs, like vanilla's hunger shake.
            if (ClientSpiritState.reinforcing && (i + age / 3) % 2 == 0) y -= 1;
            Identifier sprite = switch (pips[i]) {
                case FULL -> PIP_FULL;
                case HALF -> PIP_HALF;
                case EMPTY -> PIP_EMPTY;
            };
            if (jackpot) { // unlimited: the bar burns gold
                float pulse = 0.85f + 0.15f * MathHelper.sin((age + i * 2) * 0.35f);
                ctx.setShaderColor(1f, 0.82f * pulse, 0.25f, 1f);
                ctx.drawGuiTexture(PIP_FULL, x, y, 9, 9);
                ctx.setShaderColor(1f, 1f, 1f, 1f);
            } else {
                ctx.drawGuiTexture(sprite, x, y, 9, 9);
            }
        }
        if (jackpot) {
            var tr = MinecraftClient.getInstance().textRenderer;
            ctx.drawTextWithShadow(tr, "∞", l.pipsX() + HudLayout.PIPS_W - 9 - pips.length * 8 - tr.getWidth("∞") + 6,
                    l.pipsY() + 1, 0xFFFFC83D);
        }
    }

    private static void drawSlots(DrawContext ctx, HudLayout.Layout l, ClientInfo.Technique technique, int age) {
        var player = MinecraftClient.getInstance().player;
        String offhand = player == null ? "" : net.minecraft.registry.Registries.ITEM.getId(player.getOffHandStack().getItem()).toString();
        int shown = 0;
        for (int i = 0; i < technique.abilities().size() && shown < 3; i++) {
            ClientInfo.Ability ability = ClientDefinitions.ability(technique.abilities().get(i));
            // Straw Doll: only what the off-hand item (hammer or doll) can do.
            if (ability != null && !dev.spiritarts.ability.doll.OffhandLock.usable(ability.requiresOffhand(), offhand)) continue;
            boolean selected = i == ClientSpiritState.selectedAbility;
            int x = l.slotsX() + shown++ * HudLayout.SLOT;
            int y = l.slotsY() - (selected ? 2 : 0);
            ctx.drawGuiTexture(selected ? SLOT_SELECTED : SLOT, x, y, HudLayout.SLOT, HudLayout.SLOT);
            if (ability == null) continue;
            ctx.drawGuiTexture(ability.icon(), x + 3, y + 3, 16, 16);

            // Cooldown: a white veil like vanilla item cooldowns, shrinking as it recovers.
            int remaining = ClientSpiritState.cooldown(i);
            if (remaining > 0 && ability.cooldownTicks() > 0) {
                float f = Math.min(1f, remaining / (float) ability.cooldownTicks());
                int top = y + 3 + Math.round(16 * (1f - f));
                ctx.fill(x + 3, top, x + 19, y + 19, COOLDOWN_OVERLAY);
            }
            if (ClientSpiritState.isActive(i)) {
                ctx.drawGuiTexture(TOGGLE_FRAMES[(age / 4) % 4], x, y, HudLayout.SLOT, HudLayout.SLOT);
            }
        }
    }

    private static void drawDome(DrawContext ctx, HudLayout.Layout l, int age) {
        int x = l.domeX(), y = l.domeY();
        switch (ClientSpiritState.domeState) {
            case LOCKED -> {}
            case READY -> ctx.drawGuiTexture(DOME_READY, x, y, 16, 16);
            case BACKLASH -> ctx.drawGuiTexture(DOME_BACKLASH, x, y, 16, 16);
            case WINDUP -> { // pulses while the hand sign forms
                float pulse = 0.55f + 0.45f * MathHelper.sin(age * 0.9f);
                ctx.setShaderColor(1f, 1f, 1f, pulse);
                ctx.drawGuiTexture(DOME_READY, x, y, 16, 16);
                ctx.setShaderColor(1f, 1f, 1f, 1f);
            }
            case ACTIVE -> { // lit, with a veil that rises as the dome's time runs out
                ctx.drawGuiTexture(DOME_READY, x, y, 16, 16);
                int used = Math.round(14f * (1f - ClientSpiritState.domeTicksLeft / (float) ClientSpiritState.domeTotal));
                if (used > 0) ctx.fill(x + 1, y + 15 - used, x + 15, y + 15, 0x9F000000);
                ctx.fill(x, y, x + 16, y + 1, 0xFFB98CFF);
            }
            case BURNOUT -> { // the veil drains away as the technique cools
                ctx.drawGuiTexture(DOME_BURNOUT, x, y, 16, 16);
                int left = Math.round(14f * ClientSpiritState.burnoutTicks / (float) ClientSpiritState.burnoutTotal);
                if (left > 0) ctx.fill(x + 1, y + 15 - left, x + 15, y + 15, COOLDOWN_OVERLAY);
            }
        }
    }
}
