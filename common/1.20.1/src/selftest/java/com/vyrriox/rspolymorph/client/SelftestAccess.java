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

import com.refinedmods.refinedstorage.apiimpl.network.node.GridNetworkNode;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * What the selftest reads of the widget's package-private classes. Lives in their package but only in
 * the selftest source set, so a released jar has no such door.
 *
 * Author: vyrriox
 */
public final class SelftestAccess {

    /** One icon of the open popup and the point of the screen a player clicks to pick it. */
    public record PopupEntry(ResourceLocation id, ItemStack output, int clickX, int clickY) {
    }

    private SelftestAccess() {
    }

    public static boolean isPopupOpen(GridRecipeWidget widget) {
        return widget.isPopupOpen();
    }

    public static boolean isShowingTutorial(GridRecipeWidget widget) {
        return (boolean) read(GridRecipeWidget.class, widget, "showTutorial");
    }

    public static List<PopupEntry> popupEntries(GridRecipeWidget widget) {
        RecipeSelectorPopup popup = (RecipeSelectorPopup) read(GridRecipeWidget.class, widget, "popup");
        List<PopupEntry> found = new ArrayList<>();
        @SuppressWarnings("unchecked")
        List<RecipeSelectorPopup.Entry> entries = (List<RecipeSelectorPopup.Entry>) read(RecipeSelectorPopup.class, popup, "entries");
        for (int i = 0; i < entries.size(); i++) {
            RecipeSelectorPopup.Entry entry = entries.get(i);
            found.add(new PopupEntry(entry.id(), entry.output(),
                    popup.cellX(i) + 9, popup.cellY(i) + 9));
        }
        return found;
    }

    public static void closePopup(GridRecipeWidget widget) {
        ((RecipeSelectorPopup) read(GridRecipeWidget.class, widget, "popup")).close();
    }

    public static void showTutorial(GridRecipeWidget widget, boolean shown) {
        write(GridRecipeWidget.class, widget, "showTutorial", shown);
    }

    /** What the overlays of this widget draw now, with the pointer away from them. */
    public static OverlayProbe probe(GridRecipeWidget widget) {
        OverlayProbe probe = new OverlayProbe();
        GridNetworkNode node = (GridNetworkNode) read(GridRecipeWidget.class, widget, "node");
        ((RecipeSelectorPopup) read(GridRecipeWidget.class, widget, "popup"))
                .render(probe, -1, -1, node.getCraftingResult().getItem(0));
        if (isShowingTutorial(widget)) TutorialOverlay.render(probe);
        return probe;
    }

    /** Forgets the session cache, so only the state file says the card was seen. */
    public static void forgetTutorialCache() {
        write(TutorialState.class, null, "seenCache", null);
    }

    /** Also allows the state file to be written again, after a test deleted it. */
    public static void forgetTutorialSession() {
        forgetTutorialCache();
        write(TutorialState.class, null, "persistedThisSession", false);
    }

    private static Object read(Class<?> cls, Object owner, String name) {
        try {
            Field field = cls.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot read " + cls.getSimpleName() + "." + name, e);
        }
    }

    private static void write(Class<?> cls, Object owner, String name, Object value) {
        try {
            Field field = cls.getDeclaredField(name);
            field.setAccessible(true);
            field.set(owner, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot write " + cls.getSimpleName() + "." + name, e);
        }
    }
}
