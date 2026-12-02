package dev.nezo.burmaldaholic.client.render;

import dev.nezo.burmaldaholic.Burmaldaholic;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * Render layers of the casino blocks. 26.x reads them from each model's {@code render_type}; 1.20.1 has no such field
 * and puts every block on the solid layer, where a transparent texel is drawn as opaque black — the machine fronts and
 * glass panels came out black holes. The layer is per block here, so everything of the mod is {@code cutout} (identical
 * to solid for opaque art) and the cashier booths, whose upper model is translucent glass, are {@code translucent}.
 */
public final class BlockLayers {
	private BlockLayers() {}

	public static void register() {
		for (Block block : BuiltInRegistries.BLOCK) {
			var id = BuiltInRegistries.BLOCK.getKey(block);
			if (!Burmaldaholic.MOD_ID.equals(id.getNamespace())) continue;
			String path = id.getPath();
			boolean glass = path.equals("cashier") || path.equals("nether_cashier");
			BlockRenderLayerMap.INSTANCE.putBlock(block, glass ? RenderType.translucent() : RenderType.cutout());
		}
	}
}
