package dev.nezo.burmaldaholic.core.mixin.client;

import com.mojang.blaze3d.platform.Window;
import dev.nezo.burmaldaholic.client.ui.FitScaled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The compact layout of the casino game screens ({@link FitScaled}): while such a screen works in a larger GUI than the
 * window's (it is drawn at {@code k / guiScale}), the GUI mouse position the screen receives — clicks, releases, drags,
 * scrolls, moves and the hover position of the render pass all read it — is divided by the same factor; a framed v2
 * screen's frame offset (ui-v2.md §3.7) is subtracted first.
 *
 * <p>26.x exposes the conversion as {@code MouseHandler#getScaledXPos/getScaledYPos(Window)}. 1.20.1 has no such
 * method: it computes {@code xpos * guiScaledWidth / screenWidth} inline and keeps the raw cursor position in
 * {@code xpos}/{@code ypos}, which {@code onPress}, {@code onScroll} and the move/drag dispatch all derive from. So
 * the raw cursor position {@code onMove} stores is rewritten into the equivalent raw coordinate of the fitted GUI,
 * which makes every downstream derivation — including {@code Screen.mouseX/mouseY} for hover — land on the drawn
 * widgets. The screen only ever reports a factor {@code != 1} while it is open and not grabbing the mouse, so the
 * mouse-look deltas that the raw fields also feed are unaffected.
 */
@Mixin(MouseHandler.class)
abstract class MouseHandlerFitMixin {
	@ModifyVariable(method = "onMove", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private double burmaldaholic$fitX(double x) {
		return burmaldaholic$fit(x, FitScaled.current(), FitScaled.currentOffsetX(), true);
	}

	@ModifyVariable(method = "onMove", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private double burmaldaholic$fitY(double y) {
		return burmaldaholic$fit(y, FitScaled.current(), FitScaled.currentOffsetY(), false);
	}

	/** Raw window px in, raw window px out: convert to GUI px, subtract the frame offset, divide by the factor. */
	private static double burmaldaholic$fit(double raw, float factor, float offset, boolean horizontal) {
		if (factor == 1f && offset == 0f) {
			return raw;
		}
		Window window = Minecraft.getInstance().getWindow();
		double guiSize = horizontal ? window.getGuiScaledWidth() : window.getGuiScaledHeight();
		double rawSize = horizontal ? window.getScreenWidth() : window.getScreenHeight();
		double gui = raw * guiSize / rawSize;
		return (gui - offset) / factor * rawSize / guiSize;
	}
}