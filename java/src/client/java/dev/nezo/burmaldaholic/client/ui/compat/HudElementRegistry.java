package dev.nezo.burmaldaholic.client.ui.compat;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * 26.x's ordered HUD element registry. 1.20.1's {@code HudRenderCallback} has one insertion point (after the vanilla
 * HUD) and no ordering, so the elements registered here keep their registration order and are all drawn there; the
 * before/after anchors only decide that order among this mod's own elements.
 */
public final class HudElementRegistry {
	private HudElementRegistry() {}

	private record Entry(ResourceLocation id, HudElement element, boolean before) {}

	private static final List<Entry> ELEMENTS = new ArrayList<>();
	private static boolean installed;

	private static void install() {
		if (installed) {
			return;
		}
		installed = true;
		HudRenderCallback.EVENT.register(HudElementRegistry::render);
	}

	private static void render(GuiGraphics graphics, float partialTick) {
		GuiGraphicsExtractor g = GuiGraphicsExtractor.of(graphics);
		DeltaTracker delta = DeltaTracker.of(partialTick);
		for (Entry entry : ELEMENTS) {
			entry.element().extractRenderState(g, delta);
		}
	}

	/** Adds {@code element} after the anchored vanilla layer (appended to this mod's HUD order). */
	public static void attachElementAfter(Object anchor, ResourceLocation id, HudElement element) {
		install();
		ELEMENTS.add(new Entry(id, element, false));
	}

	/** Adds {@code element} before the anchored vanilla layer (prepended to this mod's HUD order). */
	public static void attachElementBefore(Object anchor, ResourceLocation id, HudElement element) {
		install();
		ELEMENTS.add(0, new Entry(id, element, true));
	}

	/** Appends {@code element} at the very end of this mod's HUD order (26.x's {@code HudElementRegistry#addLast}). */
	public static void addLast(ResourceLocation id, HudElement element) {
		install();
		removeElement(id);
		ELEMENTS.add(new Entry(id, element, false));
	}

	/** Replaces (or adds) the element registered under {@code id}. */
	public static void replaceElement(ResourceLocation id, HudElement element) {
		install();
		for (int i = 0; i < ELEMENTS.size(); i++) {
			if (ELEMENTS.get(i).id().equals(id)) {
				ELEMENTS.set(i, new Entry(id, element, ELEMENTS.get(i).before()));
				return;
			}
		}
		ELEMENTS.add(new Entry(id, element, false));
	}

	public static void removeElement(ResourceLocation id) {
		ELEMENTS.removeIf(entry -> entry.id().equals(id));
	}
}
