package it.trapanimafia.factions;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactionDataTest {
	@Test
	void everyMeetingStreetExistsInTheCityData() throws Exception {
		CityData data;
		try (InputStream in = FactionDataTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		Set<String> streets = data.roads().stream().map(r -> data.string(r.name())).filter(Objects::nonNull).collect(Collectors.toSet());
		for (Faction f : Faction.values()) {
			assertTrue(streets.contains(f.meetingStreet()), f + " meeting street missing: " + f.meetingStreet());
			assertTrue(streets.contains(f.secondStreet()), f + " second street missing: " + f.secondStreet());
		}
	}

	@Test
	void relationsCoverEveryPairAndDriftStaysInRange() {
		Map<String, Integer> rel = FactionWorld.initialRelations();
		assertEquals(6, rel.size());
		for (int day = 0; day < 400; day++) {
			rel = FactionWorld.drift(rel, day, 42L);
		}
		rel.values().forEach(v -> assertTrue(v >= -100 && v <= 100));
	}

	@Test
	void idsAndRanksResolve() {
		for (Faction f : Faction.values()) {
			assertEquals(f, Faction.byId(f.id()));
		}
		assertEquals("trapani_mafia.rank.capo_famiglia", Faction.rankKey(99));
	}
}
