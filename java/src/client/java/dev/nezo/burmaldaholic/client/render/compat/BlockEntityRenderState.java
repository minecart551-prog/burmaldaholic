package dev.nezo.burmaldaholic.client.render.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * 1.20.1 has no block-entity render states: {@code BlockEntityRenderer#render} is handed the entity itself every
 * frame. This stands in for the 26.x {@code net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState}
 * so the ported renderers keep their extract/submit split, with the two fields the extracted states read.
 */
public class BlockEntityRenderState {
	/** Position of the block entity being drawn this frame. */
	public BlockPos blockPos = BlockPos.ZERO;
	/** Packed light of the block entity being drawn this frame. */
	public int lightCoords = 0xF000F0;

	/** 26.x fills the base fields during extraction; on 1.20.1 {@code render} sets them right after. */
	public static void extractBase(BlockEntity be, BlockEntityRenderState state, @Nullable Object crumbling) {
		state.blockPos = be.getBlockPos();
	}
}
