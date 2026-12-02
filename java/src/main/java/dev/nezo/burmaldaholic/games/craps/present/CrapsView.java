package dev.nezo.burmaldaholic.games.craps.present;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import dev.nezo.burmaldaholic.core.nbt.Tags;

/**
 * What the craps v2 screen knows, read once per state packet from the table's client state
 * ({@code CrapsTableBlockEntity#writeClientState}) — the input of the pure {@link CrapsFlow} (ui-v2.md §5.1).
 *
 * @param seated        the viewer has a seat
 * @param seatFree      a seat is free (the viewer could sit)
 * @param balance       the viewer's chips
 * @param min           table minimum (flat bets)
 * @param max           table maximum (≤ 0 = none)
 * @param enabled       craps enabled in the config
 * @param point         point now (0 = OFF)
 * @param youShoot      the viewer holds the dice
 * @param canRoll       the server would accept {@code roll} now
 * @param needLine      the shooter has no line bet on the come-out
 * @param window        multi-player betting window open
 * @param windowSeconds seconds left of the window (-1 = none)
 * @param rollSeconds   seconds until the auto roll (-1 = none)
 * @param shooter       the shooter's name ("" = nobody)
 * @param canUndo       chips put down since the last roll exist
 * @param allowed       flat bet kinds the server accepts now ({@code pass}, {@code dont_pass}, {@code come}, {@code dont_come}, {@code field})
 * @param bets          every bet on the layout (others' with id -1)
 * @param rolling       the throw is still being shown (client presentation)
 * @param seats         players seated
 * @param settling      the roll is still being settled on the felt (chips, stick; client presentation): Roll waits (D5)
 */
public record CrapsView(boolean seated, boolean seatFree, long balance, long min, long max, boolean enabled, int point, boolean youShoot,
		boolean canRoll, boolean needLine, boolean window, long windowSeconds, long rollSeconds, String shooter, boolean canUndo,
		List<String> allowed, List<BetPub> bets, boolean rolling, int seats, boolean settling) {
	public static final String[] KINDS = {"pass", "dont_pass", "come", "dont_come", "field"};

	public CrapsView {
		allowed = List.copyOf(allowed);
		bets = List.copyOf(bets);
		settling |= rolling;
	}

	/** This view with other bets on the layout (the screen shows the bets as they were while the throw is shown). */
	public CrapsView withBets(List<BetPub> other) {
		return new CrapsView(seated, seatFree, balance, min, max, enabled, point, youShoot, canRoll, needLine, window, windowSeconds, rollSeconds, shooter,
			canUndo, allowed, other, rolling, seats, settling);
	}

	/** This view with another point (the screen shows the point before the throw while the dice fly: no spoiler). */
	public CrapsView withPoint(int p) {
		return new CrapsView(seated, seatFree, balance, min, max, enabled, p, youShoot, canRoll, needLine, window, windowSeconds, rollSeconds, shooter,
			canUndo, allowed, bets, rolling, seats, settling);
	}

	/** A view without the settling beat (the felt and Roll share the throw gate). */
	public CrapsView(boolean seated, boolean seatFree, long balance, long min, long max, boolean enabled, int point, boolean youShoot, boolean canRoll,
			boolean needLine, boolean window, long windowSeconds, long rollSeconds, String shooter, boolean canUndo, List<String> allowed, List<BetPub> bets,
			boolean rolling, int seats) {
		this(seated, seatFree, balance, min, max, enabled, point, youShoot, canRoll, needLine, window, windowSeconds, rollSeconds, shooter, canUndo, allowed,
			bets, rolling, seats, rolling);
	}

	/**
	 * One bet on the layout.
	 *
	 * @param id     the bet id (the viewer's own bets only, else -1)
	 * @param point  the come / don't come point (0 = on its own area)
	 * @param unit   odds unit (own bets with a point)
	 * @param room   odds that can still be added (own bets)
	 * @param off    come odds are off on the come-out
	 */
	public record BetPub(int id, String kind, long flat, long odds, int point, boolean mine, int unit, long oddsMax, long room, boolean off) {
		public long staked() {
			return flat + odds;
		}
	}

	public boolean allowed(String kind) {
		return allowed.contains(kind);
	}

	public boolean comeOut() {
		return point == 0;
	}

	/** Chips the viewer has on the layout (flat + odds). */
	public long myTotal() {
		long t = 0;
		for (BetPub b : bets) {
			if (b.mine()) t += b.staked();
		}
		return t;
	}

	public List<BetPub> mine() {
		List<BetPub> out = new ArrayList<>();
		for (BetPub b : bets) {
			if (b.mine()) out.add(b);
		}
		return out;
	}

	/** Own bets that can take more odds now. */
	public List<BetPub> oddsTargets() {
		List<BetPub> out = new ArrayList<>();
		for (BetPub b : bets) {
			if (b.mine() && b.room() > 0 && !"field".equals(b.kind())) out.add(b);
		}
		return out;
	}

	/**
	 * Reads the client state. {@code windowSeconds} / {@code rollSeconds} are computed by the caller from the synced
	 * timers (they tick down between packets); {@code rolling} is the screen's own presentation state.
	 */
	public static CrapsView read(CompoundTag s, long windowSeconds, long rollSeconds, boolean rolling) {
		return read(s, windowSeconds, rollSeconds, rolling, rolling);
	}

	/** {@link #read(CompoundTag, long, long, boolean)} with the settling beat (Roll waits for the stick and idle, D5). */
	public static CrapsView read(CompoundTag s, long windowSeconds, long rollSeconds, boolean rolling, boolean settling) {
		List<String> allowed = new ArrayList<>();
		CompoundTag a = Tags.compoundOrEmpty(s, "allowed");
		for (String k : KINDS) {
			if (Tags.booleanOr(a, k, false)) allowed.add(k);
		}
		List<BetPub> bets = new ArrayList<>();
		ListTag list = Tags.listOrEmpty(s, "bets");
		for (int i = 0; i < list.size(); i++) {
			CompoundTag t = Tags.compoundOrEmpty(list, i);
			bets.add(new BetPub(Tags.intOr(t, "id", -1), Tags.stringOr(t, "kind", ""), Tags.longOr(t, "flat", 0), Tags.longOr(t, "odds", 0), Tags.intOr(t, "point", 0),
				Tags.booleanOr(t, "mine", false), Tags.intOr(t, "unit", 1), Tags.longOr(t, "odds_max", 0), Tags.longOr(t, "room", 0), Tags.booleanOr(t, "off", false)));
		}
		int seated = Tags.listOrEmpty(s, "seats").size();
		boolean window = Tags.booleanOr(s, "window", false);
		return new CrapsView(Tags.intOr(s, "seat", -1) >= 0, seated < Tags.intOr(s, "seat_count", 0), Tags.longOr(s, "balance", 0), Tags.longOr(s, "min", 1),
			Tags.longOr(s, "max", 0), Tags.booleanOr(s, "enabled", true), Tags.intOr(s, "point", 0), Tags.booleanOr(s, "you_shoot", false),
			Tags.booleanOr(s, "can_roll", false), Tags.booleanOr(s, "need_line", false), window, window ? windowSeconds : -1, rollSeconds,
			Tags.stringOr(s, "shooter", ""), Tags.booleanOr(s, "can_undo", false), allowed, bets, rolling, seated, settling);
	}
}
