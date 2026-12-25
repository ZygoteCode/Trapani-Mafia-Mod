package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.basket.CestistaEntity;
import it.trapanimafia.events.basket.Partita;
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

import java.util.EnumMap;
import java.util.Map;

/**
 * Draws the players and the referees of the match ({@link BasketModels}, made in Blockbench): each in the jersey with his number, in the clip of what he is
 * doing; a shot or a pass starts from its beginning, the rest goes round.
 */
public final class CestistaRenderer extends EntityRenderer<CestistaEntity, CestistaRenderer.State> {
	static final ModelLayerLocation PLAYER = new ModelLayerLocation(TrapaniIds.id("cestista"), "main"), REFEREE = new ModelLayerLocation(TrapaniIds.id("arbitro"), "main");
	private final Identifier[] skins = new Identifier[Partita.PLAYERS];

	public static final class State extends EntityRenderState {
		int role;
		Partita.Atto act = Partita.Atto.ATTESA;
		long clock;
		float yRot;
	}

	/** A figure with a clip for each thing it does. */
	static final class Model extends EntityModel<State> {
		private final Map<Partita.Atto, KeyframeAnimation> clips = new EnumMap<>(Partita.Atto.class);
		private final KeyframeAnimation rest;

		Model(ModelPart root, Map<Partita.Atto, AnimationDefinition> clips, AnimationDefinition rest) {
			super(root);
			clips.forEach((act, clip) -> this.clips.put(act, clip.bake(root)));
			this.rest = rest.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			clips.getOrDefault(state.act, rest).apply(state.clock, 1f);
		}
	}

	private final Model player, referee;

	public CestistaRenderer(EntityRendererProvider.Context context) {
		super(context);
		// with a face and the ball round (tools/gen_palle.py), on the same bones; the ones of boxes when those cannot be read
		ModelPart free = MeshParts.carica(context.getResourceManager(), TrapaniIds.id("cestista")), whistle = MeshParts.carica(context.getResourceManager(), TrapaniIds.id("arbitro"));
		String sheet = free == null || whistle == null ? ".png" : "_mesh.png";
		for (int k = 0; k < 5; k++) {
			skins[k] = TrapaniIds.id("textures/entity/basket/cestista_casa_" + Partita.HOME_NUMBERS[k] + sheet);
			skins[5 + k] = TrapaniIds.id("textures/entity/basket/cestista_ospiti_" + Partita.AWAY_NUMBERS[k] + sheet);
		}
		skins[Partita.REFEREES] = skins[Partita.REFEREES + 1] = TrapaniIds.id("textures/entity/basket/arbitro" + sheet);
		boolean boxes = free == null || whistle == null;
		player = new Model(boxes ? context.bakeLayer(PLAYER) : free, Map.of(Partita.Atto.ATTESA, BasketModels.CESTISTA_ATTESA, Partita.Atto.CORSA, BasketModels.CESTISTA_CORSA,
				Partita.Atto.PALLEGGIO, BasketModels.CESTISTA_PALLEGGIO, Partita.Atto.TIRO, BasketModels.CESTISTA_TIRO, Partita.Atto.PASSAGGIO, BasketModels.CESTISTA_PASSAGGIO,
				Partita.Atto.DIFESA, BasketModels.CESTISTA_DIFESA, Partita.Atto.FESTA, BasketModels.CESTISTA_FESTA), BasketModels.CESTISTA_ATTESA);
		referee = new Model(boxes ? context.bakeLayer(REFEREE) : whistle, Map.of(Partita.Atto.ATTESA, BasketModels.ARBITRO_ATTESA, Partita.Atto.CORSA, BasketModels.ARBITRO_CORSA,
				Partita.Atto.FISCHIO, BasketModels.ARBITRO_FISCHIO), BasketModels.ARBITRO_ATTESA);
		shadowRadius = 0.35f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CestistaEntity who, State state, float partial) {
		super.extractRenderState(who, state, partial);
		state.role = who.role();
		state.act = who.act();
		long since = (long) ((who.inAct() + partial) * 50);
		// a shot and a pass from their beginning, and not again; the rest goes round, each at his own time
		state.clock = switch (state.act) {
			case TIRO -> Math.min(since, 1190);
			case PASSAGGIO -> Math.min(since, 490);
			default -> (long) ((who.tickCount + partial) * 50) + who.role() * 173L;
		};
		state.yRot = who.getYRot(partial);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		collector.submitModel(state.role >= Partita.REFEREES ? referee : player, state, pose, skins[state.role], state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(CestistaEntity who, float partial) {
		return super.getBoundingBoxForCulling(who, partial).inflate(1, 1, 1);
	}
}
