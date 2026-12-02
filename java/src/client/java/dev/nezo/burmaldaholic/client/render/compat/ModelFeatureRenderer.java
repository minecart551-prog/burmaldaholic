package dev.nezo.burmaldaholic.client.render.compat;

/** Stand-in for 26.x's {@code net.minecraft.client.renderer.feature.ModelFeatureRenderer}: only its crumbling
 * overlay type appears in the ported extract signatures, and 1.20.1 has no crumbling overlay to hand over. */
public final class ModelFeatureRenderer {
	/** Placeholder for a block's crumbling overlay (never produced on 1.20.1; the parameter is always null). */
	public static final class CrumblingOverlay {
		private CrumblingOverlay() {}
	}

	private ModelFeatureRenderer() {}
}
