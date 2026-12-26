package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.Cerimonia;
import it.trapanimafia.forze.Drappo;
import it.trapanimafia.forze.Orario;
import it.trapanimafia.forze.Poligono;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.gen.monument.ZonaMilitare;
import it.trapanimafia.world.live.Pieces;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The flags of the yards, that go up in the morning and come down in the evening ({@link Orario#bandiera}): no block carries them, the clock says where they are. */
final class Bandiera {
	private static final Identifier WHITE = TrapaniIds.id("textures/entity/tinta_unita.png");
	private static final double LONTANO = 260;
	/** The ground under each pole, once its square of the map has been read. */
	private static final Map<String, Integer> SUOLO = new HashMap<>();

	private Bandiera() {
	}

	static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(Bandiera::submit);
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Vec3 eye = context.levelState().cameraRenderState.pos;
		long clock = level.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Zona z : ZoneMilitari.aperte()) {
			asta(context, mc, level, eye, z.id(), z.x(0, ZonaMilitare.ASTA_V), z.z(0, ZonaMilitare.ASTA_V), z.varco(), Orario.bandiera(day, hour), day);
		}
		// the red one of the range: up before the first shot, down after the last
		Zona range = it.trapanimafia.forze.Terrequiete.zona();
		if (range != null && it.trapanimafia.forze.Sistema.POLIGONO.acceso()) {
			asta(context, mc, level, eye, "poligono", range.x(CampoManovra.BANDIERA_U, CampoManovra.BANDIERA_V), range.z(CampoManovra.BANDIERA_U, CampoManovra.BANDIERA_V), range.varco(), Poligono.bandiera(day, hour), day, Drappo.ROSSA);
		}
		// the pole that is put up in the square for the two ceremonies: where there is no pole there is no flag
		double square = Cerimonia.bandiera(day, hour);
		if (square > 0 && Math.hypot(eye.x - Cerimonia.ASTA[0], eye.z - Cerimonia.ASTA[1]) < LONTANO && level.getBlockState(new BlockPos(Cerimonia.ASTA[0], CityTerrain.standY(Cerimonia.ASTA[0], Cerimonia.ASTA[1]) + 4, Cerimonia.ASTA[1])).is(Pieces.block("asta_bandiera"))) {
			asta(context, mc, level, eye, "piazza", Cerimonia.ASTA[0], Cerimonia.ASTA[1], Cerimonia.ASTA, square, day);
		}
	}

	/** The cloth on a pole: {@code under} the column whose ground it stands on. */
	private static void asta(LevelSubmitContext context, Minecraft mc, ClientLevel level, Vec3 eye, String id, int px, int pz, int[] under, double high, long day) {
		asta(context, mc, level, eye, id, px, pz, under, high, day, null);
	}

	private static void asta(LevelSubmitContext context, Minecraft mc, ClientLevel level, Vec3 eye, String id, int px, int pz, int[] under, double high, long day, int[] colours) {
		if (high <= 0 || Math.hypot(eye.x - px, eye.z - pz) > LONTANO) {
			return;
		}
		Integer ground = SUOLO.get(id);
		if (ground == null) {
			if (CityRepository.ready(px, pz) == null) {
				return;
			}
			SUOLO.put(id, ground = CityTerrain.standY(under[0], under[1]));
		}
		double seconds = (level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 20.0;
		List<Drappo.Faccia> cloth = colours == null ? Drappo.disegno(px + 0.5, ground, pz + 0.5, high, seconds, CityWeather.of(day)) : Drappo.disegno(px + 0.5, ground, pz + 0.5, high, seconds, CityWeather.of(day), colours);
		int light = LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, new BlockPos(px, ground + 6, pz)), 15);
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.entityCutout(WHITE), (last, out) -> {
			for (Drappo.Faccia f : cloth) {
				faccia(last, out, f, eye, light);
			}
		});
	}

	private static void faccia(PoseStack.Pose pose, VertexConsumer out, Drappo.Faccia f, Vec3 eye, int light) {
		double[] a = f.punti()[0], b = f.punti()[1], c = f.punti()[3];
		double ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
		double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx, len = Math.max(1e-6, Math.sqrt(nx * nx + ny * ny + nz * nz));
		double side = (nx * (a[0] - eye.x) + ny * (a[1] - eye.y) + nz * (a[2] - eye.z)) > 0 ? -1 : 1;
		for (int i = 0; i < 4; i++) {
			double[] p = f.punti()[side > 0 ? i : 3 - i];
			out.addVertex(pose, (float) (p[0] - eye.x), (float) (p[1] - eye.y), (float) (p[2] - eye.z)).setColor(f.colore() >> 16 & 255, f.colore() >> 8 & 255, f.colore() & 255, 255).setUv(0.5f, 0.5f)
					.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, (float) (nx / len * side), (float) (ny / len * side), (float) (nz / len * side));
		}
	}
}
