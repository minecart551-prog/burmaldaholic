package dev.nezo.burmaldaholic.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 1.20.1's vanilla models are still typed to their own entity classes ({@code ShulkerModel<Shulker>},
 * {@code IllagerModel<AbstractIllager>}), while 26.x animates any entity through render states. This renderer keeps the
 * vanilla model and its animation by driving it with a client-side stand-in of the model's entity type, whose position
 * and rotation are copied from the NPC every frame. The stand-in is never added to the level.
 */
public abstract class ProxyMobRenderer<T extends Mob, P extends LivingEntity, M extends EntityModel<P>>
		extends EntityRenderer<T> {
	protected final M model;
	private final EntityType<? extends P> proxyType;
	private @Nullable P proxy;

	protected ProxyMobRenderer(EntityRendererProvider.Context context, EntityType<? extends P> proxyType, M model,
			float shadowRadius) {
		super(context);
		this.proxyType = proxyType;
		this.model = model;
		this.shadowRadius = shadowRadius;
	}

	/** The stand-in of this level, moved wherever {@code entity} is. */
	protected P proxy(T entity) {
		Level level = entity.level();
		if (proxy == null || proxy.level() != level) {
			proxy = proxyType.create(level);
		}
		P p = proxy;
		p.setPos(entity.getX(), entity.getY(), entity.getZ());
		p.xo = entity.xo;
		p.yo = entity.yo;
		p.zo = entity.zo;
		p.setYRot(entity.getYRot());
		p.yRotO = entity.yRotO;
		p.setXRot(entity.getXRot());
		p.xRotO = entity.xRotO;
		p.yHeadRot = entity.getYHeadRot();
		p.yHeadRotO = entity.yHeadRotO;
		p.yBodyRot = entity.yBodyRot;
		p.yBodyRotO = entity.yBodyRotO;
		p.tickCount = entity.tickCount;
		p.setOnGround(entity.onGround());
		p.setDeltaMovement(entity.getDeltaMovement());
		p.walkAnimation.setSpeed(1f);
		p.setNoGravity(entity.isNoGravity());
		p.setInvisible(false);
		return p;
	}

	/** Draws {@code model} animated for {@code proxy} at the current pose. */
	protected void draw(T entity, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int packedLight,
			P proxy, M model, ResourceLocation texture) {
		float limbSwing = proxy.walkAnimation.position(partialTicks);
		float limbSwingAmount = proxy.walkAnimation.speed(partialTicks);
		model.setupAnim(proxy, limbSwing, limbSwingAmount, entity.tickCount + partialTicks,
				proxy.getYHeadRot() - proxy.yBodyRot, proxy.getXRot());
		model.renderToBuffer(poseStack, buffers.getBuffer(model.renderType(texture)), packedLight,
				OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
	}

	@Override
	public abstract ResourceLocation getTextureLocation(T entity);

	/** Copies the render-relevant equipment of {@code entity} onto its stand-in. */
	protected static void copyEquipment(Mob entity, LivingEntity proxy) {
		for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
			proxy.setItemSlot(slot, entity.getItemBySlot(slot));
		}
	}
}
