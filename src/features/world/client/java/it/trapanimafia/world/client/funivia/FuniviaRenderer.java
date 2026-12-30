package it.trapanimafia.world.client.funivia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.trapanimafia.client.RiparoClient;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.funivia.Funivia;
import it.trapanimafia.world.live.funivia.Linea;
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
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongToIntFunction;

/**
 * Draws the cableway of Erice where {@link Funivia} says it is: the rope from wheel to wheel, the heads of the seventeen pylons, the wheels turning under the roofs of
 * the stations and the cabins on the rope, with their doors that open at the platforms and the people of no name inside. No entity carries them; what is beyond the
 * last chunks is drawn nearer and as much smaller, as the ships are, so the line climbs the mountain as far as one sees it. One hears the rollers as a cabin passes a
 * pylon, the machines of the stations, the doors, and the wind when one rides.
 */
public final class FuniviaRenderer {
	private static final Identifier ROPE = TrapaniIds.id("textures/entity/funivia/fune.png");
	/** The part of the view distance within which everything is drawn where it is; where the haze takes it; how far from a station its wheel is still drawn. */
	private static final double TRUE = 0.7, GONE = 7000, WHEELS = 260;
	private static final float PIXEL = 1 / 16f;
	private static final SoundEvent ROLLERS = sound("funivia_rulli"), STATION = sound("funivia_stazione"), DOORS = sound("funivia_porte"), WIND = sound("vento_quota");

	/** How many players are in the cabin of a ride: the people of no name leave them their seats (set by who carries the players). */
	public static volatile LongToIntFunction players = ride -> 0;

	private static final class Look {
	}

	private static final class Part extends Model<Look> {
		Part(ModelPart root) {
			super(root, RenderTypes::entityTranslucent);
		}
	}

	private static final Look LOOK = new Look();
	private static Part cabina, testata, fusto, ruota, binari;
	private static ModelPart wheel;
	private static final ModelPart[] LEAVES = new ModelPart[4], RIDERS = new ModelPart[6];
	private static final float[] LEAF_Z = new float[4];
	private static EntityModelSet baked;

	/** The clock of the line, which goes on a tick at a time and comes slowly back to the one of the server when the two part: a cabin never jumps. */
	private static double smooth = Double.NaN, before = Double.NaN;
	private static long seen = Long.MIN_VALUE;
	private static int still;
	/** Where each ride was at the last tick, for the rollers and the doors. */
	private static final Map<Long, double[]> LAST = new HashMap<>();
	private static int drawn;

	private FuniviaRenderer() {
	}

	private static SoundEvent sound(String name) {
		return SoundEvent.createVariableRangeEvent(TrapaniIds.id(name));
	}

	private static ModelLayerLocation layer(String id) {
		return new ModelLayerLocation(TrapaniIds.id("funivia_" + id), "main");
	}

	/** How many cabins were drawn in the last frame (for the autotest). */
	public static int drawn() {
		return drawn;
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(layer("cabina"), FuniviaMesh::cabina);
		ModelLayerRegistry.registerModelLayer(layer("testata"), FuniviaMesh::testata);
		ModelLayerRegistry.registerModelLayer(layer("fusto"), FuniviaMesh::fusto);
		ModelLayerRegistry.registerModelLayer(layer("ruota"), FuniviaMesh::ruota);
		ModelLayerRegistry.registerModelLayer(layer("binari"), FuniviaMesh::binari);
		LevelRenderEvents.COLLECT_SUBMITS.register(FuniviaRenderer::submit);
		ClientTickEvents.START_CLIENT_TICK.register(FuniviaRenderer::clock);
		RiparoClient.ogni(FuniviaRenderer::listen);
		Funivia.clientClock = FuniviaRenderer::now;
	}

	private static void bake(Minecraft mc) {
		EntityModelSet models = mc.getEntityModels();
		if (models != baked) {
			baked = models;
			cabina = new Part(models.bakeLayer(layer("cabina")));
			testata = new Part(models.bakeLayer(layer("testata")));
			fusto = new Part(models.bakeLayer(layer("fusto")));
			ruota = new Part(models.bakeLayer(layer("ruota")));
			binari = new Part(models.bakeLayer(layer("binari")));
			ModelPart body = cabina.root().getChild("body");
			String[] leaves = {"porta_destra_a", "porta_destra_b", "porta_sinistra_a", "porta_sinistra_b"};
			for (int k = 0; k < 4; k++) {
				LEAVES[k] = body.getChild(leaves[k]);
				LEAF_Z[k] = LEAVES[k].z;
			}
			for (int k = 0; k < 6; k++) {
				RIDERS[k] = body.getChild("p" + k);
			}
			wheel = ruota.root().getChild("body").getChild("ruota");
		}
	}

	// ------------------------------------------------------------------ the clock

	/** Before the entities tick: whoever rides a cabin is moved by the same clock the cabins are drawn with. */
	private static void clock(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			smooth = before = Double.NaN;
			LAST.clear();
			return;
		}
		long target = level.getOverworldClockTime();
		still = target == seen ? still + 1 : 0;
		seen = target;
		if (Double.isNaN(smooth) || Math.abs(target - smooth) > 120) {
			smooth = before = target;
			return;
		}
		before = smooth;
		smooth += (still < 30 ? 1 : 0) + Math.clamp((target - smooth) * 0.08, -0.35, 0.35);
	}

	/** The clock of the line now, between two ticks. */
	public static double now() {
		return smooth;
	}

	private static double at(float partial) {
		return before + (smooth - before) * partial;
	}

	// ------------------------------------------------------------------ drawing

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		drawn = 0;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL || Double.isNaN(smooth)) {
			return;
		}
		CameraRenderState camera = context.levelState().cameraRenderState;
		double[] where = Linea.along(camera.pos.x, camera.pos.z);
		if (Math.abs(where[1]) > GONE || where[0] < -GONE || where[0] > Linea.LENGTH + GONE) {
			return;
		}
		bake(mc);
		double clock = at(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
		double near = mc.options.getEffectiveRenderDistance() * 16 * TRUE;
		PoseStack pose = context.poseStack();
		SubmitNodeCollector nodes = context.submitNodeCollector();
		double hour = CityCalendar.hour((long) clock);
		boolean lamps = hour < 6.6 || hour > 18.4 || level.isRaining();
		int light = LightCoordsUtil.pack(0, 15);
		rope(pose, nodes, camera.pos, near, light);
		for (Linea.Pilone p : Linea.PILONI) {
			pylon(level, p, pose, nodes, camera, near, light);
		}
		boolean running = Funivia.running(clock);
		station(true, pose, nodes, camera, clock, running, light);
		station(false, pose, nodes, camera, clock, running, light);
		for (Funivia.Cabina c : Funivia.at(clock)) {
			cabin(c, pose, nodes, camera, near, clock, lamps, light);
		}
	}

	/** A point seen from the camera, nearer and smaller when it is beyond what is drawn where it is. */
	private static Vec3 view(Vec3 eye, double x, double y, double z, double near) {
		double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz), k = far > near ? near / far : 1;
		return new Vec3(dx * k, dy * k, dz * k);
	}

	/** The two sides of the rope, round the wheels: a thin strip that always faces the eye, a pixel wide however far it is. */
	private static void rope(PoseStack pose, SubmitNodeCollector nodes, Vec3 eye, double near, int light) {
		nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(ROPE), (last, out) -> {
			for (int side = -1; side <= 1; side += 2) {
				double s = 0;
				double[] a = Linea.column(0, side * Linea.HALF);
				double ay = Linea.ropeY(0);
				while (s < Linea.LENGTH) {
					double far = Math.max(1, Math.hypot(a[0] - eye.x, a[1] - eye.z));
					s = Math.min(Linea.LENGTH, s + Math.clamp(far * 0.025, 1.5, 28));
					double[] b = Linea.column(s, side * Linea.HALF);
					double by = Linea.ropeY(s);
					strip(last, out, eye, a[0], ay, a[1], b[0], by, b[1], near, light);
					a = b;
					ay = by;
				}
			}
			// round the two wheels
			for (int end = 0; end < 2; end++) {
				double s0 = end == 0 ? 0 : Linea.LENGTH, y = Linea.ropeY(s0), sign = end == 0 ? -1 : 1;
				double[] a = Linea.column(s0, -Linea.HALF);
				for (int k = 1; k <= 12; k++) {
					double t = Math.PI * k / 12, along = s0 + sign * Linea.HALF * Math.sin(t), across = -Linea.HALF * Math.cos(t);
					double[] b = Linea.column(along, across);
					strip(last, out, eye, a[0], y, a[1], b[0], y, b[1], near, light);
					a = b;
				}
			}
		});
	}

	private static void strip(PoseStack.Pose pose, VertexConsumer out, Vec3 eye, double x0, double y0, double z0, double x1, double y1, double z1, double near, int light) {
		Vec3 a = view(eye, x0, y0, z0, near), b = view(eye, x1, y1, z1, near);
		double far = Math.sqrt(Math.min(a.lengthSqr(), b.lengthSqr()));
		if (far > GONE) {
			return;
		}
		Vec3 along = b.subtract(a), across = along.cross(a).normalize().scale(Math.max(0.035, far * 0.0011) / 2);
		if (Double.isNaN(across.x)) {
			return;
		}
		int alpha = (int) (255 * Math.clamp((GONE - far) / 2500, 0, 1));
		vertex(pose, out, a.subtract(across), 0, 0, alpha, light);
		vertex(pose, out, a.add(across), 0, 1, alpha, light);
		vertex(pose, out, b.add(across), 1, 1, alpha, light);
		vertex(pose, out, b.subtract(across), 1, 0, alpha, light);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 p, float u, float v, int alpha, int light) {
		out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(255, 255, 255, alpha).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
	}

	/** The yaw of the game for whoever looks up the line. */
	private static float upward() {
		return (float) Math.toDegrees(Math.atan2(-Linea.UX, Linea.UZ));
	}

	/** The head of a pylon; where the blocks of its shaft are not there yet, the shaft too. */
	private static void pylon(ClientLevel level, Linea.Pilone p, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera, double near, int light) {
		Vec3 at = view(camera.pos, p.x(), p.rope(), p.z(), near);
		double far = Math.hypot(p.x() - camera.pos.x, p.z() - camera.pos.z), small = at.length() / Math.max(1, Math.sqrt(Math.pow(p.x() - camera.pos.x, 2) + Math.pow(p.rope() - camera.pos.y, 2) + Math.pow(p.z() - camera.pos.z, 2)));
		if (far > GONE || small == 1 && !camera.cullFrustum.isVisible(new AABB(p.x() - 5, p.rope() - 35, p.z() - 5, p.x() + 5, p.rope() + 1, p.z() + 5))) {
			return;
		}
		pose.pushPose();
		pose.translate(at.x, at.y, at.z);
		pose.scale((float) small, (float) small, (float) small);
		pose.rotateDegrees(Axis.YP, 180 - upward());
		pose.pushPose();
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5, 0);
		nodes.submitModel(testata, LOOK, pose, testata.renderType(TrapaniIds.id("textures/entity/funivia/testata.png")), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0);
		pose.popPose();
		int bx = (int) Math.floor(p.x()), bz = (int) Math.floor(p.z());
		if (!level.hasChunk(bx >> 4, bz >> 4)) {
			double ground = TerrainModel.groundBlock(p.x(), p.z()) + 1, high = p.rope() - 2.9 - ground;
			pose.translate(0, -(p.rope() - ground), 0);
			pose.scale(-1, (float) -high, 1);
			pose.translate(0, -1.5, 0);
			nodes.submitModel(fusto, LOOK, pose, fusto.renderType(TrapaniIds.id("textures/entity/funivia/fusto.png")), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0);
		}
		pose.popPose();
	}

	/** The wheel and the rails of a station, when one is near it: the wheel turns while the rope runs. */
	private static void station(boolean valley, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera, double clock, boolean running, int light) {
		double x = valley ? Linea.VALLE_X : Linea.MONTE_X, z = valley ? Linea.VALLE_Z : Linea.MONTE_Z, y = Linea.ropeY(valley ? 0 : Linea.LENGTH);
		if (Math.hypot(x - camera.pos.x, z - camera.pos.z) > WHEELS || !camera.cullFrustum.isVisible(new AABB(x - 16, y - 3, z - 16, x + 16, y + 3, z + 16))) {
			return;
		}
		pose.pushPose();
		pose.translate(x - camera.pos.x, y - camera.pos.y, z - camera.pos.z);
		// the rails go from the wheel towards the line
		pose.rotateDegrees(Axis.YP, 180 - upward() + (valley ? 0 : 180));
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5, 0);
		nodes.submitModel(binari, LOOK, pose, binari.renderType(TrapaniIds.id("textures/entity/funivia/binari.png")), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0);
		wheel.yRot = running ? (float) (clock * Linea.FAST / Linea.HALF % (2 * Math.PI)) * (valley ? 1 : -1) : 0;
		nodes.submitModel(ruota, LOOK, pose, ruota.renderType(TrapaniIds.id("textures/entity/funivia/ruota.png")), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0);
		pose.popPose();
	}

	/** How open the doors of a cabin are: they open as it slows down at a platform, and shut before it leaves. */
	static float doors(double ticks) {
		double u = ticks % Linea.RIDE, at = Linea.atPlatform();
		double edge = u < at ? at - u : u > Linea.RIDE - at ? u - (Linea.RIDE - at) : -1;
		return edge < 0 ? 0 : (float) Math.clamp(edge / 25, 0, 1);
	}

	private static void cabin(Funivia.Cabina c, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera, double near, double clock, boolean lamps, int light) {
		Linea.Punto p = c.at();
		double dx = p.x() - camera.pos.x, dy = p.y() - camera.pos.y, dz = p.z() - camera.pos.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (far > GONE) {
			return;
		}
		double small = Math.min(1, near / far);
		if (small == 1 && !camera.cullFrustum.isVisible(new AABB(p.x() - 2, p.y() - 1, p.z() - 2, p.x() + 2, p.y() + Linea.HANG + 1, p.z() + 2))) {
			return;
		}
		drawn++;
		float open = doors(c.ticks());
		for (int k = 0; k < 4; k++) {
			LEAVES[k].z = LEAF_Z[k] + (k % 2 == 0 ? -7 : 7) * open;
		}
		int riders = open > 0 ? 0 : Math.max(0, Funivia.riders(c.ride(), c.up()) - players.applyAsInt(c.ride()));
		for (int k = 0; k < 6; k++) {
			RIDERS[k].visible = k < riders;
		}
		// it swings when it leaves the rails, and a little in the wind; it hangs from the grip on the rope
		double left = Math.min(c.ticks() % Linea.RIDE - Linea.inStation(), 0) < 0 ? 999 : c.ticks() % Linea.RIDE - Linea.inStation();
		float swing = (float) (5 * Math.exp(-left / 70) * Math.sin(left * 0.11)), sway = (float) (1.2 * Math.sin(clock * 0.037 + c.number()) * (open > 0 ? 0 : 1));
		pose.pushPose();
		pose.translate(dx * small, dy * small, dz * small);
		pose.scale((float) small, (float) small, (float) small);
		pose.rotateDegrees(Axis.YP, 180 - p.yaw());
		pose.translate(0, Linea.HANG, 0);
		pose.rotateDegrees(Axis.XP, swing);
		pose.rotateDegrees(Axis.ZP, sway);
		pose.translate(0, -Linea.HANG, 0);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5, 0);
		int colour = ARGB.color((int) (255 * Math.clamp((GONE - far) / 2500, 0, 1)), 0xFFFFFF);
		nodes.submitModel(cabina, LOOK, pose, cabina.renderType(TrapaniIds.id("textures/entity/funivia/cabina.png")), light, OverlayTexture.NO_OVERLAY, colour, null, 0);
		if (lamps) {
			nodes.submitModel(cabina, LOOK, pose, RenderTypes.eyes(TrapaniIds.id("textures/entity/funivia/cabina_luci.png")), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, 0);
		}
		pose.popPose();
	}

	// ------------------------------------------------------------------ what one hears

	private static void listen(Minecraft mc) {
		LocalPlayer me = mc.player;
		ClientLevel level = mc.level;
		if (me == null || level == null || level.dimension() != TrapaniWorld.LEVEL || Double.isNaN(smooth)) {
			return;
		}
		double[] where = Linea.along(me.getX(), me.getZ());
		if (Math.abs(where[1]) > 120 || where[0] < -120 || where[0] > Linea.LENGTH + 120) {
			LAST.clear();
			return;
		}
		boolean riding = me.getVehicle() != null && me.getVehicle().getType().builtInRegistryHolder().key().identifier().getPath().equals("cabina_funivia");
		Map<Long, double[]> now = new HashMap<>();
		for (Funivia.Cabina c : Funivia.at(smooth)) {
			Linea.Punto p = c.at();
			double far = Math.hypot(p.x() - me.getX(), p.z() - me.getZ());
			if (far > 90) {
				continue;
			}
			double[] was = LAST.get(c.ride());
			now.put(c.ride(), new double[] {p.s(), doors(c.ticks())});
			if (was == null) {
				continue;
			}
			for (Linea.Pilone pylon : Linea.PILONI) {
				if ((was[0] - pylon.s()) * (p.s() - pylon.s()) < 0) {
					level.playLocalSound(pylon.x(), pylon.rope(), pylon.z(), ROLLERS, SoundSource.AMBIENT, riding && far < 4 ? 0.9f : 0.6f, 0.95f + (c.number() % 5) * 0.02f, false);
				}
			}
			if (was[1] == 0 && doors(c.ticks()) > 0 || was[1] == 1 && doors(c.ticks()) < 1) {
				level.playLocalSound(p.x(), p.y() + 1, p.z(), DOORS, SoundSource.AMBIENT, 0.5f, 1f, false);
			}
		}
		LAST.clear();
		LAST.putAll(now);
		long tick = level.getGameTime();
		if (tick % 80 == 0 && Funivia.running(smooth)) {
			for (boolean valley : new boolean[] {true, false}) {
				double x = valley ? Linea.VALLE_X : Linea.MONTE_X, z = valley ? Linea.VALLE_Z : Linea.MONTE_Z;
				if (Math.hypot(x - me.getX(), z - me.getZ()) < 30) {
					level.playLocalSound(x, Linea.ropeY(valley ? 0 : Linea.LENGTH), z, STATION, SoundSource.AMBIENT, 0.7f, 1f, false);
				}
			}
		}
		if (riding && tick % 140 == 0 && me.getY() - TerrainModel.groundBlock(me.getX(), me.getZ()) > 10) {
			level.playLocalSound(me.getX(), me.getY() + 1, me.getZ(), WIND, SoundSource.AMBIENT, 0.6f, Mth.nextFloat(level.getRandom(), 0.9f, 1.1f), false);
		}
	}
}
