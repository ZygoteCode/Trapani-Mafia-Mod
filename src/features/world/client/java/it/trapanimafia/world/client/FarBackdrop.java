package it.trapanimafia.world.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.Nebbia;
import it.trapanimafia.world.Panorama;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;

/**
 * Draws the far horizon behind the chunks (TF-17): the {@link Panorama} of the place where the camera is, at the end of the
 * sky, so that the game's own fog fades the last chunks into it. The picture is made again on another thread every few steps;
 * in between it is shifted with the camera, at its true distances made small around the eye, which nobody can tell. By day
 * it has the light of the sky, by night the lamps of the houses; rain, scirocco and the cloud of Erice hide it.
 */
public final class FarBackdrop {
	/** The world beyond the chunks made this much smaller round the eye: 45 km come to some four hundred blocks. */
	private static final float SMALL = 1 / 110f;
	/** Blocks the camera moves, along the ground and up or down, before a new picture. */
	private static final double ALONG = 20, UP = 6;
	/** The part of the view distance from which the picture begins: under the last chunks, in case some have not come yet. */
	private static final double FROM = 0.55;
	/** Bytes of a corner: three floats and a colour. */
	private static final int CORNER = 16;

	private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
			.withLocation(TrapaniIds.id("pipeline/far_backdrop"))
			.withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withVertexShader("core/position_color").withFragmentShader("core/position_color")
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
			.withPrimitiveTopology(PrimitiveTopology.QUADS)
			.withCull(false)
			.build();

	/** A picture ready for the graphics card. */
	private record Ready(double x, double y, double z, double nearest, double cloud, ByteBuffer land, int corners, ByteBuffer lamps, int lampCorners) {
	}

	private static CompletableFuture<Ready> making;
	private static Ready shown;
	private static GpuBuffer land, lamps;
	private static boolean broken;

	/** Whether a shader pack of Iris is on. */
	private static BooleanSupplier pack = () -> false;
	/** The packs put the light of the day on top of the colours, that already have it: they start this much darker. */
	private static final float UNDER_A_PACK = 0.52f;

	static {
		if (FabricLoader.getInstance().isModLoaded("iris")) {
			iris();
		}
	}

	private FarBackdrop() {
	}

	/** Iris leaves out what it does not know when a shader pack is on: by the door it keeps for other mods it is told to draw the horizon with the plain colours of the pack, not with those of its sky. */
	private static void iris() {
		try {
			Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi"), program = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
			Object iris = api.getMethod("getInstance").invoke(null);
			api.getMethod("assignPipeline", RenderPipeline.class, program).invoke(iris, PIPELINE, program.getField("BASIC").get(null));
			java.lang.reflect.Method on = api.getMethod("isShaderPackInUse");
			pack = () -> {
				try {
					return (boolean) on.invoke(iris);
				} catch (ReflectiveOperationException e) {
					return false;
				}
			};
		} catch (ReflectiveOperationException | LinkageError e) {
			TrapaniMafiaMod.LOGGER.warn("Iris does not take the far horizon: with a shader pack it is not drawn", e);
		}
	}

	/** The corners of the land and of the sea being shown, 0 before the first picture (for the autotest). */
	public static int corners() {
		return shown == null ? 0 : shown.corners();
	}

	private static boolean wanted(ClientLevel level) {
		return !broken && level != null && level.dimension() == TrapaniWorld.LEVEL;
	}

	/** Before the sky is drawn, called by {@code mixin.SkyRendererMixin}: takes the picture that is ready, asks for the next one. */
	public static void prepare() {
		Minecraft mc = Minecraft.getInstance();
		if (!wanted(mc.level)) {
			return;
		}
		try {
			if (making != null && making.isDone()) {
				Ready ready = making.join();
				making = null;
				if (ready != null) {
					show(ready);
				}
			}
			Vec3 eye = mc.gameRenderer.mainCamera().position();
			double view = mc.options.getEffectiveRenderDistance() * 16, nearest = Math.max(72, view * FROM);
			double cloud = Nebbia.density(Panorama.ERICE_X, Panorama.ERICE_Y, Panorama.ERICE_Z, mc.level.getOverworldClockTime(), mc.level.getRainLevel(1));
			if (making == null && (shown == null || shown.nearest() != nearest || Math.abs(cloud - shown.cloud()) > 0.1 || Math.hypot(eye.x - shown.x(), eye.z - shown.z()) > ALONG || Math.abs(eye.y - shown.y()) > UP)) {
				making = CompletableFuture.supplyAsync(() -> make(eye, nearest, cloud, view), Util.backgroundExecutor());
			}
			if (shown != null) {
				// the shared indices grow here, not while the sky is being drawn
				RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(Math.max(shown.corners(), shown.lampCorners()) / 4 * 6);
			}
		} catch (RuntimeException e) {
			broken = true; // the city goes on without its horizon
			TrapaniMafiaMod.LOGGER.error("The far horizon cannot be drawn", e);
		}
	}

	private static Ready make(Vec3 eye, double nearest, double cloud, double view) {
		Panorama.Mesh mesh = Panorama.from(eye.x, eye.y, eye.z, nearest, cloud, it.trapanimafia.core.TrapaniConfig.get().performance.farHouses ? Math.max(nearest, view - 6) : Double.MAX_VALUE);
		return mesh == null ? null : new Ready(eye.x, eye.y, eye.z, nearest, cloud, bytes(mesh.corners(), mesh.colours()), mesh.vertices(), bytes(mesh.lights(), mesh.lightColours()),
				mesh.lightColours().length);
	}

	/** The corners as the card wants them: where, then red, green, blue and alpha, a byte each. */
	private static ByteBuffer bytes(float[] corners, int[] colours) {
		ByteBuffer out = ByteBuffer.allocateDirect(Math.max(1, colours.length) * CORNER).order(ByteOrder.nativeOrder());
		for (int k = 0; k < colours.length; k++) {
			out.putFloat(corners[3 * k]).putFloat(corners[3 * k + 1]).putFloat(corners[3 * k + 2]);
			out.put((byte) (colours[k] >> 16)).put((byte) (colours[k] >> 8)).put((byte) colours[k]).put((byte) (colours[k] >>> 24));
		}
		return out.position(0);
	}

	private static void show(Ready ready) {
		if (DefaultVertexFormat.POSITION_COLOR.getVertexSize() != CORNER) {
			throw new IllegalStateException("the corners of the game have changed: " + DefaultVertexFormat.POSITION_COLOR.getVertexSize() + " bytes");
		}
		GpuBuffer oldLand = land, oldLamps = lamps;
		land = RenderSystem.getDevice().createBuffer(() -> "Trapani far horizon", GpuBuffer.USAGE_VERTEX, ready.land());
		lamps = RenderSystem.getDevice().createBuffer(() -> "Trapani far lamps", GpuBuffer.USAGE_VERTEX, ready.lamps());
		shown = ready;
		if (oldLand != null) {
			oldLand.close();
			oldLamps.close();
		}
	}

	/** At the end of the sky, called by {@code mixin.SkyRendererMixin}. */
	public static void render(SkyRenderState sky, RenderPass pass) {
		if (!wanted(Minecraft.getInstance().level) || shown == null || shown.corners() == 0) {
			return;
		}
		try {
			draw(sky, pass);
		} catch (RuntimeException e) {
			broken = true;
			TrapaniMafiaMod.LOGGER.error("The far horizon cannot be drawn", e);
		}
	}

	private static void draw(SkyRenderState sky, RenderPass pass) {
		Minecraft mc = Minecraft.getInstance();
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		// the clear air of the day: rain, scirocco and the cloud on the mountain take it away
		long clock = mc.level.getOverworldClockTime();
		double air = (0.3 + 0.7 * sky.rainBrightness) * (1 - Nebbia.density(eye.x, eye.y, eye.z, clock, mc.level.getRainLevel(1)));
		if (CityWeather.of(Math.floorDiv(clock + 6000, 24000)) == CityWeather.Wind.SCIROCCO) {
			air *= 0.55;
		}
		if (air < 0.02) {
			return;
		}
		// as bright as the sky, never quite black, a little of the colour of the sunset on it
		Vector3fc blue = sky.skyColor;
		float day = Math.clamp((0.3f * blue.x() + 0.5f * blue.y() + 0.2f * blue.z()) / 0.65f, 0f, 1f), light = (0.07f + 0.93f * day) * (pack.getAsBoolean() ? UNDER_A_PACK : 1);
		Vector4fc dusk = sky.sunriseAndSunsetColor;
		float glow = 0.35f * dusk.w() * (0.35f + 0.65f * day);
		Vector4f colour = new Vector4f(light * (0.92f + 0.08f * day) + glow * dusk.x(), light * (0.95f + 0.05f * day) + glow * dusk.y() * 0.6f, light + glow * dusk.z() * 0.3f, (float) air);
		draw(pass, land, shown.corners(), eye, colour);
		float night = Math.clamp(1.25f - 2.2f * day, 0f, 1f);
		if (night > 0.02f && shown.lampCorners() > 0) {
			draw(pass, lamps, shown.lampCorners(), eye, new Vector4f(1, 1, 1, night * (float) Math.sqrt(air)));
		}
	}

	private static void draw(RenderPass pass, GpuBuffer corners, int count, Vec3 eye, Vector4f colour) {
		Matrix4fStack stack = RenderSystem.getModelViewStack();
		stack.pushMatrix();
		stack.translate((float) (shown.x() - eye.x) * SMALL, (float) (shown.y() - eye.y) * SMALL, (float) (shown.z() - eye.z) * SMALL).scale(SMALL);
		GpuBufferSlice transform = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(stack), colour);
		stack.popMatrix();
		RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
		int n = count / 4 * 6;
		pass.pushDebugGroup(() -> "Trapani far horizon");
		pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
		RenderSystem.bindDefaultUniforms(pass);
		pass.setUniform("DynamicTransforms", transform);
		pass.setVertexBuffer(0, corners.slice());
		pass.setIndexBuffer(indices.getBuffer(n), indices.type());
		pass.drawIndexed(n, 1, 0, 0, 0);
		pass.popDebugGroup();
	}
}
