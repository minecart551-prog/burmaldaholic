package dev.nezo.burmaldaholic.core.data;

import dev.nezo.burmaldaholic.Burmaldaholic;
import dev.nezo.burmaldaholic.core.economy.Ledger;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import dev.nezo.burmaldaholic.core.nbt.SavedDataType;
import dev.nezo.burmaldaholic.core.nbt.Tags;
import org.jspecify.annotations.Nullable;

/**
 * Core world data ({@code <world>/data/burmaldaholic/core.dat}): chip ledger (balances, bankrolls),
 * the card-wallet index (which player last carried a wallet, and the last card of each player),
 * per-player records (streak, first-join, trade cap, soul-wager cooldown), placed-debris ledger and
 * the first-dragon-kill flag. Server thread only. Get with {@link #get(MinecraftServer)}.
 */
public final class CasinoWorldData extends SavedData {
	public static final SavedDataType<CasinoWorldData> TYPE = new SavedDataType<>(
		Burmaldaholic.id("core"), CasinoWorldData::new, CompoundTag.CODEC.xmap(CasinoWorldData::load, CasinoWorldData::save), null);

	private final Ledger ledger = new Ledger();
	private final Map<UUID, PlayerRecord> players = new HashMap<>();
	/** Wallet id -> the player who last carried the card (offline credits still reach a card). */
	private final Map<UUID, UUID> walletOwners = new HashMap<>();
	/** Player -> the card they carried last (the fallback while offline or between cards). */
	private final Map<UUID, UUID> lastWallets = new HashMap<>();
	/** dimension id -> FIFO of packed block positions of player-placed ancient debris. */
	private final Map<String, Deque<Long>> placedDebris = new HashMap<>();
	private final Map<String, Set<Long>> placedDebrisIndex = new HashMap<>();
	private boolean dragonKilled;
	/** Server ticks casino mode has been off in total (heart-penalty clock pauses, §2.1). */
	private long dormantTicks;

	public static CasinoWorldData get(MinecraftServer server) {
		return dev.nezo.burmaldaholic.core.nbt.DataStorage.get(server, TYPE);
	}

	public Ledger ledger() {
		return ledger;
	}

	/** The player a card wallet belongs to (null while unknown). */
	public @Nullable UUID walletOwner(UUID wallet) {
		return walletOwners.get(wallet);
	}

	/** The wallet of the last card this player carried (null if they never carried one). */
	public @Nullable UUID lastWallet(UUID player) {
		return lastWallets.get(player);
	}

	/** Records that {@code player} now carries {@code wallet} (a new card was bound). */
	public void noteWallet(UUID player, UUID wallet) {
		walletOwners.put(wallet, player);
		lastWallets.put(player, wallet);
		setDirty();
	}

	/**
	 * Moves a pre-card per-player balance (an older world) into the wallet now bound to the player, so
	 * existing chips land on their first card instead of an account nothing can reach.
	 */
	public void moveLegacyBalance(UUID player, UUID wallet) {
		Long legacy = ledger.balances().remove(player);
		if (legacy != null && legacy > 0) {
			ledger.balances().merge(wallet, legacy, Long::sum);
			setDirty();
		}
	}

	/** The card of this wallet is gone: its chips go with it. */
	public void destroyWallet(UUID wallet) {
		ledger.balances().remove(wallet);
		walletOwners.remove(wallet);
		lastWallets.values().removeIf(wallet::equals);
		setDirty();
	}

	public PlayerRecord player(UUID id) {
		return players.computeIfAbsent(id, k -> new PlayerRecord());
	}

	public long dormantTicks() {
		return dormantTicks;
	}

	public void addDormantTicks(long ticks) {
		dormantTicks += Math.max(0, ticks);
		setDirty();
	}

	/** Players with queued offline results / advancements (tests, admin). */
	public java.util.Collection<UUID> playerIds() {
		return java.util.List.copyOf(players.keySet());
	}

	public boolean dragonKilled() {
		return dragonKilled;
	}

	public void setDragonKilled() {
		dragonKilled = true;
		setDirty();
	}

	/** Records a player-placed ancient debris block; FIFO-capped at {@code cap}. */
	public void addPlacedDebris(String dimension, BlockPos pos, int cap) {
		if (cap <= 0) {
			return;
		}
		Deque<Long> queue = placedDebris.computeIfAbsent(dimension, k -> new ArrayDeque<>());
		Set<Long> index = placedDebrisIndex.computeIfAbsent(dimension, k -> new HashSet<>());
		long packed = pos.asLong();
		if (index.add(packed)) {
			queue.addLast(packed);
		}
		while (queue.size() > cap) {
			index.remove(queue.removeFirst());
		}
		setDirty();
	}

	/** True (and forgets it) if the position was player-placed debris. */
	public boolean consumePlacedDebris(String dimension, BlockPos pos) {
		Set<Long> index = placedDebrisIndex.get(dimension);
		long packed = pos.asLong();
		if (index == null || !index.remove(packed)) {
			return false;
		}
		placedDebris.get(dimension).remove(packed);
		setDirty();
		return true;
	}

	private CompoundTag save() {
		CompoundTag root = new CompoundTag();
		CompoundTag balances = new CompoundTag();
		ledger.balances().forEach((id, bal) -> balances.putLong(id.toString(), bal));
		root.put("balances", balances);
		CompoundTag bankrolls = new CompoundTag();
		ledger.bankrollMap().forEach((id, b) -> {
			var info = ledger.bankroll(id).orElseThrow();
			CompoundTag t = new CompoundTag();
			t.putString("owner", info.owner().toString());
			t.putLong("balance", info.balance());
			t.putLong("reserved", info.reserved());
			bankrolls.put(id, t);
		});
		root.put("bankrolls", bankrolls);
		CompoundTag closed = new CompoundTag();
		ledger.tombstones().forEach((id, t) -> {
			CompoundTag c = new CompoundTag();
			c.putString("owner", t.owner().toString());
			c.putLong("touched", t.touched());
			closed.put(id, c);
		});
		root.put("bankrolls_closed", closed);
		CompoundTag playerTag = new CompoundTag();
		players.forEach((id, r) -> playerTag.put(id.toString(), r.save()));
		root.put("players", playerTag);
		CompoundTag debris = new CompoundTag();
		placedDebris.forEach((dim, q) -> debris.put(dim, new LongArrayTag(q.stream().mapToLong(Long::longValue).toArray())));
		root.put("placed_debris", debris);
		CompoundTag wallets = new CompoundTag();
		walletOwners.forEach((wallet, owner) -> wallets.putString(wallet.toString(), owner.toString()));
		root.put("wallets", wallets);
		CompoundTag lastWalletsTag = new CompoundTag();
		lastWallets.forEach((player, wallet) -> lastWalletsTag.putString(player.toString(), wallet.toString()));
		root.put("last_wallets", lastWalletsTag);
		root.putBoolean("dragon_killed", dragonKilled);
		root.putLong("dormant_ticks", dormantTicks);
		return root;
	}

	private static CasinoWorldData load(CompoundTag root) {
		CasinoWorldData data = new CasinoWorldData();
		CompoundTag balances = Tags.compoundOrEmpty(root, "balances");
		for (String key : balances.getAllKeys()) {
			parse(key).ifPresent(id -> data.ledger.balances().put(id, Math.max(0, Tags.longOr(balances, key, 0))));
		}
		CompoundTag bankrolls = Tags.compoundOrEmpty(root, "bankrolls");
		for (String key : bankrolls.getAllKeys()) {
			CompoundTag t = Tags.compoundOrEmpty(bankrolls, key);
			parse(Tags.stringOr(t, "owner", "")).ifPresent(owner ->
				data.ledger.loadBankroll(key, owner, Tags.longOr(t, "balance", 0), Tags.longOr(t, "reserved", 0)));
		}
		CompoundTag closed = Tags.compoundOrEmpty(root, "bankrolls_closed");
		for (String key : closed.getAllKeys()) {
			CompoundTag t = Tags.compoundOrEmpty(closed, key);
			parse(Tags.stringOr(t, "owner", "")).ifPresent(owner -> data.ledger.loadTombstone(key, owner, Tags.longOr(t, "touched", 0)));
		}
		CompoundTag playerTag = Tags.compoundOrEmpty(root, "players");
		for (String key : playerTag.getAllKeys()) {
			parse(key).ifPresent(id -> data.players.put(id, PlayerRecord.load(Tags.compoundOrEmpty(playerTag, key))));
		}
		CompoundTag debris = Tags.compoundOrEmpty(root, "placed_debris");
		for (String dim : debris.getAllKeys()) {
			for (long packed : java.util.Objects.requireNonNullElse(debris.getLongArray(dim), new long[0])) {
				data.placedDebris.computeIfAbsent(dim, k -> new ArrayDeque<>()).addLast(packed);
				data.placedDebrisIndex.computeIfAbsent(dim, k -> new HashSet<>()).add(packed);
			}
		}
		CompoundTag wallets = Tags.compoundOrEmpty(root, "wallets");
		for (String key : wallets.getAllKeys()) {
			parse(key).ifPresent(wallet -> parse(Tags.stringOr(wallets, key, "")).ifPresent(owner -> data.walletOwners.put(wallet, owner)));
		}
		CompoundTag lastWalletsTag = Tags.compoundOrEmpty(root, "last_wallets");
		for (String key : lastWalletsTag.getAllKeys()) {
			parse(key).ifPresent(player -> parse(Tags.stringOr(lastWalletsTag, key, "")).ifPresent(wallet -> data.lastWallets.put(player, wallet)));
		}
		data.dragonKilled = Tags.booleanOr(root, "dragon_killed", false);
		data.dormantTicks = Tags.longOr(root, "dormant_ticks", 0);
		return data;
	}

	private static java.util.Optional<UUID> parse(String s) {
		try {
			return java.util.Optional.of(UUID.fromString(s));
		} catch (IllegalArgumentException e) {
			return java.util.Optional.empty();
		}
	}

	/** 1.20.1 has no codec-driven save: encode through the codec the data type declares. */
	@Override
	public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag) {
		TYPE.save(this, tag);
		return tag;
	}
}
