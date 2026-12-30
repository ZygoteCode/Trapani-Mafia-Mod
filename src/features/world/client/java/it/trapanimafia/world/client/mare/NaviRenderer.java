package it.trapanimafia.world.client.mare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.RiparoClient;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.Nebbia;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.mare.Nave;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio;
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
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the ships where {@link Navigazione} says they are, from the quay to the edge of the sea. No entity carries them: one that is beyond the last chunks is drawn
 * nearer and as much smaller, which the eye cannot tell, so a ship leaves the harbour, grows small, and goes down in the haze with its lamps lit. Near the player its side
 * is hard, and one hears its siren.
 */
public final class NaviRenderer {
	private static final ModelLayerLocation WAKE = layer("scia");
	private static final Identifier FOAM = TrapaniIds.id("textures/entity/nave/scia.png");
	/** The top of the water. */
	private static final double WATER = TrapaniGrid.SEA_SURFACE_Y + 0.89;
	/** The part of the view distance within which a ship is drawn where it is; where the haze begins to take it and where it is gone, in blocks. */
	private static final double TRUE = 0.7, HAZE = 2600, GONE = 7400;
	/** How far a siren carries, in blocks. */
	private static final double HEARD = 1100;
	private static final SoundEvent SIREN = SoundEvent.createVariableRangeEvent(TrapaniIds.id("sirena_nave"));

	private static final class Hull extends Model<Unit> {
		Hull(ModelPart root) {
			super(root, RenderTypes::entityTranslucent);
		}
	}

	private static final Map<Nave, Corpo<Viaggio.Stato>> HULLS = new EnumMap<>(Nave.class);
	private static Hull wake;
	private static EntityModelSet baked;
	private static final it.trapanimafia.client.mesh.Aparte<Map<Nave, Corpo<Viaggio.Stato>>> COSTRUITI = new it.trapanimafia.client.mesh.Aparte<>(NaviRenderer::costruisce);
	private static double lastClock = Double.NaN;
	private static int drawn;

	private NaviRenderer() {
	}

	private static ModelLayerLocation layer(String id) {
		return new ModelLayerLocation(TrapaniIds.id("nave_" + id), "main");
	}

	/** How many ships were drawn in the last frame (for the autotest). */
	public static int drawn() {
		return drawn;
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(layer(Nave.CROCIERA.id), NaviMesh::crociera);
		ModelLayerRegistry.registerModelLayer(layer(Nave.TRAGHETTO.id), NaviMesh::traghetto);
		ModelLayerRegistry.registerModelLayer(layer(Nave.ALISCAFO.id), NaviMesh::aliscafo);
		ModelLayerRegistry.registerModelLayer(layer(Nave.CHIATTA.id), NaviMesh::chiatta);
		for (Nave n : new Nave[] {Nave.ZEFIRA, Nave.MOTOVEDETTA}) { // made of free faces only
			ModelLayerRegistry.registerModelLayer(layer(n.id), () -> net.minecraft.client.model.geom.builders.LayerDefinition.create(new net.minecraft.client.model.geom.builders.MeshDefinition(), 16, 16));
		}
		ModelLayerRegistry.registerModelLayer(WAKE, NaviMesh::scia);
		LevelRenderEvents.COLLECT_SUBMITS.register(NaviRenderer::submit);
		RiparoClient.ogni(NaviRenderer::tick);
	}

	/** The models, when they are there. @return whether they are */
	private static boolean bake(Minecraft mc) {
		EntityModelSet models = mc.getEntityModels();
		if (models != baked) {
			baked = models;
			wake = new Hull(models.bakeLayer(WAKE));
		}
		Map<Nave, Corpo<Viaggio.Stato>> built = COSTRUITI.pronto(mc);
		if (built == null) {
			return false;
		}
		HULLS.putAll(built);
		return true;
	}

	private static Map<Nave, Corpo<Viaggio.Stato>> costruisce(Minecraft mc) {
		Map<Nave, Corpo<Viaggio.Stato>> out = new EnumMap<>(Nave.class);
		for (Nave n : Nave.values()) {
			out.put(n, new Corpo<>(mc, layer(n.id), n.id, NaviRenderer::moto, TrapaniIds.id("textures/entity/nave/" + n.id + "_luci.png"), TrapaniIds.id("textures/entity/nave/" + n.id + ".png")));
		}
		return out;
	}

	/** What of a ship is there only while she lies at the quay (her gangway, her flags), and what turns by itself. */
	private static it.trapanimafia.client.mesh.Mezzo.Moto<Viaggio.Stato> moto(ModelPart root) {
		ModelPart hull = root.hasChild("scafo") ? root.getChild("scafo") : null;
		if (hull == null) {
			return state -> {
			};
		}
		ModelPart gangway = hull.hasChild("passerella") ? hull.getChild("passerella") : null, flags = hull.hasChild("pavese") ? hull.getChild("pavese") : null, rooms = hull.hasChild("tuga") ? hull.getChild("tuga") : null,
				radar = rooms != null && rooms.hasChild("radar") ? rooms.getChild("radar") : null;
		return state -> {
			boolean there = state.phase() == Viaggio.Fase.FERMA;
			if (gangway != null) {
				gangway.visible = there;
			}
			if (flags != null) {
				flags.visible = there;
			}
			if (radar != null) {
				radar.yRot = (float) ((System.currentTimeMillis() % 3_200) / 3_200.0 * Math.PI * 2);
			}
		};
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		drawn = 0;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		if (!bake(mc)) {
			return;
		}
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		long now = level.getOverworldClockTime();
		double clock = now + partial;
		CameraRenderState camera = context.levelState().cameraRenderState;
		double hour = CityCalendar.hour(now), air = 1 - Nebbia.density(camera.pos.x, camera.pos.y, camera.pos.z, now, level.getRainLevel(1));
		boolean lamps = hour < 6.6 || hour > 18.4 || level.isRaining();
		double near = mc.options.getEffectiveRenderDistance() * 16 * TRUE;
		for (Viaggio.Stato s : Navigazione.at(clock)) {
			ship(s, context.poseStack(), context.submitNodeCollector(), camera, clock, near, air, lamps);
		}
	}

	private static void ship(Viaggio.Stato s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera, double clock, double near, double air, boolean lamps) {
		Nave n = s.ship();
		double dx = s.x() - camera.pos.x, dy = WATER - camera.pos.y, dz = s.z() - camera.pos.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
		double seen = Math.clamp((GONE - far) / (GONE - HAZE), 0, 1) * Math.clamp(air * 1.2, 0, 1) * s.fade();
		if (seen < 0.02) {
			return;
		}
		double small = Math.min(1, near / far), reach = n.length / 2 + 4;
		if (small == 1 && !camera.cullFrustum.isVisible(new AABB(s.x() - reach, WATER - 8, s.z() - reach, s.x() + reach, WATER + 36, s.z() + reach))) {
			return;
		}
		drawn++;
		// it breathes with the water; a hydrofoil that runs comes out of it, and lifts its nose
		float run = n == Nave.ALISCAFO ? (float) Math.clamp((s.speed() - 0.45) / 0.35, 0, 1) : 0, rest = n == Nave.ALISCAFO ? 0.1f : 0.06f;
		float t = (float) (clock % 100_000), roll = (Mth.sin(t * 0.031f) + 0.5f * Mth.sin(t * 0.053f + 1)) * (n == Nave.ALISCAFO ? 1.3f * (1 - 0.6f * run) : 0.35f), pitch = Mth.sin(t * 0.023f + 2) * (n == Nave.ALISCAFO ? 0.8f : 0.15f) + run * 1.6f;
		if (n.ospita() && s.phase() == Viaggio.Fase.FERMA) { // people stand on her: she does not move under their feet
			roll = pitch = 0;
			rest = 0;
		}
		pose.pushPose();
		pose.translate(dx * small, dy * small, dz * small);
		pose.scale((float) small, (float) small, (float) small);
		pose.rotateDegrees(Axis.YP, 180 - s.yaw());
		int light = LightCoordsUtil.pack(0, 15);
		if (s.speed() > 0.09 && far < 1600) {
			float wide = (float) (n.beam * (1.5 + 0.8 * Math.min(1, s.speed() * 2))), long_ = (float) (n.length * 0.55 + 40 + s.speed() * 190);
			scia(pose, nodes, light, wide, long_, n.length * (run > 0.5 ? 0.2 : 0.47));
		}
		pose.translate(0, (Mth.sin(t * 0.041f) * rest) + run * 1.7, 0);
		pose.rotateDegrees(Axis.ZP, roll);
		pose.rotateDegrees(Axis.XP, pitch);
		pose.scale(-n.scale, -n.scale, n.scale);
		pose.translate(0, -1.5, 0);
		Corpo<Viaggio.Stato> hull = HULLS.get(n);
		hull.disegna(s, 0, pose, nodes, light, (float) seen);
		if (lamps) {
			hull.luci(s, pose, nodes, (float) seen);
		}
		pose.popPose();
	}

	/** The foam a hull leaves behind, so wide and so long, from so far behind its middle: the pose looks where the ship goes. */
	public static void scia(PoseStack pose, SubmitNodeCollector nodes, int light, float wide, float long_, double astern) {
		bake(Minecraft.getInstance());
		pose.pushPose();
		pose.translate(0, 0.05, -astern);
		pose.scale(wide / 3, 1, long_ / 5);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5, 0);
		nodes.submitModel(wake, Unit.INSTANCE, pose, RenderTypes.entityCutout(FOAM), light, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}

	// ------------------------------------------------------------------ what one hears, what one bumps into

	private static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null || mc.level.dimension() != TrapaniWorld.LEVEL) {
			lastClock = Double.NaN;
			return;
		}
		double clock = mc.level.getOverworldClockTime();
		if (clock - lastClock > 0 && clock - lastClock < 40) {
			for (Viaggio v : Navigazione.voyages(clock)) {
				for (double blast : v.sirens()) {
					if (blast > lastClock && blast <= clock) {
						siren(mc, p, v.at(clock));
					}
				}
			}
		}
		lastClock = clock;
		if (!p.isSpectator()) {
			Entity who = p.getVehicle() != null && p.getVehicle().getControllingPassenger() == p ? p.getVehicle() : p.isPassenger() ? null : p;
			if (who != null) {
				for (Viaggio.Stato s : Navigazione.at(clock)) {
					keepOut(who, s);
				}
			}
		}
	}

	/** A siren as loud as it is near, from where the ship is. */
	static void siren(Minecraft mc, LocalPlayer p, Viaggio.Stato s) {
		if (s == null) {
			return;
		}
		Vec3 to = new Vec3(s.x() - p.getX(), 8, s.z() - p.getZ());
		boolean boat = s.ship() == Nave.PESCHERECCIO;
		double far = to.length(), heard = boat ? HEARD * 0.35 : HEARD;
		if (far < heard) {
			Vec3 from = p.position().add(to.scale(Math.min(1, 40 / far)));
			float loud = (float) Math.pow(1 - far / heard, 1.5) * (boat ? 0.6f : 1);
			mc.level.playLocalSound(from.x, from.y, from.z, SIREN, SoundSource.AMBIENT, Math.max(0.05f, loud) * 1.2f, s.ship() == Nave.CROCIERA ? 0.8f : s.ship() == Nave.TRAGHETTO ? 1f : boat ? 1.85f : 1.5f, false);
		}
	}

	/** The side of a ship is hard: who swims or rows against it stays outside. */
	public static void keepOut(Entity who, Viaggio.Stato s) {
		Nave n = s.ship();
		double dx = who.getX() - s.x(), dz = who.getZ() - s.z(), room = who.getBbWidth() / 2 + 0.05;
		if (Math.abs(dx) > n.length || Math.abs(dz) > n.length || who.getY() > WATER + (n.ospita() && s.phase() == Viaggio.Fase.FERMA ? 0.7 : n.beam) || who.getY() < WATER - n.draft - 2) {
			return;
		}
		double a = Math.toRadians(s.yaw()), fx = -Math.sin(a), fz = Math.cos(a), ahead = dx * fx + dz * fz, right = -dx * fz + dz * fx;
		double half = n.beam / 2 * Math.clamp((0.5 - ahead / n.length) * 4 + 0.12, 0, 1) + room;
		if (ahead < -n.length / 2 - room || ahead > n.length / 2 + room || Math.abs(right) >= half) {
			return;
		}
		double side = right >= 0 ? 1 : -1, astern = -n.length / 2 - room, out;
		if (ahead - astern < half - Math.abs(right)) { // nearer to the stern than to the side
			who.setPos(who.getX() + fx * (astern - ahead), who.getY(), who.getZ() + fz * (astern - ahead));
			out = who.getDeltaMovement().x * fx + who.getDeltaMovement().z * fz;
			who.setDeltaMovement(who.getDeltaMovement().subtract(fx * Math.max(0, out), 0, fz * Math.max(0, out)));
			return;
		}
		double move = side * half - right, rx = -fz, rz = fx;
		who.setPos(who.getX() + rx * move, who.getY(), who.getZ() + rz * move);
		out = (who.getDeltaMovement().x * rx + who.getDeltaMovement().z * rz) * side;
		if (out < 0) {
			who.setDeltaMovement(who.getDeltaMovement().subtract(rx * out * side, 0, rz * out * side));
		}
	}

	/** The ships that are somewhere to be seen (for the map and the autotest). */
	public static List<Viaggio.Stato> ships(ClientLevel level) {
		return Navigazione.at(level.getOverworldClockTime());
	}
}
