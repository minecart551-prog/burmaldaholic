package dev.nezo.burmaldaholic.client.hud;

import dev.nezo.burmaldaholic.Burmaldaholic;
import dev.nezo.burmaldaholic.client.ClientCasinoState;
import dev.nezo.burmaldaholic.client.CoreClientModule;
import dev.nezo.burmaldaholic.client.fx.CasinoPalette;
import dev.nezo.burmaldaholic.client.fx.FxSettings;
import dev.nezo.burmaldaholic.client.fx.FxSounds;
import dev.nezo.burmaldaholic.client.ui.CasinoUi;
import dev.nezo.burmaldaholic.client.ui.StyledToast;
import dev.nezo.burmaldaholic.client.ui.UiSprites;
import dev.nezo.burmaldaholic.core.config.CasinoConfig;
import dev.nezo.burmaldaholic.core.config.sections.CoreConfig;
import dev.nezo.burmaldaholic.core.mixin.client.BossHealthOverlayAccessor;
import dev.nezo.burmaldaholic.core.network.PlayerStatusPayload;
import dev.nezo.burmaldaholic.core.service.VipTiers;
import dev.nezo.burmaldaholic.core.text.Numbers;
import dev.nezo.burmaldaholic.core.text.Texts;
import dev.nezo.burmaldaholic.core.ui.BalanceTicker;
import dev.nezo.burmaldaholic.core.ui.DeltaFloaters;
import dev.nezo.burmaldaholic.core.ui.HudPlacement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import dev.nezo.burmaldaholic.client.ui.compat.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.nezo.burmaldaholic.client.ui.compat.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * The casino HUD (UI.md §1, global.md §4.1.1, docs/design/visual/extras.md §9; lane J-L2 task J6): the <b>chip
 * counter</b> pill ({@code core/hud/chip_counter}, golden during Golden Hour) with the animated chip icon and the
 * balance ticker, <b>floating delta pills</b> right of it, then the rows of every segment (streak with the animated
 * flame / cloud, VIP, loan with the bell that swings in default, Golden Hour with the turning sun). No panel: the pill
 * and outlined text sit on the world (the mockup {@code extras_hud.png}). Hidden when casino mode is off, with F1;
 * dimmed while chat is open. Extension point: {@link #register} (via {@code ClientModuleContext#hudSegment}).
 *
 * <p>Outcome fidelity (F6): the counter follows {@link ClientCasinoState#shownBalance()}, which a presentation holds
 * until its reveal ({@link ClientCasinoState#holdBalanceDelta}); the ticker always ends on the shown balance.
 *
 * <p>Placement ({@link HudPlacement}): never over a vanilla element at any GUI scale — below the boss bars when the
 * block would cross them, below the status effects in the top-right corner, above the hotbar and status bars at the
 * bottom. Cost: segments are evaluated once per client tick (their lines, the block size and the placement are
 * cached); a frame only draws, with no allocation of its own.
 */
public final class CasinoHud {
	private record Registered(ResourceLocation id, int order, HudSegment segment) {}

	private static final List<Registered> SEGMENTS = new CopyOnWriteArrayList<>();
	private static final int LINE = 10;
	/** Pseudo-sprites: glyph icons drawn from the E1 font (U+E176 bell, U+E175 sun). */
	static final ResourceLocation GLYPH_BELL = Burmaldaholic.id("hud_glyph/bell");
	static final ResourceLocation GLYPH_SUN = Burmaldaholic.id("hud_glyph/sun");
	private static final ResourceLocation BALANCE_ID = Burmaldaholic.id("balance");
	/**
	 * The E1 glyph sheet (animation.md §6: U+E175 sun, U+E176 bell; 16² cells, solid silhouettes), blitted and tinted
	 * directly — drawn as text the sun came out as the font's missing-glyph box.
	 */
	private static final ResourceLocation GLYPH_SHEET = Burmaldaholic.id("textures/font/core/glyph_e1.png");

	private static final BalanceTicker TICKER = new BalanceTicker();
	private static final DeltaFloaters FLOATERS = new DeltaFloaters();
	private static long seenDelta = Long.MIN_VALUE;
	private static long tickFrom;
	private static long tickEvery;
	private static int ticksLeft;
	private static boolean sawStatus;
	// per-tick cache (segments, sizes, placement inputs) and per-value caches of the drawn strings
	private static final List<HudLine> LINES = new ArrayList<>();
	private static final Consumer<HudLine> SINK = LINES::add;
	private static long linesTick = Long.MIN_VALUE;
	private static int linesW;
	private static int bossBars;
	private static int bossNameW;
	private static int effectRows;
	private static long shownCached = Long.MIN_VALUE;
	private static String shownText = "";
	private static final long[] DELTA_AMOUNT = new long[DeltaFloaters.MAX];
	private static final String[] DELTA_TEXT = new String[DeltaFloaters.MAX];

	private CasinoHud() {}

	public static void register(ResourceLocation id, int order, HudSegment segment) {
		SEGMENTS.removeIf(r -> r.id.equals(id));
		SEGMENTS.add(new Registered(id, order, segment));
		SEGMENTS.sort(Comparator.comparingInt(Registered::order));
	}

	public static void init() {
		// The on-screen HUD (chip counter, delta pills, streak / VIP / contract / loan rows) is not drawn: no
		// element is attached to the HUD registry, so nothing of it reaches the screen. Segments may still
		// register; they are simply never rendered.
		register(BALANCE_ID, 0, (ctx, out) -> {}); // drawn as the chip counter; kept so others can order around it
		register(Burmaldaholic.id("streak_vip"), 100, CasinoHud::streakAndVip);
		register(Burmaldaholic.id("golden_hour"), 300, CasinoHud::goldenHour);
		// J6 holdBalanceDelta: presentations (fx payload holdMs, the slot screen) keep the balance delta until the reveal
		dev.nezo.burmaldaholic.client.fx.ClientFx.balanceHold = ClientCasinoState::holdBalanceDelta;
	}

	// ---- core segments ------------------------------------------------------------------------

	private static void streakAndVip(HudContext ctx, java.util.function.Consumer<HudLine> out) {
		PlayerStatusPayload s = ctx.status();
		Component vip = dev.nezo.burmaldaholic.client.ui.compat.Colors.rgb(VipTiers.name(s.vipTier()), CasinoPalette.VIP[VipTiers.clamp(s.vipTier())]);
		if (s.streak() == 0) {
			out.accept(new HudLine(null, vip, null, CasinoPalette.BONE, false));
			return;
		}
		boolean lucky = s.streak() > 0;
		int n = Math.abs(s.streak());
		// |S| ≥ 7: the flame / cloud animates (3 frames at 8 fps); flashes off or reduce motion: static
		int frame = n >= 7 && FxSettings.flashes() && !FxSettings.reduceMotion() ? (int) (Util.getMillis() / 125 % 3) : 0;
		Component text = Component.translatable(lucky ? "hud.burmaldaholic.streak.lucky" : "hud.burmaldaholic.streak.unlucky", Texts.number(n));
		out.accept(new HudLine(null, text, vip, lucky ? CasinoPalette.BONUS : CasinoPalette.COOL, n >= 10,
			lucky ? UiSprites.flame(frame) : UiSprites.cloud(frame)));
	}

	private static void goldenHour(HudContext ctx, java.util.function.Consumer<HudLine> out) {
		long ticks = ctx.status().goldenHourTicks();
		if (ticks > 0) {
			int color = ticks <= 600 ? CasinoPalette.CHIP_RED_LIGHT : CasinoPalette.GOLD;
			out.accept(new HudLine(null, Component.translatable("hud.burmaldaholic.golden_hour", Texts.raw(Numbers.minutesSeconds(ticks))), null, color,
				false, GLYPH_SUN));
		}
	}

	// ---- state --------------------------------------------------------------------------------

	/** Feeds the ticker / floaters / loan toast from the synced state (every frame; cheap). */
	private static void update(Minecraft mc, PlayerStatusPayload s, long now) {
		boolean reduced = FxSettings.reduceMotion();
		long shown = ClientCasinoState.shownBalance();
		long before = TICKER.target();
		boolean first = !sawStatus;
		TICKER.retarget(shown, now, reduced || first);
		if (!first && shown != before && mc.screen == null && Math.abs(shown - before) >= 100) {
			// chip_count ticks: at most 6 per tween, volume 0.25 (global.md §4.1.1)
			int dur = BalanceTicker.durationMs(shown - before);
			ticksLeft = 6;
			tickFrom = now;
			tickEvery = Math.max(40, dur / 6);
		}
		if (ticksLeft > 0 && now - tickFrom >= (6 - ticksLeft) * tickEvery) {
			ticksLeft--;
			FxSounds.play("chip_count", 0.25f, 1f + 0.05f * (6 - ticksLeft));
		}
		long stamp = ClientCasinoState.deltaStamp();
		if (stamp != seenDelta) {
			if (!first && seenDelta != Long.MIN_VALUE) FLOATERS.add(ClientCasinoState.lastDelta(), now);
			seenDelta = stamp;
		}
		sawStatus = true;
	}

	/** Forget the per-session animation state (disconnect). */
	public static void reset() {
		sawStatus = false;
		seenDelta = Long.MIN_VALUE;
		FLOATERS.clear();
		ticksLeft = 0;
		LINES.clear();
		linesTick = Long.MIN_VALUE;
	}

	/** Once per client tick: the segments' lines, their width, and what the placement has to avoid. */
	private static void refresh(Minecraft mc, PlayerStatusPayload status, float partialTick) {
		long tick = ClientCasinoState.clientTicks();
		if (tick == linesTick) return;
		linesTick = tick;
		LINES.clear();
		HudContext ctx = new HudContext(mc, status, tick, partialTick);
		for (Registered r : SEGMENTS) {
			try {
				r.segment.addLines(ctx, SINK);
			} catch (RuntimeException e) {
				Burmaldaholic.LOGGER.error("HUD segment {} failed", r.id, e);
				SEGMENTS.remove(r);
			}
		}
		linesW = 0;
		for (HudLine l : LINES) linesW = Math.max(linesW, lineWidth(mc.font, l));
		bossBars = 0;
		bossNameW = 0;
		for (LerpingBossEvent e : ((BossHealthOverlayAccessor) mc.gui.getBossOverlay()).burmaldaholic$events().values()) {
			bossBars++;
			bossNameW = Math.max(bossNameW, mc.font.width(e.getName()));
		}
		boolean good = false;
		boolean bad = false;
		if (mc.screen == null || !(mc.screen instanceof net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen)) {
			for (MobEffectInstance e : mc.player.getActiveEffects()) {
				if (!e.showIcon()) continue;
				if (e.getEffect().isBeneficial()) good = true;
				else bad = true;
			}
		}
		effectRows = bad ? 2 : good ? 1 : 0;
	}

	// ---- rendering ----------------------------------------------------------------------------

	/**
	 * A casino screen (table, machine, cashier, menu…) is open: it shows the balance itself, and the HUD drawn under its
	 * panel only peeked out around the edges (top-left pill and streak lines). The HUD keeps ticking, it is just not drawn.
	 */
	public static boolean casinoScreenOpen(Minecraft mc) {
		net.minecraft.client.gui.screens.Screen s = mc.screen;
		return s != null && !(s instanceof ChatScreen) && s.getClass().getName().startsWith("dev.nezo.burmaldaholic.");
	}

	private static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !CoreClientModule.casinoEnabled() || !ClientCasinoState.hasStatus()) {
			if (mc.player == null) reset();
			return;
		}
		PlayerStatusPayload status = ClientCasinoState.status();
		long now = Util.getMillis();
		update(mc, status, now);
		if (mc.options.hideGui || casinoScreenOpen(mc)) {
			return;
		}
		CoreConfig.Hud hud = CasinoConfig.core().hud;
		if (!hud.enabled) {
			return;
		}
		refresh(mc, status, delta.getGameTimeDeltaPartialTick(false));
		List<HudLine> lines = LINES;
		Font font = mc.font;
		boolean dim = mc.screen instanceof ChatScreen;
		int alpha = dim ? 0x80 : 0xFF;
		boolean golden = status.goldenHourTicks() > 0;
		boolean reduced = FxSettings.reduceMotion();

		// chip counter geometry
		long shown = TICKER.value(now);
		if (shown != shownCached) {
			shownCached = shown;
			shownText = Numbers.format(shown);
		}
		String number = shownText;
		int counterW = font.width(number) + 26;
		int counterH = 16;
		int blockW = Math.max(counterW, linesW);
		int blockH = counterH + 2 + lines.size() * LINE;
		CoreConfig.HudPosition pos = hud.position;
		boolean right = pos.right();
		int gw = graphics.guiWidth();
		int gh = graphics.guiHeight();
		int x = right ? gw - blockW - HudPlacement.MARGIN : HudPlacement.MARGIN;
		// delta pills sit beside the counter: keep them in the placement's width
		int reach = blockW + 60;
		int y = pos.bottom() ? HudPlacement.bottom(right ? x - 60 : x, reach, blockH, gw, gh)
			: HudPlacement.top(right ? x - 60 : x, reach, gw, gh, bossBars, bossNameW, right, effectRows);
		int cx = right ? x + blockW - counterW : x;
		int tint = alpha << 24 | 0xFFFFFF;
		if (!CasinoUi.sprite(graphics, golden ? UiSprites.CHIP_COUNTER_GOLDEN : UiSprites.CHIP_COUNTER, cx, y, counterW, counterH, tint)) {
			graphics.fill(cx, y, cx + counterW, y + counterH, (alpha * 7 / 10) << 24 | 0x140822);
			graphics.outline(cx, y, counterW, counterH, golden ? CasinoPalette.GOLD : CasinoPalette.FRAME);
		}
		CasinoUi.chipIcon(graphics, cx + 3, y + 2);
		int dir = TICKER.direction(now);
		int base = CasinoPalette.GOLD;
		int numColor = dir == 0 ? base : CasinoUi.mix(base, dir > 0 ? CasinoPalette.BONUS : CasinoPalette.CHIP_RED_LIGHT, TICKER.tint(now));
		graphics.text(font, number, cx + 18, y + 4, withAlpha(numColor, alpha), true);

		// floating delta pills beside the counter (they rise and fade; newest at the counter row)
		int n = Math.min(DeltaFloaters.MAX, FLOATERS.size(now));
		for (int i = 0; i < n; i++) {
			long d = FLOATERS.amount(i);
			if (DELTA_TEXT[i] == null || DELTA_AMOUNT[i] != d) {
				DELTA_AMOUNT[i] = d;
				DELTA_TEXT[i] = (d > 0 ? "+" : "−") + Numbers.format(Math.abs(d)); // literal-ok: signed number
			}
			String label = DELTA_TEXT[i];
			int pw = font.width(label) + 6;
			int px = right ? cx - 2 - pw : cx + counterW + 2;
			int py = y + 3 + FLOATERS.yOffset(i, now, reduced);
			int a = Math.round(FLOATERS.alpha(i, now) * alpha);
			if (a < 8) continue;
			if (!CasinoUi.sprite(graphics, d > 0 ? UiSprites.DELTA_UP : UiSprites.DELTA_DOWN, px, py, pw, 10, a << 24 | 0xFFFFFF)) {
				graphics.fill(px, py, px + pw, py + 10, (a * 3 / 4) << 24 | (d > 0 ? 0x1E6A1E : 0x6A1420));
			}
			graphics.text(font, label, px + 3, py + 1, withAlpha(d > 0 ? 0xFFE8FFD8 : 0xFFFFE0E0, a), false);
		}

		// rows
		int ty = y + counterH + 3;
		for (int li = 0; li < lines.size(); li++) {
			HudLine line = lines.get(li);
			int w = lineWidth(font, line);
			int lx = right ? x + blockW - w : x + 1;
			int tx = lx;
			if (line.sprite() != null || line.icon() != null) {
				drawIcon(graphics, font, line, lx, ty, alpha, reduced);
				tx += 11;
			}
			graphics.text(font, line.left(), tx, ty, withAlpha(line.color(), alpha), true);
			if (line.right() != null) {
				graphics.text(font, line.right(), tx + font.width(line.left()) + 6, ty, withAlpha(CasinoPalette.BONE_SHADE, alpha), true);
			}
			ty += LINE;
		}
	}

	private static int lineWidth(Font font, HudLine l) {
		return (l.sprite() != null || l.icon() != null ? 11 : 0) + font.width(l.left()) + (l.right() != null ? 6 + font.width(l.right()) : 0) + 1;
	}

	private static void drawIcon(GuiGraphicsExtractor g, Font font, HudLine line, int x, int y, int alpha, boolean reduced) {
		ResourceLocation sprite = line.sprite();
		if (sprite == null) {
			g.pose().pushMatrix();
			g.pose().translate(x, y - 1);
			g.pose().scale(0.5f, 0.5f);
			g.item(line.icon(), 0, 0);
			g.pose().popMatrix();
			return;
		}
		if (sprite.equals(GLYPH_BELL) || sprite.equals(GLYPH_SUN)) {
			boolean bell = sprite.equals(GLYPH_BELL);
			float angle = 0;
			long t = Util.getMillis();
			if (!reduced && FxSettings.flashes()) {
				// the bell swings ±15° at 1 Hz in default; the sun turns in 45° steps at 4 fps
				angle = bell ? (line.pulse() ? (float) Math.toRadians(15 * Math.sin(t / 1000.0 * Math.PI * 2)) : 0) : (float) Math.toRadians(45 * (t / 250 % 8));
			}
			g.pose().pushMatrix();
			g.pose().translate(x + 4, y + 4);
			g.pose().rotate(angle);
			int glyphColor = bell ? (line.pulse() ? CasinoPalette.CHIP_RED_LIGHT : CasinoPalette.BONE) : CasinoPalette.GOLD;
			int cell = bell ? 0x76 : 0x75;
			int u = (cell % 16) * 16;
			int v = (cell / 16) * 16;
			if (!GlyphBlit.blit(g, GLYPH_SHEET, -4, -4, u, v, withAlpha(glyphColor, alpha))) {
				g.blit(GLYPH_SHEET, -4, -4, 4, 4, u / 256f, (u + 16) / 256f, v / 256f, (v + 16) / 256f); // untinted fallback
			}
			g.pose().popMatrix();
			return;
		}
		CasinoUi.sprite(g, sprite, x, y, 8, 8, alpha << 24 | 0xFFFFFF);
	}

	/**
	 * {@code blit(RenderPipelines.GUI_TEXTURED, sheet, x, y, u, v, 8, 8, 16, 16, 256, 256, argb)} bound at runtime: the
	 * pipeline type moved package between 26.2 and 26.3, so a direct call does not link on 26.3 (same as
	 * {@code FxSprites.Compat}; docs/architecture/java.md "Multi-version strategy").
	 */
	private static final class GlyphBlit {
		private static final java.lang.invoke.MethodHandle BLIT;
		private static final Object PIPELINE;

		static {
			java.lang.invoke.MethodHandle mh = null;
			Object pipeline = null;
			try {
				pipeline = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
				for (java.lang.reflect.Method m : GuiGraphicsExtractor.class.getMethods()) {
					Class<?>[] p = m.getParameterTypes();
					if (m.getName().equals("blit") && p.length == 13 && p[0].isInstance(pipeline) && p[1] == ResourceLocation.class && p[4] == float.class
						&& p[12] == int.class) {
						mh = java.lang.invoke.MethodHandles.publicLookup().unreflect(m);
						break;
					}
				}
			} catch (ReflectiveOperationException | RuntimeException e) {
				mh = null;
			}
			BLIT = mh;
			PIPELINE = pipeline;
		}

		static boolean blit(GuiGraphicsExtractor g, ResourceLocation sheet, int x, int y, int u, int v, int argb) {
			if ((argb >>> 24) == 0) return true;
			float a = ((argb >>> 24) & 0xFF) / 255f;
			float r = ((argb >> 16) & 0xFF) / 255f;
			float gg = ((argb >> 8) & 0xFF) / 255f;
			float b = (argb & 0xFF) / 255f;
			RenderSystem.setShaderColor(r, gg, b, a);
			g.graphics().blit(sheet, x, y, 0, (float) u, (float) v, 8, 8, 256, 256);
			RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
			return true;
		}
	}

	private static int withAlpha(int argb, int alpha) {
		int a = ((argb >>> 24) * alpha) / 255;
		return a << 24 | (argb & 0xFFFFFF);
	}
}
