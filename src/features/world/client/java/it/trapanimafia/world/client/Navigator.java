package it.trapanimafia.world.client;

import it.trapanimafia.client.RiparoClient;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.RoadWorks;
import it.trapanimafia.world.route.Closures;
import it.trapanimafia.world.route.Directions;
import it.trapanimafia.world.route.Directions.Step;
import it.trapanimafia.world.route.Directions.Turn;
import it.trapanimafia.world.route.DirectionsText;
import it.trapanimafia.world.route.GrandeVia;
import it.trapanimafia.world.route.StreetGraph;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Shows the way along the real streets, one thing to do at a time: "tra 30 m gira a destra in Via Torrearsa" (NC-12). Where to go is
 * what the player chose in the guide or on the map of the phone; failing that, what a feature asks for: the goal of a mission, a
 * place of the Memoria. The way is worked out on another thread, again when one strays from it; who drives gets the carriageways and
 * the one-way streets. The minimap draws the same way.
 */
public final class Navigator {
	/**
	 * Where to go.
	 *
	 * @param title   a line over the directions (the mission), or null
	 * @param colour  of the place on the map and of the panel's edge
	 * @param near    how near one has arrived, in blocks
	 * @param arrived what is said on arrival, without a sound; null for the usual words
	 */
	public record Goal(Component title, Component name, int x, int z, int colour, double near, Component arrived) {
		boolean same(Goal o) {
			return o != null && o.x == x && o.z == z;
		}
	}

	/** The way to a goal, as it was worked out. */
	public record Walk(Goal goal, boolean driving, StreetGraph.Path path, double[] along, List<Step> steps, boolean lunga) {
	}

	private static final Identifier ICONS = TrapaniIds.id("textures/gui/navigatore.png");
	private static final int CELL = 24, CELLS = 12;
	/** Farther than this from the way for a while, and it is worked out again. */
	private static final double ASTRAY = 13;

	private static final List<Supplier<Goal>> ASKING = new CopyOnWriteArrayList<>();
	private static volatile BooleanSupplier driving = () -> false, heavy = () -> false;
	private static boolean lorry;
	private static Goal chosen;
	private static Walk walk;
	private static double at = -1, off;
	private static int ticks, astray, wait, closures;
	private static boolean asked;

	private Navigator() {
	}

	/** A feature that may have somewhere to go: asked in the order of registration when the player has not chosen a place. */
	public static void register(Supplier<Goal> goal) {
		ASKING.add(goal);
	}

	/** Whether the way on foot is worked out without steps nor steep slopes (phase 19 [UL-39]). */
	private static boolean stepFree;

	public static boolean stepFree() {
		return stepFree;
	}

	/** On or off: the way is worked out again. */
	public static void stepFree(boolean on) {
		if (stepFree != on) {
			stepFree = on;
			walk = null;
		}
	}

	/** Who knows whether the player is driving. */
	public static void driving(BooleanSupplier who) {
		driving = who;
	}

	/** Who knows whether the player is at the wheel of a lorry: the way is then that of the heavy vehicles (phase 19 [UL-27]). */
	public static void heavy(BooleanSupplier who) {
		heavy = who;
	}

	/** Goes there: until one arrives, or {@link #stop} is called. */
	public static void go(Component name, int x, int z, int colour) {
		go(new Goal(null, name, x, z, 0xFF000000 | colour, 7, null));
	}

	public static void go(Goal goal) {
		chosen = goal;
	}

	public static void stop() {
		chosen = null;
	}

	/** The place the player chose, or null. */
	public static Goal chosen() {
		return chosen;
	}

	/** Where the panel leads now, or null. */
	public static Goal goal() {
		if (chosen != null) {
			return chosen;
		}
		for (Supplier<Goal> s : ASKING) {
			Goal g = s.get();
			if (g != null) {
				return g;
			}
		}
		return null;
	}

	/** The way being followed, or null. */
	public static Walk walk() {
		return walk;
	}

	/** How far along the way the player is, in metres. */
	public static double at() {
		return at;
	}

	/** What the panel says now, for the autotest; null without a way. */
	public static String saying() {
		Minecraft mc = Minecraft.getInstance();
		return walk == null || mc.player == null ? null : instruction(mc, walk).getString();
	}

	static void register() {
		RiparoClient.ogni(mc -> {
			if (++ticks % 4 == 0) {
				tick(mc);
			}
		});
		HudElementRegistry.addLast(TrapaniIds.id("navigator"), Navigator::draw);
	}

	private static void tick(Minecraft mc) {
		CityRepository.Loaded city = CityRepository.get();
		Goal goal = mc.player == null || mc.level == null || city == null || mc.level.dimension() != TrapaniWorld.LEVEL ? null : goal();
		if (goal == null) {
			walk = null;
			at = -1;
			return;
		}
		double x = mc.player.getX(), z = mc.player.getZ();
		if (Math.hypot(goal.x + 0.5 - x, goal.z + 0.5 - z) < goal.near && goal == chosen) {
			mc.player.sendOverlayMessage(goal.arrived != null ? goal.arrived : Component.translatable("trapani_mafia.nav.arrived", goal.name));
			if (goal.arrived == null) {
				mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, 1.2f, 0.4f));
			}
			chosen = null;
			walk = null;
			return;
		}
		boolean car = driving.getAsBoolean();
		if (lorry != (car && heavy.getAsBoolean())) {
			lorry = !lorry;
			walk = null;
		}
		if (ticks % 20 == 0) {
			long clock = mc.level.getOverworldClockTime();
			RoadWorks.update(CityCalendar.day(clock), CityCalendar.hour(clock));
		}
		boolean changed = car && closures != Closures.version(); // a street has been closed, or opened again
		closures = Closures.version();
		if (walk != null && (!goal.same(walk.goal) || walk.driving != car || changed)) {
			walk = null;
			at = -1;
			wait = 0;
		}
		if (walk != null) {
			Directions.Progress here = Directions.progress(walk.path, walk.along, x, z, at);
			off = here.off();
			if (off > 45) {
				// a taxi, a jump: look at the whole of it, and if it is no use make another
				here = Directions.progress(walk.path, walk.along, x, z, -1);
				off = here.off();
			}
			at = here.at();
			// the last metres, from the street to the door, are not along the way
			// the big roads of the province are drawn with fewer points than they have
			boolean lost = off > (walk.lunga ? 70 : car ? ASTRAY + 8 : ASTRAY);
			astray = lost ? astray + 1 : 0;
		}
		if (wait > 0) {
			wait--;
		}
		if ((walk == null || astray > 6) && !asked && wait == 0) {
			work(mc, goal, car, x, z);
		}
	}

	private static void work(Minecraft mc, Goal goal, boolean car, double x, double z) {
		asked = true;
		CompletableFuture.supplyAsync(() -> {
			// in the same town along its streets, from one to another along the roads of the province (phase 20 [PV-38])
			CityRepository.Loaded here = CityRepository.at((int) Math.floor(x), (int) Math.floor(z)), there = CityRepository.at(goal.x, goal.z);
			if (here == null || there == null || here.data() != there.data() || Math.hypot(goal.x - x, goal.z - z) > GrandeVia.FAR) {
				GrandeVia.Lunga far = GrandeVia.of(x, z, goal.x + 0.5, goal.z + 0.5, car);
				return far == null ? null : new Walk(goal, car, far.path(), Directions.along(far.path()), far.steps(), true);
			}
			return along(here, goal, car, x, z);
		}, Util.backgroundExecutor()).whenCompleteAsync((made, error) -> {
			asked = false;
			wait = made == null ? 40 : 6; // without a way one tries again later, from somewhere else
			astray = 0;
			if (made != null) {
				walk = made;
				at = -1;
			} else if (walk != null) { // one has left the old way, and there is no other: from an island only the direction
				walk = null;
				at = -1;
			}
		}, mc);
	}

	/** The way inside a dataset: the city, a square of the province. */
	private static Walk along(CityRepository.Loaded city, Goal goal, boolean car, double x, double z) {
		StreetGraph graph = car && lorry ? StreetGraph.heavy(city.data(), city.index()) : car ? StreetGraph.driving(city.data(), city.index()) : stepFree ? StreetGraph.stepFree(city.data(), city.index()) : StreetGraph.of(city.data(), city.index());
		StreetGraph.Path path = graph.walk(x, z, goal.x + 0.5, goal.z + 0.5);
		if (path == null || path.size() < 2) {
			return null;
		}
		return new Walk(goal, car, path, Directions.along(path), Directions.of(path, city.data(), CityTerrain::streetY), false);
	}

	// ------------------------------------------------------------------ the panel

	/** Where the player looks, against where the way goes on: 0 straight on, 180 the other way. */
	private static double turned(Minecraft mc, Walk w) {
		double[] a = Directions.at(w.path, w.along, Math.max(0, at)), b = Directions.at(w.path, w.along, Math.max(0, at) + 7);
		if (Math.hypot(b[0] - a[0], b[1] - a[1]) < 1) {
			return 0;
		}
		double to = Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[1] - a[1]));
		return ((to - mc.player.getYRot()) % 360 + 540) % 360 - 180;
	}

	private static Component instruction(Minecraft mc, Walk w) {
		double here = Math.max(0, at);
		int k = Directions.shown(w.steps, here);
		Step s = w.steps.get(k);
		if (Math.abs(turned(mc, w)) > 110 && s.at() - here > 12) {
			return Component.translatable("trapani_mafia.nav.back", DirectionsText.name(current(w, here)));
		}
		return DirectionsText.say(s, w.goal.name);
	}

	/** The street one is along. */
	private static Directions.Way current(Walk w, double here) {
		Directions.Way way = w.steps.getFirst().way();
		for (Step s : w.steps) {
			if (s.at() <= here + 2 && !s.turn().arrival()) {
				way = s.way();
			}
		}
		return way;
	}

	private static int icon(Turn turn) {
		return switch (turn) {
			case START, STRAIGHT -> 0;
			case SLIGHT_LEFT -> 1;
			case LEFT -> 2;
			case SHARP_LEFT -> 3;
			case SLIGHT_RIGHT -> 4;
			case RIGHT -> 5;
			case SHARP_RIGHT -> 6;
			case UP -> 7;
			case DOWN -> 8;
			case ARRIVE, ARRIVE_LEFT, ARRIVE_RIGHT -> 9;
		};
	}

	private static final int LARGO = 196;

	/** Where its panel begins, for who writes on the left of it; the end of the screen when there is none. */
	static int sinistra(int screen) {
		Walk w = walk;
		return (w != null ? w.goal : goal()) == null ? screen : (screen - LARGO) / 2;
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.gui.screen() != null || mc.level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Walk w = walk;
		Goal goal = w != null ? w.goal : goal();
		if (goal == null) {
			return;
		}
		Font font = mc.font;
		double here = Math.max(0, at), left;
		Component what, how;
		int icon;
		float spin = 0;
		if (w == null) {
			// no way yet: the direction as the crow flies
			double dx = goal.x + 0.5 - mc.player.getX(), dz = goal.z + 0.5 - mc.player.getZ();
			left = Math.hypot(dx, dz);
			spin = (float) Math.toRadians(Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
			icon = 0;
			what = goal.name;
			how = DirectionsText.distance(left);
		} else {
			left = Math.max(0, w.path.metres() - here);
			int k = Directions.shown(w.steps, here);
			Step s = w.steps.get(k);
			double turned = turned(mc, w), to = Math.max(0, s.at() - here);
			what = capital(instruction(mc, w).getString());
			how = to < 7 ? Component.translatable("trapani_mafia.nav.now") : DirectionsText.distance(to);
			boolean back = Math.abs(turned) > 110 && to > 12;
			icon = back ? 11 : s.ring() ? 10 : to > 90 && !s.turn().arrival() ? 0 : icon(s.turn());
			if (back) {
				how = Component.literal("");
			}
		}
		int width = LARGO, textWidth = width - 46;
		List<FormattedCharSequence> lines = font.split(what, textWidth);
		if (lines.size() > 2) {
			lines = lines.subList(0, 2);
		}
		boolean title = goal.title != null;
		int x = (g.guiWidth() - width) / 2, y = 6, top = y + (title ? 12 : 0);
		int h = (title ? 12 : 0) + 8 + Math.max(2, lines.size()) * 10 + 12;
		g.fill(x, y, x + width, y + h, 0xB0141A22);
		if (title) {
			g.centeredText(font, goal.title, g.guiWidth() / 2, y + 4, 0xFFFFE08A);
		}
		g.pose().pushMatrix();
		g.pose().translate(x + 20, top + 15);
		g.pose().rotate(spin);
		g.blit(GuiPipeline.TEXTURED, ICONS, -12, -12, icon * CELL, 0f, CELL, CELL, CELL * CELLS, CELL);
		g.pose().popMatrix();
		g.centeredText(font, how, x + 20, top + 28, 0xFFFFD27A);
		int ty = top + 5;
		for (FormattedCharSequence l : lines) {
			g.text(font, l, x + 42, ty, 0xFFF7F2E6, false);
			ty += 10;
		}
		Component rest = w == null ? Component.translatable("trapani_mafia.nav.working")
				: Component.translatable("trapani_mafia.nav.rest", DirectionsText.distance(left), Integer.toString(minutes(left, w.driving)));
		g.text(font, it.trapanimafia.client.Corto.di(font, goal.name.getString(), textWidth - font.width(rest) - 8), x + 42, y + h - 12, 0xFFB8C0CC, false);
		g.text(font, rest, x + width - 5 - font.width(rest), y + h - 12, 0xFF8FB7F2, false);
		// how much of it is done
		double all = w == null ? 1 : w.path.metres();
		g.fill(x, y + h - 2, x + width, y + h, 0x60FFFFFF);
		g.fill(x, y + h - 2, x + (int) Math.round(width * Math.clamp(1 - left / Math.max(1, all), 0, 1)), y + h, goal.colour);
	}

	private static int minutes(double metres, boolean car) {
		return car ? (int) Math.max(1, Math.round(metres / 11 / 60)) : Directions.minutes(metres);
	}

	private static Component capital(String s) {
		return Component.literal(s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1));
	}
}
