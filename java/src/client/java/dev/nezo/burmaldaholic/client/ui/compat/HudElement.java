package dev.nezo.burmaldaholic.client.ui.compat;

/** One HUD layer: 26.x's {@code HudElement#extractRenderState}. */
@FunctionalInterface
public interface HudElement {
	void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta);
}
