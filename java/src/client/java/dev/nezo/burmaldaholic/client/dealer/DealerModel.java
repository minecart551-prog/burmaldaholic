package dev.nezo.burmaldaholic.client.dealer;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

/**
 * The shared dealer model (animation/cards.md §1.4, task J-C11): the vanilla player model whose arms rest "on the
 * table" and follow the {@link DealerMotion} pose of the table's current beat (deal, flip, peek, pay, sweep, shuffle,
 * wave-off). The head keeps the vanilla look-at and adds the gesture's nod.
 *
 * <p>1.20.1 hands the entity itself to {@code setupAnim}, so the renderer writes this frame's pose into the model just
 * before it renders (26.x carried it on the render state).
 */
public class DealerModel<T extends LivingEntity> extends HumanoidModel<T> {
	private DealerMotion.Pose pose = DealerMotion.Pose.REST;
	private boolean gesturing;

	public DealerModel(ModelPart root) {
		super(root);
	}

	/** This frame's pose, written by the renderer before it draws. */
	public void setPose(DealerMotion.Pose pose, boolean gesturing) {
		this.pose = pose;
		this.gesturing = gesturing;
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
			float headPitch) {
		super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
		apply(pose, gesturing);
	}

	/** Applies a dealer pose on top of the vanilla animation of this model. */
	public void apply(DealerMotion.Pose p, boolean gesturing) {
		rightArm.xRot = p.rightX();
		rightArm.yRot = p.rightY();
		rightArm.zRot = p.rightZ();
		leftArm.xRot = p.leftX();
		leftArm.yRot = p.leftY();
		leftArm.zRot = p.leftZ();
		if (gesturing) {
			head.xRot += p.headX();
		}
	}
}
