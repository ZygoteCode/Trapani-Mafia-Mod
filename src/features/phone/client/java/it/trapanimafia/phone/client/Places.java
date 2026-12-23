package it.trapanimafia.phone.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.client.Navigator;
import it.trapanimafia.world.guide.Bottega;
import it.trapanimafia.world.guide.Guida;
import it.trapanimafia.world.guide.Orari;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What the guide and the map of the phone say of a place, and what one does with it. */
final class Places {
	static final int GREEN = 0xFF2E9E5B, RED = 0xFFB8483C, INK = 0xFF20242B, GREY = 0xFF6B7380;

	private Places() {
	}

	static String language() {
		return Minecraft.getInstance().getLanguageManager().getSelected();
	}

	/** The time of the town: {day, hour}. */
	static double[] now() {
		Minecraft mc = Minecraft.getInstance();
		long clock = mc.level == null ? 0 : mc.level.getOverworldClockTime();
		return new double[] {CityCalendar.day(clock), CityCalendar.hour(clock)};
	}

	static MutableComponent name(Guida.Found f) {
		return f.name() == null ? Component.translatable(f.kindKey()) : Component.literal(f.name());
	}

	/** "Farmacia · 120 m". */
	static Component what(Guida.Found f) {
		MutableComponent out = f.name() == null ? Component.empty() : Component.translatable(f.kindKey()).append(" · ");
		return out.append(far(f));
	}

	static Component far(Guida.Found f) {
		var p = Minecraft.getInstance().player;
		boolean there = p != null && p.level().dimension() == TrapaniWorld.LEVEL;
		return there ? it.trapanimafia.world.route.DirectionsText.distance(f.distance(p.getX(), p.getZ())) : Component.literal("-");
	}

	/** "Aperto fino alle 13:00", "Chiuso, apre alle 16:30", or null for what has no hours. */
	static Component hours(Guida.Found f) {
		PoiKind kind = f.poi();
		if (!Orari.kept(kind)) {
			return null;
		}
		double[] now = now();
		long day = (long) now[0];
		Bottega.Motivo why = Bottega.di(kind, f.ref(), day).motivo();
		if (why == Bottega.Motivo.TURNO) {
			return Component.translatable("trapani_mafia.bottega.turno");
		}
		boolean open = Bottega.aperta(kind, f.ref(), day, now[1]);
		double next = Bottega.prossima(kind, f.ref(), day, now[1]);
		if (!open && (why == Bottega.Motivo.FERIE || why == Bottega.Motivo.LUTTO || why == Bottega.Motivo.RIPOSO)) {
			return Component.translatable("trapani_mafia.bottega." + why.key());
		}
		if (next < 0) {
			return Component.translatable(open ? "trapani_mafia.guida.aperto" : "trapani_mafia.guida.chiuso_oggi");
		}
		return Component.translatable(open ? "trapani_mafia.guida.aperto_fino" : "trapani_mafia.guida.apre", Orari.clock(next));
	}

	static boolean open(Guida.Found f) {
		double[] now = now();
		return Bottega.aperta(f.poi(), f.ref(), (long) now[0], now[1]);
	}

	/** A point of the map that is no place: the street and the number nearest to it. */
	static Guida.Found point(CityRepository.Loaded city, int x, int z) {
		CityPlaces.Here here = CityPlaces.describe(city, x + 0.5, z + 0.5);
		String name = here.place() != null ? here.place() : here.street() == null ? here.quarter() : here.number() == null ? here.street() : here.street() + " " + here.number();
		return new Guida.Found("punto:" + x + "," + z, name == null ? "Trapani" : name, here.kindKey() == null ? "trapani_mafia.guida.punto" : here.kindKey(), null, null, 0x4A5260, x, z);
	}

	/** Leads there along the streets: the phone goes back in the pocket. */
	static void guide(Guida.Found f) {
		Navigator.go(name(f), f.x(), f.z(), f.colour());
		if (!f.id().startsWith("punto") && !f.id().startsWith("oggi")) {
			Preferiti.went(f.id());
		}
		Minecraft.getInstance().gui.setScreen(null);
	}

	/** Takes there at once, where the server lets players do it. */
	static void take(Guida.Found f) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && !f.id().startsWith("punto")) {
			mc.player.connection.sendCommand(f.command());
			mc.gui.setScreen(null);
		}
	}

	/** A button of the phone; with the Sicilian language the Italian shows on hover. */
	static void button(GuiGraphicsExtractor g, Font font, Component label, int x, int y, int w, int h, int colour) {
		g.fill(x + 1, y, x + w - 1, y + h, colour);
		g.fill(x, y + 1, x + w, y + h - 1, colour);
		g.centeredText(font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
		it.trapanimafia.client.Talianu.hover(g, font, label, x, y, w, h);
	}
}
