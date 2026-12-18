package dev.spiritarts.client.screen;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.client.ClientDefinitions;
import dev.spiritarts.client.ClientSpiritState;
import dev.spiritarts.network.RollTechniquePayload;
import dev.spiritarts.network.ClientInfo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static dev.spiritarts.client.screen.TechniqueScreenLayout.*;

/**
 * The technique screen, laid out like the Origins picker. PICKER is the mandatory first-join choice (no Esc, arrows
 * between techniques, Roll button); VIEWER shows your technique and the Basics, switched with the arrows.
 */
public class TechniqueScreen extends Screen {
    public enum Mode { PICKER, VIEWER }

    private static final Identifier WINDOW = SpiritArts.id("screen/window");
    private static final Identifier NAME_PLATE = SpiritArts.id("screen/name_plate");
    private static final Identifier SCROLL_SLOT = SpiritArts.id("screen/scroll_slot");
    private static final Identifier SCROLL_THUMB = SpiritArts.id("screen/scroll_thumb");
    private static final Identifier SCROLL_THUMB_PRESSED = SpiritArts.id("screen/scroll_thumb_pressed");
    private static final int BODY = 0x4A3828, HEADING = 0x2A170E, HINT = 0x8A7658, PLATE_TEXT = 0xF6E7BF, LINE = 12, ENTRY_GAP = 8;
    private static final int CLOSE_DELAY_TICKS = 15;

    private final Mode mode;
    private int index;
    private float scroll, maxScroll;
    private boolean dragging;
    private double dragOffset;
    private Layout layout;
    @Nullable private ButtonWidget mainButton;
    private int closeIn = -1;
    /** Full text with every number (More button), or the short lines. Holding Shift also shows it all. */
    private boolean expanded;
    @Nullable private ButtonWidget moreButton;

    private boolean full() { return expanded || hasShiftDown(); }

    public TechniqueScreen(Mode mode) {
        super(Text.translatable(mode == Mode.PICKER ? "screen.spiritarts.picker_title" : "screen.spiritarts.viewer_title"));
        this.mode = mode;
    }

    public Mode mode() { return mode; }

    /** True during the short pause after Awaken is pressed. */
    public boolean isClosing() { return closeIn >= 0 || rolled; }

    private int pageCount() {
        return mode == Mode.PICKER ? ClientDefinitions.techniques().size() : 2;
    }

    @Nullable
    private ClientInfo.Technique pickedTechnique() {
        List<ClientInfo.Technique> all = ClientDefinitions.techniques();
        return all.isEmpty() ? null : all.get(Math.floorMod(index, all.size()));
    }

    private ScreenPage page() {
        if (mode == Mode.PICKER) {
            ClientInfo.Technique t = pickedTechnique();
            return t == null ? ScreenPages.empty(title) : ScreenPages.technique(title, t);
        }
        if (Math.floorMod(index, 2) == 1) return ScreenPages.basics();
        ClientInfo.Technique own = ClientDefinitions.technique(ClientSpiritState.techniqueId);
        return own == null ? ScreenPages.empty(title) : ScreenPages.technique(title, own);
    }

    @Override
    protected void init() {
        layout = TechniqueScreenLayout.compute(width, height);
        int left = layout.left(), top = layout.top();
        if (pageCount() > 1) {
            addDrawableChild(new TalismanButton(left - 40, height / 2 - 10, 20, 20, Text.literal("<"), b -> turn(-1)));
            addDrawableChild(new TalismanButton(left + W + 20, height / 2 - 10, 20, 20, Text.literal(">"), b -> turn(1)));
        }
        if (mode == Mode.PICKER) {
            mainButton = new TalismanButton(left + 14, layout.buttonY(), 96, 20, Text.translatable("screen.spiritarts.roll"), b -> awaken());
            mainButton.active = closeIn < 0 && pickedTechnique() != null;
        } else {
            mainButton = new TalismanButton(left + 14, layout.buttonY(), 96, 20, Text.translatable("gui.done"), b -> close());
        }
        addDrawableChild(mainButton);
        moreButton = new TalismanButton(left + 114, layout.buttonY(), 48, 20, Text.translatable(expanded ? "screen.spiritarts.less" : "screen.spiritarts.more"), b -> {
                    expanded = !expanded;
                    scroll = 0;
                    b.setMessage(Text.translatable(expanded ? "screen.spiritarts.less" : "screen.spiritarts.more"));
                });
        addDrawableChild(moreButton);
    }

    // ---- the roll: press Roll, the server answers, the reel spins through free characters and lands on it ----
    private static final int SPIN_TICKS = 55, SPIN_STEPS = 24, AFTER_WIN_TICKS = 30;
    private boolean rolled;
    private int spin = -1;
    private int[] reel;

    private boolean spinning() { return rolled && (spin < SPIN_TICKS); }

    private dev.spiritarts.client.RollMascot.State leftPose() {
        if (!rolled) return dev.spiritarts.client.RollMascot.State.SIT;
        return spinning() ? dev.spiritarts.client.RollMascot.State.PEEK : dev.spiritarts.client.RollMascot.State.WAVE;
    }

    private dev.spiritarts.client.RollMascot.State rightPose() {
        return rolled ? dev.spiritarts.client.RollMascot.State.STICK : dev.spiritarts.client.RollMascot.State.POINT;
    }

    /** The reel: free characters in screen order, ending on the result. */
    private void startSpin(net.minecraft.util.Identifier result) {
        List<ClientInfo.Technique> all = ClientDefinitions.techniques();
        java.util.List<Integer> free = new java.util.ArrayList<>();
        int target = 0;
        for (int i = 0; i < all.size(); i++) {
            var e = dev.spiritarts.client.ClientRoll.entry(all.get(i).id());
            if (all.get(i).id().equals(result)) target = i;
            if (e == null || e.percent() > 0 || all.get(i).id().equals(result)) free.add(i);
        }
        int pos = free.indexOf(target);
        reel = new int[SPIN_STEPS + 1];
        for (int s = 0; s <= SPIN_STEPS; s++) reel[s] = free.get(Math.floorMod(pos - (SPIN_STEPS - s), free.size()));
        spin = 0;
        index = reel[0];
    }

    private void tickSpin() {
        if (!rolled) return;
        if (spin < 0) {
            if (dev.spiritarts.client.ClientRoll.result != null) startSpin(dev.spiritarts.client.ClientRoll.result);
            return;
        }
        if (spin >= SPIN_TICKS) return;
        int before = steps(spin);
        spin++;
        int after = steps(spin);
        if (after != before) {
            index = reel[after];
            scroll = 0;
            playSound(net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.4f + 0.3f * after / SPIN_STEPS);
        }
        if (spin == SPIN_TICKS) {
            index = reel[SPIN_STEPS];
            playSound(net.minecraft.sound.SoundEvents.ENTITY_PLAYER_LEVELUP, 1f);
            closeIn = AFTER_WIN_TICKS;
        }
    }

    /** Fast at first, slowing to a stop. */
    private static int steps(int t) {
        double p = Math.min(1, t / (double) SPIN_TICKS);
        return (int) Math.floor(SPIN_STEPS * (1 - (1 - p) * (1 - p)));
    }

    private void playSound(net.minecraft.sound.SoundEvent sound, float pitch) {
        if (client != null) client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(sound, pitch));
    }

    private void turn(int by) {
        if (closeIn >= 0 || rolled) return;
        index += by;
        scroll = 0;
    }

    private void awaken() {
        if (pickedTechnique() == null || closeIn >= 0 || rolled) return;
        ClientPlayNetworking.send(RollTechniquePayload.INSTANCE);
        if (mainButton != null) {
            mainButton.active = false;
            mainButton.setMessage(Text.translatable("screen.spiritarts.rolling"));
        }
        rolled = true;
    }

    @Override
    public void tick() {
        if (mode == Mode.PICKER && mainButton != null && closeIn < 0 && !rolled) mainButton.active = pickedTechnique() != null;
        if (mode == Mode.PICKER) tickSpin();
        age++;
        if (closeIn > 0 && --closeIn == 0) close();
    }

    @Override public boolean shouldCloseOnEsc() { return mode != Mode.PICKER; }
    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, width, height, 0xC0101010, 0xD0101010);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta); // dark backdrop + buttons
        ScreenPage page = page();
        int left = layout.left(), top = layout.top();

        boolean roll = mode == Mode.PICKER;
        // He also hangs around his own technique's page, for a Fever Jackpot player.
        boolean hisPage = mode == Mode.VIEWER && Math.floorMod(index, 2) == 0
                && FEVER_JACKPOT.equals(dev.spiritarts.client.ClientSpiritState.techniqueId);
        boolean mascotOn = (roll || hisPage) && dev.spiritarts.client.ClientSettings.get().rollMascot;
        if (mascotOn) mascot.draw(ctx, RollMascotLayer.Layer.BEHIND, left, top, width, age, delta, leftPose(), rightPose());
        ctx.drawGuiTexture(WINDOW, left, top, W, H);
        drawContent(ctx, page, left, top);
        ctx.drawGuiTexture(NAME_PLATE, left + 10, top + 10, 150, 26);
        dev.spiritarts.client.IconDraw.draw(ctx, page.icon(), left + 15, top + 15);
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(page.name().getString(), 112), left + 39, top + 19, PLATE_TEXT);
        if (mascotOn) {
            mascot.draw(ctx, RollMascotLayer.Layer.FRONT, left, top, width, age, delta, leftPose(), rightPose());
            mascot.bubble(ctx, textRenderer, mascotLine(), rolled ? leftPose() : rightPose(), left, top, width, age, delta);
        }
        if (roll) drawRollInfo(ctx, left, top);
        ctx.drawCenteredTextWithShadow(textRenderer, page.title(), width / 2, layout.titleY(), 0xFFFFFF);

        ctx.drawGuiTexture(SCROLL_SLOT, left + SLOT_X, top + SLOT_Y, 8, SLOT_H);
        boolean overThumb = overThumb(mouseX, mouseY);
        ctx.drawGuiTexture(dragging || overThumb ? SCROLL_THUMB_PRESSED : SCROLL_THUMB,
                left + THUMB_X, layout.thumbY(scroll, maxScroll), THUMB_W, THUMB_H);
    }

    /** The scrolling list, clipped to the window's content band. */
    private final RollMascotLayer mascot = new RollMascotLayer();
    private int age;

    /** What the mascot says: about the page you're looking at, then while it spins, then when it lands. */
    private static final net.minecraft.util.Identifier FEVER_JACKPOT = dev.spiritarts.SpiritArts.id("fever_jackpot");

    private Text mascotLine() {
        if (mode == Mode.VIEWER) return Text.translatable("screen.spiritarts.mascot.own");
        if (rolled) return Text.translatable(spinning() ? "screen.spiritarts.mascot.spin" : "screen.spiritarts.mascot.win");
        ClientInfo.Technique t = pickedTechnique();
        var e = t == null ? null : dev.spiritarts.client.ClientRoll.entry(t.id());
        if (e == null) return Text.translatable("screen.spiritarts.mascot.uncommon");
        if (!e.holder().isEmpty()) return Text.translatable("screen.spiritarts.mascot.taken");
        return Text.translatable("screen.spiritarts.mascot." + e.tier());
    }

    /** Above the window: the character's tier and odds, or who has it. */
    private void drawRollInfo(DrawContext ctx, int left, int top) {
        ClientInfo.Technique t = pickedTechnique();
        var e = t == null ? null : dev.spiritarts.client.ClientRoll.entry(t.id());
        if (e != null) {
            int color = switch (e.tier()) { case "rare" -> 0xFFD34A; case "common" -> 0xBFBFBF; default -> 0x7FD3FF; };
            Text tier = Text.translatable("screen.spiritarts.tier." + e.tier());
            Text line = !e.holder().isEmpty() ? Text.translatable("screen.spiritarts.taken", e.holder())
                    : Text.translatable("screen.spiritarts.odds", tier, String.format(java.util.Locale.ROOT, "%.1f", e.percent()));
            int c = !e.holder().isEmpty() ? 0xFF7060 : color;
            ctx.drawCenteredTextWithShadow(textRenderer, line, left + TechniqueScreenLayout.W / 2, layout.rollInfoY(), c);
        }
    }

    private void drawContent(DrawContext ctx, ScreenPage page, int left, int top) {
        int x = left + CONTENT_X;
        int y0 = top + CONTENT_TOP;
        int y = y0 - Math.round(scroll);
        ctx.enableScissor(left + 6, top + VIEW_TOP, left + SLOT_X - 2, top + VIEW_BOTTOM);
        boolean full = full();
        for (OrderedText line : textRenderer.wrapLines(Text.literal(full ? page.intro() : page.hook()), WRAP)) {
            ctx.drawText(textRenderer, line, x + 2, y, full ? BODY : HEADING, false);
            y += LINE;
        }
        if (!full) {
            ctx.drawText(textRenderer, Text.translatable("screen.spiritarts.more_hint"), x + 2, y, HINT, false);
            y += LINE;
        }
        y += ENTRY_GAP;
        for (ScreenPage.Entry e : page.entries()) {
            for (OrderedText line : textRenderer.wrapLines(e.heading().copy().formatted(Formatting.UNDERLINE), WRAP)) {
                ctx.drawText(textRenderer, line, x, y, HEADING, false);
                y += LINE;
            }
            if (e.meta() != null) {
                for (OrderedText line : textRenderer.wrapLines(Text.literal(e.meta()), WRAP)) {
                    ctx.drawText(textRenderer, line, x + 2, y, e.metaColor(), false);
                    y += LINE;
                }
            }
            for (OrderedText line : textRenderer.wrapLines(Text.literal(full ? e.body() : e.summary()), WRAP)) {
                ctx.drawText(textRenderer, line, x + 2, y, BODY, false);
                y += LINE;
            }
            y += ENTRY_GAP;
        }
        ctx.disableScissor();
        int contentHeight = (y + Math.round(scroll)) - y0;
        maxScroll = Math.max(0, contentHeight - (VIEW_BOTTOM - CONTENT_TOP) + 4);
        scroll = Math.min(scroll, maxScroll);
    }

    private boolean overThumb(double mx, double my) {
        int tx = layout.left() + THUMB_X, ty = layout.thumbY(scroll, maxScroll);
        return mx >= tx && mx < tx + THUMB_W && my >= ty && my < ty + THUMB_H;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) vertical * LINE));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && maxScroll > 0 && overThumb(mouseX, mouseY)) {
            dragging = true;
            dragOffset = mouseY - layout.thumbY(scroll, maxScroll);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging) {
            scroll = layout.scrollFor(mouseY - dragOffset, maxScroll);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }
}
