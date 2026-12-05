package dev.nezo.burmaldaholic.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import dev.nezo.burmaldaholic.core.config.sections.EconomyConfig;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** T-EC1: the v0.1 emerald / gold rate keys are dead (their rows are gone); the coin ↔ chip cage replaced them. */
class EconomyMigrationTest {
	private final ConfigBinder binder = new ConfigBinder(new com.google.gson.Gson());

	private EconomyConfig bind(String json, List<ConfigIssue> issues) {
		return binder.bind(new EconomyConfig(), JsonParser.parseString(json).getAsJsonObject(), "economy", issues);
	}

	@Test
	void v01RateKeysAreDroppedAndTheCoinRowsStay() {
		List<ConfigIssue> issues = new ArrayList<>();
		EconomyConfig c = bind("""
			{"maxBalance": 1000000000, "emeraldBuyRate": 8, "emeraldBuyRateGoldVip": 9, "emeraldSellRate": 10, "goldBuyRate": 3, "goldSellRate": 12}""", issues);
		assertEquals(List.of("stone_coin", "coal_coin", "emerald_coin"), List.copyOf(c.exchange.keySet()));
		assertEquals(1, c.exchange.get("stone_coin").toChips);
		assertEquals(10_000, c.exchange.get("emerald_coin").fromChips);
		assertEquals(List.of(), issues, "dead legacy keys are stripped, not reported unknown");
	}

	@Test
	void aPartialRowKeepsTheOtherFields() {
		List<ConfigIssue> issues = new ArrayList<>();
		EconomyConfig c = bind("{\"exchange\": {\"coal_coin\": {\"toChips\": 90}}}", issues);
		assertEquals(90, c.exchange.get("coal_coin").toChips);
		assertEquals(100, c.exchange.get("coal_coin").fromChips, "untouched fields keep their default");
		assertEquals(List.of(), issues);
	}
}
