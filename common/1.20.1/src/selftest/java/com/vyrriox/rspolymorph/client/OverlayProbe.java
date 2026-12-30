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

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Records what an overlay draws instead of drawing it, so a check can say that nothing leaves its box.
 *
 * Author: vyrriox
 */
public final class OverlayProbe extends Canvas {

    /** The background colour of the popup and of the tutorial card: the box everything must stay in. */
    private static final int CARD = 0xF0100010;
    private static final int GOLD = 0xFFFFD24A;

    private record Box(int left, int top, int right, int bottom) {
        boolean holds(int x1, int y1, int x2, int y2) {
            // Two pixels: the border and a gap.
            return x1 >= left + 2 && y1 >= top + 2 && x2 <= right - 2 && y2 <= bottom - 2;
        }
    }

    private record Text(String text, int x, int y, int width) {
    }

    public static final class Item {

        public final ItemStack stack;
        public final int x;
        public final int y;

        private Item(ItemStack stack, int x, int y) {
            this.stack = stack;
            this.x = x;
            this.y = y;
        }
    }

    private Box card;
    private final List<Text> texts = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();
    private final List<Box> gold = new ArrayList<>();

    public List<Item> items() {
        return items;
    }

    /** What leaves its box, or null when nothing does. */
    public String problem() {
        if (card == null) return "no card was drawn";
        if (card.left < 0 || card.top < 0 || card.right > screenWidth() || card.bottom > screenHeight()) {
            return card + " leaves the " + screenWidth() + "x" + screenHeight() + " screen";
        }
        for (Text t : texts) {
            if (!card.holds(t.x, t.y, t.x + t.width, t.y + lineHeight())) return t + " leaves " + card;
        }
        for (Item i : items) {
            if (!card.holds(i.x, i.y, i.x + 16, i.y + 16)) return i.stack + " leaves " + card;
        }
        if (items.size() == 5) {
            int left = items.get(0).x - card.left;
            int right = card.right - items.get(4).x - 16;
            if (Math.abs(left - right) > 1) return "the icons are off centre in " + card;
        }
        return null;
    }

    /** The icons with a gold frame. The top edge of a frame is the one wide fill above the icon. */
    public List<ItemStack> framed() {
        return items.stream().filter(i -> gold.stream().anyMatch(g -> g.left == i.x - 1 && g.top == i.y - 1
                && g.right - g.left > 1)).map(i -> i.stack).toList();
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int color) {
        if (color == CARD) card = new Box(x1, y1, x2, y2);
        if (color == GOLD) gold.add(new Box(x1, y1, x2, y2));
    }

    @Override
    public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
    }

    @Override
    public void text(Component text, int x, int y, int color, boolean shadow) {
        texts.add(new Text(text.getString(), x, y, textWidth(text)));
    }

    @Override
    public void item(ItemStack stack, int x, int y) {
        items.add(new Item(stack, x, y));
    }

    @Override
    public void itemTooltip(ItemStack stack, int mouseX, int mouseY) {
    }
}
