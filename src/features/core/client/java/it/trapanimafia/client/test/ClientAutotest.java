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

		/** What the server says, asked on its own thread: what it keeps changes under who looks at it from here. */
		public <T> T sul(java.util.function.Function<MinecraftServer, T> ask) {
			java.util.concurrent.atomic.AtomicReference<T> said = new java.util.concurrent.atomic.AtomicReference<>();
			onServer(s -> said.set(ask.apply(s)));
			return said.get();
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

		/** Presses the button of the open screen that says the words of a key; false when there is none. */
		public boolean premi(String key) {
			String words = net.minecraft.network.chat.Component.translatable(key).getString();
			return mc.gui.screen() != null && premi(mc.gui.screen(), words);
		}

		private static boolean premi(net.minecraft.client.gui.components.events.ContainerEventHandler in, String words) {
			for (var l : List.copyOf(in.children())) {
				if (l instanceof net.minecraft.client.gui.components.AbstractWidget w && w.getMessage().getString().equals(words)) {
					var e = new net.minecraft.client.input.MouseButtonEvent(w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0, new net.minecraft.client.input.MouseButtonInfo(0, 0));
					w.mouseClicked(e, false);
					w.mouseReleased(e);
					return true;
				}
				if (l instanceof net.minecraft.client.gui.components.events.ContainerEventHandler c && premi(c, words)) {
					return true;
				}
			}
			return false;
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
			Inceppi.accendi();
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
			ctx.onServer(s -> { // a sky that does not change by itself in the middle of a picture
				if (WORLD == null && s.getWorldData().worldGenSettingsLifecycle() != com.mojang.serialization.Lifecycle.stable()) {
					ctx.fail("the game calls our world experimental: it would ask about it each time one opens it");
				}
				// and a clock that goes on: one part stops it for itself, and after it no ship arrived and no night passed
				for (String line : List.of("gamerule advance_time true", "gamerule advance_weather false", "weather clear")) {
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), line);
				}
			});
			return true;
		});
		STEPS.addAll(steps);
		STEPS.add(ctx -> {
			ctx.log("PART " + part + " done in " + (System.nanoTime() - from[0]) / 1_000_000_000L + " s, " + (ctx.failures.size() - from[1]) + " failed");
			return true;
		});
	}

	private static String chiede = "";

	/** What the game asks before it opens a world (a copy, settings it calls experimental): it is written down, and the answer is to go on. The world of a test is a copy already. */
	private static void domande(Minecraft mc) {
		var screen = mc.gui.screen();
		if (context == null || screen == null || waitingForWorld % 20 != 19 || screen instanceof TitleScreen) {
			return;
		}
		List<net.minecraft.client.gui.components.Button> buttons = screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button).map(c -> (net.minecraft.client.gui.components.Button) c).toList();
		String what = screen.getClass().getSimpleName() + " «" + screen.getTitle().getString() + "» " + buttons.stream().map(b -> b.getMessage().getString()).toList();
		if (!what.equals(chiede)) {
			chiede = what;
			context.log("mentre il mondo si apre: " + what);
		}
		String on = net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton").getString(), yes = net.minecraft.network.chat.CommonComponents.GUI_PROCEED.getString();
		buttons.stream().filter(b -> b.active && (b.getMessage().getString().equals(on) || b.getMessage().getString().equals(yes))).findFirst()
				.ifPresent(b -> b.onPress(new net.minecraft.client.input.KeyEvent(257, 257, 0, false)));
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
						SelectWorldScreen.TEST_OPTIONS, WorldPresets::createNormalWorldDimensions, new TitleScreen()); // a world like the ones of the players, not the flat one of the tests of the game
				context.log("creating world");
			}
			return;
		}
		if (mc.player == null || mc.level == null || context == null) {
			domande(mc);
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
		letta(mc);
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
		if (context.stepTicks > 20 * 240) { // the train to Paceco takes three minutes
			context.fail("step " + stepIndex + " timed out");
			stepIndex++;
			context.stepTicks = 0;
		}
	}

	/** The screens already read, and for how long the one that is open has been. */
	private static final java.util.Set<String> READ = new java.util.HashSet<>();
	private static net.minecraft.client.gui.screens.Screen open;
	private static int openFor;

	/** Every screen of the mod, once it has been open for a moment, is read: whether its words can be. */
	private static void letta(Minecraft mc) {
		var s = mc.gui.screen();
		openFor = s == open ? openFor + 1 : 0;
		open = s;
		boolean question = s instanceof net.minecraft.client.gui.screens.dialog.DialogScreen<?>;
		if (question && openFor == 30) {
			// a question of the game that nobody has asked for: it is read like the others, and put away, or it would be in every picture from here on
			context.log("a window by itself: " + s.getTitle().getString());
			mc.gui.setScreen(null);
			return;
		}
		if (s == null && !mc.gui.hud.isHidden() && mc.level.getGameTime() % 50 == 0) {
			for (String w : Scritte.schermo(mc)) {
				if (READ.add(w.replaceAll("[\\d,.:]+", "#"))) {
					context.fail("sullo schermo " + w);
				}
			}
		}
		if (s == null || openFor != 12 || !question && !s.getClass().getName().startsWith("it.trapanimafia.") || s.getClass().getSimpleName().equals("PhoneScreen")) { // the phone is read page by page
			return;
		}
		for (String w : Scritte.guai(mc, s)) {
			if (READ.add(w)) {
				context.fail(s.getClass().getSimpleName() + " " + w);
			}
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
