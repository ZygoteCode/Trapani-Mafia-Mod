package it.trapanimafia.client.test;

import it.trapanimafia.TrapaniMafiaMod;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Headless-style client integration test driver, enabled with {@code -Dtrapani.autotest=<scenario>}.
 * It creates a fresh single-player world, runs a scenario made of timed steps (server work, waits,
 * screenshots, assertions), prints {@code [TRAPANI-AUTOTEST] ALL PASSED} or the failures, and quits.
 * Gradle checks the marker (see build.gradle, task runAutotest*).
 */
public final class ClientAutotest {
	public static final String PROPERTY = "trapani.autotest";
	private static final String TAG = "[TRAPANI-AUTOTEST] ";

	/** A step runs on the client thread; returning false keeps it waiting for another tick. */
	public interface Step {
		boolean run(Context ctx);
	}

	public static final class Context {
		public final Minecraft mc;
		public final List<String> failures = new ArrayList<>();
		public int stepTicks;

		Context(Minecraft mc) {
			this.mc = mc;
		}

		public MinecraftServer server() {
			return mc.getSingleplayerServer();
		}

		/** Runs work on the integrated server thread and blocks until done. */
		public void onServer(Consumer<MinecraftServer> work) {
			MinecraftServer server = server();
			if (server == null) {
				fail("server not available");
				return;
			}
			try {
				server.submit(() -> work.accept(server)).get();
			} catch (Exception e) {
				fail("server task failed: " + e);
				TrapaniMafiaMod.LOGGER.error(TAG + "server task failed", e);
			}
		}

		public void check(boolean condition, String message) {
			if (condition) {
				log("OK   " + message);
			} else {
				fail(message);
			}
		}

		public void fail(String message) {
			failures.add(message);
			log("FAIL " + message);
		}

		public void log(String message) {
			TrapaniMafiaMod.LOGGER.info(TAG + message);
		}

		public void screenshot(String name) {
			Screenshot.grab(mc.gameDirectory, "autotest-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
					msg -> log("screenshot " + name + ": " + msg.getString()));
		}
	}

	private static final List<Step> STEPS = new ArrayList<>();
	private static Context context;
	private static int stepIndex;
	private static int titleTicks;
	private static boolean worldRequested;
	private static boolean finished;
	private static int waitingForWorld;

	private ClientAutotest() {
	}

	private static boolean armed;

	/**
	 * Called by feature client entrypoints during client init. Several features may contribute steps to the
	 * same scenario; they run in entrypoint order.
	 */
	public static void scenario(String name, List<Step> steps) {
		if (!name.equals(System.getProperty(PROPERTY))) {
			return;
		}
		STEPS.addAll(steps);
		if (!armed) {
			armed = true;
			ClientTickEvents.END_CLIENT_TICK.register(ClientAutotest::tick);
		}
		TrapaniMafiaMod.LOGGER.info(TAG + "scenario '{}': {} steps (total {})", name, steps.size(), STEPS.size());
	}

	private static void tick(Minecraft mc) {
		if (finished) {
			return;
		}
		if (!worldRequested) {
			if (mc.gui.screen() instanceof TitleScreen && ++titleTicks == 40) {
				worldRequested = true;
				context = new Context(mc);
				LevelSettings settings = new LevelSettings("trapani-autotest", GameType.CREATIVE,
						new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
				mc.createWorldOpenFlows().createFreshLevel("trapani-autotest-" + System.currentTimeMillis(), settings,
						SelectWorldScreen.TEST_OPTIONS, WorldPresets::createTestWorldDimensions, new TitleScreen());
				context.log("creating world");
			}
			return;
		}
		if (mc.player == null || mc.level == null || context == null) {
			if (context != null && ++waitingForWorld > 20 * 180) {
				context.fail("world did not load within 3 minutes");
				finish(mc);
			}
			return;
		}
		mc.options.pauseOnLostFocus = false;
		if (mc.gui.screen() instanceof PauseScreen) {
			mc.gui.setScreen(null);
		}
		if (stepIndex >= STEPS.size()) {
			finish(mc);
			return;
		}
		context.stepTicks++;
		boolean done;
		try {
			done = STEPS.get(stepIndex).run(context);
		} catch (RuntimeException e) {
			context.fail("step " + stepIndex + " threw " + e);
			TrapaniMafiaMod.LOGGER.error(TAG + "step failed", e);
			done = true;
		}
		if (done) {
			stepIndex++;
			context.stepTicks = 0;
		}
		if (context.stepTicks > 20 * 120) {
			context.fail("step " + stepIndex + " timed out");
			stepIndex++;
			context.stepTicks = 0;
		}
	}

	private static void finish(Minecraft mc) {
		finished = true;
		if (context.failures.isEmpty()) {
			context.log("ALL PASSED");
		} else {
			context.log("FAILED " + context.failures.size() + ": " + String.join(" | ", context.failures));
		}
		mc.stop();
	}

	/** Waits a fixed number of ticks. */
	public static Step waitTicks(int ticks) {
		return ctx -> ctx.stepTicks >= ticks;
	}
}
