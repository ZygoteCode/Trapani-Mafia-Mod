package it.trapanimafia.usi.sera;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Lavagnette;
import it.trapanimafia.world.live.Lidi;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Where the evening is (phase 22 [CO-5, CO-12...CO-17]): three pubs of ours behind shutters without a name, the bakers with a hatch for the night, the ice-cream shops with the queue, the Marina,
 * the beach that dances; when each is awake and what it puts in the street. Chosen once from the map and from {@code commercio/sera.json}. Pure; any thread.
 */
public final class Posti {
	public enum Tipo {
		PUB, FORNO, GELATERIA, MARINA, LIDO, DISCOTECA
	}

	/** A pub: its days of music by the number of the weekday, 0 Monday. */
	public record Locale(String id, String nome, String chi, int x, int z, int riposo, String band, Set<Integer> musica) {
	}

	/**
	 * A place on the real streets.
	 *
	 * @param ref  the number of the map, 0 for what is ours
	 * @param x    the cell where one stands before it
	 * @param fronte the front it is in, null in the open
	 */
	public record Posto(String id, Tipo tipo, long ref, String nome, int x, int z, int verso, Fronte fronte) {
		int dx() {
			return verso == 1 ? 1 : verso == 3 ? -1 : 0;
		}

		int dz() {
			return verso == 2 ? 1 : verso == 0 ? -1 : 0;
		}
	}

	static final JsonObject DATI = legge();
	public static final List<Locale> LOCALI = locali();
	/** From when the pubs are open and until when at the latest: at one, at two on Friday and Saturday; when the band begins (the pact of the town says when it stops). */
	static final double APRE = 18.5, CHIUDE = 26, SUONA = 21;

	private Posti() {
	}

	private static JsonObject legge() {
		try (var in = new InputStreamReader(Posti.class.getResourceAsStream("/data/trapani_mafia/commercio/sera.json"), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(in).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static List<Locale> locali() {
		List<Locale> out = new ArrayList<>();
		for (JsonElement e : DATI.getAsJsonArray("locali")) {
			JsonObject o = e.getAsJsonObject();
			Set<Integer> nights = new HashSet<>();
			o.getAsJsonArray("musica").forEach(d -> nights.add(d.getAsInt()));
			out.add(new Locale(o.get("id").getAsString(), o.get("nome").getAsString(), o.get("chi").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("riposo").getAsInt(), o.get("band").getAsString(),
					Set.copyOf(nights)));
		}
		return List.copyOf(out);
	}

	public static Locale locale(String id) {
		return LOCALI.stream().filter(l -> l.id.equals(id)).findFirst().orElse(null);
	}

	static double[] coppia(JsonObject o, String key) {
		JsonArray a = o.getAsJsonArray(key);
		return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble()};
	}

	// ------------------------------------------------------------------ when

	/** Whether an evening that goes on past midnight is on: {@code from} and {@code to} count from the midnight before. {@code good} says of which day. */
	static boolean durante(long day, double hour, double from, double to, java.util.function.LongPredicate good) {
		return hour >= from && hour < to && good.test(day) || hour + 24 < to && good.test(day - 1);
	}

	/** The summer of the beaches: from June to the middle of September. */
	public static boolean estate(long day) {
		int m = Tempo.mese(day);
		return m >= 6 && m <= 8 || m == 9 && Tempo.mese(day + 1) == 9;
	}

	public static boolean pub(Locale l, long day, double hour) {
		return hour >= APRE && aperto(l, day) || hour + 24 < chiude(day - 1) && aperto(l, day - 1);
	}

	static boolean aperto(Locale l, long day) {
		return CityCalendar.weekday(day) != l.riposo && !CityCalendar.quiet(day);
	}

	/** At what hour the evening of a day ends for a pub, counted from its midnight before. */
	public static double chiude(long day) {
		return finesettimana(day) ? CHIUDE : CHIUDE - 1;
	}

	/** Friday and Saturday. */
	public static boolean finesettimana(long day) {
		return CityCalendar.weekday(day) == 4 || CityCalendar.weekday(day) == 5;
	}

	/** Whether the band of a pub plays: on its evenings, from nine to the hour the town has agreed. */
	public static boolean musica(Locale l, long day, double hour, double until) {
		return hour >= SUONA && hour < until && suona(l, day) || hour + 24 < Math.min(until, chiude(day - 1)) && suona(l, day - 1);
	}

	/** Whether a pub has music in the evening of a day. */
	public static boolean suona(Locale l, long day) {
		return aperto(l, day) && l.musica.contains(CityCalendar.weekday(day));
	}

	/** The hatch of the baker: from half past eleven to five. */
	public static boolean forno(long day, double hour) {
		return durante(day, hour, 23.5, 29, d -> true);
	}

	/** The queue at the ice-cream shops: after dinner, in summer. */
	public static boolean gelato(long day, double hour) {
		return estate(day) && hour >= 21 && hour < 23.5;
	}

	/** The Marina at night: on Thursday, on Friday and Saturday; in summer every evening. */
	public static boolean marina(long day, double hour) {
		double[] when = coppia(DATI.getAsJsonObject("marina"), "sera");
		return durante(day, hour, when[0], when[1], d -> (estate(d) || CityCalendar.weekday(d) >= 3 && CityCalendar.weekday(d) <= 5) && !CityCalendar.quiet(d));
	}

	private static boolean giorno(JsonObject o, long day) {
		for (JsonElement e : o.getAsJsonArray("giorni")) {
			if (e.getAsInt() == CityCalendar.weekday(day)) {
				return true;
			}
		}
		return false;
	}

	/** The evenings at the lidi. */
	public static boolean lido(long day, double hour) {
		JsonObject o = DATI.getAsJsonObject("lidi");
		double[] when = coppia(o, "sera");
		return estate(day) && giorno(o, day) && !CityCalendar.quiet(day) && hour >= when[0] && hour < when[1];
	}

	/** The party on the sand of the Sunday afternoon. */
	public static boolean festa(long day, double hour) {
		double[] when = coppia(DATI.getAsJsonObject("lidi"), "festa");
		return estate(day) && CityCalendar.weekday(day) == 6 && !CityCalendar.quiet(day) && hour >= when[0] && hour < when[1];
	}

	/** The disco on the beach. */
	public static boolean discoteca(long day, double hour) {
		JsonObject o = DATI.getAsJsonObject("discoteca");
		return durante(day, hour, o.get("dalle").getAsDouble(), o.get("alle").getAsDouble(), d -> estate(d) && giorno(o, d) && !CityCalendar.quiet(d));
	}

	// ------------------------------------------------------------------ where

	/** The places of the city, each found near the point asked for. */
	public static List<Posto> cerca(CityRepository.Loaded city, Set<String> taken) {
		List<Posto> out = new ArrayList<>();
		Set<String> used = new HashSet<>(taken);
		for (Locale l : LOCALI) {
			Fronte best = null;
			for (int reach = 100; best == null && reach <= 400; reach += 100) {
				best = Facciate.del(city, (px, pz) -> "trapani", l.x - reach, l.z - reach, 2 * reach).stream().filter(f -> f.luogo() == null && !f.saracinesche().isEmpty() && f.vicine(1).size() >= 2 && !used.contains(f.id()))
						.min(Comparator.comparingDouble(f -> Math.hypot(f.ingresso().x() - l.x, f.ingresso().z() - l.z))).orElse(null);
			}
			if (best != null) {
				used.add(best.id());
				int[] at = best.davanti();
				out.add(new Posto(l.id, Tipo.PUB, 0, l.nome, at[0], at[1], best.verso(), best));
			}
		}
		vicini(city, "forni", PoiKind.BAKERY, Tipo.FORNO, out);
		vicini(city, "gelaterie", PoiKind.ICE_CREAM, Tipo.GELATERIA, out);
		int n = 0;
		for (JsonElement street : DATI.getAsJsonObject("marina").getAsJsonArray("vie")) {
			int[] at = city.streetMidpoint(street.getAsString());
			if (at != null) {
				out.add(new Posto("marina" + n++, Tipo.MARINA, 0, street.getAsString(), at[0], at[1], 0, null));
			}
		}
		JsonObject disco = DATI.getAsJsonObject("discoteca");
		List<Lidi.Stretch> beaches = Lidi.all(city.data(), city.index()).stream().filter(s -> s.lido).toList();
		Lidi.Stretch dance = beaches.stream().min(Comparator.comparingDouble(s -> Math.hypot(s.x - disco.get("x").getAsInt(), s.z - disco.get("z").getAsInt()))).orElse(null);
		for (Lidi.Stretch s : beaches) {
			boolean dances = s == dance;
			out.add(new Posto((dances ? "discoteca" : "lido") + s.number, dances ? Tipo.DISCOTECA : Tipo.LIDO, 0, dances ? disco.get("nome").getAsString() : "", s.ingresso()[0], s.ingresso()[1], (s.way + 2) % 4, null));
		}
		return List.copyOf(out);
	}

	private static void vicini(CityRepository.Loaded city, String key, PoiKind kind, Tipo type, List<Posto> out) {
		for (JsonElement e : DATI.getAsJsonArray(key)) {
			int x = e.getAsJsonArray().get(0).getAsInt(), z = e.getAsJsonArray().get(1).getAsInt();
			boolean found = false;
			for (Poi p : city.data().pois().stream().filter(p -> p.kind() == kind && (type != Tipo.FORNO || senzaNome(city, p)) && Math.hypot(p.blockX() - x, p.blockZ() - z) < (type == Tipo.FORNO ? 160 : 400)).sorted(Comparator.comparingDouble(p -> Math.hypot(p.blockX() - x, p.blockZ() - z))).toList()) {
				if (out.stream().anyMatch(o -> o.ref == p.osmRef())) {
					continue;
				}
				Fronte f = Lavagnette.botteghe(city, p.blockX() - 48, p.blockZ() - 48, 96).stream().filter(q -> q.luogo().osmRef() == p.osmRef() && !q.vicine(1).isEmpty()).findFirst().orElse(null);
				if (f != null) {
					String name = city.data().string(p.name());
					out.add(new Posto(type.name().toLowerCase(java.util.Locale.ROOT) + p.osmRef(), type, p.osmRef(), name == null ? "" : name, f.ingresso().x() + f.dx(), f.ingresso().z() + f.dz(), f.verso(), f));
					found = true;
					break;
				}
			}
			if (type == Tipo.FORNO && !found) { // nothing is said of a baker who has a name: who works at night there is one of ours
				Facciate.del(city, (px, pz) -> "trapani", x - 350, z - 350, 700).stream().filter(f -> it.trapanimafia.realestate.bottega.Serrande.mestiere(f) == PoiKind.BAKERY && !f.vicine(1).isEmpty() && out.stream().noneMatch(o -> o.ref == numero(f)))
						.min(Comparator.comparingDouble(f -> Math.hypot(f.ingresso().x() - x, f.ingresso().z() - z)))
						.ifPresent(f -> out.add(new Posto("forno" + numero(f), type, numero(f), "", f.ingresso().x() + f.dx(), f.ingresso().z() + f.dz(), f.verso(), f)));
			}
		}
	}

	private static long numero(Fronte f) {
		return it.trapanimafia.realestate.bottega.Serrande.numero(f.id());
	}

	private static boolean senzaNome(CityRepository.Loaded city, Poi p) {
		String name = city.data().string(p.name());
		return name == null || name.isBlank();
	}

	// ------------------------------------------------------------------ what they put in the street

	private record Cerca(CityRepository.Loaded city, int x, int z, int wide, int deep, int reach, int most) {
	}

	/** The paving does not change from one day to the next. */
	private static final java.util.Map<Cerca, List<int[]>> LIBERI = new java.util.concurrent.ConcurrentHashMap<>();

	/** The free rectangles of level paving about a point, the nearest first: {x0, z0, y}. */
	static List<int[]> liberi(CityRepository.Loaded city, int x, int z, int wide, int deep, int reach, int most) {
		return LIBERI.computeIfAbsent(new Cerca(city, x, z, wide, deep, reach, most), k -> List.copyOf(cerca(city, x, z, wide, deep, reach, most)));
	}

	private static List<int[]> cerca(CityRepository.Loaded city, int x, int z, int wide, int deep, int reach, int most) {
		List<int[]> out = new ArrayList<>();
		for (int r = 1; r <= reach && out.size() < most; r++) {
			for (int k = 0; k < 8 * r && out.size() < most; k++) {
				int dx = k < 2 * r ? -r + k : k < 4 * r ? r : k < 6 * r ? r - (k - 4 * r) : -r, dz = k < 2 * r ? -r : k < 4 * r ? -r + (k - 2 * r) : k < 6 * r ? r : r - (k - 6 * r);
				int x0 = x + dx, z0 = z + dz, y = OpenGround.level(city.data(), city.index(), x0, z0, x0 + wide - 1, z0 + deep - 1, OpenGround.Where.PEOPLE);
				if (y != Integer.MIN_VALUE && out.stream().noneMatch(o -> Math.abs(o[0] - x0) < 2 && Math.abs(o[1] - z0) < 2)) {
					out.add(new int[] {x0, z0, y});
				}
			}
		}
		return out;
	}

	private static SetUps.SetUp posa(String id, List<int[]> places, double from, double to, Function<int[], Pieces> what) {
		List<Supplier<Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>>> all = new ArrayList<>();
		places.forEach(at -> all.add(() -> what.apply(at).blocks()));
		int[] first = places.getFirst();
		return new SetUps.SetUp(id, first[0], first[1], from, to, all.getFirst(), all.size() < 2 ? List.of() : List.copyOf(all.subList(1, all.size())));
	}

	/** The same thing for the part of an evening before midnight and for the one after it. */
	private static void sera(List<SetUps.SetUp> out, long day, double from, double to, java.util.function.LongPredicate good, Function<String, SetUps.SetUp> what) {
		if (good.test(day)) {
			SetUps.SetUp s = what.apply("");
			out.add(new SetUps.SetUp(s.id(), s.x(), s.z(), from, Math.min(24, to), s.blocks(), s.others(), s.loose()));
		}
		double before = to > 24 && to <= CHIUDE ? chiude(day - 1) : to; // the end of the evening of yesterday
		if (before > 24 && good.test(day - 1)) {
			SetUps.SetUp s = what.apply("/notte");
			out.add(new SetUps.SetUp(s.id() + "/notte", s.x(), s.z(), 0, before - 24, s.blocks(), s.others(), s.loose()));
		}
	}

	private static java.util.function.LongPredicate aperto(Locale l, Set<String> shut) {
		return d -> aperto(l, d) && !shut.contains(l.id);
	}

	/** What a place puts out on a day. {@code shut} the pubs the town has closed for some days; {@code school} the disco is not there where the game is used at school. */
	public static List<SetUps.SetUp> cose(CityRepository.Loaded city, Posto p, long day, Set<String> shut, boolean school) {
		List<SetUps.SetUp> out = new ArrayList<>();
		String id = "sera/" + p.id;
		switch (p.tipo) {
			case PUB -> {
				Locale l = locale(p.id);
				Fronte f = p.fronte;
				if (!f.saracinesche().isEmpty()) {
					int[] at = f.saracinesche().getFirst();
					sera(out, day, APRE, chiude(day), aperto(l, shut), n -> new SetUps.SetUp(id + "/aperto", at[0], at[1], 0, 24, () -> new Pieces().add("bottega_aperta_bar", at[0], f.livello() + 1, at[1], f.verso()).blocks()));
				}
				out.add(f.allestisce(id + "/insegna", 1, (at, y) -> new Pieces().add("insegna_bandiera_bar", at.x(), y + 2, at.z(), f.verso())));
				sera(out, day, APRE, chiude(day), aperto(l, shut), n -> f.allestisce(id + "/freccette", 1, (at, y) -> new Pieces().add("bersaglio_freccette", at.x(), y + 1, at.z(), f.verso())));
				sera(out, day, APRE, chiude(day), aperto(l, shut), n -> f.allestisce(id + "/diciotto", 2, (at, y) -> new Pieces().add("cartello_diciotto", at.x(), y + 1, at.z(), f.verso())));
				List<int[]> tables = liberi(city, p.x, p.z, 2, 2, 9, 24);
				for (int k = 0; k < Math.min(3, tables.size() / 3); k++) {
					List<int[]> own = tables.subList(k * (tables.size() / 3), tables.size());
					int table = k;
					sera(out, day, APRE, chiude(day), aperto(l, shut), n -> posa(id + "/tavolo" + table, own, 0, 24, at -> new Pieces().add("tavolo_fiori", at[0], at[2] + 1, at[1], 0).add("set_tavolo_bar", at[0], at[2] + 2, at[1], table)
							.add("sedia_bistrot", at[0] + 1, at[2] + 1, at[1], 1).add("sedia_bistrot", at[0], at[2] + 1, at[1] + 1, 2)));
				}
				if (!tables.isEmpty()) {
					List<int[]> own = tables.subList(tables.size() / 2, tables.size());
					sera(out, day, APRE + 1.5, chiude(day), d -> aperto(l, shut).test(d) && l.musica.contains(CityCalendar.weekday(d)), n -> posa(id + "/palco", own, 0, 24, at -> new Pieces().add("cassa_palco", at[0], at[2] + 1, at[1], p.verso)
							.add("microfono_palco", at[0] + 1, at[2] + 1, at[1] + 1, p.verso)));
				}
			}
			case FORNO -> sera(out, day, 23.5, 29, d -> true, n -> p.fronte.allestisce(id + "/sportello", 1, (at, y) -> new Pieces().add("sportello_forno", at.x(), y, at.z(), p.verso)));
			case GELATERIA -> {
			}
			case MARINA -> {
				List<int[]> at = liberi(city, p.x, p.z, 4, 2, 22, 40);
				if (!at.isEmpty()) {
					double[] when = coppia(DATI.getAsJsonObject("marina"), "sera");
					java.util.function.LongPredicate good = d -> marina(d, when[0]);
					sera(out, day, when[0] - 1, when[1], good, n -> posa(id + "/luci", at, 0, 24, a -> new Pieces().add("lampadine_palo", a[0], a[2] + 1, a[1], 0).add("lampadine_filo", a[0] + 1, a[2] + 3, a[1], 0)
							.add("lampadine_palo", a[0] + 3, a[2] + 1, a[1], 0)));
					List<int[]> cart = liberi(city, p.x + 7, p.z, 3, 2, 18, 30);
					if (!cart.isEmpty()) {
						sera(out, day, when[0] - 1, when[1], good, n -> posa(id + "/carretto", cart, 0, 24, a -> new Pieces().add("carretto_granite", a[0], a[2] + 1, a[1], 0)));
					}
					for (int k = 0; k < 3; k++) {
						List<int[]> table = liberi(city, p.x - 6 + 5 * k, p.z + 4, 2, 2, 14, 16);
						int nth = k;
						if (!table.isEmpty()) {
							sera(out, day, when[0] - 1, when[1], good, n -> posa(id + "/tavolo" + nth, table, 0, 24, a -> new Pieces().add("tavolo_bianco", a[0], a[2] + 1, a[1], 0).add("sedia_bistrot", a[0] + 1, a[2] + 1, a[1], 1)
									.add("sedia_bistrot", a[0], a[2] + 1, a[1] + 1, 2)));
						}
					}
				}
			}
			case LIDO -> sabbia(out, p, day, id, 1);
			case DISCOTECA -> {
				if (!school) {
					JsonObject o = DATI.getAsJsonObject("discoteca");
					double from = o.get("dalle").getAsDouble(), to = o.get("alle").getAsDouble();
					int[] c = pista(p);
					List<Supplier<Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>>> all = new ArrayList<>();
					for (int back = 0; back <= 12; back += 2) { // where the sand is free: behind the umbrellas, a little to one side or to the other
						for (int along : new int[] {0, 5, -5, 10, -10, 15, -15, 20, -20}) {
							int[] other = {c[0] + p.dx() * back + (p.dx() == 0 ? along : 0), c[1] + p.dz() * back + (p.dz() == 0 ? along : 0)};
							all.add(() -> pista(other).blocks());
						}
					}
					sera(out, day, from - 0.5, to, d -> discoteca(d, from), n -> new SetUps.SetUp(id + "/pista", c[0], c[1], 0, 24, all.getFirst(), List.copyOf(all.subList(1, all.size()))));
				} else {
					sabbia(out, p, day, id, 1);
				}
			}
			default -> {
			}
		}
		return out;
	}

	/** The bulbs over the sand of an evening at the lido, back from the umbrellas. */
	private static void sabbia(List<SetUps.SetUp> out, Posto p, long day, String id, int rows) {
		JsonObject o = DATI.getAsJsonObject("lidi");
		double[] when = coppia(o, "sera");
		if (!estate(day) || !giorno(o, day) || CityCalendar.quiet(day)) {
			return;
		}
		List<Supplier<Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>>> all = new ArrayList<>();
		for (int back = 1; back <= 9; back += 2) {
			for (int along : new int[] {0, 4, -4, 8, -8}) {
				int x = p.x + p.dx() * back + (p.dx() == 0 ? along : 0), z = p.z + p.dz() * back + (p.dz() == 0 ? along : 0);
				all.add(() -> {
					int y = CityTerrain.streetY(x, z) + 1;
					return new Pieces().add("lampadine_palo", x, y, z, 0).add("lampadine_filo", x + 1, y + 2, z, 0).add("lampadine_palo", x + 3, y, z, 0).blocks();
				});
			}
		}
		out.add(new SetUps.SetUp(id + "/luci", p.x, p.z, when[0] - 0.5, when[1], all.getFirst(), List.copyOf(all.subList(1, all.size()))));
	}

	/** The middle of the floor one dances on: on the sand behind the umbrellas. */
	public static int[] pista(Posto p) {
		return new int[] {p.x + p.dx() * 7, p.z + p.dz() * 7};
	}

	/** Five by five tiles that light up, the desk, two mirror balls, the loudspeakers: each on its own bit of sand. */
	private static Pieces pista(int[] c) {
		Pieces p = new Pieces();
		int y = Integer.MIN_VALUE;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				y = Math.max(y, CityTerrain.streetY(c[0] + dx, c[1] + dz) + 1);
			}
		}
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				p.add("pista_luci", c[0] + dx, CityTerrain.streetY(c[0] + dx, c[1] + dz) + 1, c[1] + dz, 0);
			}
		}
		p.add("console_dj", c[0], CityTerrain.streetY(c[0], c[1] - 4) + 1, c[1] - 4, 2);
		for (int side : new int[] {-1, 1}) {
			int x = c[0] + side * 4;
			p.add("cassa_palco", x, CityTerrain.streetY(x, c[1] - 4) + 1, c[1] - 4, 2).add("sfera_specchi", x, CityTerrain.streetY(x, c[1] + 1) + 1, c[1] + 1, side > 0 ? 3 : 1);
		}
		return p;
	}

	/** Where somebody of those who dance stands on the floor whose middle is there. */
	static int[] ballo(int[] middle, int n) {
		return new int[] {middle[0] - 2 + n % 5, middle[1] - 2 + (n * 2 + n / 5) % 5};
	}

	/** Where somebody of those who are there stands: round the place, always the same for the same number. */
	public static int[] dove(Posto p, int n) {
		int along = (n % 5 - 2) * 2, out = 1 + n / 5 * 2 + n % 2;
		return switch (p.tipo) {
			case GELATERIA, FORNO -> new int[] {p.x + (p.dx() == 0 ? 1 + n : 0) + p.dx(), p.z + (p.dz() == 0 ? 1 + n : 0) + p.dz()}; // one behind the other, along the wall
			case DISCOTECA -> ballo(pista(p), n);
			default -> new int[] {p.x + (p.dx() == 0 ? along : p.dx() * out), p.z + (p.dz() == 0 ? along : p.dz() * out)};
		};
	}
}
