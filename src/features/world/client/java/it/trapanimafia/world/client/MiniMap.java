package it.trapanimafia.world.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.client.Picture;
import it.trapanimafia.client.TrapaniKeys;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.map.MapView;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * The map in the corner (NC-13): a disc that turns with the player, drawn from the data of the city and not from the blocks, so it
 * knows streets nobody has walked yet; the way to follow in blue, the goals on its rim, the quarter written below. A key (M) goes
 * through near, middle, far and hidden.
 */
public final class MiniMap {
	static final KeyMapping KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.trapani_mafia.minimap", InputConstants.KEY_M, TrapaniKeys.CATEGORY));
	/** On the screen, and how many pixels of the picture for each of them. */
	private static final int SIZE = 86, FINE = 2;
	/** Blocks for each pixel of the picture, near to far; after the last one the map is hidden. */
	private static final double[] ZOOMS = {0.4, 0.8, 2.2};

	private static int zoom = 0;
	private static Picture picture;
	private static MapView view;
	private static String quarter = "";
	// what the picture shows
	private static double shownX, shownZ, shownYaw, shownZoom, shownAt;
	private static int shownTiles = -1, ticks;
	private static long shownWhen;
	private static Object shownWalk;

	private MiniMap() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (KEY.consumeClick()) {
				zoom = (zoom + 1) % (ZOOMS.length + 1);
				if (mc.player != null && zoom == ZOOMS.length) {
					mc.player.sendOverlayMessage(Component.translatable("trapani_mafia.minimap.hidden", KEY.getTranslatedKeyMessage()));
				}
			}
			if (++ticks % 20 == 0) {
				CityRepository.Loaded city = mc.player == null ? null : CityRepository.ready(mc.player.getBlockX(), mc.player.getBlockZ());
				Poi near = city == null ? null : CityPlaces.nearestQuarterPoi(city, mc.player.getBlockX(), mc.player.getBlockZ());
				String name = near == null ? null : city.data().string(near.name());
				quarter = name == null ? "" : name;
			}
		});
		HudElementRegistry.addLast(TrapaniIds.id("minimap"), MiniMap::draw);
	}

	static boolean visible() {
		return zoom < ZOOMS.length;
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (!visible() || mc.player == null || mc.level == null || mc.gui.screen() != null || mc.level.dimension() != TrapaniWorld.LEVEL || CityRepository.get() == null
				|| mc.gui.hud.getDebugOverlay().showDebugScreen()) {
			return;
		}
		if (picture == null) {
			picture = new Picture("minimap", SIZE * FINE, SIZE * FINE, true);
			view = new MapView(SIZE * FINE, SIZE * FINE, true);
		}
		float part = g.partialTicks();
		double x = mc.player.getX(part), z = mc.player.getZ(part), yaw = mc.player.getViewYRot(part);
		paint(mc, x, z, yaw);
		// the effects of the game have the corner when there are any
		boolean good = false, bad = false;
		for (var e : mc.player.getActiveEffects()) {
			if (e.showIcon()) {
				good |= e.getEffect().value().isBeneficial();
				bad |= !e.getEffect().value().isBeneficial();
			}
		}
		int left = g.guiWidth() - SIZE - 6, top = 6 + (bad ? 52 : good ? 26 : 0);
		picture.draw(g, left, top, SIZE, SIZE);
		Font font = mc.font;
		// the north, on the rim
		double a = Math.toRadians(180 - yaw);
		double r = SIZE / 2.0 - 4;
		int nx = (int) Math.round(left + SIZE / 2.0 + Math.sin(a) * r), ny = (int) Math.round(top + SIZE / 2.0 - Math.cos(a) * r);
		g.fill(nx - 4, ny - 5, nx + 4, ny + 4, 0xC0202428);
		g.centeredText(font, "N", nx, ny - 4, 0xFFFFD27A);
		if (!quarter.isEmpty()) {
			int w = font.width(quarter) + 8, mid = left + SIZE / 2;
			int from = Math.min(mid - w / 2, g.guiWidth() - w - 2);
			g.fill(from, top + SIZE + 1, from + w, top + SIZE + 12, 0x90141A22);
			g.text(font, quarter, from + 4, top + SIZE + 3, 0xFFF2E8D5, false);
		}
	}

	/** Draws the picture again when something in it has moved, at most forty times a second. */
	private static void paint(Minecraft mc, double x, double z, double yaw) {
		long now = System.nanoTime();
		int tiles = MapTiles.INSTANCE.version();
		Navigator.Walk walk = Navigator.walk();
		double blocks = ZOOMS[zoom] * (mc.player.isPassenger() && zoom < 2 ? 1.6 : 1), at = Navigator.at();
		double turned = Math.abs(((yaw - shownYaw) % 360 + 540) % 360 - 180);
		boolean moved = Math.hypot(x - shownX, z - shownZ) > blocks * 0.4 || turned > 0.4 || blocks != shownZoom || tiles != shownTiles || walk != shownWalk || Math.abs(at - shownAt) > 2;
		if ((!moved && now - shownWhen < 500_000_000L) || now - shownWhen < 25_000_000L) {
			return;
		}
		shownX = x;
		shownZ = z;
		shownYaw = yaw;
		shownZoom = blocks;
		shownTiles = tiles;
		shownWalk = walk;
		shownAt = at;
		shownWhen = now;
		view.map(MapTiles.INSTANCE, x, z, blocks, yaw);
		if (walk != null) {
			view.route(walk.path(), walk.along(), at, 5.5);
		}
		view.pins(pins(mc, walk), 5.5);
		for (Player p : mc.level.players()) {
			if (p != mc.player && !p.isInvisible() && Math.hypot(p.getX() - x, p.getZ() - z) < SIZE * blocks) {
				view.arrow(p.getX(), p.getZ(), p.getYRot(), 6, 0x2F86B8);
			}
		}
		view.arrow(x, z, yaw, 9, 0xE53935);
		view.rim(0xC9A45C, 0x2A2420);
		picture.upload(view.px);
	}

	private static List<MapView.Pin> pins(Minecraft mc, Navigator.Walk walk) {
		List<MapView.Pin> out = new ArrayList<>();
		for (MapMarkers.Marker m : MapMarkers.all()) {
			out.add(new MapView.Pin(m.x() + 0.5, m.z() + 0.5, m.colour() & 0xFFFFFF, m.stay()));
		}
		Navigator.Goal goal = walk != null ? walk.goal() : Navigator.goal();
		if (goal != null) {
			out.add(new MapView.Pin(goal.x() + 0.5, goal.z() + 0.5, goal.colour() & 0xFFFFFF, true));
		}
		return out;
	}
}
