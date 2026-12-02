package dev.nezo.burmaldaholic.vip;

import dev.nezo.burmaldaholic.Burmaldaholic;
import dev.nezo.burmaldaholic.vip.logic.CashbackRules;
import dev.nezo.burmaldaholic.vip.logic.ContractRules;
import dev.nezo.burmaldaholic.vip.logic.VipRules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import dev.nezo.burmaldaholic.core.nbt.SavedDataType;
import dev.nezo.burmaldaholic.core.nbt.Tags;

/**
 * VIP world data ({@code <world>/data/burmaldaholic/vip.dat}): per player lifetime wagered, the
 * highest tier already announced, today's cashback ledger and today's contracts. Works for offline
 * players (keyed by UUID). Server thread only.
 */
public final class VipData extends SavedData {
	public static final SavedDataType<VipData> TYPE = new SavedDataType<>(
		Burmaldaholic.id("vip"), VipData::new, CompoundTag.CODEC.xmap(VipData::load, VipData::save), null);

	/** Mutable per-player VIP record. */
	public static final class Record {
		/** Lifetime chips wagered W (never decreases). */
		public long wagered;
		/** Highest tier granted/announced (tiers are never lost): the floor of the effective tier. */
		public int tier;
		public CashbackRules.DayLedger ledger;
		public ContractRules.State contracts;
		/** Biggest single net win (payout − bet) of a settled round, and its game id (Wallet row). */
		public long biggestWin;
		public String biggestWinGame = "";
	}

	/** Record field: VIP threshold curve the record was saved under (absent = v0.1.x, 2 = v0.2.0 retune). */
	static final String THRESHOLDS_KEY = "thresholds_v";
	static final int THRESHOLDS_VERSION = 2;

	private final Map<UUID, Record> players = new HashMap<>();

	public static VipData get(MinecraftServer server) {
		return dev.nezo.burmaldaholic.core.nbt.DataStorage.get(server, TYPE);
	}

	public Record player(UUID id) {
		return players.computeIfAbsent(id, k -> new Record());
	}

	public Record peek(UUID id) {
		return players.get(id);
	}

	private CompoundTag save() {
		CompoundTag root = new CompoundTag();
		CompoundTag tag = new CompoundTag();
		players.forEach((id, r) -> tag.put(id.toString(), saveRecord(r)));
		root.put("players", tag);
		return root;
	}

	private static CompoundTag saveRecord(Record r) {
		CompoundTag t = new CompoundTag();
		t.putLong("wagered", r.wagered);
		t.putInt("tier", r.tier);
		t.putInt(THRESHOLDS_KEY, THRESHOLDS_VERSION);
		if (r.biggestWin > 0) {
			t.putLong("biggest_win", r.biggestWin);
			t.putString("biggest_win_game", r.biggestWinGame);
		}
		if (r.ledger != null) {
			CompoundTag l = new CompoundTag();
			l.putLong("day", r.ledger.day());
			l.putLong("staked", r.ledger.staked());
			l.putLong("returned", r.ledger.returned());
			l.putDouble("theo", r.ledger.theo());
			t.put("ledger", l);
		}
		if (r.contracts != null) {
			CompoundTag c = new CompoundTag();
			c.putLong("day", r.contracts.day);
			ListTag list = new ListTag();
			for (ContractRules.Contract k : r.contracts.list) {
				CompoundTag e = new CompoundTag();
				e.putString("id", k.id);
				e.putLong("target", k.target);
				e.putLong("reward", k.reward);
				e.putLong("progress", k.progress);
				e.putBoolean("done", k.done);
				e.putBoolean("rerolled", k.rerolled);
				list.add(e);
			}
			c.put("list", list);
			t.put("contracts", c);
		}
		return t;
	}

	private static VipData load(CompoundTag root) {
		VipData data = new VipData();
		CompoundTag tag = Tags.compoundOrEmpty(root, "players");
		for (String key : tag.getAllKeys()) {
			UUID id;
			try {
				id = UUID.fromString(key);
			} catch (IllegalArgumentException e) {
				continue;
			}
			data.players.put(id, loadRecord(Tags.compoundOrEmpty(tag, key)));
		}
		return data;
	}

	private static Record loadRecord(CompoundTag t) {
		Record r = new Record();
		r.wagered = Math.max(0, Tags.longOr(t, "wagered", 0));
		r.tier = Math.max(0, Math.min(5, Tags.intOr(t, "tier", 0)));
		if (Tags.intOr(t, THRESHOLDS_KEY, 1) < THRESHOLDS_VERSION) {
			// saved before the v0.2.0 VIP retune: floor the kept tier by the old thresholds, so nobody is demoted
			r.tier = Math.max(r.tier, VipRules.tierFor(r.wagered, VipRules.LEGACY_THRESHOLDS));
		}
		r.biggestWin = Math.max(0, Tags.longOr(t, "biggest_win", 0));
		r.biggestWinGame = Tags.stringOr(t, "biggest_win_game", "");
		if (t.contains("ledger")) {
			CompoundTag l = Tags.compoundOrEmpty(t, "ledger");
			r.ledger = new CashbackRules.DayLedger(Tags.longOr(l, "day", 0), Tags.longOr(l, "staked", 0), Tags.longOr(l, "returned", 0),
				Math.max(0, Tags.doubleOr(l, "theo", 0)));
		}
		if (t.contains("contracts")) {
			CompoundTag c = Tags.compoundOrEmpty(t, "contracts");
			List<ContractRules.Contract> list = new ArrayList<>();
			ListTag entries = Tags.listOrEmpty(c, "list");
			for (int i = 0; i < entries.size(); i++) {
				CompoundTag e = Tags.compoundOrEmpty(entries, i);
				String id = Tags.stringOr(e, "id", "");
				if (!ContractRules.isId(id)) {
					continue;
				}
				list.add(new ContractRules.Contract(id, Math.max(1, Tags.longOr(e, "target", 1)), Math.max(0, Tags.longOr(e, "reward", 0)),
					Math.max(0, Tags.longOr(e, "progress", 0)), Tags.booleanOr(e, "done", false), Tags.booleanOr(e, "rerolled", false)));
			}
			r.contracts = new ContractRules.State(Tags.longOr(c, "day", -1), list);
		}
		return r;
	}

	/** 1.20.1 has no codec-driven save: encode through the codec the data type declares. */
	@Override
	public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag) {
		TYPE.save(this, tag);
		return tag;
	}
}
