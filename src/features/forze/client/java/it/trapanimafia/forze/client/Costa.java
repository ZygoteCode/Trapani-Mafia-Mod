package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.RiparoClient;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.GuardiaCostiera;
import it.trapanimafia.forze.GuardiaCostiera.Caso;
import it.trapanimafia.forze.GuardiaCostiera.Stato;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.client.mare.NaviRenderer;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.mare.Nave;
import it.trapanimafia.world.live.mare.Viaggio;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/** Draws the launch of the coast guard, at its quay or out, and whoever it goes out to (phase 28 [FA-40]). No entity carries them: {@link GuardiaCostiera} says where they are. */
final class Costa {
	/** What a frame knows of the launch: its lamps flash while it goes out. */
	private record Lampi(boolean accesi, double tempo) {
	}

	private static final double WATER = TrapaniGrid.SEA_SURFACE_Y + 0.89, LONTANO = 1_500;
	private static final ModelLayerLocation VUOTO = new ModelLayerLocation(TrapaniIds.id("costa_vuoto"), "main");
	private static final SoundEvent HORN = SoundEvent.createVariableRangeEvent(TrapaniIds.id("tromba_barca"));
	static Stato stato = Stato.NIENTE;
	private static final it.trapanimafia.client.mesh.Aparte<Corpo<Lampi>> BARCA = new it.trapanimafia.client.mesh.Aparte<>(mc -> corpo(mc, "motovedetta"));
	private static final it.trapanimafia.client.mesh.Aparte<Map<Caso, Corpo<Lampi>>> CASI = new it.trapanimafia.client.mesh.Aparte<>(mc -> {
		Map<Caso, Corpo<Lampi>> out = new EnumMap<>(Caso.class);
		for (Caso c : Caso.values()) {
			out.put(c, corpo(mc, c.mesh));
		}
		return out;
	});
	private static double last = Double.NaN;
	private static int drawn;

	private Costa() {
	}

	/** How many were drawn in the last frame (for the autotest). */
	static int drawn() {
		return drawn;
	}

	static void register() {
		ModelLayerRegistry.registerModelLayer(VUOTO, () -> LayerDefinition.create(new MeshDefinition(), 16, 16));
		LevelRenderEvents.COLLECT_SUBMITS.register(Costa::submit);
		RiparoClient.ogni(Costa::tick);
	}

	private static Corpo<Lampi> corpo(Minecraft mc, String mesh) {
		Identifier none = TrapaniIds.id("textures/entity/mezzi/" + mesh + "_0.png");
		return new Corpo<>(mc, VUOTO, mesh, Costa::moto, TrapaniIds.id("textures/entity/mezzi/" + mesh + "_luci.png"), none);
	}

	private static it.trapanimafia.client.mesh.Mezzo.Moto<Lampi> moto(ModelPart root) {
		ModelPart body = root.hasChild("body") ? root.getChild("body") : root, hull = body.hasChild("scafo") ? body.getChild("scafo") : body;
		ModelPart radar = hull.hasChild("radar") ? hull.getChild("radar") : null, one = hull.hasChild("lampo_0") ? hull.getChild("lampo_0") : null, two = hull.hasChild("lampo_1") ? hull.getChild("lampo_1") : null;
		ModelPart right = body.hasChild("pinna_destra") ? body.getChild("pinna_destra") : null, left = body.hasChild("pinna_sinistra") ? body.getChild("pinna_sinistra") : null;
		return s -> {
			if (radar != null) {
				radar.yRot = (float) (s.tempo * 0.16 % (Math.PI * 2));
			}
			if (one != null && two != null) { // one after the other, small when they are off
				boolean first = s.accesi && (int) (s.tempo / 4) % 4 == 0, second = s.accesi && (int) (s.tempo / 4) % 4 == 2;
				one.xScale = one.yScale = one.zScale = first ? 1.25f : 0.8f;
				two.xScale = two.yScale = two.zScale = second ? 1.25f : 0.8f;
			}
			if (right != null && left != null) {
				right.zRot = (float) (0.14 * Math.sin(s.tempo * 0.09));
				left.zRot = -right.zRot;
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
		Corpo<Lampi> boat = BARCA.pronto(mc);
		Map<Caso, Corpo<Lampi>> casi = CASI.pronto(mc);
		if (boat == null || casi == null) {
			return;
		}
		double clock = level.getOverworldClockTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), near = mc.options.getEffectiveRenderDistance() * 16 * 0.7, hour = CityCalendar.hour((long) clock);
		Vec3 eye = context.levelState().cameraRenderState.pos;
		Viaggio.Stato b = GuardiaCostiera.barca(stato, clock);
		boolean out = b.phase() != Viaggio.Fase.FERMA, dark = hour < 6.6 || hour > 18.4;
		disegna(context.poseStack(), context.submitNodeCollector(), boat, new Lampi(out, clock % 100_000), eye, near, b.x(), b.z(), b.yaw(), 0, clock, 0.55f, (float) Math.clamp(b.speed() / 1.2, 0, 1), b, out || dark);
		double[] who = GuardiaCostiera.chi(stato, clock);
		if (who != null) {
			disegna(context.poseStack(), context.submitNodeCollector(), casi.get(stato.quale()), new Lampi(false, clock % 100_000), eye, near, who[0], who[1], (float) who[2], who[3], clock + 37, who[3] > 0 ? 0.2f : 1.3f, 0, null, false);
		}
	}

	private static void disegna(PoseStack pose, SubmitNodeCollector nodes, Corpo<Lampi> body, Lampi state, Vec3 eye, double near, double x, double z, float yaw, double high, double clock, float rocks, float run, Viaggio.Stato ship, boolean lamps) {
		double dx = x - eye.x, dy = WATER + high - eye.y, dz = z - eye.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz), seen = Math.clamp((LONTANO - far) / (LONTANO * 0.5), 0, 1);
		if (seen < 0.02) {
			return;
		}
		drawn++;
		double small = Math.min(1, near / far);
		float t = (float) (clock % 100_000), roll = (Mth.sin(t * 0.047f) + 0.6f * Mth.sin(t * 0.083f + 1)) * 2.6f * rocks, pitch = Mth.sin(t * 0.039f + 2) * 1.8f * rocks + run * 4.5f;
		int light = LightCoordsUtil.pack(0, 15);
		pose.pushPose();
		pose.translate(dx * small, dy * small, dz * small);
		pose.scale((float) small, (float) small, (float) small);
		pose.rotateDegrees(Axis.YP, 180 - yaw);
		if (ship != null && ship.speed() > 0.12 && far < 900) {
			NaviRenderer.scia(pose, nodes, light, (float) (Nave.MOTOVEDETTA.beam * 1.9), (float) (12 + ship.speed() * 42), 3);
		}
		pose.translate(0, Mth.sin(t * 0.061f) * 0.09 * rocks + run * 0.28, 0);
		pose.rotateDegrees(Axis.ZP, roll);
		pose.rotateDegrees(Axis.XP, pitch);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5, 0);
		body.disegna(state, 0, pose, nodes, light, (float) seen);
		if (lamps) {
			body.luci(state, pose, nodes, (float) seen);
		}
		pose.popPose();
	}

	/** Its horn when it casts off and when it is back; who swims against its side stays outside. */
	private static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.level.dimension() != TrapaniWorld.LEVEL) {
			last = Double.NaN;
			return;
		}
		double clock = mc.level.getOverworldClockTime();
		Viaggio.Stato b = GuardiaCostiera.barca(stato, clock);
		if (!stato.niente() && stato.chiamata() >= 0 && clock - last > 0 && clock - last < 40) {
			double[] t = GuardiaCostiera.tempi(stato);
			for (double when : new double[] {t[0], t[3]}) {
				double far = Math.hypot(b.x() - mc.player.getX(), b.z() - mc.player.getZ());
				if (when > last && when <= clock && far < 320) {
					mc.level.playLocalSound(b.x(), WATER + 2, b.z(), HORN, SoundSource.AMBIENT, 1.1f, 1.1f, false);
				}
			}
		}
		last = clock;
		if (!mc.player.isSpectator() && !mc.player.isPassenger()) {
			NaviRenderer.keepOut(mc.player, b);
		}
	}
}
