package dev.nezo.burmaldaholic.core.economy;

import dev.nezo.burmaldaholic.Burmaldaholic;
import dev.nezo.burmaldaholic.core.chips.CardWallets;
import dev.nezo.burmaldaholic.core.config.CasinoConfig;
import dev.nezo.burmaldaholic.core.data.CasinoWorldData;
import dev.nezo.burmaldaholic.core.events.CasinoEvents;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Default {@link Economy}: a {@link Ledger} stored in {@link CasinoWorldData}, keyed by <b>card
 * wallet</b> instead of player (GAME_DESIGN §3.3). Chips live on the Casino Cards a player carries
 * ({@link CardWallets}), so a card that is dropped, stolen, stored or destroyed takes its chips along.
 *
 * <ul>
 *   <li>A player's balance is the sum of the wallets of every card in their inventory; a bet is taken
 *       from the selected card first, then the others (one ledger commit, still all-or-nothing).</li>
 *   <li>Credits go to the selected card; while a player is offline (or carries no card) they go to the
 *       last card they carried, so winnings and bankroll returns are never lost. A player who never
 *       carried a card keeps the pre-card per-player balance, which a newly bound card picks up.</li>
 *   <li>A wallet whose card is destroyed is deleted with it ({@code EntityMixin}).</li>
 * </ul>
 */
public final class LedgerEconomy implements Economy {
	private final List<CreditHook> hooks = new CopyOnWriteArrayList<>();

	private static Ledger ledger(MinecraftServer server) {
		Ledger l = CasinoWorldData.get(server).ledger();
		l.setNow(server.overworld() == null ? 0 : server.overworld().getGameTime());
		return l;
	}

	private static long maxBalance() {
		return CasinoConfig.economy().maxBalance;
	}

	// ---- card wallets ---------------------------------------------------------------------------

	/** Wallets of the cards the player carries (binds any fresh card first), selected card first. */
	private static List<UUID> wallets(ServerPlayer player) {
		CardWallets.ensureAll(player);
		return CardWallets.held(player);
	}

	/** Wallets a player can be paid into / charged from while they may be offline. */
	private static List<UUID> wallets(MinecraftServer server, UUID playerId) {
		ServerPlayer online = server.getPlayerList().getPlayer(playerId);
		if (online != null) {
			return wallets(online);
		}
		UUID last = CasinoWorldData.get(server).lastWallet(playerId);
		return last == null ? List.of() : List.of(last);
	}

	/** The card credits go to: the selected card, else the last card the player carried. */
	private static @Nullable UUID creditTarget(MinecraftServer server, UUID playerId) {
		ServerPlayer online = server.getPlayerList().getPlayer(playerId);
		if (online != null) {
			CardWallets.ensureAll(online);
			UUID primary = CardWallets.primary(online);
			if (primary != null) {
				return primary;
			}
		}
		return CasinoWorldData.get(server).lastWallet(playerId);
	}

	/** A ledger account id that is itself a card wallet (not a player). */
	private static boolean isWallet(MinecraftServer server, UUID id) {
		return CasinoWorldData.get(server).walletOwner(id) != null;
	}

	// ---- balance --------------------------------------------------------------------------------

	@Override
	public long balance(ServerPlayer player) {
		long total = 0;
		for (UUID wallet : wallets(player)) {
			total += ledger(player.level().getServer()).balance(wallet);
		}
		return total;
	}

	@Override
	public long balance(MinecraftServer server, UUID playerId) {
		ServerPlayer online = server.getPlayerList().getPlayer(playerId);
		if (online != null) {
			return balance(online);
		}
		UUID last = CasinoWorldData.get(server).lastWallet(playerId);
		return last == null ? ledger(server).balance(playerId) : ledger(server).balance(last);
	}

	// ---- money moves ----------------------------------------------------------------------------

	@Override
	public boolean tryWithdraw(ServerPlayer player, long amount, Transaction reason) {
		requireNonNegative(amount);
		if (amount == 0) {
			return true;
		}
		return transfer(player.level().getServer(), AccountId.player(player.getUUID()), AccountId.HOUSE, amount, reason).ok();
	}

	@Override
	public long deposit(ServerPlayer player, long amount, Transaction reason) {
		return deposit(player.level().getServer(), player.getUUID(), amount, reason);
	}

	@Override
	public long deposit(MinecraftServer server, UUID playerId, long amount, Transaction reason) {
		requireNonNegative(amount);
		UUID target = creditTarget(server, playerId);
		if (target == null) {
			Burmaldaholic.LOGGER.warn("{} chips for {} ({}) had no card to go to", amount, playerId, reason.detail());
			return 0;
		}
		long before = ledger(server).balance(target);
		transfer(server, AccountId.HOUSE, AccountId.player(target), amount, reason);
		return ledger(server).balance(target) - before;
	}

	@Override
	public void setBalance(MinecraftServer server, UUID playerId, long amount, Transaction reason) {
		Ledger ledger = ledger(server);
		UUID target = creditTarget(server, playerId);
		UUID account = target == null ? playerId : target;
		long before = ledger.balance(account);
		ledger.setBalance(account, amount, maxBalance());
		CasinoWorldData.get(server).setDirty();
		fireChanged(server, playerId, before, ledger.balance(account), reason);
	}

	@Override
	public Batch batch(MinecraftServer server) {
		return new LedgerBatch(server);
	}

	@Override
	public Bankrolls bankrolls(MinecraftServer server) {
		return new Bankrolls() {
			@Override
			public BankrollInfo open(String id, UUID owner) {
				CasinoWorldData.get(server).setDirty();
				return ledger(server).openBankroll(id, owner);
			}

			@Override
			public Optional<BankrollInfo> get(String id) {
				return ledger(server).bankroll(id);
			}

			@Override
			public boolean reserve(String id, long amount) {
				requireNonNegative(amount);
				boolean ok = ledger(server).reserve(id, amount);
				CasinoWorldData.get(server).setDirty();
				return ok;
			}

			@Override
			public void release(String id, long amount) {
				ledger(server).release(id, amount);
				CasinoWorldData.get(server).setDirty();
			}

			@Override
			public long close(String id) {
				CasinoWorldData.get(server).setDirty();
				return ledger(server).closeBankroll(id);
			}

			@Override
			public Optional<UUID> closedOwner(String id) {
				return ledger(server).closedOwner(id);
			}
		};
	}

	@Override
	public void addCreditHook(CreditHook hook) {
		hooks.add(hook);
	}

	private final class LedgerBatch implements Batch {
		private final MinecraftServer server;
		private final List<Ledger.Leg> legs = new ArrayList<>();
		private boolean committed;

		LedgerBatch(MinecraftServer server) {
			this.server = server;
		}

		@Override
		public Batch debit(AccountId account, long amount) {
			requireNonNegative(amount);
			legs.add(new Ledger.Leg(account, -amount));
			return this;
		}

		@Override
		public Batch credit(AccountId account, long amount) {
			requireNonNegative(amount);
			legs.add(new Ledger.Leg(account, amount));
			return this;
		}

		@Override
		public TxResult commit(Transaction reason) {
			if (committed) {
				throw new IllegalStateException("batch already committed");
			}
			committed = true;
			CasinoWorldData data = CasinoWorldData.get(server);
			Ledger ledger = ledger(server);
			// Player legs become legs on the wallets of their cards; legs that already name a wallet
			// (an offline payout, an admin set) stay as they are.
			Map<UUID, UUID> legOwners = new LinkedHashMap<>();
			List<Ledger.Leg> expanded = new ArrayList<>(legs.size());
			for (Ledger.Leg leg : legs) {
				AccountId account = leg.account();
				if (!(account instanceof AccountId.Player p) || isWallet(server, p.id())) {
					expanded.add(leg);
					continue;
				}
				if (leg.delta() < 0) {
					long left = -leg.delta();
					for (UUID wallet : wallets(server, p.id())) {
						long take = Math.min(left, ledger.balance(wallet));
						if (take > 0) {
							expanded.add(new Ledger.Leg(AccountId.player(wallet), -take));
							legOwners.put(wallet, p.id());
							left -= take;
						}
						if (left == 0) {
							break;
						}
					}
					if (left > 0) {
						return TxResult.insufficient(p);
					}
				} else if (leg.delta() > 0) {
					UUID target = creditTarget(server, p.id());
					if (target == null) {
						expanded.add(leg); // no card yet: the pre-card balance, picked up by the next card
					} else {
						expanded.add(new Ledger.Leg(AccountId.player(target), leg.delta()));
						legOwners.put(target, p.id());
					}
				}
			}
			Ledger.Commit result = ledger.commit(expanded, maxBalance(), entry -> {
				long amount = entry.getValue();
				UUID owner = ownerOf(entry.getKey(), data, legOwners);
				if (!reason.kind().garnishable() || owner == null) {
					return amount;
				}
				for (CreditHook hook : hooks) {
					amount = Math.max(0, Math.min(amount, hook.beforeCredit(server, owner, amount, reason)));
				}
				return amount;
			}, owner -> {
				UUID target = creditTarget(server, owner);
				return target == null ? owner : target;
			});
			if (!result.ok()) {
				return TxResult.insufficient(playerOf(result.failed(), data, legOwners));
			}
			data.setDirty();
			result.lateReturns().forEach((id, amount) -> {
				UUID owner = data.ledger().tombstones().get(id).owner();
				Burmaldaholic.LOGGER.info("Closed bankroll {}: {} chips ({}) went to its owner {}", id, amount, reason.detail(), owner);
				ServerPlayer online = server.getPlayerList().getPlayer(owner);
				if (online != null) {
					online.sendSystemMessage(Component.translatable("msg.burmaldaholic.core.bankroll_late_return",
						dev.nezo.burmaldaholic.core.text.Texts.chips(amount)));
				}
			});
			Map<UUID, long[]> changes = new LinkedHashMap<>();
			for (Map.Entry<AccountId, Long> e : result.before().entrySet()) {
				UUID owner = ownerOf(e.getKey(), data, legOwners);
				if (owner == null) {
					continue;
				}
				long[] change = changes.computeIfAbsent(owner, k -> new long[2]);
				change[0] += e.getValue();
				change[1] += result.applied().getOrDefault(e.getKey(), 0L);
			}
			changes.forEach((owner, change) -> fireChanged(server, owner, change[0], change[0] + change[1], reason));
			if (result.lostToCap() > 0) {
				for (Map.Entry<AccountId, Long> e : result.applied().entrySet()) {
					UUID owner = ownerOf(e.getKey(), data, legOwners);
					if (owner == null) {
						continue;
					}
					ServerPlayer online = server.getPlayerList().getPlayer(owner);
					if (online != null && targetBalance(data, owner, online) >= maxBalance()) {
						online.sendSystemMessage(Component.translatable("msg.burmaldaholic.core.balance_capped"));
					}
				}
			}
			return TxResult.success(result.lostToCap());
		}

		private long targetBalance(CasinoWorldData data, UUID owner, ServerPlayer online) {
			UUID wallet = creditTarget(server, owner);
			return data.ledger().balance(wallet == null ? owner : wallet);
		}

		/** The player behind a ledger account (null for the house and bankrolls). */
		private @Nullable UUID ownerOf(AccountId account, CasinoWorldData data, Map<UUID, UUID> legOwners) {
			if (!(account instanceof AccountId.Player p)) {
				return null;
			}
			UUID owner = legOwners.get(p.id());
			if (owner != null) {
				return owner;
			}
			owner = data.walletOwner(p.id());
			return owner != null ? owner : p.id();
		}

		private AccountId playerOf(AccountId failed, CasinoWorldData data, Map<UUID, UUID> legOwners) {
			if (failed == null) {
				return AccountId.HOUSE;
			}
			UUID owner = ownerOf(failed, data, legOwners);
			return owner == null ? failed : AccountId.player(owner);
		}
	}

	private static void fireChanged(MinecraftServer server, UUID playerId, long before, long after, Transaction reason) {
		if (before == after) {
			return;
		}
		ServerPlayer player = server.getPlayerList().getPlayer(playerId);
		if (player != null) {
			CasinoEvents.BALANCE_CHANGED.invoker().onBalanceChanged(player, before, after, reason);
		}
	}

	private static void requireNonNegative(long amount) {
		if (amount < 0) {
			throw new IllegalArgumentException("amount must be >= 0: " + amount);
		}
	}
}
