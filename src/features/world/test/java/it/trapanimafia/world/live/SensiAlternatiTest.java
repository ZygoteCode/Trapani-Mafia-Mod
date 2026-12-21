package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.live.SensiAlternati.Luce;
import it.trapanimafia.world.live.SensiAlternati.Sito;
import it.trapanimafia.world.live.SensiAlternati.Tratto;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The road works that take half a street (phase 19 [UL-19]) on the real town: where, when, who has the green, who goes over to the other half. */
class SensiAlternatiTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() {
		CityRepository.Loaded city = CityRepository.get();
		data = city.data();
		index = city.index();
		SensiAlternati.register();
	}

	@Test
	void theStretches() {
		long t0 = System.nanoTime();
		List<Tratto> all = SensiAlternati.stretches(data, index);
		System.out.printf("sensi alternati: %d tratti in %d vie, %.0f ms%n", all.size(), all.stream().map(Tratto::name).distinct().count(), (System.nanoTime() - t0) / 1e6);
		assertTrue(all.size() >= 40, "stretches with room for a site: " + all.size());
		for (Tratto t : all) {
			Road r = data.roads().get(t.road());
			assertFalse(r.hasFlag(CityEnums.FLAG_ONEWAY), "both ways: " + t.name());
			assertTrue(t.half() >= 3.2, "a car passes on half of " + t.name());
			for (double s = -SensiAlternati.LINE; s <= SensiAlternati.CLOSED + SensiAlternati.LINE; s += 2) {
				assertTrue(r.line().distance((t.x() + t.ux() * s) * 10, (t.z() + t.uz() * s) * 10) < 2, "along the axis of " + t.name());
			}
		}
	}

	@Test
	void aFewInACycleAndNeverTwoNearEachOther() {
		int total = 0, busy = 0, together = 0;
		for (long cycle = 0; cycle < 24; cycle++) {
			List<Sito> sites = SensiAlternati.of(data, index, cycle);
			assertTrue(sites.size() >= 4 && sites.size() <= 6, "sites in cycle " + cycle + ": " + sites.size());
			assertEquals(sites, SensiAlternati.of(data, index, cycle), "the same for everybody");
			total += sites.size();
			for (Sito s : sites) {
				assertTrue(s.days() >= 2 && s.days() <= 6 && s.from() >= cycle * CityCalendar.CYCLE && s.last() < (cycle + 1) * CityCalendar.CYCLE, "two to six days, within the cycle");
			}
			for (long day = cycle * CityCalendar.CYCLE; day < (cycle + 1) * CityCalendar.CYCLE; day++) {
				long d = day;
				List<Sito> open = sites.stream().filter(s -> s.on(d)).toList();
				busy += open.isEmpty() ? 0 : 1;
				together += open.size() > 1 ? 1 : 0;
				for (Sito a : open) {
					for (Sito b : open) {
						assertTrue(a == b || Math.hypot(a.tratto().x() - b.tratto().x(), a.tratto().z() - b.tratto().z()) >= SensiAlternati.APART, "far from each other");
					}
				}
			}
		}
		System.out.printf("cantieri: %d in 24 cicli, almeno uno aperto in %d giorni, due insieme in %d%n", total, busy, together);
		assertTrue(together > 20, "more than one at a time, now and then: " + together);
	}

	@Test
	void neverGreenForBoth() {
		Sito s = SensiAlternati.of(data, index, 3).getFirst();
		int[] green = new int[2];
		long last = -1;
		int by = 0;
		for (long t = 0; t < 10L * SensiAlternati.TURN; t++) {
			boolean a = SensiAlternati.lamp(s, 1, t) != Luce.ROSSO, b = SensiAlternati.lamp(s, -1, t) != Luce.ROSSO;
			assertFalse(a && b, "one way at a time");
			int now = a ? 1 : b ? -1 : 0;
			if (now != 0) {
				if (by != 0 && now != by) {
					assertTrue(t - last > SensiAlternati.CLEAR - SensiAlternati.AMBER - 1, "time for the last one to come out: " + (t - last));
				}
				by = now;
				last = t;
			}
			green[0] += SensiAlternati.lamp(s, 1, t) == Luce.VERDE ? 1 : 0;
			green[1] += SensiAlternati.lamp(s, -1, t) == Luce.VERDE ? 1 : 0;
		}
		assertEquals(green[0], green[1], "as much for one as for the other");
		// the slowest of the traffic, four blocks and a half a second in a narrow street, is out before the others start
		assertTrue((SensiAlternati.CLOSED + 2 * SensiAlternati.LINE) / 4.5 <= SensiAlternati.CLEAR, "the way through is long enough only for the time given");
	}

	@Test
	void whoWaitsAndWhoGoesOver() {
		long day = Long.MIN_VALUE;
		for (long d = 0; d < 28 * 6 && day == Long.MIN_VALUE; d++) {
			day = SensiAlternati.today(d).isEmpty() ? Long.MIN_VALUE : d;
		}
		Sito s = SensiAlternati.today(day).getFirst();
		Tratto t = s.tratto();
		long red = 0;
		while (SensiAlternati.lamp(s, 1, red) != Luce.ROSSO) {
			red++;
		}
		double lane = t.half() / 2;
		double[] line = s.point(-SensiAlternati.LINE - 1, lane), past = s.point(-SensiAlternati.LINE + 2, lane), far = s.point(-SensiAlternati.LINE - 8, lane);
		assertTrue(SensiAlternati.waits(day, line[0], line[1], t.ux(), t.uz(), red), "at the line, with the red");
		assertFalse(SensiAlternati.waits(day, past[0], past[1], t.ux(), t.uz(), red), "who has passed the line goes on");
		assertFalse(SensiAlternati.waits(day, far[0], far[1], t.ux(), t.uz(), red), "who is far drives up to it");
		assertFalse(SensiAlternati.waits(day, line[0], line[1], -t.ux(), -t.uz(), red), "who comes out does not stop");
		int closed = s.side();
		double[] before = s.point(closed > 0 ? -8 : SensiAlternati.CLOSED + 8, closed * lane), in = s.point(9, closed * lane), after = s.point(closed > 0 ? SensiAlternati.CLOSED + 6 : -6, closed * lane);
		assertTrue(SensiAlternati.aside(day, before[0], before[1], closed * t.ux(), closed * t.uz()) && SensiAlternati.aside(day, in[0], in[1], closed * t.ux(), closed * t.uz()), "who has the closed half goes over");
		assertFalse(SensiAlternati.aside(day, after[0], after[1], closed * t.ux(), closed * t.uz()), "and comes back");
		double[] other = s.point(9, -closed * lane);
		assertFalse(SensiAlternati.aside(day, other[0], other[1], -closed * t.ux(), -closed * t.uz()), "the others stay where they are");
		assertTrue(SensiAlternati.covers(day, in[0], in[1]), "nobody parks there");
		assertEquals(s, SensiAlternati.inside(day, in[0], in[1]));
		// the hole is all on the closed half
		for (int[] c : SensiAlternati.dug(s)) {
			assertTrue(s.across(c[0] + 0.5, c[1] + 0.5) * closed > 0.2, "nothing dug on the half that is open");
		}
		Set<String> names = SetUps.of(day).stream().map(SetUps.SetUp::id).filter(n -> n.startsWith("alternato/")).collect(Collectors.toSet());
		assertTrue(names.size() >= 14, "what is put up: " + names.size());
	}

	/** The sites of the first cycles, for the pictures, when TRAPANI_ALTERNATI asks for them. */
	@Test
	void printsTheSites() {
		for (long c = 0; c < 10 && System.getenv("TRAPANI_ALTERNATI") != null; c++) {
			for (Sito s : SensiAlternati.of(data, index, c)) {
				System.out.printf("SITO %s %.0f %.0f mezza %.1f lato %d %s dal %d per %d verso %.2f %.2f%n", s.tratto().name(), s.tratto().x(), s.tratto().z(), s.tratto().half(), s.side(), s.lavoro(), s.from(), s.days(), s.tratto().ux(),
						s.tratto().uz());
			}
		}
	}

	@Test
	void byHand() {
		Sito s = SensiAlternati.of(data, index, 5).getFirst();
		try {
			SensiAlternati.hand = x -> 1;
			assertEquals(Luce.VERDE, SensiAlternati.lamp(s, 1, 40));
			assertEquals(Luce.ROSSO, SensiAlternati.lamp(s, -1, 40));
			SensiAlternati.hand = x -> 0;
			assertEquals(Luce.ROSSO, SensiAlternati.lamp(s, 1, 40));
		} finally {
			SensiAlternati.hand = x -> SensiAlternati.AUTOMATIC;
		}
	}
}
