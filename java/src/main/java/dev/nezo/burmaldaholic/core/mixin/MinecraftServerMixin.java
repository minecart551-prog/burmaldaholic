package dev.nezo.burmaldaholic.core.mixin;

import dev.nezo.burmaldaholic.core.mode.CasinoMode;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.progress.ChunkProgressListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Resolves the world's casino mode at the one start-up point 1.20.1 has between "the overworld (and its saved
 * data) exists" and "spawn chunks generate": the end of {@code createLevels}. {@code
 * ServerLifecycleEvents.SERVER_STARTING} fires earlier, while {@code server.overworld()} is still null (NPE), and
 * {@code SERVER_STARTED} later, after spawn chunks generated.
 */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
	@Inject(method = "createLevels", at = @At("TAIL"))
	private void burmaldaholic$bootstrapCasinoMode(ChunkProgressListener listener, CallbackInfo ci) {
		CasinoMode.bootstrap((MinecraftServer) (Object) this);
	}
}
