package dev.nezo.burmaldaholic.core.mixin;

import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 1.20.1 keeps {@code ItemDisplay#setItemStack} package-private, so a display entity spawned from this mod
 * cannot be given its item directly. 1.21 opened it up; this accessor restores that for the ported call sites.
 */
@Mixin(Display.ItemDisplay.class)
public interface ItemDisplayAccessor {
	@Invoker("setItemStack")
	void burmaldaholic$setItemStack(ItemStack stack);
}
