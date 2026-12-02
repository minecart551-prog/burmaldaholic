package dev.nezo.burmaldaholic.bots.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nezo.burmaldaholic.bots.client.BotTagVisibility;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides a bot's {@code [BOT]} nameplate while it sits at a table with an in-world board (the board's seat plates are the
 * one name system there)
 * (docs/architecture/ui-v2.md §7.4; {@link BotTagVisibility} decides). Replaces the former global TEXT_DISPLAY renderer
 * override: the vanilla renderer (and any other mod's mixins on it) stays in place, every other text display is untouched.
 * 1.20.1 has no render-state extract pass, so the whole inner render is cancelled for a hidden plate.
 */
@Mixin(DisplayRenderer.TextDisplayRenderer.class)
public abstract class TextDisplayRendererMixin {
	@Inject(method = "renderInner", at = @At("HEAD"), cancellable = true)
	private void burmaldaholic$hideBotTagAtBoard(Display.TextDisplay entity, Display.TextDisplay.TextRenderState state,
			PoseStack pose, MultiBufferSource buffers, int light, float partialTicks, CallbackInfo ci) {
		if (BotTagVisibility.hidden(entity)) ci.cancel();
	}
}
