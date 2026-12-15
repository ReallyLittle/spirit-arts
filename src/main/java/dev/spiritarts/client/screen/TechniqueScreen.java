package dev.spiritarts.client.screen;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.client.ClientDefinitions;
import dev.spiritarts.client.ClientSpiritState;
import dev.spiritarts.network.ChooseTechniquePayload;
import dev.spiritarts.network.ClientInfo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The technique screen. PICKER is the mandatory first-join choice (no Esc, one tab, Awaken button); VIEWER shows
 * the player's own technique and the Basics tab.
 */
public class TechniqueScreen extends Screen {
    public enum Mode { PICKER, VIEWER }

    private static final Identifier PANEL = SpiritArts.id("screen/panel");
    private static final Identifier TAB = SpiritArts.id("screen/tab");
    private static final Identifier TAB_SELECTED = SpiritArts.id("screen/tab_selected");
    private static final Identifier ARROW_LEFT = SpiritArts.id("screen/arrow_left");
    private static final Identifier ARROW_RIGHT = SpiritArts.id("screen/arrow_right");
    private static final Identifier ARROW_LEFT_HI = SpiritArts.id("screen/arrow_left_highlighted");
    private static final Identifier ARROW_RIGHT_HI = SpiritArts.id("screen/arrow_right_highlighted");
    private static final int TAB_W = 28, TAB_H = 32, TAB_STEP = 29;
    private static final int ARROW_W = 14, ARROW_H = 22;
    private static final int CLOSE_DELAY_TICKS = 15;

    private final Mode mode;
    private final List<ScreenTab> tabs = new ArrayList<>();
    private int selectedTab;
    private int techniqueIndex;
    private TechniqueScreenLayout.Layout layout;
    @Nullable private ButtonWidget awaken;
    private int closeIn = -1;
    @Nullable private List<OrderedText> tooltip;

    public TechniqueScreen(Mode mode) {
        super(Text.translatable(mode == Mode.PICKER ? "screen.spiritarts.picker_title" : "screen.spiritarts.tab.technique"));
        this.mode = mode;
        tabs.add(new TechniqueTab(this));
        if (mode == Mode.VIEWER) tabs.add(new BasicsTab(this));
    }

    public Mode mode() { return mode; }

    /** True during the short pause after Awaken is pressed. */
    public boolean isClosing() { return closeIn >= 0; }

    @Nullable
    ClientInfo.Technique shownTechnique() {
        if (mode == Mode.VIEWER) return ClientDefinitions.technique(ClientSpiritState.techniqueId);
        List<ClientInfo.Technique> all = ClientDefinitions.techniques();
        return all.isEmpty() ? null : all.get(Math.floorMod(techniqueIndex, all.size()));
    }

    TechniqueScreenLayout.Layout layout() { return layout; }
    TextRenderer font() { return textRenderer; }
    void showTooltip(List<OrderedText> lines) { tooltip = lines; }

    @Override
    protected void init() {
        layout = TechniqueScreenLayout.compute(width, height);
        if (mode == Mode.PICKER) {
            awaken = ButtonWidget.builder(Text.translatable("screen.spiritarts.awaken"), b -> awaken())
                    .dimensions(layout.panelX() + layout.panelW() - 8 - 64, layout.rowY()[0], 64, 20).build();
            awaken.active = closeIn < 0 && shownTechnique() != null;
            addDrawableChild(awaken);
        }
    }

    private void awaken() {
        ClientInfo.Technique t = shownTechnique();
        if (t == null || closeIn >= 0) return;
        ClientPlayNetworking.send(new ChooseTechniquePayload(t.id()));
        if (awaken != null) awaken.active = false;
        closeIn = CLOSE_DELAY_TICKS;
    }

    @Override
    public void tick() {
        if (awaken != null && closeIn < 0) awaken.active = shownTechnique() != null;
        if (closeIn > 0 && --closeIn == 0) close();
    }

    @Override public boolean shouldCloseOnEsc() { return mode != Mode.PICKER; }
    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        if (tabs.size() > 1) {
            for (int i = 0; i < tabs.size(); i++) if (i != selectedTab) drawTab(ctx, i, false);
        }
        ctx.drawGuiTexture(PANEL, layout.panelX(), layout.panelY(), layout.panelW(), layout.panelH());
        if (tabs.size() > 1) drawTab(ctx, selectedTab, true);
    }

    private void drawTab(DrawContext ctx, int i, boolean selected) {
        int x = layout.panelX() + i * TAB_STEP;
        int y = selected ? layout.tabsY() : layout.tabsY() + 2;
        ctx.drawGuiTexture(selected ? TAB_SELECTED : TAB, x, y, TAB_W, TAB_H);
        ctx.drawGuiTexture(tabs.get(i).icon(), x + 6, y + (selected ? 9 : 8), 16, 16);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        tooltip = null;
        super.render(ctx, mouseX, mouseY, delta);
        if (mode == Mode.PICKER) {
            ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, layout.tabsY() + 10, 0xFFFFFF);
            if (showArrows()) {
                ctx.drawGuiTexture(overLeft(mouseX, mouseY) ? ARROW_LEFT_HI : ARROW_LEFT, leftArrowX(), arrowY(), ARROW_W, ARROW_H);
                ctx.drawGuiTexture(overRight(mouseX, mouseY) ? ARROW_RIGHT_HI : ARROW_RIGHT, rightArrowX(), arrowY(), ARROW_W, ARROW_H);
            }
        }
        tabs.get(selectedTab).render(ctx, layout.panelX(), layout.panelY(), layout.panelW(), layout.panelH(), mouseX, mouseY, delta);
        if (tabs.size() > 1) {
            int i = tabAt(mouseX, mouseY);
            if (i >= 0) ctx.drawTooltip(textRenderer, tabs.get(i).title(), mouseX, mouseY);
        }
        if (tooltip != null) ctx.drawOrderedTooltip(textRenderer, tooltip, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int i = tabs.size() > 1 ? tabAt(mouseX, mouseY) : -1;
            if (i >= 0 && i != selectedTab) {
                selectedTab = i;
                click();
                return true;
            }
            if (mode == Mode.PICKER && showArrows() && closeIn < 0) {
                if (overLeft(mouseX, mouseY)) { techniqueIndex--; click(); return true; }
                if (overRight(mouseX, mouseY)) { techniqueIndex++; click(); return true; }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static void click() {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    private int tabAt(double mx, double my) {
        for (int i = 0; i < tabs.size(); i++) {
            int x = layout.panelX() + i * TAB_STEP;
            if (mx >= x && mx < x + TAB_W && my >= layout.tabsY() && my < layout.panelY()) return i;
        }
        return -1;
    }

    private boolean showArrows() { return ClientDefinitions.techniques().size() > 1; }
    private int leftArrowX() { return layout.panelX() - ARROW_W - 4; }
    private int rightArrowX() { return layout.panelX() + layout.panelW() + 4; }
    private int arrowY() { return layout.panelY() + layout.panelH() / 2 - ARROW_H / 2; }
    private boolean overLeft(double mx, double my) { return in(mx, my, leftArrowX(), arrowY()); }
    private boolean overRight(double mx, double my) { return in(mx, my, rightArrowX(), arrowY()); }
    private static boolean in(double mx, double my, int x, int y) {
        return mx >= x && mx < x + ARROW_W && my >= y && my < y + ARROW_H;
    }
}
