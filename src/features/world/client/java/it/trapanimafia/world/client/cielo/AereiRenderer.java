package it.trapanimafia.world.client.cielo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.Nebbia;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.client.mare.NaviMesh;
import it.trapanimafia.world.live.cielo.Voli;
import it.trapanimafia.world.live.cielo.Volo;
import it.trapanimafia.world.live.cielo.Volo.Aereo;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Unit;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/** Draws what flies over the town ({@link Voli}): far up and far off, nearer and smaller than it is so that the game can show it; and its sound, that comes late. */
public final class AereiRenderer {
	private static final double HAZE = 5000, GONE = 14000, HEARD = 7000;
	private static final SoundEvent LINER = SoundEvent.createVariableRangeEvent(TrapaniIds.id("aereo_lontano")), FIGHTER = SoundEvent.createVariableRangeEvent(TrapaniIds.id("caccia_lontano"));

	private static final Map<Aereo, Corpo<Unit>> BODIES = new EnumMap<>(Aereo.class);
	private static EntityModelSet baked;
	private static double lastClock = Double.NaN;
	private static int drawn;

	private AereiRenderer() {
	}

	private static ModelLayerLocation layer(Aereo a) {
		return new ModelLayerLocation(TrapaniIds.id("cielo_" + a.id), "main");
	}

	public static int drawn() {
		return drawn;
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(layer(Aereo.LINEA), NaviMesh::aereo);
		ModelLayerRegistry.registerModelLayer(layer(Aereo.CACCIA), NaviMesh::caccia);
		LevelRenderEvents.COLLECT_SUBMITS.register(AereiRenderer::submit);
		ClientTickEvents.END_CLIENT_TICK.register(AereiRenderer::tick);
	}

	/** The model of one of them, with its wheels up: also for who draws some of their own. */
	public static Corpo<Unit> corpo(Minecraft mc, Aereo a) {
		net.minecraft.resources.Identifier[] skins = new net.minecraft.resources.Identifier[a.livree];
		java.util.Arrays.fill(skins, TrapaniIds.id("textures/entity/nave/" + a.id + ".png"));
		return new Corpo<>(mc, layer(a), a.id, root -> {
			net.minecraft.client.model.geom.ModelPart body = root.hasChild("body") ? root.getChild("body") : root, wheels = body.hasChild("carrello") ? body.getChild("carrello") : null;
			return state -> {
				if (wheels != null) {
					wheels.visible = false;
				}
			};
		}, TrapaniIds.id("textures/entity/nave/" + a.id + "_luci.png"), skins);
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		drawn = 0;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		if (mc.getEntityModels() != baked) {
			baked = mc.getEntityModels();
			for (Aereo a : Aereo.values()) {
				BODIES.put(a, corpo(mc, a));
			}
		}
		long now = level.getOverworldClockTime();
		double clock = now + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), hour = CityCalendar.hour(now);
		CameraRenderState camera = context.levelState().cameraRenderState;
		double air = 1 - Nebbia.density(camera.pos.x, camera.pos.y, camera.pos.z, now, level.getRainLevel(1)), near = mc.options.getEffectiveRenderDistance() * 16 * 0.72;
		for (Volo v : Voli.at(clock)) {
			Volo.Punto p = v.at(clock);
			double dx = p.x() - camera.pos.x, dy = p.y() - camera.pos.y, dz = p.z() - camera.pos.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
			double seen = Math.clamp((GONE - far) / (GONE - HAZE), 0, 1) * air;
			if (seen < 0.03) {
				continue;
			}
			drawn++;
			// at their true size they would be a dot: a little larger, as the eye makes of them what moves in the sky
			double small = Math.min(1, near / far), large = 1 + Math.min(0.8, far / 9000);
			PoseStack pose = context.poseStack();
			pose.pushPose();
			pose.translate(dx * small, dy * small, dz * small);
			pose.rotateDegrees(Axis.YP, 180 - p.yaw());
			pose.rotateDegrees(Axis.XP, p.climb());
			pose.rotateDegrees(Axis.ZP, -p.bank());
			float scale = (float) (v.kind.scale * small * large);
			pose.scale(-scale, -scale, scale);
			pose.translate(0, -1.5, 0);
			Corpo<Unit> body = BODIES.get(v.kind);
			body.disegna(Unit.INSTANCE, v.livrea, pose, context.submitNodeCollector(), LightCoordsUtil.pack(0, 15), (float) seen);
			if (hour < 6.8 || hour > 18.2 || v.kind == Aereo.CACCIA) {
				body.luci(Unit.INSTANCE, pose, context.submitNodeCollector(), (float) Math.min(1, seen * 1.4));
			}
			pose.popPose();
		}
	}

	/** What else happens to who is under a jet when it passes: where they are, how far it is (the panes of forze). */
	public static volatile java.util.function.ObjDoubleConsumer<Vec3> passa = (ear, far) -> {
	};

	private static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.level.dimension() != TrapaniWorld.LEVEL) {
			lastClock = Double.NaN;
			return;
		}
		double clock = mc.level.getOverworldClockTime();
		if (clock - lastClock > 0 && clock - lastClock < 40) {
			Vec3 ear = mc.player.position();
			for (Volo v : Voli.at(clock)) {
				// the sound swells and dies away in ten seconds or so: it begins some seconds before it is nearest
				double when = v.nearest(ear.x, ear.z) - (v.kind == Aereo.CACCIA ? 40 : 110);
				Volo.Punto p = v.at(clock);
				if (when > lastClock && when <= clock && p != null) {
					Volo.Punto there = v.at(v.nearest(ear.x, ear.z));
					Vec3 to = there == null ? new Vec3(0, 1, 0) : new Vec3(there.x() - ear.x, there.y() - ear.y, there.z() - ear.z);
					double far = to.length();
					if (v.kind == Aereo.CACCIA) {
						passa.accept(ear, far);
					}
					if (far < HEARD) {
						Vec3 from = ear.add(to.scale(20 / far));
						mc.level.playLocalSound(from.x, from.y, from.z, v.kind == Aereo.CACCIA ? FIGHTER : LINER, SoundSource.AMBIENT, (float) Math.max(0.06, Math.pow(1 - far / HEARD, 1.6)), 1f, false);
					}
				}
			}
		}
		lastClock = clock;
	}
}
