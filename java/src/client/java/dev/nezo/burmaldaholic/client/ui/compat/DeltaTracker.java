package dev.nezo.burmaldaholic.client.ui.compat;

import net.minecraft.client.Minecraft;

/**
 * 26.x passes a delta tracker to HUD elements; 1.20.1's {@code HudRenderCallback} passes the frame's partial tick as a
 * float. This holds that value for the ported {@code extractRenderState(GuiGraphicsExtractor, DeltaTracker)} signatures.
 */
public final class DeltaTracker {
	public static final DeltaTracker ZERO = new DeltaTracker(1f);

	private final float partialTick;

	public DeltaTracker(float partialTick) {
		this.partialTick = partialTick;
	}

	public static DeltaTracker of(float partialTick) {
		return new DeltaTracker(partialTick);
	}

	/** The frame's partial tick, as 1.20.1's HUD callback hands it over. */
	public float getGameTimeDeltaPartialTick(boolean ignorePause) {
		return partialTick;
	}

	public float getGameTimeDeltaTicks() {
		return 1f;
	}

	public float getRealtimeDeltaTicks() {
		return Minecraft.getInstance().getDeltaFrameTime();
	}
}
