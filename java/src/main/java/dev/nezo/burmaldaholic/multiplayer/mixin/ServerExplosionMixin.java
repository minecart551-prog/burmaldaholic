package dev.nezo.burmaldaholic.multiplayer.mixin;

import dev.nezo.burmaldaholic.multiplayer.Ownership;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * §18.2: explosions don't destroy charters and linked tables of live casinos
 * ({@code ownership.explosionProof}).
 *
 * <p>26.x splits explosions into {@code ServerExplosion} and exposes the computed block list from
 * {@code calculateExplodedPositions}. 1.20.1 has a single {@link Explosion} that keeps the blocks it
 * will break in {@code toBlow} until {@code finalizeExplosion} applies them, so the protection filters
 * that list instead — same effect, same point in the pipeline (nothing has been removed yet).
 */
@Mixin(Explosion.class)
abstract class ServerExplosionMixin {
	@Shadow
	@Final
	private Level level;

	@Shadow
	private ObjectArrayList<BlockPos> toBlow;

	@Inject(method = "finalizeExplosion", at = @At("HEAD"))
	private void burmaldaholic$protectCasinos(boolean spawnParticles, CallbackInfo ci) {
		if (!(level instanceof ServerLevel serverLevel) || toBlow.isEmpty()) {
			return;
		}
		toBlow.removeIf(pos -> Ownership.isExplosionProof(serverLevel, pos) || burmaldaholic$houseProof(serverLevel, pos));
	}

	/** MT: house games (CB-G hook) are explosion-proof as a whole — any part resolves to the main block. */
	@org.spongepowered.asm.mixin.Unique
	private boolean burmaldaholic$houseProof(ServerLevel serverLevel, BlockPos pos) {
		var state = serverLevel.getBlockState(pos);
		return state.getBlock() instanceof dev.nezo.burmaldaholic.core.table.CasinoTableBlock
			&& dev.nezo.burmaldaholic.core.table.parts.TableProtection.get().explosionProof(serverLevel,
				dev.nezo.burmaldaholic.core.table.parts.TableParts.mainPos(pos, state));
	}
}
