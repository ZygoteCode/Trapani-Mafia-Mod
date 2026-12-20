package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.corrieri.CorriereEntity;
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
 * Draws the van of a courier ({@link CorriereModels}, made in Blockbench) in the colours of its firm: the side door slides back along the rail when it has
 * stopped and shut again before it leaves; the clip «aperto» is played to the end, and backwards to shut it.
 */
public final class CorriereRenderer extends EntityRenderer<CorriereEntity, CorriereRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("furgone_corriere"), "main");
	private static final Identifier[] SKINS = {TrapaniIds.id("textures/entity/corrieri/furgone_corriere_0.png"), TrapaniIds.id("textures/entity/corrieri/furgone_corriere_1.png"),
			TrapaniIds.id("textures/entity/corrieri/furgone_corriere_2.png"), TrapaniIds.id("textures/entity/corrieri/furgone_corriere_3.png")};
	/** Where the clip «aperto» has the door open and still, in seconds. */
	private static final float OPEN = 1.15f, SWING = 1.15f;

	public static final class State extends EntityRenderState {
		boolean open;
		float since;
		float yRot;
		int firm;
	}

	static final class Model extends EntityModel<State> {
		private final KeyframeAnimation shut, opening;

		Model(ModelPart root) {
			super(root);
			shut = CorriereModels.CORRIERE_CHIUSO.bake(root);
			opening = CorriereModels.CORRIERE_APERTO.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			if (state.open) {
				opening.apply((long) (Math.min(OPEN, state.since) * 1000), 1f);
			} else if (state.since < 1f) {
				opening.apply((long) (Math.max(0f, SWING * (1f - state.since)) * 1000), 1f);
			} else {
				shut.apply(0L, 1f);
			}
		}
	}

	private final Model model;

	public CorriereRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER));
		shadowRadius = 1.4f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CorriereEntity van, State state, float partial) {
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

	/** Five metres and a half of van go well beyond the box of the entity. */
	@Override
	protected AABB getBoundingBoxForCulling(CorriereEntity van, float partial) {
		return super.getBoundingBoxForCulling(van, partial).inflate(3.5, 0.5, 3.5);
	}
}
