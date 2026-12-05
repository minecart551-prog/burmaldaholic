package dev.nezo.burmaldaholic.core.mixin;

import dev.nezo.burmaldaholic.core.chips.CardWallets;
import dev.nezo.burmaldaholic.core.chips.WalletCard;
import dev.nezo.burmaldaholic.core.data.CasinoWorldData;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A dropped Casino Card that is destroyed (lava, fire, explosion, cactus, the void, despawn) takes its
 * wallet with it: chips live on the card, so burning the card burns the chips. Unloading a chunk or a
 * dimension change is not destruction, and a picked-up card leaves an empty stack behind (the chips
 * travelled into the inventory), so both are skipped.
 */
@Mixin(Entity.class)
abstract class EntityMixin {
	@Inject(method = "remove", at = @At("HEAD"))
	private void burmaldaholic$destroyCardWallet(Entity.RemovalReason reason, CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (!(self instanceof ItemEntity item) || !(item.level() instanceof ServerLevel level)) {
			return;
		}
		if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK || reason == Entity.RemovalReason.UNLOADED_WITH_PLAYER
				|| reason == Entity.RemovalReason.CHANGED_DIMENSION) {
			return;
		}
		ItemStack stack = item.getItem();
		if (stack.isEmpty() || !(stack.getItem() instanceof WalletCard)) {
			return;
		}
		UUID wallet = CardWallets.wallet(stack);
		if (wallet != null) {
			CasinoWorldData.get(level.getServer()).destroyWallet(wallet);
		}
	}
}
