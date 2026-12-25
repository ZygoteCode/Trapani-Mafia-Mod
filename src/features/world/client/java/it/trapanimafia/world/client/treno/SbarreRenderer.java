package it.trapanimafia.world.client.treno;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.treno.PassaggiALivello;
import it.trapanimafia.world.signals.StreetThings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Unit;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The bars of the level crossings (phase 20 [PV-8], {@link PassaggiALivello}): up, coming down with the bell, down while the train goes by. Each hangs from the case of its gate, where the generator
 * has put one (StreetThings).
 */
public final class SbarreRenderer {
	private static final double VISTA = 96, SENTITA = 40;

	private static Corpo<Unit> bar;
	private static Object baked;
	/** The gates near the player, looked for again now and then: the block of the case and the way it faces. */
	private static List<BlockPos> gates = List.of();
	private static int wait;

	private SbarreRenderer() {
	}

	public static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(SbarreRenderer::submit);
		ClientTickEvents.END_CLIENT_TICK.register(SbarreRenderer::tick);
	}

	private static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null || level.dimension() != TrapaniWorld.LEVEL) {
			gates = List.of();
			return;
		}
		if (--wait <= 0) {
			wait = 40;
			gates = cerca(mc.player.getBlockX(), mc.player.getBlockZ());
		}
		double clock = level.getOverworldClockTime();
		if (level.getGameTime() % 14 == 0) {
			for (BlockPos g : gates) {
				double far = Math.sqrt(g.distToCenterSqr(mc.player.position())), down = far < SENTITA ? PassaggiALivello.chiusura(g.getX(), g.getZ(), clock) : 0;
				if (down > 0 && down < 1) { // the bell rings while they move
					level.playLocalSound(g.getX() + 0.5, g.getY() + 2, g.getZ() + 0.5, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.7f, 1.26f, false);
				}
			}
		}
	}

	private static List<BlockPos> cerca(int x, int z) {
		CityRepository.Loaded here = CityRepository.ready(x, z);
		List<BlockPos> out = new ArrayList<>();
		if (here == null || PassaggiALivello.di(here.data()).stream().noneMatch(c -> Math.hypot(c[0] - x, c[1] - z) < VISTA + 20)) {
			return out;
		}
		int far = (int) VISTA >> 4;
		for (int cz = (z >> 4) - far - 1; cz <= (z >> 4) + far + 1; cz++) {
			for (int cx = (x >> 4) - far - 1; cx <= (x >> 4) + far + 1; cx++) {
				for (StreetThings.Thing t : StreetThings.in(here.data(), here.index(), cx, cz)) {
					if (t.piece().equals("passaggio_livello")) {
						out.add(new BlockPos(t.x(), CityTerrain.streetY(t.x(), t.z()) + 1, t.z()));
					}
				}
			}
		}
		return out;
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || gates.isEmpty() || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		if (baked != mc.getEntityModels()) {
			baked = mc.getEntityModels();
			bar = new Corpo<>(MeshParts.carica(mc.getResourceManager(), TrapaniIds.id("sbarra_ferrovia")), () -> new ModelPart(List.of(), Map.of()), "sbarra_ferrovia", Corpo.fermo(), null,
					TrapaniIds.id("textures/entity/mezzi/sbarra_ferrovia_0.png"));
		}
		CameraRenderState camera = context.levelState().cameraRenderState;
		PoseStack pose = context.poseStack();
		double clock = level.getOverworldClockTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (BlockPos g : gates) {
			BlockState state = level.getBlockState(g);
			if (!state.is(Pieces.block("passaggio_livello"))) {
				continue; // there was no room for it, or somebody has taken it away
			}
			if (g.distToCenterSqr(camera.pos.x, camera.pos.y, camera.pos.z) > VISTA * VISTA || !camera.cullFrustum.isVisible(new AABB(g).inflate(5, 5, 5))) {
				continue;
			}
			Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
			double down = PassaggiALivello.chiusura(g.getX(), g.getZ(), clock), f = down * down * (3 - 2 * down);
			pose.pushPose();
			pose.translate(g.getX() + 0.5 - camera.pos.x, g.getY() - camera.pos.y, g.getZ() + 0.5 - camera.pos.z);
			pose.rotateDegrees(Axis.YP, 180 - facing.toYRot()); // from here on as the piece is drawn, that faces north
			pose.translate(13.3 / 16 - 0.5, 13.6 / 16, 4.5 / 16 - 0.5);
			pose.rotateDegrees(Axis.ZP, (float) (90 - 90 * f)); // over the road, that is on its right
			pose.scale(-1, -1, 1);
			pose.translate(0, -1.5, 0);
			boolean lit = down > 0 && (level.getGameTime() / 10) % 2 == 0;
			bar.disegna(Unit.INSTANCE, 0, pose, context.submitNodeCollector(), LightCoordsUtil.pack(lit ? 15 : level.getBrightness(LightLayer.BLOCK, g.above()), level.getBrightness(LightLayer.SKY, g.above())), 1);
			pose.popPose();
		}
	}
}
