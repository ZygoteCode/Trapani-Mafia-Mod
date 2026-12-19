package it.trapanimafia.arredi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.DailyEvents.Event;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.Concert;
import it.trapanimafia.world.live.Opening;
import it.trapanimafia.world.live.RoadWorks;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.route.Closures;
import it.trapanimafia.world.route.RouteFinder;
import it.trapanimafia.world.route.StreetGraph;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The events of the day (NC-19): how often they come, what they put up on the real ground, how one goes round the road works. */
class DayEventsTest {
	private static final long DAY = 9;
	private static CityRepository.Loaded city;
	private static Census census;

	@BeforeAll
	static void register() throws Exception {
		GameBlocks.containers();
		city = CityRepository.get();
		assertNotNull(city, "city data");
		census = CensusGenerator.generate(city.data(), PlaceBook.get(), 42L, 2000);
		Programme.census(() -> census);
		RoadWorks.register();
		Concert.register();
		Opening.register();
	}

	@AfterEach
	void normalDay() {
		DailyEvents.force(-1, Event.NONE);
		Closures.shut(null);
	}

	private static long clock(double hour) {
		return Math.round((DAY * 24 + hour - 6) * 1000);
	}

	@Test
	void theCalendar() {
		Map<Event, Integer> times = new EnumMap<>(Event.class);
		int market = 0;
		for (long d = 0; d < 2800; d++) {
			Event e = DailyEvents.of(d);
			times.merge(e, 1, Integer::sum);
			int cycle = CityCalendar.cycleDay(d);
			if (CityCalendar.quiet(d) || cycle == CityCalendar.MISTERI_DAY || DailyEvents.feast(d)) {
				assertEquals(Event.NONE, e, "nothing else on the day " + cycle + " of the cycle");
			}
			market += DailyEvents.market(d) ? 1 : 0;
		}
		System.out.println("In a hundred cycles: " + times + ", " + market + " markets");
		for (Event e : Event.values()) {
			assertTrue(times.getOrDefault(e, 0) > 60, e + " comes now and then: " + times.get(e));
		}
		assertTrue(times.get(Event.NONE) > 1400, "most of the days are like the others");
		assertTrue(market >= 300, "a market a week");
	}

	/** What finds its room of the things of today. */
	private static int raised(String prefix, int[] asked) throws Exception {
		List<SetUps.SetUp> all = SetUps.of(DAY).stream().filter(s -> s.id().startsWith(prefix)).toList();
		asked[0] = all.size();
		if (all.isEmpty()) {
			return 0;
		}
		Town town = new Town(all.stream().mapToInt(SetUps.SetUp::x).min().orElse(0) - 12, all.stream().mapToInt(SetUps.SetUp::z).min().orElse(0) - 12,
				all.stream().mapToInt(SetUps.SetUp::x).max().orElse(0) + 12, all.stream().mapToInt(SetUps.SetUp::z).max().orElse(0) + 12);
		int up = 0;
		StringBuilder no = new StringBuilder();
		for (SetUps.SetUp s : all) {
			if (town.raise(s)) {
				up++;
			} else {
				BlockPos first = s.blocks().get().keySet().iterator().next();
				no.append(' ').append(s.id()).append(" at ").append(first.toShortString()).append(" on ").append(town.getBlockState(first).getBlock()).append(';');
			}
		}
		System.out.println(prefix + ": " + up + " of " + all.size() + no);
		return up;
	}

	@Test
	void theRoadWorks() throws Exception {
		DailyEvents.force(DAY, Event.LAVORI);
		int[] asked = {0};
		int up = raised("lavori/", asked);
		assertTrue(asked[0] > 20 && up >= asked[0] * 0.8, "the site: " + up + " of " + asked[0]);
		// who drives along Via Fardella goes round, and who walks does not mind
		int[] from = {960, -163}, to = {1180, -188};
		List<double[]> straight = RouteFinder.drive(city.data(), city.index(), from[0], from[1], to[0], to[1]);
		StreetGraph cars = StreetGraph.driving(city.data(), city.index());
		StreetGraph.Path before = cars.walk(from[0], from[1], to[0], to[1]);
		RoadWorks.update(DAY, 10);
		Closures.Stretch shut = Closures.now();
		assertNotNull(shut, "the street is closed at ten");
		List<double[]> round = RouteFinder.drive(city.data(), city.index(), from[0], from[1], to[0], to[1]);
		StreetGraph.Path after = cars.walk(from[0], from[1], to[0], to[1]);
		int[] middle = RoadWorks.middle();
		System.out.printf("Via Fardella: taxi %.0f m, with the works %.0f m; navigator %.0f m, %.0f m; the site at %d,%d%n", RouteFinder.length(straight), RouteFinder.length(round), before.metres(), after.metres(), middle[0], middle[1]);
		assertTrue(round.size() > 2 && RouteFinder.length(round) > RouteFinder.length(straight) + 20, "there is a way round, and it is longer");
		assertTrue(after.metres() > before.metres() + 20, "the navigator knows it");
		for (double[] p : round) {
			assertTrue(Math.hypot(p[0] - middle[0], p[1] - middle[1]) > 20, "not through the site");
		}
		for (int i = 0; i < after.size(); i++) {
			assertTrue(Math.hypot(after.x()[i] - middle[0], after.z()[i] - middle[1]) > 20, "nor the navigator");
		}
		RoadWorks.update(DAY, 20);
		assertNull(Closures.now(), "in the evening it is open again");
		assertEquals(RouteFinder.length(straight), RouteFinder.length(RouteFinder.drive(city.data(), city.index(), from[0], from[1], to[0], to[1])), 0.01);
		assertTrue(RoadWorks.covers(DAY, middle[0], middle[1]));
		assertFalse(RoadWorks.covers(DAY, middle[0], middle[1] + 60));
	}

	@Test
	void theConcertAndTheOpening() throws Exception {
		DailyEvents.force(DAY, Event.CONCERTO);
		int[] asked = {0};
		assertTrue(raised("concerto/", asked) >= asked[0] * 0.9 && asked[0] >= 9, "the stage");
		Premises.Place crowd = Premises.gathering(Concert.CROWD_X, Concert.CROWD_Z);
		assertNotNull(crowd);
		assertEquals(70, crowd.guests().size(), "room for those who listen");
		DailyEvents.force(DAY, Event.MOSTRA);
		assertNotNull(Opening.place(), "a place by the museum");
		System.out.println("mostra a " + Opening.place()[0] + "," + Opening.place()[1]);
		assertEquals(1, raised("mostra/", asked), "the carpet");
	}

	@Test
	void whoTakesPart() {
		Map<Event, Map<Activity, Integer>> doing = new EnumMap<>(Event.class);
		for (Event e : Event.values()) {
			DailyEvents.force(DAY, e);
			double hour = switch (e) {
				case SCIOPERO -> 10.5;
				case LAVORI -> 10;
				case MOSTRA -> 18.6;
				default -> 22;
			};
			Map<Activity, Integer> count = new HashMap<>();
			for (Resident r : census.residents()) {
				Programme.Duty d = Programme.of(r, clock(hour));
				if (d != null && d.activity() != Activity.FRESCO) {
					count.merge(d.activity(), 1, Integer::sum);
					if (e == Event.SCIOPERO) {
						assertEquals(Profession.AUTISTA, r.profession());
					}
				}
			}
			doing.put(e, count);
		}
		System.out.println("who takes part: " + doing);
		assertTrue(doing.get(Event.NONE).isEmpty());
		assertEquals(5, doing.get(Event.LAVORI).get(Activity.WORK), "five men at work");
		assertEquals(4, doing.get(Event.CONCERTO).get(Activity.WORK), "four musicians");
		assertTrue(doing.get(Event.CONCERTO).get(Activity.PASSEGGIATA) > 150, "the town listens");
		assertTrue(doing.get(Event.MOSTRA).get(Activity.PASSEGGIATA) >= 25, "some go to the opening");
		assertTrue(doing.get(Event.SCIOPERO).get(Activity.BAR) >= 10, "the drivers are at the bar");
	}
}
