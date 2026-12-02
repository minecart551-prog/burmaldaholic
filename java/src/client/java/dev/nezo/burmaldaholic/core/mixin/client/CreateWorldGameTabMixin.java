package dev.nezo.burmaldaholic.core.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import dev.nezo.burmaldaholic.client.CasinoModeCreationState;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds "Casino Mode: ON/OFF" to the Create World "Game" tab directly below "Difficulty" (GAME_DESIGN.md
 * §2.1). The value lives in the screen's {@code WorldCreationUiState} ({@link CasinoModeCreationState},
 * default OFF) and is saved with the new world in {@code data/burmaldaholic/mode.dat}
 * ({@code CreateWorldScreenMixin} -> {@code CasinoMode}). It is not a game rule.
 *
 * <p>1.20.1's {@code GameTab} constructor builds two row helpers: {@code rowHelper} belongs to the tab's
 * {@code layout} and receives the nested "name" grid, Game Mode ({@code addChild} ordinal 3), Difficulty
 * (ordinal 4) and Allow Commands; {@code rowHelper2} is the nested grid that holds the name box. The
 * button is added to the Difficulty row helper right after Difficulty, so it sits directly below it in
 * the tab's own grid. Both helpers are live at that point, so they are told apart by whose grid is the
 * tab layout. If a future version reshuffles the constructor the injection is skipped rather than
 * failing the screen.
 */
@Mixin(CreateWorldScreen.GameTab.class)
abstract class CreateWorldGameTabMixin {
	@Unique
	private static final String KEY = "gui.burmaldaholic.core.create_world.casino_mode";

	@Unique
	private boolean burmaldaholic$added;

	@Inject(method = "<init>", require = 0, at = @At(value = "INVOKE", ordinal = 4, shift = At.Shift.AFTER,
		target = "Lnet/minecraft/client/gui/layouts/GridLayout$RowHelper;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;Lnet/minecraft/client/gui/layouts/LayoutSettings;)Lnet/minecraft/client/gui/layouts/LayoutElement;"))
	private void burmaldaholic$addBelowDifficulty(CreateWorldScreen screen, CallbackInfo ci,
			@Local(ordinal = 0) GridLayout.RowHelper helper, @Local(ordinal = 1) GridLayout.RowHelper nested,
			@Local LayoutSettings buttonSettings) {
		// The tab's own row helper is the one whose grid is the tab layout.
		GridLayout layout = ((GridLayoutTabAccessor) (Object) this).burmaldaholic$layout();
		burmaldaholic$add(screen, helper.getGrid() == layout ? helper : nested, buttonSettings);
	}

	@Unique
	private void burmaldaholic$add(CreateWorldScreen screen, GridLayout.RowHelper helper, LayoutSettings settings) {
		if (burmaldaholic$added) {
			return;
		}
		burmaldaholic$added = true;
		CasinoModeCreationState state = (CasinoModeCreationState) screen.getUiState();
		CycleButton<Boolean> button = CycleButton.booleanBuilder(
				Component.translatable(KEY, Component.translatable("gui.burmaldaholic.common.on")),
				Component.translatable(KEY, Component.translatable("gui.burmaldaholic.common.off")))
			.withInitialValue(state.burmaldaholic$casinoMode())
			.displayOnlyValue()
			.withTooltip(value -> Tooltip.create(Component.translatable(KEY + ".tooltip")))
			// Same size as Game Mode / Difficulty / Allow Commands (210x20).
			.create(0, 0, 210, 20, Component.translatable("gui.burmaldaholic.core.setup.casino_mode"),
				(b, value) -> state.burmaldaholic$setCasinoMode(value));
		helper.addChild(button, settings);
	}
}