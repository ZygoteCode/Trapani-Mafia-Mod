package it.trapanimafia.forze;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.mare.Nave;
import it.trapanimafia.world.live.mare.Rotta;
import it.trapanimafia.world.live.mare.Viaggio;
import it.trapanimafia.world.live.mare.Viaggio.Fase;
import it.trapanimafia.world.live.mare.Viaggio.Ormeggio;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The launch of the coast guard and whom it goes out to (phase 28 [FA-40]): a hired boat whose engine has died, a windsurfer too tired to go home, a turtle in an old net, a buoy that has broken its chain. Nobody is hurt and nobody is
 * chased; there are no arms aboard. Where everything is at a moment follows from when it began and when somebody called: pure, the same on both sides.
 */
public final class GuardiaCostiera {
	/** What there is out there: the boats one sees are all drawn by the screen. */
	public enum Caso {
		GOMMONE("gommone_fermo"), SURF("surf"), TARTARUGA("tartaruga"), BOA("boa_persa");

		/** The name of its model. */
		public final String mesh;

		Caso(String mesh) {
			this.mesh = mesh;
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** A piece of sea: where, and the way there from the quay. */
	record Zona(String id, int x, int z, double[][] via) {
	}

	/** Who will need help on a day, where, from when. */
	record Intervento(Caso caso, int zona, double ora) {
	}

	/** What is going on: who, where, since when one can see them, when somebody has called (-1: nobody yet). On the clock of the town. */
	public record Stato(int caso, int zona, long da, long chiamata) {
		public static final Stato NIENTE = new Stato(-1, 0, 0, -1);

		public boolean niente() {
			return caso < 0;
		}

		public Caso quale() {
			return Caso.values()[Math.floorMod(caso, Caso.values().length)];
		}
	}

	/** How long after a call they cast off, how much slower they come back with something behind them. */
	static final double PRONTI = 70, TRAINO = 1.35;
	private static Ormeggio molo;
	private static List<Zona> zone;
	private static int estate, altrimenti;
	private static double dalle, alle, aspetta;
	private static long lavora, resta;
	private static final java.util.Map<Integer, Rotta[]> VIE = new java.util.concurrent.ConcurrentHashMap<>();

	private GuardiaCostiera() {
	}

	private static synchronized void leggi() {
		if (molo != null) {
			return;
		}
		try (InputStream in = GuardiaCostiera.class.getResourceAsStream("/data/trapani_mafia/forze/mare.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), quay = o.getAsJsonObject("capitaneria"), what = o.getAsJsonObject("interventi");
			List<Zona> out = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("zone")) {
				JsonObject z = e.getAsJsonObject();
				JsonArray at = z.getAsJsonArray("dove"), way = z.getAsJsonArray("via");
				double[][] points = new double[way.size()][];
				for (int k = 0; k < points.length; k++) {
					points[k] = new double[] {way.get(k).getAsJsonArray().get(0).getAsDouble(), way.get(k).getAsJsonArray().get(1).getAsDouble()};
				}
				out.add(new Zona(z.get("id").getAsString(), at.get(0).getAsInt(), at.get(1).getAsInt(), points));
			}
			zone = List.copyOf(out);
			estate = what.get("estate").getAsInt();
			altrimenti = what.get("altrimenti").getAsInt();
			dalle = what.getAsJsonArray("ore").get(0).getAsDouble();
			alle = what.getAsJsonArray("ore").get(1).getAsDouble();
			aspetta = what.get("aspetta").getAsDouble();
			lavora = what.get("lavora").getAsLong();
			resta = what.get("resta").getAsLong();
			JsonArray at = quay.getAsJsonArray("molo"), along = quay.getAsJsonArray("lungo");
			// alongside, with the bow to the west: the way out
			double ax = along.get(0).getAsDouble(), az = along.get(1).getAsDouble(), off = quay.get("scarto").getAsDouble(), nx = az, nz = -ax;
			molo = new Ormeggio("capitaneria", at.get(0).getAsDouble() + nx * off, at.get(1).getAsDouble() + nz * off, (float) Math.toDegrees(Math.atan2(-ax, az)), nx, nz);
		} catch (IOException | NullPointerException e) {
			throw new IllegalStateException("mare.json", e);
		}
	}

	/** Where the launch lies when it has nothing to do. */
	public static Ormeggio molo() {
		leggi();
		return molo;
	}

	static List<Zona> zone() {
		leggi();
		return zone;
	}

	/** How long somebody waits before somebody else than a player calls, in hours. */
	static double aspetta() {
		leggi();
		return aspetta;
	}

	/** Who will need them on a day, or null: more often in the season of the bathing; never when the sea keeps everybody ashore. */
	static Intervento di(long day) {
		leggi();
		if (day < 1 || CityWeather.of(day) == CityWeather.Wind.MAESTRALE || CityCalendar.solemn(day) || Allerte.di(day).motivo() == Allerte.Motivo.PIOGGIA && Allerte.di(day).almeno(Allerte.Livello.ARANCIONE)) {
			return null;
		}
		boolean summer = DailyEvents.bathing(day);
		long h = CityHash.mix(day * 0x9E3779B97F4A7C15L + 0x1530);
		if (Math.floorMod(h, 100L) >= (summer ? estate : altrimenti)) {
			return null;
		}
		// nobody hires a rubber boat nor surfs in winter
		Caso[] who = summer ? Caso.values() : new Caso[] {Caso.TARTARUGA, Caso.BOA};
		return new Intervento(who[(int) Math.floorMod(h >>> 9, (long) who.length)], (int) Math.floorMod(h >>> 17, (long) zone.size()), dalle + Math.floorMod(h >>> 25, 1000L) / 1000.0 * (alle - dalle));
	}

	/** The way out to a piece of sea, and the way back. */
	private static Rotta[] vie(int zone_) {
		leggi();
		return VIE.computeIfAbsent(zone_, k -> {
			Zona z = zone.get(k);
			double[][] out = new double[z.via.length + 2][], back = new double[z.via.length + 2][];
			out[0] = new double[] {molo.x(), molo.z()};
			System.arraycopy(z.via, 0, out, 1, z.via.length);
			out[out.length - 1] = new double[] {z.x + 7, z.z + 5}; // beside them, not on top of them
			for (int n = 0; n < out.length; n++) {
				back[n] = out[out.length - 1 - n];
			}
			return new Rotta[] {new Rotta(out, Nave.MOTOVEDETTA, false, molo.yaw(), true), new Rotta(back, Nave.MOTOVEDETTA, true, molo.yaw(), true)};
		});
	}

	/** When they cast off, get there, turn for home, are back, and when it is all over. On the clock of the town; nothing of it before somebody has called. */
	public static double[] tempi(Stato s) {
		Rotta[] way = vie(s.zona);
		double off = s.chiamata + PRONTI, there = off + way[0].duration(), home = there + lavora, back = home + way[1].duration() * (s.quale() == Caso.TARTARUGA ? 1 : TRAINO);
		return new double[] {off, there, home, back, back + resta};
	}

	/** Where the launch is at a moment. */
	public static Viaggio.Stato barca(Stato s, double clock) {
		Ormeggio m = molo();
		if (s.niente() || s.chiamata < 0) {
			return new Viaggio.Stato(Nave.MOTOVEDETTA, m.x(), m.z(), m.yaw(), 0, Fase.FERMA);
		}
		double[] t = tempi(s);
		if (clock < t[0] || clock >= t[3]) {
			return new Viaggio.Stato(Nave.MOTOVEDETTA, m.x(), m.z(), m.yaw(), 0, Fase.FERMA);
		}
		Rotta[] way = vie(s.zona);
		double slow = s.quale() == Caso.TARTARUGA ? 1 : TRAINO;
		Rotta.Punto p = clock < t[1] ? way[0].at(clock - t[0]) : clock < t[2] ? way[0].at(way[0].duration()) : way[1].at((clock - t[2]) / slow);
		double speed = clock < t[1] ? p.speed() : clock < t[2] ? 0 : p.speed() / slow;
		// at the place it turns round while they work
		float yaw = p.yaw();
		if (clock >= t[1] && clock < t[2]) {
			float home = way[1].at(0).yaw();
			double f = Math.clamp((clock - t[1]) / (t[2] - t[1]), 0, 1), turn = ((home - yaw + 180) % 360 + 360) % 360 - 180;
			yaw += (float) (turn * f * f * (3 - 2 * f));
		}
		return new Viaggio.Stato(Nave.MOTOVEDETTA, p.x(), p.z(), yaw, speed, clock < t[1] ? Fase.PARTE : clock < t[2] ? Fase.ACCOSTA : Fase.ARRIVA);
	}

	/** Where who needed help is: {x, z, yaw, height over the water}, or null when there is nobody to be seen any more. */
	public static double[] chi(Stato s, double clock) {
		if (s.niente() || clock < s.da) {
			return null;
		}
		Zona z = zone().get(s.zona);
		double[] t = s.chiamata < 0 ? null : tempi(s);
		if (t == null || clock < t[2]) { // it drifts about its place
			double a = (clock - s.da) / 900.0;
			return new double[] {z.x + 5 * Math.sin(a) - 0.5, z.z + 4 * Math.cos(a * 0.7) - 4, 40 * Math.sin(a * 0.6) + 60, 0};
		}
		if (clock >= t[4]) {
			return null;
		}
		Viaggio.Stato boat = barca(s, clock);
		if (s.quale() == Caso.TARTARUGA) { // in her tub on the deck; once ashore she is in the one on the quay
			double[] at = boat.point(-5.2, 0);
			return clock < t[3] ? new double[] {at[0], at[1], boat.yaw() + 90, 1.25} : null;
		}
		double[] at = boat.point(-(s.quale() == Caso.GOMMONE ? 13 : 11), 0);
		return new double[] {at[0], at[1], boat.yaw(), 0};
	}

	/** Whether something is out there to be told of: seen, and nobody has called. */
	static boolean daChiamare(Stato s, double clock) {
		return !s.niente() && s.chiamata < 0 && clock >= s.da;
	}

	/** Whether they are back at the quay with somebody. */
	static boolean rientrati(Stato s, double clock) {
		if (s.niente() || s.chiamata < 0) {
			return false;
		}
		double[] t = tempi(s);
		return clock >= t[3] && clock < t[4];
	}
}
