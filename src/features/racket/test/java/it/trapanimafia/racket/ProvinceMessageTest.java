package it.trapanimafia.racket;

import it.trapanimafia.factions.ProvincialGroup;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where the car of the province waits: never in a street named after a victim, a magistrate or a town of the
 * province, always inside the comune, on the bundled city data.
 */
class ProvinceMessageTest {
	@Test
	void namesToAvoid() {
		assertTrue(ProvinceMessage.avoided("Corso Piersanti Mattarella"));
		assertTrue(ProvinceMessage.avoided("Via Giovanni Falcone"));
		assertTrue(ProvinceMessage.avoided("Piazza Vittime della Mafia"));
		assertTrue(ProvinceMessage.avoided("Via Marsala"));
		assertTrue(ProvinceMessage.avoided("Autostrada Alcamo-Trapani"));
		assertTrue(ProvinceMessage.avoided("Strada Provinciale 29 Trapani - Salemi"));
		assertTrue(ProvinceMessage.avoided("Via Monte San Giuliano"));
		assertTrue(ProvinceMessage.avoided("Via Mazara del Vallo"));
		assertTrue(ProvinceMessage.avoided("Viale Barbara Rizzo Giuseppe e Salvatore Asta"));
		assertTrue(ProvinceMessage.avoided("Via Rocco Di Cillo"));
		assertTrue(ProvinceMessage.avoided("Via Antonio Montinaro"));
		assertTrue(ProvinceMessage.avoided("Piazza Martiri di Nassiriya"));
		assertFalse(ProvinceMessage.avoided("Via Guglielmo Marconi"));
		assertFalse(ProvinceMessage.avoided("Via Acqua Bona"));
		assertFalse(ProvinceMessage.avoided(""));
		assertFalse(ProvinceMessage.avoided(null));
	}

	@Test
	void everyZoneHasAMeetingPlaceInsideTheComuneAwayFromNamesToAvoid() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city, "bundled city data");
		for (ProvincialGroup.Zone zone : ProvincialGroup.Zone.values()) {
			int[] at = ProvinceMessage.meetingPoint(zone);
			assertNotNull(at, "a meeting place for " + zone);
			assertTrue(city.data().comune().containsBlock(at[0], at[1]) || city.data().comune().distanceToEdge(at[0] * 10.0, at[1] * 10.0) < 20,
					"inside the comune: " + zone + " " + at[0] + "," + at[1]);
			CityPlaces.Here here = CityPlaces.describe(city, at[0] + 0.5, at[1] + 0.5);
			assertFalse(ProvinceMessage.avoided(here.street()) || ProvinceMessage.avoided(here.quarter()) || ProvinceMessage.avoided(here.place()),
					zone + " meets in " + here.street() + " / " + here.quarter());
			System.out.println(zone + " -> " + at[0] + "," + at[1] + " yaw " + at[2] + " · " + here.street() + " · " + here.quarter());
		}
	}

	/** Every other week the car waits on a provincial road, on the side of the zone, far from every town: nobody can say whose it is. */
	@Test
	void outOnTheProvincialRoad() {
		var map = it.trapanimafia.core.provincia.Mappa.get();
		int found = 0;
		for (ProvincialGroup.Zone zone : ProvincialGroup.Zone.values()) {
			int[] at = ProvinceMessage.sullaProvinciale(zone, 8);
			if (at == null) {
				continue;
			}
			found++;
			double far = Math.hypot(at[0] - ProvinceMessage.CENTRE_X, at[1] - ProvinceMessage.CENTRE_Z);
			assertTrue(far > ProvinceMessage.VICINO - 100 && far < ProvinceMessage.LONTANO + 100, zone + " " + far);
			assertTrue(map.localita.stream().noneMatch(q -> Math.hypot(q.x() - at[0], q.z() - at[1]) < ProvinceMessage.DAI_PAESI - 60), zone + ": a town is near");
		}
		System.out.println("  lettere sulla provinciale: " + found + " zone su " + ProvincialGroup.Zone.values().length);
		assertTrue(found >= 5, "" + found);
	}
}
