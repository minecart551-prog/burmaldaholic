package dev.nezo.burmaldaholic.client.anim;

import dev.nezo.burmaldaholic.core.anim.TimelineSeed;

/**
 * Frame-rate independent time sources for the client animation runtime (docs/architecture/animation.md §2.1).
 *
 * <ul>
 *   <li><b>Shared time</b>: the smoothed server level time of {@link SmoothClock} (SY-SPEC §1), so the screen, the BER
 *       and other viewers agree and time packets never make it jump ({@link #sharedMs}). Pauses with the game.</li>
 *   <li><b>Local time</b>: wall-clock milliseconds ({@link #localMs}) for decoration that respects
 *       {@code anim.speed} and skip.</li>
 * </ul>
 */
public final class AnimClock {
	private AnimClock() {}

	/** The test level time every client clock reads ({@link SmoothClock.Test#frozenLevelMs}), else NaN. */
	public static double testLevelMs() {
		return SmoothClock.Test.frozenLevelMs();
	}

	/** True while a test froze the clock. */
	public static boolean frozen() {
		return !Double.isNaN(testLevelMs());
	}

	/** Milliseconds since beat 0 of {@code seed} at the current frame; 0 when no level is loaded. */
	public static double sharedMs(TimelineSeed seed, float partialTick) {
		if (!frozen() && !SmoothClock.started() && net.minecraft.client.Minecraft.getInstance().level == null) return 0;
		double ms = levelMs(partialTick);
		long tick = (long) Math.floor(ms / 50.0);
		return seed.elapsedMs(tick, (float) ((ms - tick * 50.0) / 50.0));
	}

	/** The shared level time in ms ({@link SmoothClock#nowMs}); the partial tick matters only before the first sync. */
	public static double levelMs(float partialTick) {
		return SmoothClock.nowMs(partialTick);
	}

	/**
	 * The frame's partial tick. 1.20.1 has no delta tracker to read it from, so the frame's delta time is used (it only
	 * matters before the first level-time sync, see {@link #levelMs}).
	 */
	public static float partialTick() {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		return mc == null ? 0f : Math.min(1f, mc.getFrameTime());
	}

	/**
	 * Wall-clock milliseconds for local-time beats: {@link SmoothClock#wallMs} (the same monotonic nano clock as
	 * {@code Util.getMillis()} in production; a test {@link SmoothClock.Test#source} drives it).
	 */
	public static long localMs() {
		return (long) Math.floor(SmoothClock.wallMs());
	}
}
