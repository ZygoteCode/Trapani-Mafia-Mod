package it.trapanimafia.client.test;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.Riparo;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.DatapackLoadFailureScreen;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Headless-style client integration test driver, enabled with {@code -Dtrapani.autotest=<scenario>}.
 * It creates a fresh single-player world, runs a scenario made of timed steps (server work, waits,
 * screenshots, assertions), prints {@code [TRAPANI-AUTOTEST] ALL PASSED} or the failures, and quits.
 * Gradle checks the marker (see build.gradle, task runAutotest*).
 *
 * <p>The steps come in parts, one for each class that gives them: {@code -Dtrapani.autotest.parti=City,Town} runs only those, in that order ({@code -Dtrapani.autotest.parti=} none), and
 * {@code -Dtrapani.autotest.mondo=<folder>} opens a world that has already been saved. {@link #regista} takes over when the steps are over: with it the game stays on and does what it is told.
 */
public final class ClientAutotest {
	public static final String PROPERTY = "trapani.autotest";
	private static final String PARTS_ONLY = System.getProperty("trapani.autotest.parti"), WORLD = System.getProperty("trapani.autotest.mondo");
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
	/** The steps of each part, by the name of the class that gives them without its ending: City, Town, Arredi. */
	private static final Map<String, List<Step>> PARTS = new LinkedHashMap<>();
	/** What goes on when the steps are over, tick by tick, until it says that it has finished. */
	private static Step director;
	private static java.util.function.BooleanSupplier cut = () -> false;
	private static Context context;
	private static int stepIndex;
	private static int titleTicks;
	private static boolean worldRequested;
	private static boolean finished;
	private static int waitingForWorld;
	/** How many of the things that have failed under their roof have been counted. */
	private static int guasti;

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
		parte(name, StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass().getSimpleName().replaceAll("(Autotest|Client)$", ""), steps);
	}

	/** The same with a name for the part: a long one is better cut in some. */
	public static void parte(String name, String part, List<Step> steps) {
		if (!name.equals(System.getProperty(PROPERTY))) {
			return;
		}
		PARTS.computeIfAbsent(part, k -> new ArrayList<>()).addAll(steps);
		if (PARTS_ONLY == null) {
			add(part, steps);
		}
		if (!armed) {
			armed = true;
			ClientTickEvents.END_CLIENT_TICK.register(ClientAutotest::tick);
		}
		TrapaniMafiaMod.LOGGER.info(TAG + "scenario '{}', part {}: {} steps (total {})", name, part, steps.size(), STEPS.size());
	}

	/** Whether a scenario is being run at all. */
	public static boolean active() {
		return System.getProperty(PROPERTY) != null;
	}

	/** Gives the game to somebody once the steps are over: it goes on until they say that it is enough. They can also say, at any moment, that what is left of the steps is not wanted. */
	public static void regista(Step who, java.util.function.BooleanSupplier enough) {
		director = who;
		cut = enough;
	}

	/** Puts the steps of a part at the end of those to be done; false if there is none with that name. */
	public static boolean part(String name) {
		List<Step> steps = PARTS.get(name);
		if (steps == null) {
			return false;
		}
		add(name, steps);
		return true;
	}

	/** The names of the parts. */
	public static java.util.Set<String> parts() {
		return PARTS.keySet();
	}

	/** The steps of a part between two lines of the log: how long it took and how many of its checks failed. */
	private static void add(String part, List<Step> steps) {
		long[] from = new long[2];
		STEPS.add(ctx -> {
			from[0] = System.nanoTime();
			from[1] = ctx.failures.size();
			ctx.log("PART " + part + ": " + steps.size() + " steps");
			return true;
		});
		STEPS.addAll(steps);
		STEPS.add(ctx -> {
			ctx.log("PART " + part + " done in " + (System.nanoTime() - from[0]) / 1_000_000_000L + " s, " + (ctx.failures.size() - from[1]) + " failed");
			return true;
		});
	}

	private static void tick(Minecraft mc) {
		if (finished) {
			return;
		}
		if (!worldRequested) {
			if (mc.gui.screen() instanceof TitleScreen && ++titleTicks == 40) {
				worldRequested = true;
				context = new Context(mc);
				if (PARTS_ONLY != null) {
					for (String p : PARTS_ONLY.split(",")) {
						if (!p.isBlank() && !part(p.strip())) {
							context.fail("no part " + p + " among " + PARTS.keySet());
						}
					}
				}
				if (WORLD != null) {
					mc.createWorldOpenFlows().openWorld(WORLD, () -> context.fail("the world " + WORLD + " does not open"));
					context.log("opening world " + WORLD);
					return;
				}
				LevelSettings settings = new LevelSettings("trapani-autotest", GameType.CREATIVE,
						new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
				mc.createWorldOpenFlows().createFreshLevel("trapani-autotest-" + System.currentTimeMillis(), settings,
						SelectWorldScreen.TEST_OPTIONS, WorldPresets::createTestWorldDimensions, new TitleScreen());
				context.log("creating world");
			}
			return;
		}
		if (mc.player == null || mc.level == null || context == null) {
			if (context != null && (++waitingForWorld > 20 * 180 || mc.gui.screen() instanceof DatapackLoadFailureScreen)) {
				context.fail("the world does not load: " + (mc.gui.screen() == null ? "three minutes" : mc.gui.screen().getClass().getSimpleName() + " after " + waitingForWorld / 20 + " s"));
				finish(mc);
			}
			return;
		}
		mc.options.pauseOnLostFocus = false;
		if (mc.gui.screen() instanceof PauseScreen) {
			mc.gui.setScreen(null);
		}
		if (stepIndex < STEPS.size() && mc.level.getGameTime() % 20 == 0 && cut.getAsBoolean()) {
			context.log("the rest of the steps is left out");
			stepIndex = STEPS.size();
		}
		if (stepIndex >= STEPS.size()) {
			boolean over = true;
			if (director != null) {
				try {
					over = director.run(context);
				} catch (RuntimeException e) {
					context.fail("the director threw " + e);
					TrapaniMafiaMod.LOGGER.error(TAG + "director failed", e);
					over = false;
				}
			}
			if (over) {
				finish(mc);
			}
			return;
		}
		context.stepTicks++;
		if (mc.level.getGameTime() % 10 == 0) {
			ParoleMancanti.guarda().forEach(k -> context.fail("no words for " + k));
		}
		List<String> broken = Riparo.guasti();
		for (; guasti < broken.size(); guasti++) {
			context.fail("GUASTO " + broken.get(guasti));
		}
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
