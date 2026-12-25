package it.trapanimafia.world.client.mare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.Porti;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.mare.Uscite;
import it.trapanimafia.world.live.mare.Viaggio;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Draws the trawlers of the small ports where {@link Uscite} says they are (phase 20 [PV-22, PV-37]): at their moorings, in a line along the harbour canal, out at sea until the haze takes them.
 * No entity carries them, as for the ships of {@link NaviRenderer}; what one walks on when one goes aboard is laid by the generator, and is not there while the boat is away. They breathe with
 * the water a little; in the evening their lamps are lit; one blast when they cast off, two when they are home.
 */
public final class PescherecciRenderer {
	private static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("nave_peschereccio"), "main");
	private static final Identifier[] HULLS = new Identifier[Porti.LIVREE];
	private static final Identifier LAMPS = TrapaniIds.id("textures/entity/nave/peschereccio_luci.png");
	private static final double WATER = TrapaniGrid.SEA_SURFACE_Y + 0.89;
	/** How many times larger than life the model is: a pixel is an eighth of a block. */
	private static final float SCALE = 2;
	/** How far out of a port its boats are still drawn. */
	private static final double LARGO = 1100;

	private static Corpo<Unit> hull;
	private static EntityModelSet baked;
	private static double lastClock = Double.NaN;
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
		ClientTickEvents.END_CLIENT_TICK.register(PescherecciRenderer::tick);
	}

	/** The boats of the ports one is near enough to see, or none while they are being worked out. */
	private static List<Uscite.Barca> near(double x, double z, double see) {
		Set<String> towns = new LinkedHashSet<>();
		for (Porti.Porto p : Porti.all()) {
			if (p.pescherecci() > 0 && Math.hypot(p.x() - x, p.z() - z) < p.raggio() + LARGO + see) {
				towns.add(p.comune());
			}
		}
		List<Uscite.Barca> out = List.of();
		for (String town : towns) {
			List<Uscite.Barca> boats = Uscite.note(town);
			if (boats != null) {
				List<Uscite.Barca> more = new ArrayList<>(out);
				more.addAll(boats);
				out = more;
			}
		}
		return out;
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
		List<Uscite.Barca> boats = near(camera.pos.x, camera.pos.z, see);
		if (boats.isEmpty()) {
			return;
		}
		EntityModelSet models = mc.getEntityModels();
		if (models != baked) {
			baked = models;
			hull = new Corpo<>(mc, LAYER, "peschereccio", Corpo.fermo(), LAMPS, HULLS);
		}
		long now = level.getOverworldClockTime();
		double clock = now + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), hour = CityCalendar.hour(now);
		float t = (float) (clock % 100_000);
		boolean lamps = hour < 6.4 || hour > 18.6 || level.isRaining();
		PoseStack pose = context.poseStack();
		for (Uscite.Barca b : boats) {
			Viaggio.Stato s = Uscite.dove(b, clock);
			if (s == null) {
				continue;
			}
			double dx = s.x() - camera.pos.x, dy = WATER - camera.pos.y, dz = s.z() - camera.pos.z;
			if (dx * dx + dz * dz > see * see || s.fade() < 0.02f || !camera.cullFrustum.isVisible(new AABB(s.x() - 13, WATER - 2, s.z() - 13, s.x() + 13, WATER + 12, s.z() + 13))) {
				continue;
			}
			drawn++;
			float own = (float) (b.posto().x() * 0.7 + b.posto().z() * 0.3), run = (float) Math.clamp(s.speed() / 0.4, 0, 1);
			var nodes = context.submitNodeCollector();
			int light = LightCoordsUtil.pack(0, 15);
			pose.pushPose();
			pose.translate(dx, dy, dz);
			pose.rotateDegrees(Axis.YP, 180 - s.yaw());
			if (run > 0.2f) {
				NaviRenderer.scia(pose, nodes, light, 9.5f, 12 + 26 * run, 11.5);
			}
			pose.translate(0, Mth.sin(t * 0.037f + own) * (0.025f + 0.05f * run), 0);
			pose.rotateDegrees(Axis.ZP, Mth.sin(t * 0.029f + own) * (0.5f + 0.9f * run));
			pose.rotateDegrees(Axis.XP, Mth.sin(t * 0.047f + own) * 0.8f * run);
			pose.scale(-SCALE, -SCALE, SCALE);
			pose.translate(0, -1.5, 0);
			hull.disegna(Unit.INSTANCE, b.posto().livrea(), pose, nodes, light, s.fade());
			if (lamps) {
				hull.luci(Unit.INSTANCE, pose, nodes, s.fade());
			}
			pose.popPose();
		}
	}

	/** One hears them, and their sides are hard also while they go. */
	private static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null || mc.level.dimension() != TrapaniWorld.LEVEL) {
			lastClock = Double.NaN;
			return;
		}
		double clock = mc.level.getOverworldClockTime();
		List<Uscite.Barca> boats = near(p.getX(), p.getZ(), 0);
		boolean ticks = clock - lastClock > 0 && clock - lastClock < 40;
		Entity who = p.isSpectator() ? null : p.getVehicle() != null && p.getVehicle().getControllingPassenger() == p ? p.getVehicle() : p.isPassenger() ? null : p;
		long day = CityCalendar.day((long) clock);
		for (Uscite.Barca b : boats) {
			if (ticks) {
				double leaves = Uscite.parte(b, day), back = Uscite.torna(b, day);
				for (double blast : new double[] {leaves - 240, back - 420, back - 380}) {
					if (blast > lastClock && blast <= clock) {
						NaviRenderer.siren(mc, p, Uscite.dove(b, clock));
					}
				}
			}
			if (who != null && Math.abs(who.getY() - WATER) < 4) {
				Viaggio.Stato s = Uscite.dove(b, clock);
				if (s != null && s.phase() != Viaggio.Fase.FERMA) {
					NaviRenderer.keepOut(who, s);
				}
			}
		}
		lastClock = clock;
	}
}
