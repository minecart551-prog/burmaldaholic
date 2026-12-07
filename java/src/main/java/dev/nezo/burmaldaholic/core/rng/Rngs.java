package dev.nezo.burmaldaholic.core.rng;

import dev.nezo.burmaldaholic.Burmaldaholic;
import java.util.ServiceConfigurationError;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

/**
 * Creates {@link RandomGenerator}s without assuming that every JVM ships the LXM algorithms.
 *
 * <p>{@code RandomGenerator.of("L64X128MixRandom")} resolves its provider through {@link java.util.ServiceLoader}
 * and throws {@link IllegalArgumentException} when the implementation is not visible to the current class loader
 * (reported in the field on Java 17 with Fabric's Knot loader). OddsService uses this class at class-init, so a
 * failed lookup used to crash the whole mod. Every factory here falls back to {@link java.util.SplittableRandom},
 * a concrete JDK class that never needs a provider lookup; it is lower quality but always present.
 */
public final class Rngs {
	/** Preferred algorithm: long period, good statistical quality. */
	private static final String PREFERRED = "L64X128MixRandom";
	private static volatile boolean warned;

	private Rngs() {}

	/** Fresh non-deterministic generator (or the best fallback the runtime offers). */
	public static RandomGenerator fresh() {
		try {
			return RandomGenerator.of(PREFERRED);
		} catch (IllegalArgumentException | ServiceConfigurationError e) {
			fallback();
			return new java.util.SplittableRandom();
		}
	}

	/** Deterministic generator for {@code debug.fixedSeed} and seeded bot streams. */
	public static RandomGenerator seeded(long seed) {
		try {
			return RandomGeneratorFactory.<RandomGenerator>of(PREFERRED).create(seed);
		} catch (IllegalArgumentException | ServiceConfigurationError e) {
			fallback();
			return new java.util.SplittableRandom(seed);
		}
	}

	private static void fallback() {
		if (!warned) {
			warned = true;
			Burmaldaholic.LOGGER.warn("Random generator {} is not available in this JVM; using SplittableRandom instead", PREFERRED);
		}
	}
}
