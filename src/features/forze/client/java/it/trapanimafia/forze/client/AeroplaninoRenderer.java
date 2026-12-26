package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.forze.Aeroplanino;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** A paper aeroplane in the air: the model one has in the hand, with its nose where it goes, rocking a little. */
final class AeroplaninoRenderer extends EntityRenderer<Aeroplanino, AeroplaninoRenderer.Stato> {
	static final class Stato extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw, pitch, roll;
	}

	private final ItemModelResolver models;

	AeroplaninoRenderer(EntityRendererProvider.Context context) {
		super(context);
		models = context.getItemModelResolver();
		shadowRadius = 0.12f;
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(Aeroplanino e, Stato s, float partial) {
		super.extractRenderState(e, s, partial);
		models.updateForNonLiving(s.item, e.getItem(), ItemDisplayContext.GROUND, e);
		Vec3 v = e.getDeltaMovement();
		s.yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z));
		s.pitch = (float) Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
		s.roll = 9 * Mth.sin((e.tickCount + partial) * 0.23f + e.getId());
	}

	@Override
	public void submit(Stato s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, 0.1, 0);
		pose.rotateDegrees(Axis.YP, 180 - s.yaw);
		pose.rotateDegrees(Axis.XP, s.pitch);
		pose.rotateDegrees(Axis.ZP, s.roll);
		s.item.submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
		super.submit(s, pose, nodes, camera);
	}
}
