package it.trapanimafia.events.processioni;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessioniTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		CityData data;
		try (InputStream in = ProcessioniTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		city = new CityRepository.Loaded(data, new CityIndex(data));
	}

	private static Corteo corteo(Rito rito, String itinerary) {
		Percorso p = Percorso.of(city, itinerary);
		assertNotNull(p, itinerary);
		return new Corteo(p, rito.orario, rito.gruppi, g -> p.saluti(city, g.botteghe, 3));
	}

	@Test
	void everyItineraryGoesAlongItsStreets() throws Exception {
		Set<String> names = new HashSet<>();
		for (Road r : city.data().roads()) {
			names.add(city.data().string(r.name()));
		}
		Files.createDirectories(Path.of("build", "processioni"));
		for (String name : Percorso.names()) {
			Percorso p = Percorso.of(city, name);
			assertNotNull(p, name);
			assertTrue(Percorso.source(name).startsWith("https://"), name + " has its source");
			for (String street : p.streets()) {
				assertTrue(names.contains(street), name + ": " + street + " is not on the map");
			}
			StringBuilder csv = new StringBuilder();
			double turned = 0;
			for (double w = 0; w <= p.length(); w += 2) {
				double[] at = p.point(w, 0);
				csv.append(Math.round(at[0])).append(',').append(Math.round(at[1])).append('\n');
				if (w > 8 && w < p.length() - 8 && Math.abs(w - p.rest()) > 14) {
					turned = Math.max(turned, Math.abs(net.minecraft.util.Mth.wrapDegrees(p.yaw(w + 2) - p.yaw(w))));
				}
			}
			Files.writeString(Path.of("build", "processioni", name + ".csv"), csv);
			System.out.printf("%s: %.0f blocks, rests at %.0f, the sharpest turn %.0f degrees in two blocks%n", name, p.length(), p.rest(), turned);
			assertTrue(p.length() > 60 && p.length() < 9000, name + ": " + p.length());
			assertTrue(turned < 150, name + " never turns back: " + turned);
		}
		Percorso misteri = Percorso.of(city, "misteri_purgatorio");
		StringBuilder thanks = new StringBuilder();
		for (Gruppo g : Gruppo.MISTERI) {
			thanks.append(g.key()).append(' ').append(misteri.saluti(city, g.botteghe, 3).size()).append(", ");
		}
		System.out.println("Shops they turn to: " + thanks);
		assertTrue(misteri.length() > 5000 && misteri.length() < 7500, "some six kilometres: " + misteri.length());
		double[] rest = misteri.point(misteri.rest(), 0);
		assertTrue(Math.hypot(rest[0] - 344, rest[1] + 97) < 25, "they rest in Piazza Vittorio Emanuele");
	}

	@Test
	void theYearHasItsProcessions() {
		Map<Rito, Integer> times = new java.util.HashMap<>();
		for (long d = 1; d <= CityCalendar.CYCLE * 10L; d++) {
			int out = 0;
			for (Rito r : Rito.values()) {
				if (r.on(d)) {
					times.merge(r, 1, Integer::sum);
					out++;
				}
			}
			assertTrue(out <= 1, "one leaves on a day at most: day " + d);
		}
		for (Rito r : Rito.values()) {
			assertEquals(10, times.getOrDefault(r, 0), r + " once a year");
		}
		Rito m = Rito.MISTERI;
		assertEquals(20, m.gruppi.size());
		assertEquals(Gruppo.SEPARAZIONE, m.gruppi.getFirst());
		assertEquals(Gruppo.ADDOLORATA, m.gruppi.getLast());
	}

	/** Nobody looking, the vare keep to the timetable: out at two, resting at midnight, back in the morning, always in their order. */
	@Test
	void unseenTheyKeepToTheirHours() {
		Corteo c = corteo(Rito.MISTERI, "misteri_purgatorio");
		Corteo.Vista nobody = (x, z) -> false;
		c.place(13.9);
		long now = 0;
		for (double hour = 13.9; hour < 40; hour += 0.001) {
			c.tick(hour, now++, nobody);
			if (now % 500 == 0) {
				double before = Double.MAX_VALUE;
				for (Corteo.Vara v : c.vare()) {
					if (v.out() && !v.home()) {
						assertTrue(before == Double.MAX_VALUE || v.way() <= before - Corteo.CLOSE + 0.01, "at " + hour + " number " + v.number() + " keeps its distance: " + v.way() + " after " + before);
						before = v.way();
					}
				}
			}
			if (Math.abs(hour - 24) < 0.0005) {
				for (Corteo.Vara v : c.vare()) {
					assertEquals(Corteo.Stato.RIPOSO, v.stato(), "at midnight number " + v.number() + " rests");
					assertFalse(v.lifted());
				}
				double[] first = c.percorso().point(c.vare().getFirst().way(), 0);
				assertTrue(Math.hypot(first[0] - 344, first[1] + 97) < 25, "in the square");
			}
			if (Math.abs(hour - 17) < 0.0005) {
				assertTrue(c.vare().getFirst().way() > 600 && c.vare().getLast().out(), "at five all are out");
			}
			if (Math.abs(hour - 32.4) < 0.0005) {
				assertFalse(c.vare().getFirst().home(), "they go back from half past eight on");
			}
		}
		assertTrue(c.over(), "all are back");
	}

	/** Somebody stands in Via Garibaldi: the groups come one by one at the pace of a walk, stop, are lifted; none appears before their eyes. */
	@Test
	void whoWaitsSeesThemAllPass() {
		Corteo c = corteo(Rito.MISTERI, "misteri_purgatorio");
		Percorso p = c.percorso();
		double here = 500;
		double[] eye = p.point(here, 3);
		Corteo.Vista vista = (x, z) -> Math.hypot(x - eye[0], z - eye[1]) < 92;
		double start = 15.6;
		c.place(start);
		Map<Integer, Double> was = new java.util.HashMap<>();
		Set<Integer> passed = new HashSet<>(), lifted = new HashSet<>();
		int strokes = 0, lifts = 0, greetings = 0;
		long ticks = 0;
		for (; ticks < 20_000 && passed.size() < 20; ticks++) {
			c.tick(start + ticks / 1000.0, ticks, vista);
			for (Corteo.Vara v : c.vare()) {
				if (!v.out()) {
					continue;
				}
				double[] at = p.point(v.way(), 0);
				boolean sees = vista.sees(at[0], at[1]);
				Double before = was.get(v.number());
				if (sees && before != null) {
					double step = v.way() - before;
					double[] b = p.point(before, 0);
					if (vista.sees(b[0], b[1])) {
						assertTrue(step >= -1e-9 && step <= Corteo.LATE + 1e-9, "nobody runs under a vara: " + step);
					}
				}
				Corteo.Segno s = v.segno();
				if (sees && s != null) {
					strokes += s == Corteo.Segno.COLPO ? 1 : 0;
					lifts += s == Corteo.Segno.AISATA ? 1 : 0;
				}
				if (v.stato() == Corteo.Stato.VUTATA && v.turned() > 0.99) {
					greetings++;
				}
				if (v.lifted()) {
					lifted.add(v.number());
				}
				if (v.way() > here + 2) {
					passed.add(v.number());
				}
				was.put(v.number(), v.way());
			}
		}
		System.out.printf("All twenty go by in %.1f hours of the game (%d s); %d strokes, %d lifts, %d ticks turned to a shop%n", ticks / 1000.0, ticks / 20, strokes, lifts, greetings);
		assertEquals(20, passed.size(), "all the groups have passed");
		assertEquals(20, lifted.size());
		assertTrue(strokes > 20 && lifts > 20, "the clapper gives the orders: " + strokes + ", " + lifts);
		assertTrue(ticks < 14_000, "in a time one can wait: " + ticks);
	}

	@Test
	void theTwoPaintingsMeetInPiazzaLucatelli() {
		Corteo porters = corteo(Rito.MASSARI, "massari_purgatorio"), people = corteo(Rito.POPOLO, "popolo_purgatorio");
		porters.place(24 + 18.7);
		people.place(18.7);
		double[] a = porters.percorso().point(porters.vare().getFirst().way(), 0), b = people.percorso().point(people.vare().getFirst().way(), 0);
		System.out.printf("The meeting: %.0f,%.0f and %.0f,%.0f%n", a[0], a[1], b[0], b[1]);
		assertEquals(Corteo.Stato.RIPOSO, porters.vare().getFirst().stato());
		assertEquals(Corteo.Stato.RIPOSO, people.vare().getFirst().stato());
		double apart = Math.hypot(a[0] - b[0], a[1] - b[1]);
		assertTrue(apart > 9 && apart < 40, "one before the other: " + apart);
	}

	@Test
	void everyGroupHasItsPaintingAndItsNames() throws Exception {
		for (Gruppo g : Gruppo.values()) {
			assertTrue(Files.exists(Path.of("src/features/events/client/resources/assets/trapani_mafia/textures/entity/vara/" + g.key() + ".png")), g + " is painted");
		}
		String lang = Files.readString(Path.of("src/features/events/main/lang/it_it.json"));
		for (Gruppo g : Gruppo.values()) {
			assertTrue(lang.contains("\"trapani_mafia.vara." + g.key() + "\"") && lang.contains("\"trapani_mafia.ceto." + g.key() + "\""), g + " has a name and a guild");
		}
	}

	@Test
	void theSameShouldersUnderTheSameGroup() {
		var census = it.trapanimafia.residents.gen.CensusGenerator.generate(city.data(), it.trapanimafia.residents.sim.PlaceBook.get(), 42L, 2000);
		List<Squadre.Squadra> all = Squadre.of(census, Rito.MISTERI), again = Squadre.of(census, Rito.MISTERI);
		assertEquals(20, all.size());
		Set<java.util.UUID> seen = new HashSet<>();
		int own = 0, people = 0;
		for (int k = 0; k < all.size(); k++) {
			Squadre.Squadra s = all.get(k);
			assertEquals(VaraEntity.BEARERS + 1, s.bearers().size(), s.gruppo() + ": eight under the poles and who gives the orders");
			assertEquals(4, s.before().size(), s.gruppo() + " has its candles");
			assertEquals(k == 0 ? 4 : 0, s.others().size(), "the drums and the banner go before the first");
			assertEquals(s.bearers(), again.get(k).bearers());
			for (var id : s.bearers()) {
				assertTrue(seen.add(id), "nobody with two groups");
				people++;
				own += s.gruppo().ceto.isEmpty() || s.gruppo().ceto.contains(census.get(id).profession()) ? 1 : 0;
			}
		}
		System.out.println("Of " + people + " who carry, " + own + " are of the guild");
		assertTrue(own > people * 0.6, "most are of the trade: " + own + " of " + people);
	}

	@Test
	void theCrowdStandsAlongTheStreet() {
		Percorso p = Percorso.of(city, "misteri_purgatorio");
		List<it.trapanimafia.world.signals.Premises.Spot> spots = Folla.spots(p, 12);
		assertTrue(spots.size() > 50, "room for many: " + spots.size());
		for (var s : spots) {
			double best = 99;
			for (double w = 350; w < 400; w += 0.5) {
				double[] a = p.point(w, 0);
				best = Math.min(best, Math.hypot(a[0] - s.x() - 0.5, a[1] - s.z() - 0.5));
			}
			assertTrue(best > 2.1 && best < 6, "beside the street, not in it: " + best);
		}
	}

	/** The six groups of Erice go out on Good Friday, along the real streets and back, and there are shoulders enough up there for all of them [AE 5]. */
	@Test
	void theMisteriOfErice() {
		Rito erice = Rito.deiPaesi().stream().filter(r -> !r.patronale()).findFirst().orElseThrow();
		assertEquals(6, erice.gruppi.size());
		assertTrue(erice.on(28 + it.trapanimafia.core.CityCalendar.MISTERI_DAY) && !erice.on(28 + 9));
		assertEquals("misteri_erice", erice.key());
		assertTrue(Rito.paesi().stream().allMatch(Rito::patronale), "the feasts are those of the patrons");
		Percorso way = Percorso.of(null, erice.itinerary());
		assertTrue(way.length() > 1_500 && way.length() < 2_600, "" + way.length());
		double[] door = way.point(0, 0), end = way.point(way.length(), 0);
		assertEquals(0, Math.hypot(door[0] - end[0], door[1] - end[1]), 3, "back into San Giuliano");
		List<it.trapanimafia.residents.model.Resident> near = new java.util.ArrayList<>();
		for (var g : it.trapanimafia.residents.sim.Paesani.around(door[0], door[1], 42)) {
			g.census().residents().stream().filter(r -> r.home() != null && Math.hypot(r.home().doorX() - door[0], r.home().doorZ() - door[1]) < 6_500
					&& "erice".equals(java.util.Optional.ofNullable(it.trapanimafia.core.provincia.Comuni.at(r.home().doorX(), r.home().doorZ())).map(it.trapanimafia.core.provincia.Comuni.Profilo::id).orElse(""))).forEach(near::add);
		}
		near.sort(java.util.Comparator.comparingDouble(r -> Math.hypot(r.home().doorX() - door[0], r.home().doorZ() - door[1])));
		var teams = Squadre.of(near.subList(0, Math.min(900, near.size())), erice);
		System.out.println("  Erice: " + near.size() + " persone, portatori " + teams.stream().map(t -> t.bearers().size()).toList() + ", ceri " + teams.stream().map(t -> t.before().size()).toList() + ", percorso " + Math.round(way.length()));
		assertTrue(teams.stream().allMatch(t -> t.bearers().size() >= 6), "shoulders for all six");
	}
}
