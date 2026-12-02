package dev.nezo.burmaldaholic.client.ui.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * 26.x draws through an extraction object handed to {@code Screen#extractRenderState}; 1.20.1 draws immediately
 * through {@link GuiGraphics} in {@code Screen#render}. This adapter keeps the ported call sites unchanged: the same
 * methods ({@code pose}, {@code fill}, {@code text}, scissor, {@code outline}, {@code blit}, items) over the 1.20.1
 * graphics, so only the screen's entry point differs from 26.x.
 */
public final class GuiGraphicsExtractor {
	private final GuiGraphics graphics;

	private GuiGraphicsExtractor(GuiGraphics graphics) {
		this.graphics = graphics;
	}

	public static GuiGraphicsExtractor of(GuiGraphics graphics) {
		return new GuiGraphicsExtractor(graphics);
	}

	/** The wrapped 1.20.1 graphics, for vanilla calls the adapter does not cover. */
	public GuiGraphics graphics() {
		return graphics;
	}

	/** A player's skin face (the 8 x 8 head) at {@code size} px, as 26.x's {@code PlayerFaceExtractor} draws it. */
	public void playerFace(ResourceLocation skin, int x, int y, int size) {
		net.minecraft.client.gui.components.PlayerFaceRenderer.draw(graphics, skin, x, y, size);
	}

	public Pose pose() {
		return new Pose(graphics);
	}

	/** 26.x names the pose stack {@code pushMatrix}/{@code popMatrix}/{@code translate}/{@code scale}. */
	public static final class Pose {
		private final GuiGraphics graphics;

		private Pose(GuiGraphics graphics) {
			this.graphics = graphics;
		}

		public void pushMatrix() {
			graphics.pose().pushPose();
		}

		public void popMatrix() {
			graphics.pose().popPose();
		}

		public void translate(float x, float y) {
			graphics.pose().translate(x, y, 0f);
		}

		public void translate(float x, float y, float z) {
			graphics.pose().translate(x, y, z);
		}

		public void scale(float x, float y) {
			graphics.pose().scale(x, y, 1f);
		}

		public void scale(float x, float y, float z) {
			graphics.pose().scale(x, y, z);
		}

		public void rotate(float degrees) {
			graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(degrees));
		}
	}

	public void fill(int x1, int y1, int x2, int y2, int color) {
		graphics.fill(x1, y1, x2, y2, color);
	}

	public void fillGradient(int x1, int y1, int x2, int y2, int colorFrom, int colorTo) {
		graphics.fillGradient(x1, y1, x2, y2, colorFrom, colorTo);
	}

	public void text(Font font, Component text, int x, int y, int color) {
		graphics.drawString(font, text, x, y, color, false);
	}

	public void text(Font font, Component text, int x, int y, int color, boolean shadow) {
		graphics.drawString(font, text, x, y, color, shadow);
	}

	public void text(Font font, String text, int x, int y, int color) {
		graphics.drawString(font, text, x, y, color, false);
	}

	public void text(Font font, String text, int x, int y, int color, boolean shadow) {
		graphics.drawString(font, text, x, y, color, shadow);
	}

	public void text(Font font, FormattedCharSequence text, int x, int y, int color) {
		graphics.drawString(font, text, x, y, color, false);
	}

	public void text(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
		graphics.drawString(font, text, x, y, color, shadow);
	}

	public void centeredText(Font font, Component text, int centerX, int y, int color) {
		graphics.drawCenteredString(font, text, centerX, y, color);
	}

	public void centeredText(Font font, String text, int centerX, int y, int color) {
		graphics.drawCenteredString(font, text, centerX, y, color);
	}

	public void enableScissor(int x1, int y1, int x2, int y2) {
		graphics.enableScissor(x1, y1, x2, y2);
	}

	public void disableScissor() {
		graphics.disableScissor();
	}

	/** A one-pixel rectangle border, the four edges of {@code (x, y, w, h)}. */
	public void outline(int x, int y, int w, int h, int color) {
		graphics.fill(x, y, x + w, y + 1, color);
		graphics.fill(x, y + h - 1, x + w, y + h, color);
		graphics.fill(x, y + 1, x + 1, y + h - 1, color);
		graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	/** Whole-image blit into a rectangle. */
	public void blit(ResourceLocation texture, int x, int y, int w, int h, int argb) {
		graphics.blit(texture, x, y, 0, 0f, 0f, w, h, w, h);
	}

	/** Region blit with normalised texture coordinates, as the ported call sites pass them. */
	public void blit(ResourceLocation texture, int x1, int y1, int x2, int y2, float u0, float u1, float v0, float v1) {
		int[] d = pngDims(texture);
		int tw = d[0], th = d[1];
		int destW = x2 - x1, destH = y2 - y1;
		if (destW <= 0 || destH <= 0) return;
		int srcW = Math.max(1, Math.round((u1 - u0) * tw));
		int srcH = Math.max(1, Math.round((v1 - v0) * th));
		int uPx = Math.round(u0 * tw);
		int vPx = Math.round(v0 * th);
		if (destW == srcW && destH == srcH) {
			graphics.blit(texture, x1, y1, 0, (float) uPx, (float) vPx, srcW, srcH, tw, th);
		} else {
			graphics.pose().pushPose();
			graphics.pose().translate(x1, y1, 0f);
			graphics.pose().scale(destW / (float) srcW, destH / (float) srcH, 1f);
			graphics.blit(texture, 0, 0, 0, (float) uPx, (float) vPx, srcW, srcH, tw, th);
			graphics.pose().popPose();
		}
	}

	/** Cached PNG dimensions (width, height) read from the resource's IHDR header; falls back to 256×256. */
	private static final java.util.Map<ResourceLocation, int[]> PNG_DIMS = new java.util.HashMap<>();

	private static int[] pngDims(ResourceLocation id) {
		int[] cached = PNG_DIMS.get(id);
		if (cached != null) return cached;
		int[] res = new int[] {256, 256};
		try {
			var opt = net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(id);
			if (opt.isPresent()) {
				try (var in = opt.get().open()) {
					byte[] hdr = new byte[24];
					if (in.read(hdr) == 24 && hdr[0] == (byte) 0x89 && hdr[1] == 0x50 && hdr[2] == 0x4E && hdr[3] == 0x47) {
						int w = ((hdr[16] & 0xFF) << 24) | ((hdr[17] & 0xFF) << 16) | ((hdr[18] & 0xFF) << 8) | (hdr[19] & 0xFF);
						int h = ((hdr[20] & 0xFF) << 24) | ((hdr[21] & 0xFF) << 16) | ((hdr[22] & 0xFF) << 8) | (hdr[23] & 0xFF);
						if (w > 0 && h > 0) {
							res[0] = w;
							res[1] = h;
						}
					}
				}
			}
		} catch (Exception ignored) {
		}
		PNG_DIMS.put(id, res);
		return res;
	}

	public void item(ItemStack stack, int x, int y) {
		graphics.renderItem(stack, x, y);
	}

	/** An item drawn without its decorations, for slots that are not real inventory. */
	public void fakeItem(ItemStack stack, int x, int y) {
		graphics.renderFakeItem(stack, x, y);
	}

	public void setTooltipForNextFrame(Font font, ItemStack stack, int mouseX, int mouseY) {
		graphics.renderTooltip(font, stack, mouseX, mouseY);
	}

	public void setTooltipForNextFrame(Font font, Component text, int mouseX, int mouseY) {
		graphics.renderTooltip(font, text, mouseX, mouseY);
	}

	public void setTooltipForNextFrame(Font font, java.util.List<? extends FormattedCharSequence> lines, int mouseX, int mouseY) {
		graphics.renderTooltip(font, lines, mouseX, mouseY);
	}

	public void setTooltipForNextFrame(java.util.List<? extends FormattedCharSequence> lines, int mouseX, int mouseY) {
		graphics.renderTooltip(Minecraft.getInstance().font, lines, mouseX, mouseY);
	}

	/** 26.x starts a new draw layer here; 1.20.1 batches per render type on its own. */
	public void nextStratum() {
	}

	/** 26.x blurs everything drawn before the layer; 1.20.1 has no blur pass. */
	public void blurBeforeThisStratum() {
	}

	public int guiWidth() {
		return Minecraft.getInstance().getWindow().getGuiScaledWidth();
	}

	public int guiHeight() {
		return Minecraft.getInstance().getWindow().getGuiScaledHeight();
	}
}
