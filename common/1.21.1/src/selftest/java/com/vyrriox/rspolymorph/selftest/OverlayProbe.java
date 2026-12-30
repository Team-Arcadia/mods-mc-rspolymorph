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
package com.vyrriox.rspolymorph.selftest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Records what an overlay draws instead of drawing it, so a check can say that nothing leaves its box.
 *
 * Author: vyrriox
 */
final class OverlayProbe extends GuiGraphics {

    /** The background colour of the popup and of the tutorial card: the box everything must stay in. */
    private static final int CARD = 0xF0100010;
    private static final int GOLD = 0xFFFFD24A;

    record Box(int left, int top, int right, int bottom) {
        boolean holds(int x1, int y1, int x2, int y2, int margin) {
            return x1 >= left + margin && y1 >= top + margin && x2 <= right - margin && y2 <= bottom - margin;
        }
    }

    record Text(String text, int x, int y, int width) {
    }

    record Item(ItemStack stack, int x, int y) {
    }

    private final Font font;
    private final int height;
    private final int width;
    private Box card;
    private final List<Text> texts = new ArrayList<>();
    final List<Item> items = new ArrayList<>();
    private final List<Box> gold = new ArrayList<>();

    OverlayProbe(Minecraft mc) {
        super(mc, mc.renderBuffers().bufferSource());
        this.font = mc.font;
        this.width = mc.getWindow().getGuiScaledWidth();
        this.height = mc.getWindow().getGuiScaledHeight();
    }

    /** What leaves its box, or null when nothing does. Two pixels: the border and a gap. */
    String problem() {
        if (card == null) return "no card was drawn";
        if (card.left < 0 || card.top < 0 || card.right > width || card.bottom > height) {
            return card + " leaves the " + width + "x" + height + " screen";
        }
        for (Text t : texts) {
            if (!card.holds(t.x, t.y, t.x + t.width, t.y + font.lineHeight, 2)) return t + " leaves " + card;
        }
        int right = Integer.MIN_VALUE;
        int left = Integer.MAX_VALUE;
        for (Item i : items) {
            if (!card.holds(i.x, i.y, i.x + 16, i.y + 16, 2)) return i + " leaves " + card;
            left = Math.min(left, i.x - card.left);
            right = Math.max(right, i.x + 16);
        }
        if (items.size() == 5 && Math.abs(left - (card.right - right)) > 1) return "the icons are off centre in " + card;
        return null;
    }

    int textCount() {
        return texts.size();
    }

    /** The icons with a gold frame. The top edge of a frame is the one wide fill above the icon. */
    List<ItemStack> framed() {
        return items.stream().filter(i -> gold.stream().anyMatch(g -> g.left == i.x - 1 && g.top == i.y - 1
                && g.right - g.left > 1)).map(Item::stack).toList();
    }

    private static String plain(FormattedCharSequence text) {
        StringBuilder sb = new StringBuilder();
        text.accept((index, style, codePoint) -> {
            sb.appendCodePoint(codePoint);
            return true;
        });
        return sb.toString();
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int color) {
        if (color == CARD) card = new Box(x1, y1, x2, y2);
        if (color == GOLD) gold.add(new Box(x1, y1, x2, y2));
    }

    @Override
    public void fillGradient(int x1, int y1, int x2, int y2, int from, int to) {
    }

    @Override
    public int drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        texts.add(new Text(text, x, y, font.width(text)));
        return x;
    }

    @Override
    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        texts.add(new Text(plain(text), x, y, font.width(text)));
        return x;
    }

    @Override
    public int drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        return drawString(font, text.getVisualOrderText(), x, y, color, shadow);
    }

    @Override
    public void renderItem(ItemStack stack, int x, int y) {
        items.add(new Item(stack, x, y));
    }

    @Override
    public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
    }

    @Override
    public void renderTooltip(Font font, ItemStack stack, int mouseX, int mouseY) {
    }
}
