package dev.nezo.burmaldaholic.client.render.compat;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

/**
 * Stand-in for 26.x's {@code net.minecraft.util.LightCoordsUtil}: packing and max of packed block/sky light. 1.20.1
 * spells the packing bit by bit in {@code LevelRenderer} and {@code LightTexture}.
 */
public final class LightCoordsUtil {
	private LightCoordsUtil() {}

	/** Packs a block light level and a sky light level into one lightmap coordinate. */
	public static int pack(int blockLight, int skyLight) {
		return (skyLight & 0xFFFF) << 20 | (blockLight & 0xFFFF) << 4;
	}

	/** The brighter of two packed lightmap coordinates. */
	public static int max(int a, int b) {
		int block = Math.max((a & 0xFFFF) >> 4, (b & 0xFFFF) >> 4);
		int sky = Math.max(a >>> 20, b >>> 20);
		return pack(block, sky);
	}

	/** The packed light at {@code pos}, as the chunk renderer would use it. */
	public static int getLightCoords(BlockAndTintGetter level, BlockPos pos) {
		return LevelRenderer.getLightColor(level, pos);
	}
}
