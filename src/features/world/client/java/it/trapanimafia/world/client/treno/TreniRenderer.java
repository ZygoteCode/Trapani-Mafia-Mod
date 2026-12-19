package it.trapanimafia.world.client.treno;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.client.funivia.FuniviaRenderer;
import it.trapanimafia.world.live.treno.Treni;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the regional trains where {@link Treni} says they are: two cars on the rails of the map, their cabs at the two ends, the windows lit in the evening. No entity
 * carries them, as for the ships and the cableway; one hears the horn as a train leaves a platform and the rumble as it goes by.
 */
public final class TreniRenderer {
	private static final ModelLayerLocation CAR = new ModelLayerLocation(TrapaniIds.id("treno_carrozza"), "main");
	private static final double SEEN = 1800;
	private static final SoundEvent HORN = SoundEvent.createVariableRangeEvent(TrapaniIds.id("treno_tromba")), PASSING = SoundEvent.createVariableRangeEvent(TrapaniIds.id("treno_passa"));

	private static final class Look {
	}

	private static final class Part extends Model<Look> {
		Part(ModelPart root) {
			super(root, RenderTypes::entityTranslucent);
		}
	}

	private static final Look LOOK = new Look();
	private static Part car;
	private static EntityModelSet baked;
	/** Each train as it was at the last tick: still or running, and how far from the player. */
	private static final Map<Long, double[]> LAST = new HashMap<>();
	private static int drawn;

	private TreniRenderer() {
	}

	public static int drawn() {
		return drawn;
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(CAR, TrenoMesh::carrozza);
		LevelRenderEvents.COLLECT_SUBMITS.register(TreniRenderer::submit);
		ClientTickEvents.END_CLIENT_TICK.register(TreniRenderer::listen);
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		drawn = 0;
		double clock = FuniviaRenderer.now();
		if (level == null || level.dimension() != TrapaniWorld.LEVEL || Double.isNaN(clock)) {
			return;
		}
		EntityModelSet models = mc.getEntityModels();
		if (models != baked) {
			baked = models;
			car = new Part(models.bakeLayer(CAR));
		}
		clock += mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		CameraRenderState camera = context.levelState().cameraRenderState;
		PoseStack pose = context.poseStack();
		SubmitNodeCollector nodes = context.submitNodeCollector();
		double hour = CityCalendar.hour((long) clock);
		boolean lamps = hour < 6.8 || hour > 18.2 || level.isRaining();
		for (Treni.Treno t : Treni.at(clock)) {
			for (int k = 0; k < 2; k++) {
				double[] c = t.car(k);
				double dx = c[0] - camera.pos.x, dy = c[1] - camera.pos.y, dz = c[2] - camera.pos.z;
				if (dx * dx + dz * dz > SEEN * SEEN || !camera.cullFrustum.isVisible(new AABB(c[0] - 15, c[1] - 1, c[2] - 15, c[0] + 15, c[1] + 5, c[2] + 15))) {
					continue;
				}
				drawn++;
				pose.pushPose();
				pose.translate(dx, dy, dz);
				// the second car turns its cab the other way, at the back of the train
				pose.rotateDegrees(Axis.YP, (float) (180 - c[3] + (k == 1 ? 180 : 0)));
				pose.rotateDegrees(Axis.XP, (float) (k == 1 ? -c[4] : c[4]));
				pose.scale(-2, -2, 2);
				pose.translate(0, -1.5, 0);
				int light = LightCoordsUtil.pack(0, 15), colour = ARGB.color((int) (255 * t.fade()), 0xFFFFFF);
				nodes.submitModel(car, LOOK, pose, car.renderType(TrapaniIds.id("textures/entity/treno/carrozza.png")), light, OverlayTexture.NO_OVERLAY, colour, null, 0);
				if (lamps) {
					nodes.submitModel(car, LOOK, pose, RenderTypes.eyes(TrapaniIds.id("textures/entity/treno/carrozza_luci.png")), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0);
				}
				pose.popPose();
			}
		}
	}

	private static void listen(Minecraft mc) {
		LocalPlayer me = mc.player;
		ClientLevel level = mc.level;
		double clock = FuniviaRenderer.now();
		if (me == null || level == null || level.dimension() != TrapaniWorld.LEVEL || Double.isNaN(clock)) {
			LAST.clear();
			return;
		}
		Map<Long, double[]> now = new HashMap<>();
		for (Treni.Treno t : Treni.at(clock)) {
			double[] c = t.car(0);
			double far = Math.hypot(c[0] - me.getX(), c[2] - me.getZ());
			if (far > 400) {
				continue;
			}
			double[] was = LAST.get(t.run());
			now.put(t.run(), new double[] {t.speed(), far});
			if (was == null) {
				continue;
			}
			if (was[0] == 0 && t.speed() > 0) {
				level.playLocalSound(c[0], c[1] + 3, c[2], HORN, SoundSource.AMBIENT, 1.2f, 1f, false); // it leaves the platform
			}
			if (was[1] > 40 && far <= 40 && t.speed() > 0.5) {
				level.playLocalSound(c[0], c[1] + 1, c[2], PASSING, SoundSource.AMBIENT, 1f, 0.9f + (float) (t.speed() * 0.05), false);
			}
		}
		LAST.clear();
		LAST.putAll(now);
	}
}
