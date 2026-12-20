package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.porto.CamionEntity;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

/**
 * Draws a lorry of the port ({@link PortoModels}, made in Blockbench) with the curtains of its colour.
 */
public final class CamionRenderer extends EntityRenderer<CamionEntity, CamionRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("camion"), "main");
	private static final Identifier[] SKINS = {TrapaniIds.id("textures/entity/porto/camion_0.png"), TrapaniIds.id("textures/entity/porto/camion_1.png"),
			TrapaniIds.id("textures/entity/porto/camion_2.png")};

	public static final class State extends EntityRenderState {
		boolean open;
		float since;
		float yRot;
		int firm;
	}

	static final class Model extends EntityModel<State> {
		Model(ModelPart root) {
			super(root);
		}
	}

	private final Model model;

	public CamionRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER));
		shadowRadius = 1.4f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CamionEntity van, State state, float partial) {
		super.extractRenderState(van, state, partial);
		state.open = van.open();
		state.since = van.sinceChange(partial);
		state.yRot = van.getYRot(partial);
		state.firm = van.firm();
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		collector.submitModel(model, state, pose, SKINS[Math.floorMod(state.firm, SKINS.length)], state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	/** Fourteen metres of lorry go well beyond the box of the entity. */
	@Override
	protected AABB getBoundingBoxForCulling(CamionEntity van, float partial) {
		return super.getBoundingBoxForCulling(van, partial).inflate(9, 1.5, 9);
	}
}
