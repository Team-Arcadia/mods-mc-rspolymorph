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

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.item.ItemStack;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Popup drawn over a grid screen: a grid of the candidate outputs, in the vanilla tooltip palette.
 * Clicking one fires the callback with its recipe id. Owned and driven by {@link GridRecipeWidget}.
 *
 * Author: vyrriox
 */
final class RecipeSelectorPopup {

    /** One selectable recipe: its id and the output stack shown as the icon. */
    static final class Entry {

        private final ResourceLocation id;
        private final ItemStack output;

        Entry(ResourceLocation id, ItemStack output) {
            this.id = id;
            this.output = output;
        }

        ResourceLocation id() {
            return id;
        }

        ItemStack output() {
            return output;
        }
    }

    private static final int SLOT = 18;
    private static final int COLS = 5;
    private static final int PADDING = 4;
    private static final int HEADER = 13;
    /** Gap kept to the edges of the window. */
    private static final int MARGIN = 2;
    private static final int MAX_ROWS = 8;
    /** A longer title is cut. */
    private static final int MAX_TITLE = 180;
    private static final int SCROLLBAR = 3;

    private static final int BG = 0xF0100010;
    private static final int BORDER_TOP = 0x505000FF;
    private static final int BORDER_BOT = 0x5028007F;
    private static final int TITLE_COLOR = 0xFFFFE08A;
    private static final int SEP = 0x60FFFFFF;
    private static final int SLOT_BG = 0xFF22222F;
    private static final int SLOT_DARK = 0xFF101019;
    private static final int SLOT_LITE = 0xFF44445F;
    private static final int THUMB = 0xFF9A9AB8;
    private static final int HOVER = 0x80FFFFFF;
    private static final int SELECTED = 0xFFFFD24A;

    private static final ITextComponent TITLE = new TranslationTextComponent("rspolymorph.gui.recipe_selection");

    private final Consumer<ResourceLocation> onSelect;

    private List<Entry> entries = Collections.emptyList();
    private boolean open;
    private int x;
    private int y;
    private int w;
    private int h;
    private int gridX;
    private int visibleRows;
    private int scrollRow;
    private ITextComponent title = TITLE;
    /** The last recipe picked here: it tells recipes with the same output apart. */
    private ResourceLocation picked;

    RecipeSelectorPopup(Consumer<ResourceLocation> onSelect) {
        this.onSelect = onSelect;
    }

    boolean isOpen() {
        return open;
    }

    private int rows() {
        return (entries.size() + COLS - 1) / COLS;
    }

    private int maxScroll() {
        return rows() - visibleRows;
    }

    /** Opens to the left of and above the anchor (the result slot), clamped on screen. */
    void open(List<Entry> newEntries, ItemStack current, int anchorX, int anchorY) {
        entries = newEntries;
        int roomForRows = (Canvas.screenHeight() - MARGIN * 2 - PADDING * 2 - HEADER) / SLOT;
        visibleRows = Math.max(1, Math.min(rows(), Math.min(MAX_ROWS, roomForRows)));
        scrollRow = Math.max(0, Math.min(activeIndex(current) / COLS - visibleRows + 1, maxScroll()));
        title = Canvas.fit(TITLE, Math.min(MAX_TITLE, Canvas.screenWidth() - MARGIN * 2 - PADDING * 2));
        int gridW = COLS * SLOT + (maxScroll() > 0 ? SCROLLBAR + 1 : 0);
        w = Math.max(gridW, Canvas.textWidth(title)) + PADDING * 2;
        h = PADDING + HEADER + visibleRows * SLOT + PADDING;
        x = Math.max(MARGIN, Math.min(anchorX - w - 4, Canvas.screenWidth() - w - MARGIN));
        y = Math.max(MARGIN, Math.min(anchorY - h + SLOT, Canvas.screenHeight() - h - MARGIN));
        gridX = x + (w - gridW) / 2;
        open = true;
    }

    void close() {
        open = false;
        entries = Collections.emptyList();
    }

    void render(Canvas canvas, int mouseX, int mouseY, ItemStack current) {
        if (!open) {
            return;
        }
        canvas.fill(x, y, x + w, y + h, BG);
        canvas.gradient(x, y + 1, x + 1, y + h - 1, BORDER_TOP, BORDER_BOT);
        canvas.gradient(x + w - 1, y + 1, x + w, y + h - 1, BORDER_TOP, BORDER_BOT);
        canvas.fill(x, y, x + w, y + 1, BORDER_TOP);
        canvas.fill(x, y + h - 1, x + w, y + h, BORDER_BOT);

        canvas.text(title, x + (w - Canvas.textWidth(title)) / 2, y + PADDING - 1, TITLE_COLOR, false);
        int sepY = y + PADDING + HEADER - 4;
        canvas.fill(x + PADDING, sepY, x + w - PADDING, sepY + 1, SEP);

        int active = activeIndex(current);
        int hovered = entryAt(mouseX, mouseY);
        int first = scrollRow * COLS;
        int end = Math.min(entries.size(), first + visibleRows * COLS);
        for (int i = first; i < end; i++) {
            int cx = cellX(i);
            int cy = cellY(i);

            canvas.fill(cx, cy, cx + SLOT, cy + SLOT, SLOT_BG);
            canvas.fill(cx, cy, cx + SLOT, cy + 1, SLOT_DARK);
            canvas.fill(cx, cy, cx + 1, cy + SLOT, SLOT_DARK);
            canvas.fill(cx, cy + SLOT - 1, cx + SLOT, cy + SLOT, SLOT_LITE);
            canvas.fill(cx + SLOT - 1, cy, cx + SLOT, cy + SLOT, SLOT_LITE);

            ItemStack output = entries.get(i).output();
            if (i == active) {
                canvas.fill(cx, cy, cx + SLOT, cy + 1, SELECTED);
                canvas.fill(cx, cy + SLOT - 1, cx + SLOT, cy + SLOT, SELECTED);
                canvas.fill(cx, cy, cx + 1, cy + SLOT, SELECTED);
                canvas.fill(cx + SLOT - 1, cy, cx + SLOT, cy + SLOT, SELECTED);
            }
            if (i == hovered) {
                canvas.fill(cx + 1, cy + 1, cx + SLOT - 1, cy + SLOT - 1, HOVER);
            }
            canvas.item(output, cx + 1, cy + 1);
        }

        if (maxScroll() > 0) {
            int barX = gridX + COLS * SLOT + 1;
            int barY = y + PADDING + HEADER;
            int track = visibleRows * SLOT;
            int thumb = Math.max(SLOT / 2, track * visibleRows / rows());
            int thumbY = barY + (track - thumb) * scrollRow / maxScroll();
            canvas.fill(barX, barY, barX + SCROLLBAR, barY + track, SLOT_DARK);
            canvas.fill(barX, thumbY, barX + SCROLLBAR, thumbY + thumb, THUMB);
        }
        if (hovered >= 0) {
            canvas.itemTooltip(entries.get(hovered).output(), mouseX, mouseY);
        }
    }

    boolean isMouseOver(double mouseX, double mouseY) {
        return open && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** @return true if the click was inside the popup; a click outside closes it and passes through */
    boolean mouseClicked(double mouseX, double mouseY) {
        if (!open) {
            return false;
        }
        if (!isMouseOver(mouseX, mouseY)) {
            close();
            return false;
        }
        int index = entryAt(mouseX, mouseY);
        if (index >= 0) {
            ResourceLocation id = entries.get(index).id();
            picked = id;
            close();
            onSelect.accept(id);
        }
        return true;
    }

    /** @return true if the wheel was over the popup: it moves the list there, never the grid behind */
    boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        scrollRow = Math.max(0, Math.min(scrollRow - (int) Math.signum(amount), maxScroll()));
        return true;
    }

    /**
     * The recipe the grid uses now, or -1. Only its result is known here, so between recipes with the
     * same output it is the one picked in this screen, else the first, which is the grid's default.
     */
    private int activeIndex(ItemStack current) {
        int first = -1;
        for (int i = 0; i < entries.size(); i++) {
            if (!ItemStack.matches(entries.get(i).output(), current)) {
                continue;
            }
            if (entries.get(i).id().equals(picked)) {
                return i;
            }
            if (first < 0) {
                first = i;
            }
        }
        return first;
    }

    int cellX(int index) {
        return gridX + index % COLS * SLOT;
    }

    int cellY(int index) {
        return y + PADDING + HEADER + (index / COLS - scrollRow) * SLOT;
    }

    /** The entry under a point, or -1. */
    private int entryAt(double mouseX, double mouseY) {
        int gridY = y + PADDING + HEADER;
        if (mouseX < gridX || mouseX >= gridX + COLS * SLOT || mouseY < gridY || mouseY >= gridY + visibleRows * SLOT) {
            return -1;
        }
        int index = (scrollRow + (int) (mouseY - gridY) / SLOT) * COLS + (int) (mouseX - gridX) / SLOT;
        return index < entries.size() ? index : -1;
    }
}
