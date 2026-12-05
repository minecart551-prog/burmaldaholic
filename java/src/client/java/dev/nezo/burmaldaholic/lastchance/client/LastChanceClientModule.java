package dev.nezo.burmaldaholic.lastchance.client;

import dev.nezo.burmaldaholic.client.module.CasinoClientModule;
import dev.nezo.burmaldaholic.client.module.ClientModuleContext;

/**
 * Client half of Last Chance. The coin flip is off for this build (see {@code LastChance#COIN_FLIP_ON_DEATH}):
 * nothing is registered, so no overlay is drawn and the server sends no flip payload to show.
 */
public final class LastChanceClientModule implements CasinoClientModule {
	@Override
	public String id() {
		return "lastchance";
	}

	@Override
	public void registerClient(ClientModuleContext ctx) {
	}

	/** Client game-test hook: the coin-flip frame shown now, or null (lane J-L3). */
	public static dev.nezo.burmaldaholic.lastchance.logic.CoinFlipTimeline.Frame flipFrame() {
		return CoinFlipOverlay.active() ? CoinFlipOverlay.frameNow() : null;
	}
}
