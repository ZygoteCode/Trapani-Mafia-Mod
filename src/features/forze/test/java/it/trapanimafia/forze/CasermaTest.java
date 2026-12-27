package it.trapanimafia.forze;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityWeather.Wind;
import it.trapanimafia.forze.Posti.Cosa;
import it.trapanimafia.forze.Posti.Posto;
import it.trapanimafia.forze.Rumori.Rumore;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.ZonaMilitare;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The day in the yard and what one hears of it (phase 28 [FA-3, FA-4, FA-6]). */
class CasermaTest {
	private static final int N = 26;

	/** Nobody stands in a table, nobody sits where there is no chair, no two in one place, at any moment of a working day. */
	@Test
	void everybodyHasTheirPlace() throws Exception {
		Set<String> soft = new HashSet<>(Set.of("light", "porta_verde", "porta_interna_noce", "riga_campo", "poppy", "azure_bluet")), seats = new HashSet<>();
		for (JsonElement e : JsonParser.parseString(Files.readString(Path.of("src/features/arredi/main/resources/data/trapani_mafia/arredi/interni.json"))).getAsJsonObject().getAsJsonArray("pieces")) {
			JsonObject o = e.getAsJsonObject();
			if (o.has("soft") && o.get("soft").getAsBoolean()) {
				soft.add(o.get("id").getAsString());
			}
			if (o.has("seat")) {
				seats.add(o.get("id").getAsString());
			}
		}
		Zona z = ZoneMilitari.di("giannettino");
		ZonaMilitare yard = ZonaMilitare.di(z);
		assertNotNull(yard);
		Map<Cosa, Integer> seen = new EnumMap<>(Cosa.class);
		Set<String> wrong = new java.util.TreeSet<>();
		for (long day : new long[] {29, 30, 31, 32}) {
			for (double hour = 7; hour < 17; hour += 1 / 16.0) {
				Set<String> taken = new HashSet<>();
				for (Posto p : Posti.tutti(N, day, hour)) {
					String at = p.u() + " " + p.piano() + " " + p.v();
					if (!taken.add(at)) {
						wrong.add("two at " + at + " " + p.cosa());
					}
					Column c = yard.plan(z.x(p.u(), p.v()), z.z(p.u(), p.v()), new Column());
					int floor = p.piano() * ZonaMilitare.PIANO;
					String feet = nome(c.get(floor + 1)), head = nome(c.get(floor + 2)), ground = nome(c.get(floor));
					if (ground.isEmpty()) {
						wrong.add("nothing under " + p);
					}
					if (p.siede() ? !seats.contains(feet) : !feet.isEmpty() && !soft.contains(feet)) {
						wrong.add(p + (p.siede() ? " sits on " : " stands in ") + feet);
					}
					if (!head.isEmpty() && !soft.contains(head)) {
						wrong.add(p + " has the head in " + head);
					}
					seen.merge(p.cosa(), 1, Integer::sum);
				}
			}
		}
		System.out.println(seen);
		assertTrue(wrong.isEmpty(), wrong.size() + ":\n" + String.join("\n", wrong));
		assertEquals(Cosa.values().length, seen.size(), "everything is done by somebody: " + seen);
	}

	private static String nome(String state) {
		String s = state == null ? "" : state.replaceAll("\\[.*", "").replaceAll(".*:", "");
		return s.equals("air") ? "" : s;
	}

	@Test
	void theDayBeginsAndEnds() {
		assertTrue(Posti.tutti(N, 28, 8.2).isEmpty(), "nobody on the first of January");
		long monday = 42;
		assertTrue(Posti.tutti(N, monday, 7.2).isEmpty());
		assertEquals(N, Posti.tutti(N, monday, 8.2).size());
		assertTrue(Posti.tutti(N, monday, 8.2).stream().allMatch(p -> p.cosa() == Cosa.SCHIERATO && p.verso() == 0), "in ranks, looking at the flag");
		assertEquals(new Posto(0, 0, 26, 0, Cosa.SCHIERATO, false), Posti.di(0, N, monday, 14.1), "who commands is before the others");
		assertTrue(Posti.tutti(N, monday, 17).isEmpty());
		assertTrue(Posti.tutti(N, monday + 6, 10).isEmpty(), "nobody on a Sunday");
		assertNull(Posti.di(3, 3, monday, 10));
		long eat = Posti.tutti(N, monday, 12.8).stream().filter(p -> p.cosa() == Cosa.MENSA).count() + Posti.tutti(N, monday, 13.4).stream().filter(p -> p.cosa() == Cosa.MENSA).count();
		assertTrue(eat >= N - 4, "nearly everybody eats: " + eat);
		assertEquals(it.trapanimafia.residents.model.Gesto.SALUTO_MILITARE, Posti.gesto(Posti.di(4, N, monday, 8.2), monday, 8.2));
		assertEquals(it.trapanimafia.residents.model.Gesto.SULL_ATTENTI, Posti.gesto(Posti.di(4, N, monday, 14.1), monday, 14.1));
	}

	@Test
	void theNoisesOfADay() {
		int work = 0, sunday = 0, night = 0;
		Map<Rumore, Integer> kinds = new EnumMap<>(Rumore.class);
		for (long turn = 0; turn < 20_000; turn++) {
			Rumore r = Rumori.di("giannettino", 30, 9 + turn % 30 / 10.0, turn);
			work += r == null ? 0 : 1;
			if (r != null) {
				kinds.merge(r, 1, Integer::sum);
			}
			Rumore band = Rumori.di("giannettino", 29, 11, turn);
			if (band != null) {
				kinds.merge(band, 1, Integer::sum);
			}
			sunday += Rumori.di("giannettino", 34, 10, turn) == null ? 0 : 1;
			night += Rumori.di("giannettino", 30, 2, turn) == null ? 0 : 1;
		}
		assertEquals(0.42, work / 20_000.0, 0.02);
		assertEquals(0.05, sunday / 20_000.0, 0.01);
		assertEquals(0, night, "at night they sleep");
		assertEquals(Rumore.values().length, kinds.size(), kinds.toString());
		assertEquals(120, Rumori.OGNI, "at most one every six seconds");
	}

	@Test
	void theWindTakesSomeOfIt() {
		assertEquals(0, Rumori.forza(120, 200, 0, Wind.CALMO));
		assertEquals(1, Rumori.forza(-5, 10, 0, Wind.CALMO));
		double near = Rumori.forza(20, 60, 50, Wind.CALMO), far = Rumori.forza(80, 60, 50, Wind.CALMO);
		assertTrue(near > far && far > 0);
		// the maestrale blows to the south-east: one hears it there, and hardly on the other side
		assertTrue(Rumori.forza(40, 60, 50, Wind.MAESTRALE) > Rumori.forza(40, 60, 50, Wind.CALMO));
		assertTrue(Rumori.forza(40, -60, -50, Wind.MAESTRALE) < Rumori.forza(40, -60, -50, Wind.CALMO) * 0.7);
	}

	/** The bars and the bakeries by the barracks open at six on working days, and take a little more; the others know nothing of it. */
	@Test
	void theShopsRoundIt() {
		var city = it.trapanimafia.world.CityRepository.get();
		var near = Indotto.negozi(city.data());
		assertTrue(near.size() >= 3, "shops within two hundred blocks: " + near.size());
		it.trapanimafia.world.guide.Bottega.Mattiniera before = it.trapanimafia.world.guide.Bottega.mattiniera;
		it.trapanimafia.world.guide.Bottega.mattiniera = Indotto::mattiniera;
		try {
			int early = 0;
			for (var p : city.data().pois()) {
				var kind = p.kind();
				boolean here = near.containsKey(p.osmRef());
				if (kind == it.trapanimafia.world.city.CityEnums.PoiKind.BAR || kind == it.trapanimafia.world.city.CityEnums.PoiKind.CAFE || kind == it.trapanimafia.world.city.CityEnums.PoiKind.BAKERY) {
					double[] monday = it.trapanimafia.world.guide.Bottega.di(kind, p.osmRef(), 35).ore();
					if (here && monday != null && monday.length > 1) {
						assertTrue(monday[0] <= 6, p + " opens at " + monday[0]);
						early++;
					}
				}
				assertEquals(here && Indotto.affluenza(kind, p.osmRef(), 35) > 1, Indotto.affluenza(kind, p.osmRef(), 35) > 1, "only near the barracks");
			}
			assertTrue(early > 0, "somebody has the coffee ready");
			System.out.println(near.size() + " negozi vicino alle caserme, " + early + " aperti dalle sei; trattoria: " + (Indotto.trattoria(city.data()) == null ? "nessuna" : Math.round(Math.hypot(Indotto.trattoria(city.data()).blockX() - 2244, Indotto.trattoria(city.data()).blockZ() + 436)) + " blocchi"));
		} finally {
			it.trapanimafia.world.guide.Bottega.mattiniera = before;
		}
	}

	@Test
	void theEveningOut() {
		var city = it.trapanimafia.world.CityRepository.get();
		var census = it.trapanimafia.residents.gen.CensusGenerator.generate(city.data(), it.trapanimafia.residents.sim.PlaceBook.get(), 20_281L, 3600);
		List<it.trapanimafia.residents.model.Resident> all = Organico.di(census, "giannettino");
		Set<java.util.UUID> once = new HashSet<>();
		for (long day = 28; day < 42; day++) {
			int many = LiberaUscita.quanti(day, false);
			assertTrue(many >= 6 && many <= 14, "between six and fourteen: " + many);
			assertTrue(LiberaUscita.quanti(day, true) < many);
			var out = LiberaUscita.scegli(all, day, many);
			assertTrue(out.size() <= many && out.size() >= 6 && out.stream().allMatch(r -> r.identity().age() < 34));
			out.forEach(r -> once.add(r.id()));
		}
		assertTrue(once.size() >= 14, "not always the same ones: " + once.size());
		assertEquals(24, LiberaUscita.fino(33), "until midnight on Saturdays");
		assertEquals(23, LiberaUscita.fino(30));
		for (String street : List.of("Corso Vittorio Emanuele", "Via Giuseppe Garibaldi", "Via Torrearsa", "Viale Regina Elena", "Lungomare Dante Alighieri", "Via Ammiraglio Staiti")) {
			assertNotNull(city.streetMidpoint(street), street);
		}
		Organico.clear();
	}

	@Test
	void everybodyHasSomethingToSay() throws Exception {
		Set<String> topics = new HashSet<>();
		int lines = 0;
		try (var files = Files.list(Path.of("src/features/forze/main/resources/data/trapani_mafia/dialogue"))) {
			for (Path f : files.toList()) {
				for (JsonElement e : JsonParser.parseString(Files.readString(f)).getAsJsonObject().getAsJsonArray("lines")) {
					JsonObject o = e.getAsJsonObject();
					topics.add(o.get("topic").getAsString());
					lines++;
					for (String lang : List.of("scn", "it", "en")) {
						assertTrue(o.get(lang).getAsString().length() > 10, o.toString());
					}
				}
			}
		}
		assertTrue(topics.containsAll(Set.of("caserma_vicini", "caserma_bottega", "caserma_militare", "caserma_casa", "caserma_uscita", "caserma_comando")));
		assertTrue(lines >= 38, "lines: " + lines);
	}

	@Test
	void everySoundIsThere() throws Exception {
		JsonObject table = JsonParser.parseString(Files.readString(Path.of("src/features/personaggi/client/resources/assets/trapani_mafia/sounds.json"))).getAsJsonObject();
		for (String id : List.of("squillo_sveglia", "squillo_alzabandiera", "squillo_adunata", "squillo_ammainabandiera", "squillo_silenzio", "caserma_passo", "caserma_motore", "caserma_fischio", "caserma_ferro", "caserma_fanfara")) {
			assertTrue(table.has(id), id);
			assertTrue(Files.size(Path.of("src/features/forze/client/resources/assets/trapani_mafia/sounds/forze/" + id + ".ogg")) > 5_000, id);
		}
	}

	/** The leaf of the gate: drawn at night after the last of those on leave are back, one leaf at any hour, never where something else is; a step beside the sentry stays open. */
	@Test
	void theLeafOfTheGate() {
		for (long day = 0; day < 14; day++) {
			List<it.trapanimafia.world.live.SetUps.SetUp> all = Cancelli.cose(day);
			for (double h = 0.01; h < 24; h += 0.1) {
				double hour = h;
				for (Zona z : ZoneMilitari.aperte()) {
					var now = all.stream().filter(s -> s.id().startsWith("cancello/" + z.id() + "/") && hour >= s.from() && hour < s.to()).toList();
					assertEquals(1, now.size(), z.id() + " on day " + day + " at " + hour);
					boolean shut = now.getFirst().id().endsWith("/notte") || now.getFirst().id().endsWith("/sera");
					assertEquals(Cancelli.chiuso(day, hour), shut, "day " + day + " at " + hour);
					int week = it.trapanimafia.core.CityCalendar.weekday(day);
					if (hour > 6 && hour < (week == 5 ? 24 : LiberaUscita.ALLE)) {
						assertFalse(shut, "somebody is still out");
					}
				}
			}
		}
		for (Zona z : ZoneMilitari.aperte()) {
			it.trapanimafia.world.gen.monument.Monument plan = z.tipo() == ZoneMilitari.Tipo.ADDESTRAMENTO ? it.trapanimafia.world.gen.monument.CampoManovra.di(z) : it.trapanimafia.world.gen.monument.ZonaMilitare.di(z);
			assertNotNull(plan, z.id());
			for (int u = -5 - Cancelli.RACCOLTA; u <= 4; u++) {
				if (u == -5) {
					continue; // the pillar between where it stands by day and the lane
				}
				it.trapanimafia.world.gen.monument.Column c = plan.plan(z.x(u, Cancelli.V), z.z(u, Cancelli.V), new it.trapanimafia.world.gen.monument.Column());
				for (int y = 1; y <= 2; y++) {
					assertEquals(it.trapanimafia.world.gen.monument.Column.AIR, c.get(y), z.id() + " at " + u); // cleared, not left as the hill has it
				}
			}
			assertTrue(Cancelli.PRIMO < 4, "beside the box one passes on foot");
		}
	}
}
