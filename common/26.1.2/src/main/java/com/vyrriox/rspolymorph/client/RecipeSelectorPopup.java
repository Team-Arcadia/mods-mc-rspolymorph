/*
 * Copyright 2026 vyrriox / Team Arcadia
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.vyrriox.rspolymorph.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A self-contained recipe-selection popup drawn over an RS grid screen. It renders a vertical grid of candidate recipe outputs as item icons;
 * clicking one fires the selection callback with that recipe's id.
 *
 * Pure vanilla GUI, no loader API. Owned and driven by {@link RsGridRecipeWidget};
 * rendered and click-routed by the screen mixins.
 *
 * Author: vyrriox
 */
public final class RecipeSelectorPopup {

    /** One selectable recipe: its id and the output stack to show as the icon. */
    public record Entry(Identifier id, ItemStack output) {}

    private static final int SLOT = 18;          // icon cell size
    private static final int COLS = 5;           // icons per row
    private static final int PADDING = 4;
    private static final int HEADER = 13;         // title-bar height inside the box
    private static final int MARGIN = 2;          // gap kept to the window edges
    private static final int MAX_ROWS = 8;
    private static final int MAX_TITLE = 180;     // a longer title is cut
    private static final int SCROLLBAR = 3;

    // Vanilla-tooltip palette so the popup reads as a native MC element.
    private static final int BG = 0xF0100010;          // tooltip background
    private static final int BORDER_TOP = 0xFF5000A0;  // bevel border (top/left, brighter)
    private static final int BORDER_BOT = 0xFF28004F;  // bevel border (bottom/right, darker)
    private static final int TITLE = 0xFFFFE08A;       // soft gold title text
    private static final int SEP = 0x60FFFFFF;         // header separator line
    // Inset slot bevel.
    private static final int SLOT_BG = 0xFF22222F;
    private static final int SLOT_DARK = 0xFF101019;
    private static final int SLOT_LITE = 0xFF44445F;
    private static final int THUMB = 0xFF9A9AB8;
    private static final int HOVER = 0x80FFFFFF;        // vanilla slot-hover overlay
    private static final int SELECTED = 0xFFFFD24A;     // active-recipe frame (gold)

    private static final Component HEADER_TEXT = Component.translatable("rspolymorph.gui.recipe_selection");

    private final List<Entry> entries = new ArrayList<>();
    private final Consumer<Identifier> onSelect;

    private boolean open = false;
    // Laid out once in open(), in screen space, not measured per frame.
    private int x, y, w, h;
    private int gridX, gridY;
    private String title = "";
    private int titleX;
    private int visibleRows;
    private int scrollRow;
    private int hovered = -1;
    /** The last recipe picked here: it tells recipes with the same output apart. */
    private Identifier picked;

    public RecipeSelectorPopup(Consumer<Identifier> onSelect) {
        this.onSelect = onSelect;
    }

    public boolean isOpen() {
        return open;
    }

    private int rows() {
        return Math.max(1, (entries.size() + COLS - 1) / COLS);
    }

    private int maxScroll() {
        return rows() - visibleRows;
    }

    /** Opens the popup anchored with its bottom-right near (anchorX, anchorY) — e.g. the result slot. */
    public void open(List<Entry> newEntries, ItemStack current, int anchorX, int anchorY) {
        entries.clear();
        entries.addAll(newEntries);
        Font font = Minecraft.getInstance().font;
        int screenW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();

        int roomForRows = (screenH - MARGIN * 2 - PADDING * 2 - HEADER) / SLOT;
        visibleRows = Math.max(1, Math.min(rows(), Math.min(MAX_ROWS, roomForRows)));
        scrollRow = Math.max(0, Math.min(activeIndex(current) / COLS - visibleRows + 1, maxScroll()));

        title = fit(font, HEADER_TEXT.getString(), Math.min(MAX_TITLE, screenW - MARGIN * 2 - PADDING * 2));
        int gridW = COLS * SLOT + (maxScroll() > 0 ? SCROLLBAR + 1 : 0);
        w = Math.max(gridW, font.width(title)) + PADDING * 2;
        h = PADDING + HEADER + visibleRows * SLOT + PADDING;
        // To the left of and above the anchor so it doesn't cover the result, but always fully on screen.
        x = Math.max(MARGIN, Math.min(anchorX - w - 4, screenW - w - MARGIN));
        y = Math.max(MARGIN, Math.min(anchorY - h + SLOT, screenH - h - MARGIN));
        titleX = x + (w - font.width(title)) / 2;
        gridX = x + (w - gridW) / 2;
        gridY = y + PADDING + HEADER;
        open = true;
        hovered = -1;
    }

    private static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, width - font.width("...")).stripTrailing() + "...";
    }

    /**
     * The recipe the grid uses now, or -1. Only its result is known here, so between recipes with the
     * same output it is the one picked in this screen, else the first, which is the grid's default.
     */
    private int activeIndex(ItemStack current) {
        int first = -1;
        for (int i = 0; i < entries.size(); i++) {
            ItemStack out = entries.get(i).output();
            if (current.isEmpty() || out.getCount() != current.getCount() || !ItemStack.isSameItemSameComponents(out, current)) {
                continue;
            }
            if (entries.get(i).id().equals(picked)) return i;
            if (first < 0) first = i;
        }
        return first;
    }

    /** The entry under a point, or -1. */
    private int entryAt(double mouseX, double mouseY) {
        if (mouseX < gridX || mouseX >= gridX + COLS * SLOT || mouseY < gridY || mouseY >= gridY + visibleRows * SLOT) {
            return -1;
        }
        int index = (scrollRow + (int) (mouseY - gridY) / SLOT) * COLS + (int) (mouseX - gridX) / SLOT;
        return index < entries.size() ? index : -1;
    }

    public void close() {
        open = false;
        entries.clear();
        hovered = -1;
    }

    /** Renders the popup. Call from the screen's render RETURN so it draws on top. */
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, ItemStack current) {
        if (!open || entries.isEmpty()) return;

        Font font = Minecraft.getInstance().font;

        // We draw at the RETURN of vanilla AbstractContainerScreen.extractRenderState (after all four
        // extract phases: contents -> carriedItem -> snapbackItem -> tooltip). Each of those phases
        // advanced the stratum; one more nextStratum() here puts the popup on a fresh top stratum,
        // above the carried-item layer, so it composites over everything. (See MixinScreenPopupRender.)
        graphics.nextStratum();

        // ── Chrome: vanilla-tooltip background + beveled border ───────────────
        graphics.fill(x, y, x + w, y + h, BG);
        graphics.fill(x, y, x + w, y + 1, BORDER_TOP);                 // top
        graphics.fill(x, y, x + 1, y + h, BORDER_TOP);                 // left
        graphics.fill(x, y + h - 1, x + w, y + h, BORDER_BOT);         // bottom
        graphics.fill(x + w - 1, y, x + w, y + h, BORDER_BOT);         // right

        // ── Header: centred title + separator ─────────────────────────────────
        graphics.text(font, title, titleX, y + PADDING - 1, TITLE);
        int sepY = y + PADDING + HEADER - 4;
        graphics.fill(x + PADDING, sepY, x + w - PADDING, sepY + 1, SEP);

        int active = activeIndex(current);
        hovered = entryAt(mouseX, mouseY);
        int first = scrollRow * COLS;
        int end = Math.min(entries.size(), first + visibleRows * COLS);
        for (int i = first; i < end; i++) {
            int cx = gridX + i % COLS * SLOT;
            int cy = gridY + (i / COLS - scrollRow) * SLOT;

            // Inset slot bevel (top/left dark, bottom/right light) so icons sit on a real frame.
            graphics.fill(cx, cy, cx + SLOT, cy + SLOT, SLOT_BG);
            graphics.fill(cx, cy, cx + SLOT, cy + 1, SLOT_DARK);
            graphics.fill(cx, cy, cx + 1, cy + SLOT, SLOT_DARK);
            graphics.fill(cx, cy + SLOT - 1, cx + SLOT, cy + SLOT, SLOT_LITE);
            graphics.fill(cx + SLOT - 1, cy, cx + SLOT, cy + SLOT, SLOT_LITE);

            ItemStack out = entries.get(i).output();
            if (i == active) {
                graphics.fill(cx, cy, cx + SLOT, cy + 1, SELECTED);
                graphics.fill(cx, cy + SLOT - 1, cx + SLOT, cy + SLOT, SELECTED);
                graphics.fill(cx, cy, cx + 1, cy + SLOT, SELECTED);
                graphics.fill(cx + SLOT - 1, cy, cx + SLOT, cy + SLOT, SELECTED);
            }

            if (i == hovered) {
                graphics.fill(cx + 1, cy + 1, cx + SLOT - 1, cy + SLOT - 1, HOVER);
            }
            graphics.item(out, cx + 1, cy + 1);
            graphics.itemDecorations(font, out, cx + 1, cy + 1);
        }

        if (maxScroll() > 0) {
            int barX = gridX + COLS * SLOT + 1;
            int track = visibleRows * SLOT;
            int thumb = Math.max(SLOT / 2, track * visibleRows / rows());
            int thumbY = gridY + (track - thumb) * scrollRow / maxScroll();
            graphics.fill(barX, gridY, barX + SCROLLBAR, gridY + track, SLOT_DARK);
            graphics.fill(barX, thumbY, barX + SCROLLBAR, thumbY + thumb, THUMB);
        }

        // Hovered recipe as a native tooltip. It is deferred to the end of the frame, on its own
        // stratum above this popup. The screen's own tooltip pass is suppressed while the popup is
        // open (MixinScreenTooltipSuppress), so nothing else claims the deferred slot.
        if (hovered >= 0) {
            graphics.setTooltipForNextFrame(font, entries.get(hovered).output(), mouseX, mouseY);
        }
    }

    /** True if the cursor is within the popup box — used to suppress the screen's slot tooltip. */
    public boolean isMouseOver(double mouseX, double mouseY) {
        if (!open || entries.isEmpty()) return false;
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /**
     * Handles a click. Returns true if the click was consumed by the popup (either selecting an
     * entry or clicking inside the popup background) so the screen does not pass it to slots.
     */
    public boolean mouseClicked(double mouseX, double mouseY) {
        if (!open || entries.isEmpty()) return false;

        if (!isMouseOver(mouseX, mouseY)) {
            // Click outside closes the popup but is not consumed (let the screen handle it).
            close();
            return false;
        }

        int index = entryAt(mouseX, mouseY);
        if (index >= 0) {
            Identifier id = entries.get(index).id();
            picked = id;
            close();
            onSelect.accept(id);
        }
        // The popup background (not an icon) consumes too, so slots don't react.
        return true;
    }

    /** @return true if the wheel was over the popup: it moves the list there, never the grid behind */
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (!isMouseOver(mouseX, mouseY)) return false;
        scrollRow = Math.max(0, Math.min(scrollRow - (int) Math.signum(amount), maxScroll()));
        return true;
    }

}
