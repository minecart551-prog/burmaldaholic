package dev.nezo.burmaldaholic.chaos.client;

import dev.nezo.burmaldaholic.chaos.ChaosFxNet;
import dev.nezo.burmaldaholic.chaos.logic.ChaosFxMath;
import dev.nezo.burmaldaholic.client.fx.CasinoParticle;
import dev.nezo.burmaldaholic.client.fx.FxSettings;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * The mob-wave summon rune (global.md §4.6): a ground decal that lies flat where a mob will appear, grows in over
 * 200 ms, pulses through its 4 frames and lives exactly {@link ChaosFxMath#RUNE_LEAD_TICKS} + 6 ticks (it is still on
 * the ground when the mob steps out of it). Full-bright, translucent; shares the casino particle budget.
 */
final class RuneParticle extends TextureSheetParticle {
	private static final int FULL_BRIGHT = 0xF000F0;
	private static final float SIZE = 0.62f;
	private final SpriteSet sprites;
	private int token;

	private RuneParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, int token) {
		super(level, x, y, z);
		setSprite(sprites.get(0, 0));
		this.sprites = sprites;
		this.token = token;
		this.lifetime = ChaosFxMath.RUNE_LEAD_TICKS + 6;
		this.hasPhysics = false;
		this.gravity = 0;
		this.xd = 0;
		this.yd = 0;
		this.zd = 0;
		this.quadSize = 0.01f;
	}

	static void register() {
		SimpleParticleType type = ChaosFxNet.rune();
		if (type != null) ParticleFactoryRegistry.getInstance().register(type, sprites -> new Provider(sprites));
	}

	@Override
	public void tick() {
		super.tick();
		if (removed) return;
		float t = age / 4f;
		quadSize = SIZE * Math.min(1f, t) * (FxSettings.reduceMotion() ? 1f : 1f + 0.06f * (float) Math.sin(age * 0.8));
		setSprite(sprites.get(age % 8 < 4 ? age % 4 : 3 - age % 4, 3));
		int left = lifetime - age;
		setAlpha(left < 4 ? left / 4f : 0.95f);
	}

	/**
	 * Flat on the ground, whatever the camera does (26.x's {@code FacingCameraMode}; 1.20.1 always billboards, so the
	 * quad is built in the XZ plane here instead).
	 */
	@Override
	public void render(VertexConsumer vertexConsumer, Camera camera, float partialTick) {
		float size = getQuadSize(partialTick) * 0.5f;
		float u0 = getU0(), u1 = getU1(), v0 = getV0(), v1 = getV1();
		int light = getLightColor(partialTick);
		Vec3 cam = camera.getPosition();
		float px = (float) (Mth.lerp(partialTick, this.xo, this.x) - cam.x);
		float py = (float) (Mth.lerp(partialTick, this.yo, this.y) - cam.y);
		float pz = (float) (Mth.lerp(partialTick, this.zo, this.z) - cam.z);
		// seen from above the glyphs read upright: texture v grows towards -z
		vertexConsumer.vertex(px - size, py, pz + size).uv(u0, v0).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
		vertexConsumer.vertex(px + size, py, pz + size).uv(u1, v0).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
		vertexConsumer.vertex(px + size, py, pz - size).uv(u1, v1).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
		vertexConsumer.vertex(px - size, py, pz - size).uv(u0, v1).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
	}

	@Override
	public void remove() {
		CasinoParticle.release(token);
		token = -1;
		super.remove();
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	protected int getLightColor(float partialTick) {
		return FULL_BRIGHT;
	}

	private record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
			int token = CasinoParticle.acquire(level);
			return token < 0 ? null : new RuneParticle(level, x, y, z, sprites, token);
		}
	}
}
