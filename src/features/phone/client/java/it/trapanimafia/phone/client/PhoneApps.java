package it.trapanimafia.phone.client;

import it.trapanimafia.world.client.MapMarkers;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side registry of phone apps and map markers. Features add their own apps (missions, factions...)
 * from their client entrypoints.
 */
public final class PhoneApps {
	/** A phone application drawn inside the phone screen area. */
	public interface App {
		String id();

		Component name();

		int color();

		String glyph();

		int order();

		default int badge() {
			return 0;
		}

		/** Draws what is on the app's square, (cx, cy) being its middle: the letters of {@link #glyph} unless it has a sign. */
		default void icon(GuiGraphicsExtractor g, Font font, int cx, int cy) {
			g.centeredText(font, Component.literal(glyph()), cx, cy - 4, 0xFFFFFFFF);
		}

		default void onOpen() {
		}

		/**
		 * A click inside the app content, in content coordinates (0,0 = top-left of what {@link #render} drew,
		 * scroll included). @return true when handled
		 */
		default boolean click(double x, double y) {
			return false;
		}

		/** The button held while the mouse moves, after a click the app took; same coordinates as {@link #click}. */
		default void drag(double x, double y, double dx, double dy) {
		}

		/** The button let go. */
		default void release(double x, double y) {
		}

		/** The wheel over the app. @return true when the app uses it itself (the map goes nearer and farther) */
		default boolean wheel(double x, double y, double notches) {
			return false;
		}

		/** What the search field of the app says when it is empty; null for an app without one. */
		default Component search() {
			return null;
		}

		/** How much one can write in the field. */
		default int searchLength() {
			return 48;
		}

		/** Asked at every picture: whether what was written in the field has been used, and it is to be emptied. */
		default boolean cleared() {
			return false;
		}

		/** Something was typed in the search field. */
		default void typed(String text) {
		}

		/** Goes back one step inside the app. @return false when there is nowhere to go back to: the phone shows its apps */
		default boolean back() {
			return false;
		}

		/** Draws the app content in the given area; {@code scroll} is in pixels. @return content height */
		int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll);
	}

	/** A point on the map (the free shops, the goal of a mission); {@link #registerGoals} for those worth showing from afar. */
	public record Marker(int x, int z, int color, String label) {
	}

	private static final List<App> APPS = new ArrayList<>();

	private PhoneApps() {
	}

	public static void register(App app) {
		APPS.add(app);
		APPS.sort(Comparator.comparingInt(App::order));
	}

	/** Points shown where they are, on the map of the phone and on the one in the corner. */
	public static void registerMarkers(Supplier<List<Marker>> supplier) {
		markers(supplier, false);
	}

	/** Points that stay on the rim of the minimap when they are farther away. */
	public static void registerGoals(Supplier<List<Marker>> supplier) {
		markers(supplier, true);
	}

	private static void markers(Supplier<List<Marker>> supplier, boolean stay) {
		MapMarkers.register(() -> supplier.get().stream().map(m -> new MapMarkers.Marker(m.x, m.z, m.color, m.label, stay)).toList());
	}

	public static List<App> apps() {
		return APPS;
	}
}
