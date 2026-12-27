package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.forze.Simulacro;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** The piece of green wood (phase 29 [AR-38]): it turns over itself in the air, it lies on its side where it has fallen. */
final class SimulacroRenderer extends EntityRenderer<Simulacro, SimulacroRenderer.Stato> {
	static final class Stato extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw, turn;
		boolean down;
	}

	private final ItemModelResolver models;

	SimulacroRenderer(EntityRendererProvider.Context context) {
		super(context);
		models = context.getItemModelResolver();
		shadowRadius = 0.14f;
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(Simulacro e, Stato s, float partial) {
		super.extractRenderState(e, s, partial);
		models.updateForNonLiving(s.item, e.getItem(), ItemDisplayContext.GROUND, e);
		Vec3 v = e.getDeltaMovement();
		s.down = e.posato();
		s.yaw = s.down ? e.getId() * 47 % 360 : (float) Math.toDegrees(Math.atan2(-v.x, v.z));
		s.turn = s.down ? 90 : (e.tickCount + partial) * 24;
	}

	@Override
	public void submit(Stato s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, s.down ? 0.1 : 0.15, 0);
		pose.rotateDegrees(Axis.YP, 180 - s.yaw);
		pose.rotateDegrees(Axis.XP, -s.turn);
		pose.translate(0, -0.22, 0); // about its own middle
		s.item.submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
		super.submit(s, pose, nodes, camera);
	}
}
