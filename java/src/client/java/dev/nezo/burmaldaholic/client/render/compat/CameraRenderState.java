package dev.nezo.burmaldaholic.client.render.compat;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Stand-in for 26.x's {@code net.minecraft.client.renderer.state.level.CameraRenderState}: the camera pose a 26.x
 * submit pass receives as a value. On 1.20.1 it is read off {@link Camera} once per frame.
 */
public final class CameraRenderState {
	public Vec3 pos = Vec3.ZERO;
	public Quaternionf orientation = new Quaternionf();
	public float yRot;
	public float xRot;

	public static CameraRenderState of(Camera camera) {
		CameraRenderState state = new CameraRenderState();
		state.pos = camera.getPosition();
		state.orientation = camera.rotation();
		state.yRot = camera.getYRot();
		state.xRot = camera.getXRot();
		return state;
	}
}
