package it.trapanimafia.civic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.civic.lavori.MezzoLavoriEntity;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.animation.AnimationDefinition;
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

/** Draws the excavator or the roller of the road works ({@link MezziLavoriModels}, made in Blockbench) and plays its work in the hours of the men. */
public final class MezzoLavoriRenderer extends EntityRenderer<MezzoLavoriEntity, MezzoLavoriRenderer.State> {
	static final ModelLayerLocation DIGGER = new ModelLayerLocation(TrapaniIds.id("escavatore"), "main"), ROLLER = new ModelLayerLocation(TrapaniIds.id("rullo_compressore"), "main");
	private static final Identifier[] SKINS = {TrapaniIds.id("textures/entity/lavori/escavatore.png"), TrapaniIds.id("textures/entity/lavori/rullo.png")};

	public static final class State extends EntityRenderState {
		boolean roller;
		float yRot;
		/** Milliseconds of work, or -1 when the machine stands still. */
		long work;
	}

	static final class Model extends EntityModel<State> {
		private final KeyframeAnimation work;

		Model(ModelPart root, AnimationDefinition clip) {
			super(root);
			work = clip.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			// still, it stands as at the first moment of its work
			work.apply(Math.max(0, state.work), 1f);
		}
	}

	private final Model digger, roller;

	public MezzoLavoriRenderer(EntityRendererProvider.Context context) {
		super(context);
		digger = new Model(context.bakeLayer(DIGGER), MezziLavoriModels.ESCAVATORE_SCAVA);
		roller = new Model(context.bakeLayer(ROLLER), MezziLavoriModels.RULLO_RULLA);
		shadowRadius = 1.1f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MezzoLavoriEntity machine, State state, float partial) {
		super.extractRenderState(machine, state, partial);
		state.roller = machine.roller();
		state.yRot = machine.getYRot(partial);
		state.work = machine.working() ? (long) ((machine.tickCount + partial) * 50) : -1;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		collector.submitModel(state.roller ? roller : digger, state, pose, SKINS[state.roller ? 1 : 0], state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	/** The arm reaches out three metres, the roller goes four ahead. */
	@Override
	protected AABB getBoundingBoxForCulling(MezzoLavoriEntity machine, float partial) {
		return super.getBoundingBoxForCulling(machine, partial).inflate(5, 1.5, 5);
	}
}
