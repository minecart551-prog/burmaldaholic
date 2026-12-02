package dev.nezo.burmaldaholic.core.mixin.client;

import dev.nezo.burmaldaholic.client.ui.v2.V2Chrome;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla toasts (advancements, recipes) wait while a v2 table screen is open (review DES 6: they covered the balance and
 * the layout at the moment of the result). Neither drawn nor updated: the queue is kept and a visible toast's time does
 * not run; they show when the screen closes. The kit shows its own notices on the felt ({@code V2Toast}).
 *
 * <p>Port note: 1.20.1 advances each toast's visible time inside {@link ToastComponent#render}, so cancelling that call
 * both hides them and freezes their time.
 */
@Mixin(ToastComponent.class)
public abstract class ToastManagerV2Mixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void burmaldaholic$hideDuringV2(GuiGraphics graphics, CallbackInfo ci) {
		if (minecraft.screen instanceof V2Chrome.Holder) ci.cancel();
	}
}
