package it.trapanimafia.world.city;

import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The storeys of a house from its measured height (TF-3): the houses of Trapani whose floors OSM counts and the laser has measured. */
class StoreysTest {
	@Test
	void theMeasuredHousesHaveTheStoreysOsmGivesThem() {
		assertEquals(3, Storeys.count(Epoch.BAROQUE, BuildingKind.GENERIC, 13), "three old storeys are thirteen metres");
		assertEquals(4, Storeys.count(Epoch.NINETEENTH, BuildingKind.GENERIC, 17), "four are seventeen");
		assertEquals(5, Storeys.count(Epoch.POSTWAR, BuildingKind.APARTMENTS, 18), "five new ones eighteen");
		assertEquals(7, Storeys.count(Epoch.POSTWAR, BuildingKind.APARTMENTS, 25), "seven twenty-five");
		assertEquals(1, Storeys.count(Epoch.VILLAGE, BuildingKind.HOUSE, 4), "a low house of the villages");
		assertEquals(1, Storeys.count(Epoch.BAROQUE, BuildingKind.CHURCH, 18), "a church is one room");
		assertEquals(1, Storeys.count(Epoch.WORKS, BuildingKind.WAREHOUSE, 9), "and so is a shed");
	}

	/** Whatever the height, the floors fill it, none is lower than three blocks, the lower ones are the higher. */
	@Test
	void theFloorsFillTheHouse() {
		for (Epoch epoch : Epoch.values()) {
			for (int height = 3; height <= 60; height++) {
				int count = Storeys.count(epoch, BuildingKind.GENERIC, height);
				int[] floors = Storeys.floors(count, height);
				assertEquals(0, floors[0]);
				assertEquals(height, floors[floors.length - 1], epoch + " " + height);
				assertTrue(floors.length - 1 == count, epoch + " " + height + ": " + count + " storeys, " + (floors.length - 1) + " floors");
				for (int k = 1; k < floors.length; k++) {
					int high = floors[k] - floors[k - 1];
					assertTrue(high >= Storeys.LOWEST, epoch + " " + height + ": a storey of " + high);
					assertTrue(k == 1 || high <= floors[k - 1] - floors[k - 2], epoch + " " + height + ": a storey higher than the one under it");
				}
			}
		}
	}
}
