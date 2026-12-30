package it.trapanimafia.armi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.armi.ArmiFeature;
import it.trapanimafia.armi.PiattelloEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** A clay in the air: it turns on itself, tilted a little to the side it goes to. */
final class PiattelloRenderer extends EntityRenderer<PiattelloEntity, PiattelloRenderer.Stato> {
	static final class Stato extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float gira;
	}

	private final ItemModelResolver models;
	/** Made the first time it is drawn: when the renderers are born the game does not know yet what an object is made of. */
	private ItemStack clay;

	PiattelloRenderer(EntityRendererProvider.Context context) {
		super(context);
		models = context.getItemModelResolver();
		shadowRadius = 0.2f;
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(PiattelloEntity e, Stato s, float partial) {
		super.extractRenderState(e, s, partial);
		if (clay == null) {
			clay = new ItemStack(ArmiFeature.PIATTELLO_COSA);
		}
		models.updateForNonLiving(s.item, clay, ItemDisplayContext.NONE, e);
		s.gira = (e.tickCount + partial) * 47 % 360;
	}

	@Override
	public void submit(Stato s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, 0.12, 0);
		pose.rotateDegrees(Axis.XP, 12);
		pose.rotateDegrees(Axis.YP, s.gira);
		pose.scale(0.72f, 0.72f, 0.72f);
		s.item.submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
		super.submit(s, pose, nodes, camera);
	}
}
