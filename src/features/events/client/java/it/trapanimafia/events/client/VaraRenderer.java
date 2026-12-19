package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.processioni.Gruppo;
import it.trapanimafia.events.processioni.VaraEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Draws a vara ({@link VaraMesh}) with the velvet, the flowers and the cloth of its group, swaying on the shoulders of who carries it, or down on its trestles.
 * Its candles light it in the dark and flicker. When the people of the town are not there yet, because the player is far, the men under the poles
 * are those of the model.
 */
public final class VaraRenderer extends EntityRenderer<VaraEntity, VaraRenderer.State> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("vara"), "main");
	/** The model is drawn at twenty-four pixels to the metre, the game has sixteen. */
	private static final float SCALE = 16f / 24;
	/** How far it comes down when it rests, in blocks, and about which height it sways. */
	private static final float DOWN = 0.2f, SHOULDERS = 1.45f;

	/** What one sees of it in one frame. */
	public static final class State extends EntityRenderState {
		Gruppo group;
		float yRot, sway, surge, height, flicker;
		boolean alone, night, resting;
	}

	/** The whole vara, or the flames alone. */
	private static final class Model extends EntityModel<State> {
		private final Map<String, ModelPart> various = new HashMap<>();
		private final ModelPart vara, flames, trestles, men;
		private final boolean onlyFlames;

		Model(ModelPart root, boolean onlyFlames) {
			super(root);
			this.onlyFlames = onlyFlames;
			vara = root.getChild("vara");
			flames = vara.getChild("fiamme");
			trestles = root.getChild("cavalletti");
			men = root.getChild("portatori");
			for (String name : VaraMesh.VARIOUS) {
				various.put(name, (vara.hasChild(name) ? vara : root).getChild(name));
			}
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			Set<String> shown = VaraMesh.shown(state.group.key());
			various.forEach((name, part) -> part.visible = !onlyFlames && shown.contains(name));
			vara.skipDraw = onlyFlames;
			trestles.visible = !onlyFlames && state.height < 0.5f && !state.group.cart();
			men.visible = !onlyFlames && state.alone && state.height > 0.5f;
			flames.visible = true;
			flames.yScale = 1; // the flames stand where the candles end: they only tremble
			flames.xRot = state.flicker * 0.0016f;
			vara.y = vara.getInitialPose().y() + (1 - state.height) * DOWN * 24;
		}
	}

	private static final Map<Gruppo, Identifier> TEXTURES = new EnumMap<>(Gruppo.class);
	private final Model model, light;

	public VaraRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER), false);
		light = new Model(context.bakeLayer(LAYER), true);
		shadowRadius = 0;
		for (Gruppo g : Gruppo.values()) {
			TEXTURES.computeIfAbsent(g, k -> TrapaniIds.id("textures/entity/vara/" + k.key() + ".png"));
		}
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(VaraEntity vara, State state, float partial) {
		super.extractRenderState(vara, state, partial);
		state.group = vara.group();
		state.yRot = vara.getYRot(partial);
		state.sway = vara.sway(partial);
		state.surge = vara.surge(partial);
		state.height = vara.group() != null && vara.group().cart() ? 1 : vara.height(partial);
		state.alone = vara.getPassengers().size() < 4;
		double hour = CityCalendar.hour(vara.level().getOverworldClockTime());
		state.night = hour < 6.6 || hour > 18.6;
		float t = vara.tickCount + partial + vara.getId() * 17;
		state.flicker = Mth.sin(t * 0.9f) + Mth.sin(t * 2.3f + 1) * 0.6f;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.group != null) {
			pose.pushPose();
			pose.rotateDegrees(Axis.YP, 180 - state.yRot);
			// the model looks north: its right is at +x, and forward is -z
			pose.translate(state.sway * VaraEntity.SIDE, 0, -state.surge * VaraEntity.FORWARD);
			pose.translate(0, SHOULDERS, 0);
			pose.rotateDegrees(Axis.ZP, -state.sway * (state.group.cart() ? 1.2f : 3.1f));
			pose.rotateDegrees(Axis.YP, state.sway * 1.3f);
			pose.translate(0, -SHOULDERS, 0);
			pose.scale(-SCALE, -SCALE, SCALE);
			pose.translate(0, -1.501, 0);
			// its own candles, and the lamps hidden among the flowers
			int lit = state.night ? LightCoordsUtil.pack(Math.max(12, LightCoordsUtil.block(state.lightCoords)), LightCoordsUtil.sky(state.lightCoords)) : state.lightCoords;
			Identifier texture = TEXTURES.get(state.group);
			collector.submitModel(model, state, pose, texture, lit, OverlayTexture.NO_OVERLAY, state.outlineColor);
			collector.submitModel(light, state, pose, RenderTypes.eyes(texture), lit, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
		}
		super.submit(state, pose, collector, camera);
	}

	/** The poles, the candles and the canopy go far beyond the box. */
	@Override
	protected AABB getBoundingBoxForCulling(VaraEntity vara, float partial) {
		return super.getBoundingBoxForCulling(vara, partial).inflate(2.2, 1.2, 2.2);
	}
}
