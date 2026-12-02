package dev.nezo.burmaldaholic.multiplayer;

import dev.nezo.burmaldaholic.Burmaldaholic;
import dev.nezo.burmaldaholic.multiplayer.logic.CasinoBook;
import dev.nezo.burmaldaholic.multiplayer.logic.CasinoStats;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import dev.nezo.burmaldaholic.core.nbt.SavedDataType;
import dev.nezo.burmaldaholic.core.nbt.Tags;

/**
 * World data {@code <world>/data/burmaldaholic/multiplayer.dat}: casinos, linked tables, statistics,
 * bankrolls waiting to be paid out and "charter removed" notices for offline owners. The bankroll chips
 * themselves live in core's ledger ({@code Economy.bankrolls()}).
 */
public final class MultiplayerData extends SavedData {
	public static final SavedDataType<MultiplayerData> TYPE = new SavedDataType<>(
		Burmaldaholic.id("multiplayer"), MultiplayerData::new, CompoundTag.CODEC.xmap(MultiplayerData::load, MultiplayerData::save), null);

	private final CasinoBook book = new CasinoBook();
	/** Owner → chips returned from a removed charter while they were offline (message on join). */
	private final Map<UUID, Long> notices = new HashMap<>();

	public static MultiplayerData get(MinecraftServer server) {
		return dev.nezo.burmaldaholic.core.nbt.DataStorage.get(server, TYPE);
	}

	public CasinoBook book() {
		return book;
	}

	public void addNotice(UUID owner, long amount) {
		notices.merge(owner, amount, Long::sum);
		setDirty();
	}

	/** Returns and forgets a pending notice (-1 = none). */
	public long takeNotice(UUID owner) {
		Long v = notices.remove(owner);
		if (v != null) {
			setDirty();
		}
		return v == null ? -1 : v;
	}

	// ---- persistence --------------------------------------------------------------------------

	private static CompoundTag tally(CasinoStats.Tally t) {
		CompoundTag tag = new CompoundTag();
		tag.putLong("handle", t.handle);
		tag.putLong("paid", t.paid);
		tag.putLong("rake", t.rake);
		tag.putLong("rounds", t.rounds);
		return tag;
	}

	private static CasinoStats.Tally tally(CompoundTag tag) {
		CasinoStats.Tally t = new CasinoStats.Tally();
		t.handle = Tags.longOr(tag, "handle", 0);
		t.paid = Tags.longOr(tag, "paid", 0);
		t.rake = Tags.longOr(tag, "rake", 0);
		t.rounds = Tags.longOr(tag, "rounds", 0);
		return t;
	}

	private CompoundTag save() {
		CompoundTag root = new CompoundTag();
		root.putInt("counter", book.counter());
		ListTag casinos = new ListTag();
		for (CasinoBook.Casino c : book.casinos()) {
			CompoundTag t = new CompoundTag();
			t.putString("id", c.id);
			t.putString("owner", c.owner.toString());
			t.putString("owner_name", c.ownerName);
			t.putString("dimension", c.dimension);
			t.putInt("x", c.x);
			t.putInt("y", c.y);
			t.putInt("z", c.z);
			t.putInt("radius", c.radius);
			t.putLong("created", c.created);
			t.putBoolean("broke", c.broke);
			t.putLong("day", c.stats.day());
			t.put("today", tally(c.stats.today()));
			t.put("total", tally(c.stats.total()));
			casinos.add(t);
		}
		root.put("casinos", casinos);
		CompoundTag tables = new CompoundTag();
		book.tables().forEach((key, r) -> {
			CompoundTag t = new CompoundTag();
			if (r.casinoId != null) {
				t.putString("casino", r.casinoId);
			}
			t.putString("owner", r.owner.toString());
			t.putString("game", r.game);
			t.putString("table", r.tableName);
			t.putString("desc", r.descriptionId);
			t.putBoolean("open", r.open);
			t.putLong("min", r.min);
			t.putLong("max", r.max);
			t.putBoolean("bots", r.bots);
			t.putBoolean("slots_buy", r.slotsBuy);
			t.putBoolean("slots_autoplay", r.slotsAutoplay);
			t.putLong("game_min", r.gameMin);
			tables.put(key, t);
		});
		root.put("tables", tables);
		CompoundTag closing = new CompoundTag();
		book.closing().forEach((id, owner) -> closing.putString(id, owner.toString()));
		root.put("closing", closing);
		CompoundTag notes = new CompoundTag();
		notices.forEach((id, amount) -> notes.putLong(id.toString(), amount));
		root.put("notices", notes);
		return root;
	}

	private static UUID uuid(String s) {
		try {
			return UUID.fromString(s);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static MultiplayerData load(CompoundTag root) {
		MultiplayerData data = new MultiplayerData();
		CasinoBook book = data.book;
		book.restoreCounter(Tags.intOr(root, "counter", 0));
		ListTag casinos = Tags.listOrEmpty(root, "casinos");
		for (int i = 0; i < casinos.size(); i++) {
			CompoundTag t = Tags.compoundOrEmpty(casinos, i);
			UUID owner = uuid(Tags.stringOr(t, "owner", ""));
			String id = Tags.stringOr(t, "id", "");
			if (owner == null || id.isEmpty()) {
				continue;
			}
			CasinoBook.Casino c = new CasinoBook.Casino(id, owner, Tags.stringOr(t, "owner_name", ""), Tags.stringOr(t, "dimension", "minecraft:overworld"),
				Tags.intOr(t, "x", 0), Tags.intOr(t, "y", 0), Tags.intOr(t, "z", 0), Tags.intOr(t, "radius", 24), Tags.longOr(t, "created", 0));
			c.broke = Tags.booleanOr(t, "broke", false);
			c.stats.load(Tags.longOr(t, "day", 0), tally(Tags.compoundOrEmpty(t, "today")), tally(Tags.compoundOrEmpty(t, "total")));
			book.restore(c);
		}
		CompoundTag tables = Tags.compoundOrEmpty(root, "tables");
		for (String key : tables.getAllKeys()) {
			CompoundTag t = Tags.compoundOrEmpty(tables, key);
			UUID owner = uuid(Tags.stringOr(t, "owner", ""));
			if (owner == null) {
				continue;
			}
			String casino = Tags.stringOr(t, "casino", "");
			CasinoBook.TableRecord r = new CasinoBook.TableRecord(casino.isEmpty() ? null : casino, owner,
				Tags.stringOr(t, "game", ""), Tags.stringOr(t, "table", ""), Tags.stringOr(t, "desc", ""));
			r.open = Tags.booleanOr(t, "open", true);
			r.min = Math.max(0, Tags.longOr(t, "min", 0));
			r.max = Math.max(0, Tags.longOr(t, "max", 0));
			r.bots = Tags.booleanOr(t, "bots", true);
			r.slotsBuy = Tags.booleanOr(t, "slots_buy", true);
			r.slotsAutoplay = Tags.booleanOr(t, "slots_autoplay", true);
			r.gameMin = Math.max(1, Tags.longOr(t, "game_min", 1));
			book.restore(key, r);
		}
		CompoundTag closing = Tags.compoundOrEmpty(root, "closing");
		for (String id : closing.getAllKeys()) {
			UUID owner = uuid(Tags.stringOr(closing, id, ""));
			if (owner != null) {
				book.closing().put(id, owner);
			}
		}
		CompoundTag notes = Tags.compoundOrEmpty(root, "notices");
		for (String id : notes.getAllKeys()) {
			UUID owner = uuid(id);
			if (owner != null) {
				data.notices.put(owner, Tags.longOr(notes, id, 0));
			}
		}
		return data;
	}

	/** 1.20.1 has no codec-driven save: encode through the codec the data type declares. */
	@Override
	public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag) {
		TYPE.save(this, tag);
		return tag;
	}
}
