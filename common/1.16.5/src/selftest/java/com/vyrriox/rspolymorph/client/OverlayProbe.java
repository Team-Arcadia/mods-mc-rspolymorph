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

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays the popup and the tutorial card out for the current language and GUI scale without drawing them,
 * and says what leaves its box.
 *
 * Author: vyrriox
 */
public final class OverlayProbe extends Canvas {

    /** The background colour of the popup and of the tutorial card: the box everything must stay in. */
    private static final int CARD = 0xF0100010;
    private static final int GOLD = 0xFFFFD24A;

    private final int screenW;
    private final int screenH;
    private int left;
    private int top;
    private int right;
    private int bottom;
    private int icons;
    private int goldEdges;
    private String problem;

    private OverlayProbe(int screenW, int screenH) {
        this.screenW = screenW;
        this.screenH = screenH;
    }

    /** What is wrong with a popup of this many recipes whose last one is active, or null. */
    public static String popup(int recipes) {
        List<RecipeSelectorPopup.Entry> entries = new ArrayList<>();
        for (int i = 0; i < recipes; i++) {
            entries.add(new RecipeSelectorPopup.Entry(new ResourceLocation("rspolymorph", "choice_" + i),
                    new ItemStack(i < 64 ? Items.DIAMOND : Items.EMERALD, i % 64 + 1)));
        }
        ItemStack current = entries.get(recipes - 1).output();
        RecipeSelectorPopup popup = new RecipeSelectorPopup(id -> {
        });
        OverlayProbe probe = new OverlayProbe(screenWidth(), screenHeight());
        popup.open(entries, current, probe.screenW / 2, probe.screenH / 2);
        popup.render(probe, -1, -1, current);
        if (probe.problem == null && probe.icons != Math.min(recipes, 40)) {
            return probe.icons + " icons for " + recipes + " recipes";
        }
        if (probe.problem == null && probe.goldEdges != 2) {
            return "the active recipe is not the one framed";
        }
        return probe.problem;
    }

    /** What is wrong with the tutorial card, or null. */
    public static String tutorial() {
        OverlayProbe probe = new OverlayProbe(screenWidth(), screenHeight());
        TutorialOverlay.render(probe);
        return probe.problem;
    }

    private void require(int x1, int y1, int x2, int y2, String what) {
        // Two pixels: the border and a gap.
        if (problem == null && (x1 < left + 2 || y1 < top + 2 || x2 > right - 2 || y2 > bottom - 2)) {
            problem = what + " at " + x1 + ".." + x2 + " leaves the box " + left + ".." + right;
        }
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int color) {
        if (color == CARD) {
            left = x1;
            top = y1;
            right = x2;
            bottom = y2;
            if (x1 < 0 || y1 < 0 || x2 > screenW || y2 > screenH) {
                problem = "the box " + x1 + "," + y1 + ".." + x2 + "," + y2 + " leaves the " + screenW + "x" + screenH + " screen";
            }
        } else if (color == GOLD && x2 - x1 > 1) {
            goldEdges++;
        }
    }

    @Override
    public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
    }

    @Override
    public void text(ITextComponent text, int x, int y, int color, boolean shadow) {
        require(x, y, x + textWidth(text), y + lineHeight(), text.getString());
    }

    @Override
    public void item(ItemStack stack, int x, int y) {
        icons++;
        require(x, y, x + 16, y + 16, "icon " + icons);
    }
}
