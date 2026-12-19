package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParkingSpotsTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = ParkingSpotsTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
	}

	@Test
	void spotsLieOnTheKerbOfWideEnoughStreetsAwayFromJunctions() {
		int roads = 0, spots = 0, onKerb = 0, occupied = 0, clear = 0;
		Map<VehicleType, Integer> kinds = new EnumMap<>(VehicleType.class);
		for (int ri = 0; ri < data.roads().size(); ri++) {
			Road r = data.roads().get(ri);
			List<ParkingSpots.Spot> list = ParkingSpots.of(data, ri);
			if (!ParkingSpots.parkable(r)) {
				assertTrue(list.isEmpty(), "no parking on narrow streets, footways, bridges");
				continue;
			}
			roads++;
			assertEquals(list, ParkingSpots.of(data, ri), "deterministic");
			double offset = ParkingSpots.offset(data, ri);
			boolean stalls = offset < r.widthDm() / 20.0;
			for (ParkingSpots.Spot s : list) {
				spots++;
				if (r.hasFlag(CityEnums.FLAG_ONEWAY) && !stalls) {
					assertEquals(0L, s.key() & 1L, "one-way streets: parking only on the left, the lane stays free");
				}
				double d = Math.sqrt(ParkingSpots.distanceSq(r.line(), s.x(), s.z()));
				assertTrue(d <= offset + 0.05, "never farther than the kerb: " + d + " > " + offset);
				if (Math.abs(d - offset) < 0.05) {
					onKerb++;
				}
				// the moving lane of TrafficDirector (a city car 1.75 blocks wide) stays clear
				double lane = it.trapanimafia.world.signals.Righe.lane(data, ri);
				assertTrue(offset - 0.875 > lane + 0.875 - 1e-9, "a parked car would touch the moving lane on " + data.string(r.name()));
				if (ParkingSpots.occupied(s.key())) {
					occupied++;
					kinds.merge(ParkingSpots.kindFor(s.key()), 1, Integer::sum);
				}
				if (ParkingSpots.clear(s, data, index, ri)) {
					clear++;
				}
			}
		}
		assertTrue(roads > 200, "parkable streets: " + roads);
		assertTrue(spots > 2000, "spots: " + spots);
		assertTrue(onKerb > spots * 0.9, "spots on the kerb line: " + onKerb + "/" + spots);
		double share = occupied / (double) spots;
		assertTrue(share > 0.30 && share < 0.40, "about 35% of the spots are taken: " + share);
		assertTrue(kinds.getOrDefault(VehicleType.UTILITARIA, 0) > occupied * 0.7, "mostly city cars: " + kinds);
		assertTrue(kinds.getOrDefault(VehicleType.MOTOCARRO, 0) > 0 && kinds.getOrDefault(VehicleType.MOTORINO, 0) > 0, "some three-wheelers and scooters");
		double clearShare = clear / (double) spots;
		assertTrue(clearShare > 0.25 && clearShare < 0.98, "junctions remove some spots, not all: " + clearShare);
	}

	@Test
	void noSpotsNearTheEndsOfAWay() {
		for (int ri = 0; ri < data.roads().size(); ri++) {
			Road r = data.roads().get(ri);
			double total = r.line().lengthMetres();
			for (ParkingSpots.Spot s : ParkingSpots.of(data, ri)) {
				assertEquals(ri, (int) (s.key() >>> 20), "the key names the road");
				long k = (s.key() >>> 1) & 0x7FFFFL;
				boolean[] stalls = it.trapanimafia.world.signals.Righe.stalls(data, ri);
				double along = ParkingSpots.along(stalls[0] || stalls[1], k);
				// measured along the street (a winding road can come back near its own start)
				assertTrue(along >= ParkingSpots.END_CLEARANCE && along <= total - ParkingSpots.END_CLEARANCE + 1e-6,
						"spot " + k + " too close to the end of " + data.string(r.name()));
			}
		}
	}
}
