package dev.nezo.burmaldaholic.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nezo.burmaldaholic.client.anim.AnimClock;
import dev.nezo.burmaldaholic.client.render.compat.BlockEntityRenderState;
import dev.nezo.burmaldaholic.client.render.compat.CameraRenderState;
import dev.nezo.burmaldaholic.client.render.compat.ModelFeatureRenderer;
import dev.nezo.burmaldaholic.client.render.compat.SubmitNodeCollector;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Framework for in-world spectator views (docs/architecture/animation.md §2.5; research §2.6). Subclasses
 * (e.g. {@code SlotCabinetRenderer}, {@code RouletteTableRenderer}, {@code CardTableRenderer}) only:
 * <ol>
 *   <li>copy the block entity's last {@code TimelineSeed} + outcome into their state in
 *       {@link #extractAnimated} (rebuilding the game's pure timeline when {@code seq} changes, cached on
 *       the state owner, never per frame);</li>
 *   <li>draw in {@code submit} from the state only, using the LOD the base computed.</li>
 * </ol>
 * The base computes the shared clock ({@link AnimClock#levelMs}) and the LOD tiers, so every BER lands on the
 * same tick as the acting player's screen (fidelity F10).
 *
 * <p>Port note: 1.20.1 calls {@link BlockEntityRenderer#render} per frame with the entity and a
 * {@link MultiBufferSource}; this base keeps the ported extract/submit split by holding one render state per block
 * entity (weakly referenced), extracting into it and then submitting with a {@link SubmitNodeCollector} over that
 * buffer source. The pose handed to {@code render} is already translated to the block, exactly like 26.x's submit
 * pass, so the drawing code is unchanged.
 */
public abstract class SpectatorBlockEntityRenderer<T extends BlockEntity, S extends SpectatorRenderState>
		implements BlockEntityRenderer<T> {
	/** Detail levels (tables.md §0.7, cards.md §0.8, slots.md §2.6). */
	public enum Lod {
		/** Tweened motion, text, particles. */
		FULL,
		/** Settled state, no tweens (animations snap to their current beat's terminal frame). */
		SETTLED,
		/** Static face / idle pose only. */
		STATIC
	}

	/** One extracted state per block entity; the map drops entries with the block entity. */
	private final Map<BlockEntity, SpectatorRenderState> states = new WeakHashMap<>();

	/** Blocks within which motion is tweened (default 20; slots 24, roulette 32). */
	protected int animateRadius() {
		return 20;
	}

	@Override
	public int getViewDistance() {
		return 32;
	}

	/**
	 * MT: content of a multi-block table/machine reaches beyond the main block, so it must not depend on the main
	 * block's chunk section being visible; {@link #shouldRender} culls it by the whole footprint instead.
	 */
	@Override
	public boolean shouldRenderOffScreen(T be) {
		return true;
	}

	/** View distance, then the camera frustum against the footprint box ({@code TableCulling}). */
	@Override
	public boolean shouldRender(T be, Vec3 cameraPos) {
		return BlockEntityRenderer.super.shouldRender(be, cameraPos) && dev.nezo.burmaldaholic.client.table.TableCulling.visible(be);
	}

	/** The render state of {@code be}, created on first sight (26.x's createRenderState). */
	public abstract S createRenderState();

	@SuppressWarnings("unchecked")
	private S stateOf(T be) {
		return (S) states.computeIfAbsent(be, k -> createRenderState());
	}

	/** 26.x's extract pass: fills {@code state} from the block entity. */
	public void extractRenderState(T be, S state, float partialTick, Vec3 cameraPos,
			ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, state, crumbling);
		state.levelMs = AnimClock.levelMs(partialTick);
		state.tablePart = dev.nezo.burmaldaholic.core.table.parts.TableParts.partOf(be.getBlockState());
		state.tableGame = dev.nezo.burmaldaholic.core.table.parts.TableParts.gameOf(be.getBlockState());
		state.machineKind = dev.nezo.burmaldaholic.core.table.parts.TableParts.machineOf(be.getBlockState());
		state.distSq = cameraPos.distanceToSqr(Vec3.atCenterOf(be.getBlockPos()));
		int r = animateRadius();
		int view = getViewDistance();
		state.lod = state.distSq <= (double) r * r ? Lod.FULL : state.distSq <= (double) view * view ? Lod.SETTLED : Lod.STATIC;
		extractAnimated(be, state, partialTick);
	}

	/** 26.x's submit pass: draws only from {@code state}. */
	public abstract void submit(S s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera);

	/** Copies the game-specific sync data into {@code state}. */
	protected void extractAnimated(T be, S state, float partialTick) {
	}

	@Override
	public final void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
		S state = stateOf(be);
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		Vec3 cameraPos = camera.getPosition();
		extractRenderState(be, state, partialTick, cameraPos, null);
		state.blockPos = be.getBlockPos();
		state.lightCoords = packedLight;
		submit(state, pose, new SubmitNodeCollector(buffers), CameraRenderState.of(camera));
	}
}
