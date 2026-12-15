package dev.spiritarts.client;

import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.data.TechniqueDefinition;
import dev.spiritarts.data.SpiritDefinitions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/** Spirit Energy bar drawn above the vanilla health/armor rows. */
public final class SpiritHud {
    private SpiritHud() {}

    private static final int BAR_WIDTH = 182;
    private static final int BAR_HEIGHT = 5;
    /** Distance from the bottom of the screen to the top of the bar (clears hotbar, XP, hearts, armor). */
    private static final int BOTTOM_OFFSET = 60;

    private static float displayedSe;
    private static long lastFrameNanos;

    static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.player.isSpectator()
                || !ClientSpiritState.received) return;

        // Smooth the bar toward the synced value, frame-rate independent.
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0 ? 0f : Math.min(0.25f, (now - lastFrameNanos) / 1_000_000_000f);
        lastFrameNanos = now;
        displayedSe = MathHelper.lerp(1f - (float) Math.exp(-12f * dt), displayedSe, ClientSpiritState.currentSe);

        int x = ctx.getScaledWindowWidth() / 2 - BAR_WIDTH / 2;
        int y = ctx.getScaledWindowHeight() - BOTTOM_OFFSET;
        float fraction = MathHelper.clamp(displayedSe / ClientSpiritState.maxSe, 0f, 1f);
        int filled = Math.round(BAR_WIDTH * fraction);

        boolean zone = ClientSpiritState.zoneTicks > 0;
        boolean reinforcing = ClientSpiritState.reinforcing;
        int top, bottom;
        if (zone) { top = 0xFFFF3B3B; bottom = 0xFF7A0010; }
        else { top = 0xFF5FE3FF; bottom = 0xFF1C4FD8; }
        if (reinforcing) {
            float pulse = 0.5f + 0.5f * MathHelper.sin(client.player.age * 0.6f);
            top = lighten(top, 0.35f * pulse);
        }

        // Frame, track, fill, and a highlight line on top.
        ctx.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, 0xC0000000);
        ctx.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF1A1A24);
        if (filled > 0) {
            ctx.fillGradient(x, y, x + filled, y + BAR_HEIGHT, top, bottom);
            ctx.fill(x, y, x + filled, y + 1, 0x60FFFFFF);
        }
        // 80% tick: the Reality Dome threshold (Step 3).
        int mark = x + Math.round(BAR_WIDTH * 0.8f);
        ctx.fill(mark, y - 1, mark + 1, y + BAR_HEIGHT + 1, 0xA0FFFFFF);

        TextRenderer font = client.textRenderer;
        int textY = y - 10;
        String se = Math.round(ClientSpiritState.currentSe) + " / " + Math.round(ClientSpiritState.maxSe) + " SE";
        int seColor = zone ? 0xFFFF6B6B : 0xFF9FE8FF;
        ctx.drawTextWithShadow(font, se, x, textY, seColor);

        if (reinforcing) {
            Text tag = Text.translatable("hud.spiritarts.reinforcing");
            ctx.drawTextWithShadow(font, tag, x + (BAR_WIDTH - font.getWidth(tag)) / 2, textY, 0xFFFFD45F);
        }

        ResolvedTechnique technique = SpiritDefinitions.current().technique(ClientSpiritState.techniqueId);
        if (technique == null) {
            Text none = Text.translatable("hud.spiritarts.no_technique");
            ctx.drawTextWithShadow(font, none, x + BAR_WIDTH - font.getWidth(none), textY, 0xFF8A8A99);
            return;
        }
        renderAbility(ctx, font, technique, x + BAR_WIDTH, textY);
        ctx.drawTextWithShadow(font, dev.spiritarts.ability.AbilityText.technique(technique.id()), x, textY - 10, 0xFFB9A6FF);
    }

    /** Right-aligned: [pips] Ability name + state (cost / cooldown / ON). */
    private static void renderAbility(DrawContext ctx, TextRenderer font, ResolvedTechnique technique, int right, int y) {
        int sel = Math.floorMod(ClientSpiritState.selectedAbility, TechniqueDefinition.ABILITY_COUNT);
        ResolvedAbility<?> ability = technique.ability(sel);
        int cd = ClientSpiritState.cooldown(sel);
        boolean active = ClientSpiritState.isActive(sel);

        Text label;
        int color;
        if (active) {
            label = Text.translatable("hud.spiritarts.ability_on", dev.spiritarts.ability.AbilityText.ability(ability.id()));
            color = 0xFF7DF9C6;
        } else if (cd > 0) {
            label = Text.translatable("hud.spiritarts.ability_cooldown", dev.spiritarts.ability.AbilityText.ability(ability.id()), String.format("%.1f", cd / 20f));
            color = 0xFF8A8A99;
        } else {
            boolean affordable = ClientSpiritState.currentSe >= ability.definition().seCost();
            label = Text.translatable("hud.spiritarts.ability_ready", dev.spiritarts.ability.AbilityText.ability(ability.id()), Math.round(ability.definition().seCost()));
            color = affordable ? 0xFFF2F2FF : 0xFFFF7A7A;
        }
        int labelX = right - font.getWidth(label);
        ctx.drawTextWithShadow(font, label, labelX, y, color);

        // Three slot pips, left of the label: outline = selected, green = toggle on, dim = cooling down.
        int pipX = labelX - 4 - TechniqueDefinition.ABILITY_COUNT * 6;
        for (int i = 0; i < TechniqueDefinition.ABILITY_COUNT; i++) {
            int px = pipX + i * 6, py = y + 1;
            int fill = ClientSpiritState.isActive(i) ? 0xFF7DF9C6
                    : ClientSpiritState.cooldown(i) > 0 ? 0xFF44444F : 0xFFB9A6FF;
            if (i == sel) ctx.fill(px - 1, py - 1, px + 5, py + 7, 0xFFFFFFFF);
            ctx.fill(px, py, px + 4, py + 6, fill);
        }
    }

    private static int lighten(int argb, float amount) {
        int a = argb >>> 24, r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        r += (int) ((255 - r) * amount);
        g += (int) ((255 - g) * amount);
        b += (int) ((255 - b) * amount);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
