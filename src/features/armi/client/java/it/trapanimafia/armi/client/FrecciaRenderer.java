package it.trapanimafia.armi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.armi.Freccia;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

/** The arrow with the rubber cup (phase 29 [AR-46]): it looks where it goes, and where it has stuck it goes on looking there. */
final class FrecciaRenderer extends EntityRenderer<Freccia, FrecciaRenderer.Stato> {
	static final class Stato extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw, pitch;
	}

	private final ItemModelResolver models;

	FrecciaRenderer(EntityRendererProvider.Context context) {
		super(context);
		models = context.getItemModelResolver();
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(Freccia e, Stato s, float partial) {
		super.extractRenderState(e, s, partial);
		models.updateForNonLiving(s.item, e.getItem(), ItemDisplayContext.NONE, e);
		s.yaw = e.getYRot(partial);
		s.pitch = e.getXRot(partial);
	}

	@Override
	public void submit(Stato s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		pose.pushPose();
		// something that flies keeps its angles as an arrow does: from the south towards the east, upwards; the model looks north
		pose.rotateDegrees(Axis.YP, 180 + s.yaw);
		pose.rotateDegrees(Axis.XP, s.pitch);
		s.item.submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
		super.submit(s, pose, nodes, camera);
	}
}
