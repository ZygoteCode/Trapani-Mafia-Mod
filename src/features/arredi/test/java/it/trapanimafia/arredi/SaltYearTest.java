package it.trapanimafia.arredi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.gen.SaltWorks.Heap;
import it.trapanimafia.world.gen.monument.Cumulo;
import it.trapanimafia.world.live.SaltYear;
import it.trapanimafia.world.live.SaltYear.Tempo;
import it.trapanimafia.world.live.SetUps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The year of the salt pans: the seasons in their order, the heaps that grow, are covered and go, the basin where one learns. */
class SaltYearTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
		city = CityRepository.get();
		assertNotNull(city);
		SaltYear.register();
	}

	@Test
	void theSeasonsFollowOneAnother() {
		Map<Tempo, Integer> days = new EnumMap<>(Tempo.class);
		List<Tempo> order = new ArrayList<>();
		for (long d = 28; d < 56; d++) {
			Tempo t = SaltYear.of(d);
			days.merge(t, 1, Integer::sum);
			if (order.isEmpty() || order.getLast() != t) {
				order.add(t);
			}
		}
		System.out.println("The salt in the cycle: " + days);
		assertEquals(List.of(Tempo.RIPOSO, Tempo.CURA, Tempo.ACQUA, Tempo.RACCOLTA, Tempo.TEGOLE, Tempo.RIPOSO), order);
		for (Tempo t : Tempo.values()) {
			assertTrue(days.get(t) >= 2, t + " lasts some days");
		}
	}

	@Test
	void theHeapsGrowAndGo() {
		List<Heap> yards = SaltYear.yards(city);
		assertTrue(yards.size() >= 5, "open yards: " + yards.size());
		double before = 0;
		int most = 0;
		for (long d = 28; d < 56; d++) {
			double grown = SaltYear.grown(d, 0);
			if (SaltYear.of(d) == Tempo.RACCOLTA) {
				assertTrue(grown > before, "day by day it grows: " + grown);
				before = grown;
				assertEquals(0, SaltYear.tiled(d));
			}
			if (SaltYear.of(d) == Tempo.ACQUA) {
				assertEquals(0, grown, "nothing before the harvest");
			}
			if (SaltYear.of(d) == Tempo.TEGOLE) {
				assertEquals(1, grown);
				assertTrue(SaltYear.tiled(d) > 0);
			}
			long day = d;
			List<SetUps.SetUp> salt = SetUps.of(d).stream().filter(s -> s.id().startsWith("sale/")).toList();
			most = Math.max(most, salt.size());
			if (SaltYear.of(d) == Tempo.CURA || SaltYear.of(d) == Tempo.ACQUA) {
				assertTrue(salt.isEmpty(), "in spring the yards are swept: day " + day);
			}
		}
		assertTrue(most > yards.size(), "in the harvest the rows in the basins too: " + most);
		Heap h = yards.getFirst();
		int ground = CityTerrain.streetY(h.x(), h.z()), few = Cumulo.salt(h, ground, 0.2, 0).size(), half = Cumulo.salt(h, ground, 0.6, 0).size(), whole = Cumulo.salt(h, ground, 1, 0).size();
		System.out.println("A heap of " + (h.half() * 2 + 1) + " blocks: " + few + ", " + half + ", " + whole + " pieces");
		assertTrue(few > 0 && few < half && half < whole);
		long tiles = Cumulo.salt(h, ground, 1, 1).values().stream().filter(s -> s.is(Materiali.COPPI_VECCHI_LASTRA) || s.getBlock().getDescriptionId().contains("coppi")).count();
		long some = Cumulo.salt(h, ground, 1, 0.5).values().stream().filter(s -> s.is(Materiali.COPPI_VECCHI_LASTRA) || s.getBlock().getDescriptionId().contains("coppi")).count();
		assertTrue(tiles > some && some > 0, "the tiles go on little by little: " + some + ", " + tiles);
		assertTrue(Cumulo.salt(h, ground, 0, 0).isEmpty());
	}

	@Test
	void theRowsFindTheirRoom() throws Exception {
		long day = 28;
		while (SaltYear.of(day) != Tempo.RACCOLTA) {
			day++;
		}
		int up = 0, asked = 0, blocks = 0;
		for (SetUps.SetUp s : SetUps.of(day + 2)) {
			if (!s.id().startsWith("sale/") || asked >= 14) {
				continue;
			}
			asked++;
			Town town = new Town(s.x() - 60, s.z() - 60, s.x() + 60, s.z() + 60);
			if (town.raise(s)) {
				up++;
				blocks += s.blocks().get().size();
			} else {
				System.out.println("no room for " + s.id() + " at " + s.x() + "," + s.z());
			}
		}
		System.out.println("Salt: " + up + " of " + asked + " find their room, " + blocks + " blocks");
		assertTrue(up >= asked * 0.75, up + " of " + asked);
	}

	@Test
	void thereIsABasinToLearnIn() {
		SaltYear.Casella c = SaltYear.casella(city);
		assertNotNull(c, "a white basin by a mill");
		assertEquals(24, c.wide() * c.deep());
		int floor = CityTerrain.streetY(c.x(), c.z());
		for (int x = c.x(); x < c.x() + c.wide(); x++) {
			for (int z = c.z(); z < c.z() + c.deep(); z++) {
				assertTrue(c.has(x, z));
				assertEquals(floor, CityTerrain.streetY(x, z), "level");
			}
		}
		assertFalse(c.has(c.x() - 1, c.z()));
		System.out.println("The basin: " + c);
		int harvests = 0;
		for (long year = 1; year < 40; year++) {
			long day = year * CityCalendar.CYCLE + 20;
			harvests += SaltYear.harvest(day) == 0 ? 0 : 1;
		}
		assertTrue(harvests > 5, "some years are good, some are poor: " + harvests);
	}
}
