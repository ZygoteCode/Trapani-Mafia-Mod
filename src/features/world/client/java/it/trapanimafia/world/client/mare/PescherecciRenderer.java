package it.trapanimafia.world.client.mare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.gen.Porti;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Draws the trawlers of the small ports where {@link Porti} moors them (phase 20 [PV-37]). No entity carries them, as for the ships of {@link NaviRenderer}; what one walks on
 * when one goes aboard is laid by the generator. They stay where they are, and breathe with the water a little; in the evening their lamps are lit.
 */
public final class PescherecciRenderer {
	private static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("nave_peschereccio"), "main");
	private static final Identifier[] HULLS = new Identifier[Porti.LIVREE];
	private static final Identifier LAMPS = TrapaniIds.id("textures/entity/nave/peschereccio_luci.png");
	private static final double WATER = TrapaniGrid.SEA_SURFACE_Y + 0.89;
	/** How many times larger than life the model is: a pixel is an eighth of a block. */
	private static final float SCALE = 2;

	private static final class Hull extends Model<Integer> {
		Hull(ModelPart root) {
			super(root, RenderTypes::entityCutout);
		}
	}

	private static Hull hull;
	private static EntityModelSet baked;
	/** The boats of the datasets seen so far: worked out aside, for the first time takes a while. */
	private static final Map<CityData, CompletableFuture<List<Porti.Ormeggio>>> KNOWN = new java.util.WeakHashMap<>();
	private static int drawn;

	private PescherecciRenderer() {
	}

	/** How many were drawn in the last frame (for the autotest). */
	public static int drawn() {
		return drawn;
	}

	public static void register() {
		for (int k = 0; k < HULLS.length; k++) {
			HULLS[k] = TrapaniIds.id("textures/entity/nave/peschereccio" + (k == 0 ? "" : "_" + k) + ".png");
		}
		ModelLayerRegistry.registerModelLayer(LAYER, NaviMesh::peschereccio);
		LevelRenderEvents.COLLECT_SUBMITS.register(PescherecciRenderer::submit);
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		drawn = 0;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		CameraRenderState camera = context.levelState().cameraRenderState;
		double see = mc.options.getEffectiveRenderDistance() * 16;
		Set<CityData> near = new LinkedHashSet<>();
		Map<CityData, CityRepository.Loaded> of = new HashMap<>();
		for (Porti.Porto p : Porti.all()) {
			if (p.pescherecci() == 0 || Math.hypot(p.x() - camera.pos.x, p.z() - camera.pos.z) > p.raggio() + see) {
				continue;
			}
			for (int[] at : new int[][] {{p.x(), p.z()}, {p.x(), p.z() - p.raggio()}, {p.x(), p.z() + p.raggio()}, {p.x() - p.raggio(), p.z()}, {p.x() + p.raggio(), p.z()}}) {
				CityRepository.Loaded data = CityRepository.ready(at[0], at[1]);
				if (data != null && near.add(data.data())) {
					of.put(data.data(), data);
				}
			}
		}
		if (near.isEmpty()) {
			return;
		}
		EntityModelSet models = mc.getEntityModels();
		if (models != baked) {
			baked = models;
			hull = new Hull(models.bakeLayer(LAYER));
		}
		long now = level.getOverworldClockTime();
		float t = (float) ((now + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) % 100_000);
		double hour = CityCalendar.hour(now);
		boolean lamps = hour < 6.4 || hour > 18.6 || level.isRaining();
		PoseStack pose = context.poseStack();
		for (CityData data : near) {
			CityRepository.Loaded loaded = of.get(data);
			List<Porti.Ormeggio> boats = KNOWN.computeIfAbsent(data, k -> CompletableFuture.supplyAsync(() -> Porti.barche(loaded.data(), loaded.index()).pescherecci())).getNow(List.of());
			for (Porti.Ormeggio o : boats) {
				double dx = o.x() - camera.pos.x, dy = WATER - camera.pos.y, dz = o.z() - camera.pos.z;
				if (dx * dx + dz * dz > see * see || !camera.cullFrustum.isVisible(new AABB(o.x() - 13, WATER - 2, o.z() - 13, o.x() + 13, WATER + 12, o.z() + 13))) {
					continue;
				}
				drawn++;
				float own = (float) (o.x() * 0.7 + o.z() * 0.3);
				pose.pushPose();
				pose.translate(dx, dy + Mth.sin(t * 0.037f + own) * 0.025f, dz);
				pose.rotateDegrees(Axis.YP, 180 - o.yaw());
				pose.rotateDegrees(Axis.ZP, Mth.sin(t * 0.029f + own) * 0.5f);
				pose.scale(-SCALE, -SCALE, SCALE);
				pose.translate(0, -1.5, 0);
				var nodes = context.submitNodeCollector();
				nodes.submitModel(hull, 0, pose, RenderTypes.entityCutout(HULLS[Math.floorMod(o.livrea(), HULLS.length)]), LightCoordsUtil.pack(0, 15), OverlayTexture.NO_OVERLAY, 0);
				if (lamps) {
					nodes.submitModel(hull, 0, pose, RenderTypes.eyes(LAMPS), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
				}
				pose.popPose();
			}
		}
	}
}
