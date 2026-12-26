package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.Aeromodello;
import it.trapanimafia.forze.ForzeSuoni;
import it.trapanimafia.forze.Sistema;
import it.trapanimafia.forze.Ventomuto;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Draws the model aeroplane over the long range, and lets one hear it (phase 28 [FA-46]). No entity carries it: {@link Aeromodello} says where it is at any tick of the clock. */
final class Modellino {
	private static final double LONTANO = 260, SENTE = 110;
	private static final ModelLayerLocation VUOTO = new ModelLayerLocation(TrapaniIds.id("aeromodello_vuoto"), "main");
	private static Corpo<Double> body;
	private static EntityModelSet baked;
	private static Ronzio noise;

	private Modellino() {
	}

	static void register() {
		ModelLayerRegistry.registerModelLayer(VUOTO, () -> LayerDefinition.create(new MeshDefinition(), 16, 16));
		LevelRenderEvents.COLLECT_SUBMITS.register(Modellino::submit);
		ClientTickEvents.END_CLIENT_TICK.register(Modellino::tick);
	}

	private static it.trapanimafia.client.mesh.Mezzo.Moto<Double> moto(ModelPart root) {
		ModelPart b = root.hasChild("body") ? root.getChild("body") : root, prop = b.hasChild("elica") ? b.getChild("elica") : null;
		return time -> {
			if (prop != null) {
				prop.zRot = (float) (time * 1.9 % (Math.PI * 2));
			}
		};
	}

	/** Where it is now: {x, y, z, yaw, pitch, roll}, or null when it is not up. */
	static double[] adesso(ClientLevel level, double partial) {
		if (level == null || level.dimension() != TrapaniWorld.LEVEL || !Sistema.POLIGONO.acceso()) {
			return null;
		}
		long clock = level.getOverworldClockTime();
		double high = Ventomuto.vola(CityCalendar.day(clock), CityCalendar.hour(clock));
		return high <= 0 ? null : Aeromodello.dove(clock + partial, high);
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		double[] at = adesso(mc.level, partial);
		if (at == null) {
			return;
		}
		Vec3 eye = context.levelState().cameraRenderState.pos;
		if (Math.hypot(at[0] - eye.x, at[2] - eye.z) > LONTANO) {
			return;
		}
		if (mc.getEntityModels() != baked) {
			baked = mc.getEntityModels();
			body = new Corpo<>(mc, VUOTO, "aeromodello", Modellino::moto, null, TrapaniIds.id("textures/entity/mezzi/aeromodello_0.png"));
		}
		PoseStack pose = context.poseStack();
		pose.pushPose();
		pose.translate(at[0] - eye.x, at[1] - eye.y, at[2] - eye.z);
		pose.rotateDegrees(Axis.YP, (float) (180 - at[3]));
		pose.rotateDegrees(Axis.XP, (float) at[4]);
		pose.rotateDegrees(Axis.ZP, (float) -at[5]);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5, 0);
		body.disegna((double) (mc.level.getGameTime() % 100_000) + partial, 0, pose, context.submitNodeCollector(), LightCoordsUtil.pack(0, 15), 1);
		pose.popPose();
	}

	private static void tick(Minecraft mc) {
		double[] at = mc.player == null ? null : adesso(mc.level, 0);
		if (at != null && (noise == null || noise.isStopped()) && Math.hypot(at[0] - mc.player.getX(), at[2] - mc.player.getZ()) < SENTE) {
			noise = new Ronzio(at);
			mc.getSoundManager().play(noise);
		}
	}

	/** Its little engine, that goes where it goes: higher when it dives, lower when it climbs. */
	private static final class Ronzio extends AbstractTickableSoundInstance {
		Ronzio(double[] at) {
			super(ForzeSuoni.MODELLINO, SoundSource.NEUTRAL, RandomSource.create());
			looping = true;
			delay = 0;
			volume = 0.05f;
			x = at[0];
			y = at[1];
			z = at[2];
		}

		@Override
		public void tick() {
			Minecraft mc = Minecraft.getInstance();
			double[] at = mc.player == null ? null : adesso(mc.level, 0);
			if (at == null || Math.hypot(at[0] - mc.player.getX(), at[2] - mc.player.getZ()) > SENTE * 1.2) {
				stop();
				return;
			}
			x = at[0];
			y = at[1];
			z = at[2];
			volume = Mth.lerp(0.1f, volume, 0.9f);
			pitch = Mth.lerp(0.12f, pitch, 1f - (float) Math.clamp(at[4] * 0.007, -0.22, 0.2));
		}
	}
}
