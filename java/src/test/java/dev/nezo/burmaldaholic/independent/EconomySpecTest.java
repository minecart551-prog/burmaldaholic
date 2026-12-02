package dev.nezo.burmaldaholic.independent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nezo.burmaldaholic.core.economy.AccountId;
import dev.nezo.burmaldaholic.core.economy.Ledger;
import dev.nezo.burmaldaholic.core.text.Plural;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Plural helper incl. the actual RU strings, ledger atomicity and the balance cap (§3.1). */
class EconomySpecTest {
	private static final long MAX = 1_000_000_000L;
	private static final UUID A = new UUID(4, 1);
	private static final UUID B = new UUID(4, 2);

	private static JsonObject lang(String module, String code) throws Exception {
		Path root = Path.of(System.getProperty("burmaldaholic.projectDir", "."));
		return JsonParser.parseString(Files.readString(root.resolve("src/main/lang/" + module + "/" + code + ".json"))).getAsJsonObject();
	}

	@ParameterizedTest(name = "{0} {1}")
	@CsvSource({
		"1,фишка", "2,фишки", "4,фишки", "5,фишек", "11,фишек", "12,фишек", "14,фишек", "20,фишек", "21,фишка", "22,фишки",
		"25,фишек", "101,фишка", "111,фишек", "112,фишек", "1001,фишка", "0,фишек", "1000000,фишек",
	})
	void russianChipForms(long n, String word) throws Exception {
		JsonObject ru = lang("core", "ru_ru");
		String s = ru.get(Plural.key("unit.burmaldaholic.chip", n)).getAsString();
		assertEquals("%1$s " + word, s);
	}

	@Test
	void englishPluralsAreSingularOnlyForOne() throws Exception {
		JsonObject en = lang("core", "en_us");
		assertEquals("%1$s chip", en.get(Plural.key("unit.burmaldaholic.chip", 1)).getAsString());
		assertEquals("%1$s chips", en.get(Plural.key("unit.burmaldaholic.chip", 21)).getAsString(), "EN p21 is plural");
		assertEquals("%1$s chips", en.get(Plural.key("unit.burmaldaholic.chip", 0)).getAsString());
	}

	// ---- ledger --------------------------------------------------------------------------------

	@Test
	void batchIsAllOrNothing() {
		Ledger l = new Ledger();
		l.setBalance(A, 100, MAX);
		l.setBalance(B, 10, MAX);
		Ledger.Commit c = l.commit(List.of(new Ledger.Leg(AccountId.player(A), -50), new Ledger.Leg(AccountId.player(B), -20),
			new Ledger.Leg(AccountId.HOUSE, 70)), MAX, null);
		assertFalse(c.ok());
		assertEquals(100, l.balance(A), "A untouched when B cannot pay");
		assertEquals(10, l.balance(B));
	}

	@Test
	void balanceCapLosesTheExcess() {
		Ledger l = new Ledger();
		l.setBalance(A, MAX - 10, MAX);
		Ledger.Commit c = l.commit(List.of(new Ledger.Leg(AccountId.HOUSE, -100), new Ledger.Leg(AccountId.player(A), 100)), MAX, null);
		assertTrue(c.ok());
		assertEquals(MAX, l.balance(A));
		assertEquals(90, c.lostToCap());
		l.setBalance(B, MAX * 5, MAX);
		assertEquals(MAX, l.balance(B), "admin set is capped too");
		l.setBalance(B, -5, MAX);
		assertEquals(0, l.balance(B), "never negative");
	}

	/** Regression: a credit to a bankroll that no longer exists (charter broken) threw mid-commit after debiting the player. */
	@Test
	void creditToMissingBankrollFailsCleanly() {
		Ledger l = new Ledger();
		l.setBalance(A, 100, MAX);
		Ledger.Commit c = l.commit(List.of(new Ledger.Leg(AccountId.player(A), -40), new Ledger.Leg(AccountId.bankroll("multiplayer:charter/gone"), 40)),
			MAX, null);
		assertFalse(c.ok());
		assertEquals(100, l.balance(A), "player not debited");
	}

	@Test
	void bankrollCannotGoNegative() {
		Ledger l = new Ledger();
		l.openBankroll("b", A);
		l.setBalance(B, 0, MAX);
		Ledger.Commit c = l.commit(List.of(new Ledger.Leg(AccountId.bankroll("b"), -1), new Ledger.Leg(AccountId.player(B), 1)), MAX, null);
		assertFalse(c.ok());
		assertEquals(0, l.balance(B));
	}
}
