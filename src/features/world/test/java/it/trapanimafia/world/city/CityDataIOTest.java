package it.trapanimafia.world.city;

import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.HeightSource;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityEnums.Surface;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CityDataIOTest {
	static CityData sample() {
		Polygon2 square = new Polygon2(new int[][]{{-50, 150, 150, -50}}, new int[][]{{-30, -30, 170, 170}});
		LandMask mask = new LandMask(-2, new int[]{0, 2, 4, 6}, new int[]{-5, 5, -6, 6, -7, 7});
		return new CityData("2026-12-12T21:21:21Z", "test", 281700, 4210700, 33, -100, -100, 100, 100,
				new String[]{"Via Garibaldi", "12", "Palazzo di prova"}, mask, square,
				List.of(new Building(105137673L, BuildingKind.CATHEDRAL, square, 26, 1, RoofShape.DOME, HeightSource.LANDMARK,
						2, 0, 1, Landmark.CATTEDRALE_SAN_LORENZO, CityEnums.FLAG_IN_COMUNE | CityEnums.FLAG_HISTORIC_CENTRE,
						List.of(new CityFeatures.Lot(10, 20, 1, -3, 0, 1, -1, 77, true), new CityFeatures.Lot(90, 120, 9, 15, 0, 1, 1, 3, false)))),
				List.of(new Road(-7L, RoadKind.PEDESTRIAN, new Polyline2(new int[]{0, 100, 250}, new int[]{0, -40, 10}), 50,
						Surface.PAVING_STONES, 0, 0, CityEnums.FLAG_ONEWAY)),
				List.of(new Area(9L, AreaKind.SALT_POND, square, -1, 0)),
				List.of(new Poi(11L, PoiKind.BAR, 123, -456, -1, 0, 0, 1, 0)),
				List.of(new Barrier(13L, BarrierKind.CITY_WALL, new Polyline2(new int[]{0, 10}, new int[]{0, 10}), 7, 0)),
				List.of(new CityFeatures.BusLine(17L, 1, 0, new Polyline2(new int[]{0, 500, 900}, new int[]{0, 40, -20}))),
				List.of(new CityFeatures.Tree(4242L, -123, 456, 2, 95, CityFeatures.Tree.ROW)),
				List.of(new CityFeatures.Fixture(4343L, 2, -77, 88, 1, CityEnums.FLAG_IN_COMUNE)));
	}

	@Test
	void roundTripPreservesEverything() throws IOException {
		CityData original = sample();
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		CityDataIO.write(original, bytes);
		CityData copy = CityDataIO.read(new ByteArrayInputStream(bytes.toByteArray()));

		assertEquals(original.osmTimestamp(), copy.osmTimestamp());
		assertArrayEquals(original.strings(), copy.strings());
		assertEquals(original.regionMinX(), copy.regionMinX());
		Building b = copy.buildings().getFirst();
		assertEquals(Landmark.CATTEDRALE_SAN_LORENZO, b.landmark());
		assertEquals(26, b.height());
		assertEquals(RoofShape.DOME, b.roof());
		assertArrayEquals(original.buildings().getFirst().shape().ringX(0), b.shape().ringX(0));
		assertEquals(original.buildings().getFirst().lots(), b.lots());
		assertEquals(1, b.lotAt(9, 12), "column nearer the second seed belongs to lot 1");
		assertEquals(0, b.lotAt(0, 0));
		Road r = copy.roads().getFirst();
		assertEquals(RoadKind.PEDESTRIAN, r.kind());
		assertTrue(r.hasFlag(CityEnums.FLAG_ONEWAY));
		assertArrayEquals(new int[]{0, 100, 250}, r.line().xs());
		assertEquals(PoiKind.BAR, copy.pois().getFirst().kind());
		assertEquals(-456, copy.pois().getFirst().zDm());
		assertEquals(BarrierKind.CITY_WALL, copy.barriers().getFirst().kind());
		assertEquals(original.fixtures(), copy.fixtures());
		assertEquals(1, copy.busLines().size());
		assertEquals("12", copy.string(copy.busLines().getFirst().ref()));
		assertArrayEquals(new int[]{0, 500, 900}, copy.busLines().getFirst().stops().xs());
		assertEquals(original.trees(), copy.trees(), "the trees of OSM with species, height and row (format 4)");
		assertTrue(copy.landMask().isLand(0, -1));
		assertFalse(copy.landMask().isLand(6, -2));
		assertEquals(original.landMask().landArea(), copy.landMask().landArea());
	}

	@Test
	void rejectsForeignFiles() {
		byte[] notGzip = {1, 2, 3, 4};
		assertThrows(IOException.class, () -> CityDataIO.read(new ByteArrayInputStream(notGzip)));
	}
}
