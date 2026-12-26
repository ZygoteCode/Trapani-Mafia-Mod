package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.Drappo;
import it.trapanimafia.forze.Orario;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.ZonaMilitare;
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
		for (Zona z : ZoneMilitari.aperte()) {
			int px = z.x(0, ZonaMilitare.ASTA_V), pz = z.z(0, ZonaMilitare.ASTA_V);
			if (Math.hypot(eye.x - px, eye.z - pz) > LONTANO) {
				continue;
			}
			long clock = level.getOverworldClockTime(), day = CityCalendar.day(clock);
			double high = Orario.bandiera(day, CityCalendar.hour(clock));
			if (high <= 0) {
				continue;
			}
			Integer ground = SUOLO.get(z.id());
			if (ground == null) {
				if (CityRepository.ready(px, pz) == null) {
					continue;
				}
				SUOLO.put(z.id(), ground = CityTerrain.standY(z.varco()[0], z.varco()[1]));
			}
			double seconds = (level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 20.0;
			List<Drappo.Faccia> cloth = Drappo.disegno(px + 0.5, ground, pz + 0.5, high, seconds, CityWeather.of(day));
			int light = LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, new BlockPos(px, ground + 6, pz)), 15);
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.entityCutout(WHITE), (last, out) -> {
				for (Drappo.Faccia f : cloth) {
					faccia(last, out, f, eye, light);
				}
			});
		}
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
