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

import com.refinedmods.refinedstorage.common.grid.screen.AbstractGridScreen;
import com.refinedmods.refinedstorage.common.support.containermenu.DisabledSlot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * Client-only helpers for the recipe-selection UI. The widget is created
 * directly when a grid screen initializes (from {@code MixinAbstractBaseScreen}) and the result
 * slot is detected from RS's own slot types.
 *
 * Author: vyrriox
 */
public final class ClientSetup {

    private ClientSetup() {}

    /**
     * Gives an initialized grid screen its {@link RsGridRecipeWidget} and side button if the grid can
     * craft (it has matrix slots and a result slot); a plain storage grid gets neither. Called from
     * {@code MixinAbstractBaseScreen} after each {@code init()}, a resize included, so all slots exist.
     */
    public static void onGridScreenInit(AbstractGridScreen<?> screen) {
        List<Slot> matrices = RsGridRecipeWidget.findMatrices(screen.getMenu());
        if (matrices.isEmpty()) return;
        Slot resultSlot = findResultSlot(screen);
        if (resultSlot == null) return;
        RsGridRecipeWidget widget = RsGridRecipeWidget.getActiveInstance();
        if (widget == null || !widget.isOpenForScreen(screen)) {
            // Constructing the widget registers it as the active instance.
            widget = new RsGridRecipeWidget(screen);
        }
        screen.addSideButton(widget.attach(resultSlot, matrices));
    }

    /**
     * Finds the crafting result slot on the grid screen. RS's own {@code CraftingGridResultSlot}
     * is package-private, so we match on the vanilla {@code ResultSlot} it extends first, then fall
     * back to any active {@code DisabledSlot} (public RS slot used for the grid result), then any
     * {@code DisabledSlot}.
     */
    private static Slot findResultSlot(AbstractContainerScreen<?> screen) {
        for (Slot slot : screen.getMenu().slots) {
            if (slot instanceof ResultSlot) {
                return slot;
            }
        }
        for (Slot slot : screen.getMenu().slots) {
            if (slot.isActive() && slot instanceof DisabledSlot) {
                return slot;
            }
        }
        for (Slot slot : screen.getMenu().slots) {
            if (slot instanceof DisabledSlot) {
                return slot;
            }
        }
        return null;
    }
}
