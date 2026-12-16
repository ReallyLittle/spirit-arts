package dev.spiritarts.client.screen;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.client.ClientDefinitions;
import dev.spiritarts.client.ClientSpiritState;
import dev.spiritarts.network.ChooseTechniquePayload;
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
 * between techniques, Awaken button); VIEWER shows your technique and the Basics, switched with the arrows.
 */
public class TechniqueScreen extends Screen {
    public enum Mode { PICKER, VIEWER }

    private static final Identifier WINDOW = SpiritArts.id("screen/window");
    private static final Identifier NAME_PLATE = SpiritArts.id("screen/name_plate");
    private static final Identifier SCROLL_SLOT = SpiritArts.id("screen/scroll_slot");
    private static final Identifier SCROLL_THUMB = SpiritArts.id("screen/scroll_thumb");
    private static final Identifier SCROLL_THUMB_PRESSED = SpiritArts.id("screen/scroll_thumb_pressed");
    private static final int BODY = 0xCCCCCC, HEADING = 0xFFFFFF, LINE = 12, ENTRY_GAP = 8;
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
    public boolean isClosing() { return closeIn >= 0; }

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
            addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> turn(-1))
                    .dimensions(left - 40, height / 2 - 10, 20, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> turn(1))
                    .dimensions(left + W + 20, height / 2 - 10, 20, 20).build());
        }
        if (mode == Mode.PICKER) {
            mainButton = ButtonWidget.builder(Text.translatable("screen.spiritarts.awaken"), b -> awaken())
                    .dimensions(left + 14, layout.buttonY(), 96, 20).build();
            mainButton.active = closeIn < 0 && pickedTechnique() != null;
        } else {
            mainButton = ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                    .dimensions(left + 14, layout.buttonY(), 96, 20).build();
        }
        addDrawableChild(mainButton);
        moreButton = ButtonWidget.builder(Text.translatable(expanded ? "screen.spiritarts.less" : "screen.spiritarts.more"), b -> {
                    expanded = !expanded;
                    scroll = 0;
                    b.setMessage(Text.translatable(expanded ? "screen.spiritarts.less" : "screen.spiritarts.more"));
                })
                .dimensions(left + 114, layout.buttonY(), 48, 20).build();
        addDrawableChild(moreButton);
    }

    private void turn(int by) {
        if (closeIn >= 0) return;
        index += by;
        scroll = 0;
    }

    private void awaken() {
        ClientInfo.Technique t = pickedTechnique();
        if (t == null || closeIn >= 0) return;
        ClientPlayNetworking.send(new ChooseTechniquePayload(t.id()));
        if (mainButton != null) mainButton.active = false;
        closeIn = CLOSE_DELAY_TICKS;
    }

    @Override
    public void tick() {
        if (mode == Mode.PICKER && mainButton != null && closeIn < 0) mainButton.active = pickedTechnique() != null;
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

        ctx.drawGuiTexture(WINDOW, left, top, W, H);
        drawContent(ctx, page, left, top);
        ctx.drawGuiTexture(NAME_PLATE, left + 10, top + 10, 150, 26);
        ctx.drawGuiTexture(page.icon(), left + 15, top + 15, 16, 16);
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(page.name().getString(), 118), left + 36, top + 19, HEADING);
        ctx.drawCenteredTextWithShadow(textRenderer, page.title(), width / 2, layout.titleY(), 0xFFFFFF);

        ctx.drawGuiTexture(SCROLL_SLOT, left + SLOT_X, top + SLOT_Y, 8, SLOT_H);
        boolean overThumb = overThumb(mouseX, mouseY);
        ctx.drawGuiTexture(dragging || overThumb ? SCROLL_THUMB_PRESSED : SCROLL_THUMB,
                left + THUMB_X, layout.thumbY(scroll, maxScroll), THUMB_W, THUMB_H);
    }

    /** The scrolling list, clipped to the window's content band. */
    private void drawContent(DrawContext ctx, ScreenPage page, int left, int top) {
        int x = left + CONTENT_X;
        int y0 = top + CONTENT_TOP;
        int y = y0 - Math.round(scroll);
        ctx.enableScissor(left + 6, top + VIEW_TOP, left + SLOT_X - 2, top + VIEW_BOTTOM);
        boolean full = full();
        for (OrderedText line : textRenderer.wrapLines(Text.literal(full ? page.intro() : page.hook()), WRAP)) {
            ctx.drawTextWithShadow(textRenderer, line, x + 2, y, full ? BODY : HEADING);
            y += LINE;
        }
        if (!full) {
            ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.spiritarts.more_hint"), x + 2, y, 0x808080);
            y += LINE;
        }
        y += ENTRY_GAP;
        for (ScreenPage.Entry e : page.entries()) {
            for (OrderedText line : textRenderer.wrapLines(e.heading().copy().formatted(Formatting.UNDERLINE), WRAP)) {
                ctx.drawTextWithShadow(textRenderer, line, x, y, HEADING);
                y += LINE;
            }
            if (e.meta() != null) {
                for (OrderedText line : textRenderer.wrapLines(Text.literal(e.meta()), WRAP)) {
                    ctx.drawTextWithShadow(textRenderer, line, x + 2, y, e.metaColor());
                    y += LINE;
                }
            }
            for (OrderedText line : textRenderer.wrapLines(Text.literal(full ? e.body() : e.summary()), WRAP)) {
                ctx.drawTextWithShadow(textRenderer, line, x + 2, y, BODY);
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
