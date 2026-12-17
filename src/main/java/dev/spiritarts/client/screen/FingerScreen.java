package dev.spiritarts.client.screen;

import dev.spiritarts.ability.vessel.VesselRules;
import dev.spiritarts.client.ClientFingers;
import dev.spiritarts.registry.ModItems;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** K for a Vessel: fingers eaten, what each count awakens, the next unlock, and which way the nearest finger is. */
public class FingerScreen extends Screen {
    private static final int ROW_H = 18, WIDTH = 240;
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    public FingerScreen() { super(Text.translatable("screen.spiritarts.fingers")); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int n = ClientFingers.count;
        int x = (width - WIDTH) / 2, y = Math.max(40, height / 2 - 70);
        ctx.drawItem(new ItemStack(ModItems.CURSED_FINGER), width / 2 - 8, y - 56);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, y - 36, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.spiritarts.fingers.count", n, VesselRules.MAX_FINGERS), width / 2, y - 24, 0xE04040);
        var next = VesselRules.nextUnlock(n, VesselRules.UNLOCKS.stream().map(VesselRules.Unlock::fingers).toList());
        Text nextText = next.isPresent()
                ? Text.translatable("screen.spiritarts.fingers.next", unlockName(next.getAsInt()), next.getAsInt())
                : Text.translatable("screen.spiritarts.fingers.all");
        ctx.drawCenteredTextWithShadow(textRenderer, nextText, width / 2, y - 12, 0xA0A0A0);
        for (int i = 0; i < VesselRules.UNLOCKS.size(); i++) {
            VesselRules.Unlock u = VesselRules.UNLOCKS.get(i);
            boolean have = VesselRules.unlocked(n, u.fingers());
            int ry = y + i * ROW_H;
            ctx.fill(x, ry, x + WIDTH, ry + ROW_H - 2, have ? 0x70400000 : 0x60000000);
            ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.spiritarts.fingers.unlock." + u.key()), x + 5, ry + 4, have ? 0xFF6060 : 0x909090);
            Text right = have ? Text.literal("✔") : Text.translatable("screen.spiritarts.fingers.needs", u.fingers());
            ctx.drawTextWithShadow(textRenderer, right, x + WIDTH - 5 - textRenderer.getWidth(right), ry + 4, have ? 0xFF6060 : 0x707070);
        }
        int sy = y + VesselRules.UNLOCKS.size() * ROW_H + 10;
        ctx.drawCenteredTextWithShadow(textRenderer, senseText(), width / 2, sy, 0xC080FF);
    }

    private Text senseText() {
        Vec3d s = ClientFingers.sense;
        if (s == null || client == null || client.player == null) return Text.translatable("screen.spiritarts.fingers.no_sense");
        Vec3d d = s.subtract(client.player.getPos());
        double yawTo = Math.toDegrees(Math.atan2(-d.x, d.z));          // Minecraft yaw of the direction to the finger
        double rel = MathHelper.wrapDegrees(yawTo - client.player.getYaw());
        int idx = Math.floorMod((int) Math.round(rel / 45.0), 8);
        int blocks = (int) Math.round(Math.sqrt(d.x * d.x + d.z * d.z) / 10.0) * 10;
        return Text.translatable("screen.spiritarts.fingers.sense", ARROWS[idx], Math.max(10, blocks));
    }

    private static Text unlockName(int fingers) {
        return VesselRules.UNLOCKS.stream().filter(u -> u.fingers() == fingers).findFirst()
                .map(u -> (Text) Text.translatable("screen.spiritarts.fingers.unlock." + u.key())).orElse(Text.empty());
    }

    @Override public boolean shouldPause() { return false; }
}
