package dev.nezo.burmaldaholic.client.fx;

import dev.nezo.burmaldaholic.Burmaldaholic;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import dev.nezo.burmaldaholic.client.ui.compat.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import org.jspecify.annotations.Nullable;

/**
 * GUI sprites of the presentation kit ({@code textures/gui/sprites/core/…}, written by the X-L0 asset
 * generator). The kit must work before the art lands (global.md §1.5: "degrades when an asset is missing"), so
 * every draw goes through {@link #has}: a missing sprite is drawn with the caller's fill fallback instead of the
 * magenta "missing" texture. Presence is cached per resource reload ({@link #invalidate}).
 *
 * <p>1.20.1 has no sprite atlas for GUI art (26.x draws them with {@code blitSprite}), so each sprite is blitted
 * from its PNG directly, and the {@code .mcmeta} {@code gui.scaling} block is applied by hand: {@code nine_slice}
 * panels keep their 3–6 px borders and only stretch the middle, {@code tile} strips repeat instead of stretching,
 * and animated sheets advance their frame. Without that, a panel would be one smeared stretch of its PNG.
 */
public final class FxSprites {
	public static final ResourceLocation RAYS = sprite("fx/rays");
	public static final ResourceLocation COIN_SPIN = sprite("fx/coin_spin");
	public static final ResourceLocation SPARKLE = sprite("fx/sparkle");
	public static final ResourceLocation CONFETTI = sprite("fx/confetti");
	public static final ResourceLocation TOAST = sprite("toast/casino");
	public static final ResourceLocation PANEL = sprite("panel/casino");

	private static final Map<ResourceLocation, Sprite> CACHE = new ConcurrentHashMap<>();

	private FxSprites() {}

	/** Sprite id {@code burmaldaholic:core/<path>} (file {@code textures/gui/sprites/core/<path>.png}). */
	public static ResourceLocation sprite(String path) {
		return Burmaldaholic.id("core/" + path);
	}

	/** Chip sprite of a denomination (one of {@code ChipMath.DENOMINATIONS}). */
	public static ResourceLocation chip(int denom) {
		return sprite("fx/chip_" + denom);
	}

	public static boolean has(ResourceLocation spriteId) {
		return sprite(spriteId) != null;
	}

	/** Forget the sprite cache (resource reload). */
	public static void invalidate() {
		CACHE.clear();
	}

	/** Blits a GUI sprite tinted with {@code argb}; returns false (nothing drawn) when the sprite is missing. */
	public static boolean blit(GuiGraphicsExtractor g, ResourceLocation spriteId, int x, int y, int w, int h, int argb) {
		Sprite sprite = sprite(spriteId);
		if (sprite == null) return false;
		if (w <= 0 || h <= 0 || (argb >>> 24) == 0) return true;
		float a = ((argb >>> 24) & 0xFF) / 255f;
		if (a < 1 / 255f) return true;
		RenderSystem.setShaderColor(((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f, a);
		try {
			sprite.draw(g.graphics(), x, y, w, h);
		} finally {
			RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
		}
		return true;
	}

	private static @Nullable Sprite sprite(ResourceLocation id) {
		return CACHE.computeIfAbsent(id, FxSprites::load);
	}

	private static @Nullable Sprite load(ResourceLocation id) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.getResourceManager() == null) return null;
		ResourceLocation file = new ResourceLocation(id.getNamespace(), "textures/gui/sprites/" + id.getPath() + ".png");
		ResourceLocation meta = new ResourceLocation(id.getNamespace(), file.getPath() + ".mcmeta");
		int[] size = pngSize(mc, file);
		if (size == null) return null;
		JsonObject json = readJson(mc, meta);
		return new Sprite(file, size[0], size[1], json);
	}

	/** Width and height from the PNG header, or null when the file is absent (missing art). */
	private static int @Nullable [] pngSize(Minecraft mc, ResourceLocation file) {
		var found = mc.getResourceManager().getResource(file);
		if (found.isEmpty()) return null;
		try (InputStream in = found.get().open()) {
			byte[] head = in.readNBytes(24);
			if (head.length < 24) return null;
			int w = be32(head, 16);
			int h = be32(head, 20);
			return w > 0 && h > 0 ? new int[] {w, h} : null;
		} catch (IOException e) {
			return null;
		}
	}

	private static int be32(byte[] b, int at) {
		return (b[at] & 0xFF) << 24 | (b[at + 1] & 0xFF) << 16 | (b[at + 2] & 0xFF) << 8 | (b[at + 3] & 0xFF);
	}

	private static @Nullable JsonObject readJson(Minecraft mc, ResourceLocation meta) {
		var found = mc.getResourceManager().getResource(meta);
		if (found.isEmpty()) return null;
		try (InputStream in = found.get().open()) {
			String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			JsonElement parsed = JsonParser.parseString(text);
			return parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
		} catch (IOException | RuntimeException e) {
			Burmaldaholic.LOGGER.debug("Unreadable sprite metadata {}", meta, e);
			return null;
		}
	}

	/** One sprite PNG with the scale / animation rules of its {@code .mcmeta}. */
	private record Sprite(ResourceLocation file, int texW, int texH, @Nullable NineSlice slice, int tileW, int tileH, int frameH,
		int frametime, int[] frameTicks, int[] frameIndex) {
		Sprite(ResourceLocation file, int texW, int texH, @Nullable JsonObject meta) {
			this(file, texW, texH, nineSlice(meta, texW, texH), tileW(meta, texW), tileH(meta, texH), frameHeight(meta, texH),
				frametime(meta), frameTicks(meta), frameIndex(meta));
		}

		private static int frametime(@Nullable JsonObject meta) {
			JsonObject animation = animation(meta);
			return animation == null ? 1 : Math.max(1, number(animation, "frametime", 1));
		}

		private static @Nullable JsonObject scaling(@Nullable JsonObject meta) {
			if (meta == null || !meta.has("gui") || !meta.get("gui").isJsonObject()) return null;
			JsonObject gui = meta.getAsJsonObject("gui");
			return gui.has("scaling") && gui.get("scaling").isJsonObject() ? gui.getAsJsonObject("scaling") : null;
		}

		private static @Nullable NineSlice nineSlice(@Nullable JsonObject meta, int texW, int texH) {
			JsonObject scaling = scaling(meta);
			if (scaling == null || !"nine_slice".equalsIgnoreCase(string(scaling, "type", ""))) return null;
			JsonElement border = scaling.get("border");
			if (border == null) return null;
			if (border.isJsonObject()) {
				JsonObject b = border.getAsJsonObject();
				return new NineSlice(number(b, "left", 0), number(b, "top", 0), number(b, "right", 0), number(b, "bottom", 0));
			}
			int all = border.isJsonPrimitive() ? border.getAsInt() : 0;
			return all > 0 ? new NineSlice(all, all, all, all) : null;
		}

		private static int tileW(@Nullable JsonObject meta, int texW) {
			JsonObject scaling = scaling(meta);
			if (scaling == null || !"tile".equalsIgnoreCase(string(scaling, "type", ""))) return 0;
			int w = number(scaling, "width", texW);
			return w > 0 ? w : texW;
		}

		private static int tileH(@Nullable JsonObject meta, int texH) {
			JsonObject scaling = scaling(meta);
			if (scaling == null || !"tile".equalsIgnoreCase(string(scaling, "type", ""))) return 0;
			int h = number(scaling, "height", texH);
			return h > 0 ? h : texH;
		}

		private static @Nullable JsonObject animation(@Nullable JsonObject meta) {
			if (meta == null || !meta.has("animation") || !meta.get("animation").isJsonObject()) return null;
			return meta.getAsJsonObject("animation");
		}

		private static int frameHeight(@Nullable JsonObject meta, int texH) {
			JsonObject animation = animation(meta);
			if (animation == null) return texH;
			int h = number(animation, "height", texH);
			return h >= 1 && texH % h == 0 ? h : texH;
		}

		private static int[] frameTicks(@Nullable JsonObject meta) {
			JsonObject animation = animation(meta);
			if (animation == null || !animation.has("frames") || !animation.get("frames").isJsonArray()) return null;
			JsonArray frames = animation.getAsJsonArray("frames");
			int[] ticks = new int[frames.size()];
			int def = number(animation, "frametime", 1);
			for (int i = 0; i < ticks.length; i++) {
				JsonElement e = frames.get(i);
				ticks[i] = e.isJsonObject() ? Math.max(1, number(e.getAsJsonObject(), "time", def)) : Math.max(1, def);
			}
			return ticks;
		}

		private static int[] frameIndex(@Nullable JsonObject meta) {
			JsonObject animation = animation(meta);
			if (animation == null || !animation.has("frames") || !animation.get("frames").isJsonArray()) return null;
			JsonArray frames = animation.getAsJsonArray("frames");
			int[] index = new int[frames.size()];
			for (int i = 0; i < index.length; i++) {
				JsonElement e = frames.get(i);
				index[i] = e.isJsonObject() ? number(e.getAsJsonObject(), "index", i) : e.isJsonPrimitive() ? e.getAsInt() : i;
			}
			return index;
		}

		/** Top row of the frame drawn now (0 for a still sprite). */
		private int frameTop() {
			int frames = Math.max(1, texH / frameH);
			if (frames == 1) return 0;
			long ticks = Util.getMillis() / 50L;
			if (frameTicks == null || frameIndex == null || frameTicks.length == 0) {
				return (int) ((ticks / frametime) % frames) * frameH;
			}
			int total = 0;
			for (int t : frameTicks) total += t;
			if (total <= 0) return 0;
			int at = (int) (ticks % total);
			int acc = 0;
			for (int i = 0; i < frameTicks.length; i++) {
				acc += frameTicks[i];
				if (at < acc) return Math.floorMod(frameIndex[i], frames) * frameH;
			}
			return 0;
		}

		void draw(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h) {
			int v0 = frameTop();
			int srcH = frameH;
			if (slice != null) {
				slice.draw(g, file, x, y, w, h, texW, texH, v0, srcH);
				return;
			}
			if (tileW > 0 && tileH > 0) {
				tile(g, x, y, w, h, v0);
				return;
			}
			region(g, x, y, w, h, 0, v0, texW, srcH);
		}

		/** A pixel rect of the sheet into a dest rect (may stretch). */
		private void region(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h, int u, int v, int uw, int vh) {
			part(g, file, x, y, w, h, u, v, uw, vh, texW, texH);
		}

		/** Repeats the frame over the area instead of stretching it (progress bars, felt, hatch fills). */
		private void tile(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h, int v0) {
			g.enableScissor(x, y, x + w, y + h);
			try {
				for (int dy = 0; dy < h; dy += tileH) {
					for (int dx = 0; dx < w; dx += tileW) {
						int dw = Math.min(tileW, w - dx);
						int dh = Math.min(tileH, h - dy);
						int uw = Math.min(tileW, dw);
						int vh = Math.min(tileH, dh);
						region(g, x + dx, y + dy, dw, dh, 0, v0, uw, vh);
					}
				}
			} finally {
				g.disableScissor();
			}
		}
	}

	/** {@code nine_slice}: corners at their natural size, edges stretched on one axis, centre on both. */
	private record NineSlice(int left, int top, int right, int bottom) {
		void draw(net.minecraft.client.gui.GuiGraphics g, ResourceLocation file, int x, int y, int w, int h, int texW, int texH, int v0,
			int srcH) {
			int midW = w - left - right;
			int midH = h - top - bottom;
			int srcMidW = texW - left - right;
			int srcMidH = srcH - top - bottom;
			if (midW <= 0 || midH <= 0 || srcMidW <= 0 || srcMidH <= 0) {
				// smaller than its own borders: one stretch is all that is left to do
				part(g, file, x, y, w, h, 0, v0, texW, srcH, texW, texH);
				return;
			}
			int vTop = v0;
			int vMid = v0 + top;
			int vBottom = v0 + srcH - bottom;
			// corners
			part(g, file, x, y, left, top, 0, vTop, left, top, texW, texH);
			part(g, file, x + w - right, y, right, top, texW - right, vTop, right, top, texW, texH);
			part(g, file, x, y + h - bottom, left, bottom, 0, vBottom, left, bottom, texW, texH);
			part(g, file, x + w - right, y + h - bottom, right, bottom, texW - right, vBottom, right, bottom, texW, texH);
			// edges
			part(g, file, x + left, y, midW, top, left, vTop, srcMidW, top, texW, texH);
			part(g, file, x + left, y + h - bottom, midW, bottom, left, vBottom, srcMidW, bottom, texW, texH);
			part(g, file, x, y + top, left, midH, 0, vMid, left, srcMidH, texW, texH);
			part(g, file, x + w - right, y + top, right, midH, texW - right, vMid, right, srcMidH, texW, texH);
			// centre
			part(g, file, x + left, y + top, midW, midH, left, vMid, srcMidW, srcMidH, texW, texH);
		}
	}

	/**
	 * A {@code uw × vh} pixel rect of {@code file} at (u, v) into the {@code w × h} box at (x, y). 1.20.1 only blits a
	 * texture rect at its own pixel size, so a stretch is a scaled pose around that blit.
	 */
	private static void part(net.minecraft.client.gui.GuiGraphics g, ResourceLocation file, int x, int y, int w, int h, int u, int v, int uw,
		int vh, int texW, int texH) {
		if (w <= 0 || h <= 0 || uw <= 0 || vh <= 0) return;
		if (w == uw && h == vh) {
			g.blit(file, x, y, 0, (float) u, (float) v, uw, vh, texW, texH);
			return;
		}
		g.pose().pushPose();
		g.pose().translate(x, y, 0f);
		g.pose().scale(w / (float) uw, h / (float) vh, 1f);
		g.blit(file, 0, 0, 0, (float) u, (float) v, uw, vh, texW, texH);
		g.pose().popPose();
	}

	private static String string(JsonObject o, String key, String def) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : def;
	}

	private static int number(JsonObject o, String key, int def) {
		JsonElement e = o.get(key);
		try {
			return e != null && e.isJsonPrimitive() ? e.getAsInt() : def;
		} catch (RuntimeException ex) {
			return def;
		}
	}
}
