package dev.nezo.burmaldaholic.client.render.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

/**
 * Stand-in for 26.x's {@code net.minecraft.client.renderer.SubmitNodeCollector}. 26.x collects draw commands and
 * replays them when the whole world has been gathered; 1.20.1 hands the renderer a {@link MultiBufferSource} and
 * batches per {@link RenderType} as geometry is written, so submitting is just writing into that source.
 */
public final class SubmitNodeCollector {
	/** A run of custom geometry, written into the vertex consumer of one render type. */
	@FunctionalInterface
	public interface CustomGeometryRenderer {
		void render(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer vertexConsumer);
	}

	private final MultiBufferSource buffers;

	public SubmitNodeCollector(MultiBufferSource buffers) {
		this.buffers = buffers;
	}

	public MultiBufferSource buffers() {
		return buffers;
	}

	/** Runs {@code geometry} against the buffer of {@code type}, with a pose snapshot of the caller's matrix. */
	public void submitCustomGeometry(PoseStack pose, RenderType type, CustomGeometryRenderer geometry) {
		PoseStack snapshot = new PoseStack();
		snapshot.mulPoseMatrix(pose.last().pose());
		geometry.render(snapshot.last(), buffers.getBuffer(type));
	}

	/** Draws text in the world at the current pose (26.x's {@code submitText}). */
	public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode,
			int light, int color, int backgroundColor, int outlineColor) {
		Font font = Minecraft.getInstance().font;
		Matrix4f matrix = glyphMatrix(pose);
		if (outlineColor != 0) {
			font.drawInBatch8xOutline(text, x, y, color, outlineColor, matrix, buffers, light);
			return;
		}
		font.drawInBatch(text, x, y, color, shadow, matrix, buffers, mode, backgroundColor, light);
	}

	/**
	 * The matrix the glyph quads are written with. In-world billboards flip Y ({@code scale(px, -px, px)}: font space is
	 * Y-down, world space Y-up), which makes the pose's determinant negative; 1.20.1's text render types cull back
	 * faces, so every such billboard would draw its backing panel and no letters. Mirroring Z as well restores the
	 * winding without moving a vertex — glyphs are written at z = 0, so their x/y (what the reader sees) are unchanged.
	 */
	private static Matrix4f glyphMatrix(PoseStack pose) {
		Matrix4f m = new Matrix4f(pose.last().pose());
		float det = m.m00() * (m.m11() * m.m22() - m.m12() * m.m21())
			- m.m01() * (m.m10() * m.m22() - m.m12() * m.m20())
			+ m.m02() * (m.m10() * m.m21() - m.m11() * m.m20());
		if (det < 0f) {
			m.mul(new Matrix4f().scale(1f, 1f, -1f));
		}
		return m;
	}

	/** Draws a component in the world at the current pose. */
	public void submitText(PoseStack pose, float x, float y, Component text, boolean shadow, Font.DisplayMode mode,
			int light, int color, int backgroundColor, int outlineColor) {
		submitText(pose, x, y, text.getVisualOrderText(), shadow, mode, light, color, backgroundColor, outlineColor);
	}
}
