package it.trapanimafia.phone.client;

import it.trapanimafia.client.Picture;
import it.trapanimafia.client.Talianu;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.client.MapMarkers;
import it.trapanimafia.world.client.MapTiles;
import it.trapanimafia.world.client.Navigator;
import it.trapanimafia.world.guide.Atlante;
import it.trapanimafia.world.guide.Guida;
import it.trapanimafia.world.map.MapLabels;
import it.trapanimafia.world.map.MapView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The map of the phone: the whole region, from the sea bed off Ligny to the top of Erice, to drag and to look at from near and from
 * far. The names of the streets and of the quarters, the places of the Atlante, the goals of the missions, the way one is
 * following. A touch on it says what is there and leads to it.
 */
final class MapApp implements PhoneApps.App {
	/** Blocks for each pixel of the screen, from near to far. */
	private static final double[] ZOOMS = {0.35, 0.6, 1, 1.7, 3, 5.2, 9, 16, 28};
	private static final int FINE = 2, BUTTON = 16;

	private Picture picture;
	private MapView view;
	private int w, h;
	private double cx, cz;
	private int zoom = 2;
	/** Whether the map stays on the player. */
	private boolean follow = true, dragged;
	private Guida.Found chosen;
	private List<MapLabels.Label> labels = List.of();
	private List<Guida.Found> pins = List.of();
	// what the picture shows
	private double shownX, shownZ, shownZoom = -1, shownYaw;
	private int shownTiles;
	private Object shownWalk;
	private long shownWhen, labelled;

	public String id() { return "mappa"; }
	public Component name() { return Component.translatable("trapani_mafia.phone.app.map"); }
	public int color() { return 0xFF4C8C3F; }
	public String glyph() { return ""; }
	public int order() { return 40; }

	@Override
	public void icon(GuiGraphicsExtractor g, Font font, int x, int y) {
		PlaceIcon.PIN.large(g, x, y);
	}

	@Override
	public void onOpen() {
		follow = true;
		chosen = null;
		zoom = 2;
		shownZoom = -1;
	}

	/** Opens the map on a place. */
	static void show(Guida.Found f) {
		if (Minecraft.getInstance().gui.screen() instanceof PhoneScreen phone) {
			for (PhoneApps.App a : PhoneApps.apps()) {
				if (a instanceof MapApp map) {
					phone.open(map);
					map.follow = false;
					map.cx = f.x() + 0.5;
					map.cz = f.z() + 0.5;
					map.zoom = 1;
					map.chosen = f;
				}
			}
		}
	}

	@Override
	public boolean back() {
		if (chosen != null) {
			chosen = null;
			return true;
		}
		return false;
	}

	/** The middle of the map, in blocks, and the place touched last: for the autotest. */
	double[] middle() {
		return new double[] {cx, cz};
	}

	Guida.Found chosen() {
		return chosen;
	}

	// ------------------------------------------------------------------ touching it

	private int cardTop() {
		return h - 44;
	}

	@Override
	public boolean click(double x, double y) {
		dragged = false;
		return x >= 0 && x < w && y >= 0 && y < h;
	}

	@Override
	public void drag(double x, double y, double dx, double dy) {
		if (!dragged && Math.hypot(dx, dy) < 0.5) {
			return;
		}
		dragged = true;
		follow = false;
		move(cx - dx * ZOOMS[zoom], cz - dy * ZOOMS[zoom]);
	}

	private void move(double x, double z) {
		// the whole province, down to Pantelleria
		cx = Math.clamp(x, -7 * CityRepository.SIDE, 7 * CityRepository.SIDE - 1);
		cz = Math.clamp(z, -3 * CityRepository.SIDE, 18 * CityRepository.SIDE - 1);
	}

	@Override
	public boolean wheel(double x, double y, double notches) {
		nearer(notches > 0 ? -1 : 1, x - w / 2.0, y - h / 2.0);
		return true;
	}

	/** Goes a step nearer or farther, keeping under the finger what is there. */
	private void nearer(int step, double dx, double dy) {
		int next = Math.clamp(zoom + step, 0, ZOOMS.length - 1);
		if (next != zoom && !follow) {
			move(cx + dx * (ZOOMS[zoom] - ZOOMS[next]), cz + dy * (ZOOMS[zoom] - ZOOMS[next]));
		}
		zoom = next;
	}

	@Override
	public void release(double x, double y) {
		if (dragged) {
			return;
		}
		if (x >= w - BUTTON - 3 && y >= 3 && y < 3 + 4 * (BUTTON + 3)) {
			switch ((int) ((y - 3) / (BUTTON + 3))) {
				case 0 -> nearer(-1, 0, 0);
				case 1 -> nearer(1, 0, 0);
				case 2 -> follow = true;
				default -> {
					// the way without steps (phase 19 [UL-39])
					it.trapanimafia.world.client.Navigator.stepFree(!it.trapanimafia.world.client.Navigator.stepFree());
					if (Minecraft.getInstance().player != null) {
						Minecraft.getInstance().player.sendOverlayMessage(Component.translatable(it.trapanimafia.world.client.Navigator.stepFree()
								? "trapani_mafia.mappa.senza_gradini" : "trapani_mafia.mappa.con_gradini"));
					}
				}
			}
			return;
		}
		if (chosen != null && y >= cardTop()) {
			int third = (w - 8) / 3;
			if (y >= cardTop() + 25) {
				if (x < third + 2) {
					Places.guide(chosen);
				} else if (x < 2 * third + 4 && !chosen.id().startsWith("punto")) {
					GuideApp.show(chosen);
				} else if (x >= 2 * third + 4) {
					chosen = null;
				}
			}
			return;
		}
		choose(x, y);
	}

	private void choose(double x, double y) {
		if (view == null) {
			return;
		}
		Guida.Found best = null;
		double least = 8;
		for (Guida.Found f : pins) {
			double[] at = view.place(f.x() + 0.5, f.z() + 0.5);
			double d = Math.hypot(at[0] / FINE - x, at[1] / FINE - y);
			if (d < least) {
				least = d;
				best = f;
			}
		}
		for (MapLabels.Label l : labels) {
			if (best == null && l.meta() != null && Math.abs(l.x() - x) < 30 && Math.abs(l.y() - y) < 5) {
				best = Guida.of(l.meta(), Places.language());
			}
		}
		double[] under = view.under(x * FINE, y * FINE);
		CityRepository.Loaded city = CityRepository.ready((int) Math.floor(under[0]), (int) Math.floor(under[1]));
		chosen = best != null ? best : city == null ? null : Places.point(city, (int) Math.floor(under[0]), (int) Math.floor(under[1]));
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int width, int height, int scroll) {
		Minecraft mc = Minecraft.getInstance();
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || mc.player == null) {
			return 0;
		}
		height -= 4;
		if (picture == null || w != width || h != height) {
			if (picture != null) {
				picture.close();
			}
			w = width;
			h = height;
			picture = new Picture("mappa", w * FINE, h * FINE, true);
			view = new MapView(w * FINE, h * FINE, false);
			shownZoom = -1;
		}
		boolean there = mc.level != null && mc.level.dimension() == TrapaniWorld.LEVEL;
		if (follow) {
			move(there ? mc.player.getX() : 0, there ? mc.player.getZ() : 100);
		}
		paint(mc, city, font, there);
		picture.draw(g, x, y, w, h);
		write(g, font, x, y);
		// nearer, farther, back on oneself, the way without steps
		int bx = x + w - BUTTON - 3;
		for (int k = 0; k < 4; k++) {
			int by = y + 3 + k * (BUTTON + 3);
			g.fill(bx, by, bx + BUTTON, by + BUTTON, 0xE0FFFFFF);
			g.outline(bx, by, BUTTON, BUTTON, 0x60202428);
			if (k < 2) {
				g.fill(bx + 4, by + 7, bx + 12, by + 9, Places.INK);
				if (k == 0) {
					g.fill(bx + 7, by + 4, bx + 9, by + 12, Places.INK);
				}
			} else if (k == 2) {
				g.fill(bx + 6, by + 6, bx + 10, by + 10, follow ? 0xFFE53935 : Places.INK);
				g.outline(bx + 4, by + 4, 8, 8, follow ? 0xFFE53935 : Places.INK);
			} else {
				// a wheelchair, drawn in pixels: the head, the back and the seat, the big wheel
				int ink = it.trapanimafia.world.client.Navigator.stepFree() ? 0xFF1565C0 : Places.INK;
				g.fill(bx + 6, by + 2, bx + 8, by + 4, ink);
				g.fill(bx + 6, by + 5, bx + 8, by + 9, ink);
				g.fill(bx + 6, by + 8, bx + 12, by + 10, ink);
				g.fill(bx + 11, by + 10, bx + 13, by + 13, ink);
				g.outline(bx + 3, by + 8, 7, 7, ink);
			}
		}
		scale(g, font, x, y);
		if (chosen != null) {
			card(g, font, x, y + cardTop());
		}
		return height;
	}

	/** The map, the way, the pins and the player, when something has changed since the last time. */
	private void paint(Minecraft mc, CityRepository.Loaded city, Font font, boolean there) {
		long now = System.nanoTime();
		int tiles = MapTiles.INSTANCE.version();
		Navigator.Walk walk = Navigator.walk();
		double yaw = mc.player.getYRot();
		boolean moved = cx != shownX || cz != shownZ || ZOOMS[zoom] != shownZoom || tiles != shownTiles || walk != shownWalk || Math.abs(yaw - shownYaw) > 2;
		if (!moved && now - shownWhen < 1_000_000_000L || now - shownWhen < 25_000_000L) {
			return;
		}
		boolean names = cx != shownX || cz != shownZ || ZOOMS[zoom] != shownZoom || now - labelled > 3_000_000_000L;
		shownX = cx;
		shownZ = cz;
		shownZoom = ZOOMS[zoom];
		shownTiles = tiles;
		shownWalk = walk;
		shownYaw = yaw;
		shownWhen = now;
		double blocks = ZOOMS[zoom] / FINE;
		view.map(MapTiles.INSTANCE, cx, cz, blocks, 180);
		if (names) {
			labelled = now;
			CityRepository.Loaded here = CityRepository.ready((int) cx, (int) cz);
			city = here == null ? city : here;
			pins = around(city);
			float size = size(mc);
			labels = MapLabels.of(city, cx, cz, ZOOMS[zoom], w, h, Places.language(), s -> (int) Math.ceil(font.width(s) * size), (int) Math.ceil(9 * size));
		}
		if (walk != null) {
			view.route(walk.path(), walk.along(), Navigator.at(), 6);
		}
		List<MapView.Pin> out = new ArrayList<>();
		for (Guida.Found f : pins) {
			out.add(new MapView.Pin(f.x() + 0.5, f.z() + 0.5, f.colour(), false));
		}
		view.pins(out, 5);
		out.clear();
		for (MapMarkers.Marker m : MapMarkers.all()) {
			out.add(new MapView.Pin(m.x() + 0.5, m.z() + 0.5, m.colour() & 0xFFFFFF, true));
		}
		if (Navigator.goal() != null) {
			out.add(new MapView.Pin(Navigator.goal().x() + 0.5, Navigator.goal().z() + 0.5, Navigator.goal().colour() & 0xFFFFFF, true));
		}
		if (chosen != null) {
			out.add(new MapView.Pin(chosen.x() + 0.5, chosen.z() + 0.5, 0x20242B, true));
		}
		view.pins(out, 7);
		if (there) {
			view.arrow(mc.player.getX(), mc.player.getZ(), yaw, 9, 0xE53935);
		}
		picture.upload(view.px);
	}

	/** What has a pin: the places of the Atlante, and the shops when one looks closely. */
	private List<Guida.Found> around(CityRepository.Loaded city) {
		List<Guida.Found> out = new ArrayList<>();
		double blocks = ZOOMS[zoom];
		int x0 = (int) (cx - w / 2.0 * blocks), z0 = (int) (cz - h / 2.0 * blocks), x1 = (int) (cx + w / 2.0 * blocks), z1 = (int) (cz + h / 2.0 * blocks);
		if (blocks < 4) {
			for (Atlante.Meta m : Atlante.all()) {
				if (m.x() >= x0 && m.x() <= x1 && m.z() >= z0 && m.z() <= z1) {
					out.add(Guida.of(m, Places.language()));
				}
			}
		}
		if (blocks < 0.8) {
			for (int i : city.index().pois(x0, z0, x1, z1)) {
				Poi p = city.data().pois().get(i);
				if (Guida.Category.of(p.kind()) != null && p.blockX() >= x0 && p.blockX() <= x1 && p.blockZ() >= z0 && p.blockZ() <= z1) {
					out.add(Guida.of(city, p));
				}
			}
		}
		return out;
	}

	/** How big the names are: a whole number of pixels of the screen for each one of the letters, so that they stay sharp. */
	private static float size(Minecraft mc) {
		double gui = mc.getWindow().getGuiScale();
		return (float) (Math.max(1, Math.round(gui * 0.6)) / gui);
	}

	private void write(GuiGraphicsExtractor g, Font font, int x, int y) {
		float size = size(Minecraft.getInstance());
		for (MapLabels.Label l : labels) {
			int colour = switch (l.kind()) {
				case TOWN -> 0xFF20242B;
				case QUARTER -> 0xFF6B5A3E;
				case PLACE -> 0xFF8C2F22;
				case SQUARE -> 0xFF4A5260;
				case STREET -> 0xFF3A404A;
			};
			g.pose().pushMatrix();
			g.pose().translate((float) (x + l.x()), (float) (y + l.y()));
			g.pose().rotate((float) l.angle());
			g.pose().scale(size, size);
			int tx = -font.width(l.text()) / 2;
			for (int[] d : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
				g.text(font, l.text(), tx + d[0], -4 + d[1], 0xC8FFFFFF, false);
			}
			g.text(font, l.text(), tx, -4, colour, false);
			g.pose().popMatrix();
		}
	}

	/** How long a hundred metres are, or a kilometre. */
	private void scale(GuiGraphicsExtractor g, Font font, int x, int y) {
		int[] steps = {10, 25, 50, 100, 250, 500, 1000, 2000};
		int metres = steps[0];
		for (int s : steps) {
			if (s / ZOOMS[zoom] <= 50) {
				metres = s;
			}
		}
		int len = (int) Math.round(metres / ZOOMS[zoom]), by = y + (chosen == null ? h : cardTop()) - 6;
		g.fill(x + 5, by, x + 5 + len, by + 2, 0xD020242B);
		g.fill(x + 5, by - 3, x + 6, by + 2, 0xD020242B);
		g.fill(x + 4 + len, by - 3, x + 5 + len, by + 2, 0xD020242B);
		g.text(font, metres < 1000 ? metres + " m" : metres / 1000 + " km", x + 9 + len, by - 5, 0xFF20242B, false);
	}

	private void card(GuiGraphicsExtractor g, Font font, int x, int y) {
		g.fill(x, y, x + w, y + 44, 0xF5FFFFFF);
		g.fill(x, y, x + w, y + 1, 0x60202428);
		PlaceIcon.of(chosen).draw(g, x + 3, y + 5, chosen.colour());
		g.text(font, it.trapanimafia.client.Corto.di(font, Places.name(chosen).getString(), w - 26), x + 23, y + 5, Places.INK, false);
		g.text(font, it.trapanimafia.client.Corto.di(font, Places.what(chosen).getString(), w - 26), x + 23, y + 15, Places.GREY, false);
		int third = (w - 8) / 3;
		Places.button(g, font, Component.translatable("trapani_mafia.guida.guidami"), x + 2, y + 27, third, 14, Places.GREEN);
		if (!chosen.id().startsWith("punto")) {
			Places.button(g, font, Component.translatable("trapani_mafia.guida.scheda"), x + 4 + third, y + 27, third, 14, 0xFF3D7BD9);
		}
		Places.button(g, font, Component.translatable("trapani_mafia.guida.chiudi"), x + 6 + 2 * third, y + 27, third, 14, 0xFF8A93A0);
		Talianu.hover(g, font, Places.name(chosen), x + 23, y + 5, w - 26, 9);
	}
}
