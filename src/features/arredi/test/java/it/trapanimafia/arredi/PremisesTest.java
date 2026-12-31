package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.Monument;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The places of the citizens inside the shops, the offices and the churches ({@link Premises}): where the plan says one sits there
 * is a chair of the game, turned that way; where one stands nothing is in the way; nobody shares a place.
 */
class PremisesTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
		city = CityRepository.get();
		assertNotNull(city, "city data");
	}

	private static double seat(String block) {
		return ArrediInterni.seat(BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(block.replaceAll("\\[.*", ""))));
	}

	@Test
	void everyPlaceIsWhereOneStandsOrSits() {
		CityData data = city.data();
		Map<PoiKind, int[]> kinds = new EnumMap<>(PoiKind.class);
		int places = 0, kept = 0, posts = 0, desks = 0, seats = 0, pews = 0;
		List<String> wrong = new ArrayList<>();
		for (Poi poi : data.pois()) {
			Premises.Place place = Premises.plan(data, city.index(), poi);
			if (place.empty()) {
				continue;
			}
			places++;
			kept += place.posts().isEmpty() ? 0 : 1;
			kinds.computeIfAbsent(poi.kind(), k -> new int[1])[0]++;
			Set<Premises.Spot> all = new HashSet<>(place.posts());
			all.addAll(place.guests());
			assertEquals(place.posts().size() + place.guests().size(), all.size(), "shared places at " + poi.blockX() + "," + poi.blockZ());
			House house = Houses.of(data, city.index(), poi.building());
			for (Premises.Spot s : place.guests()) {
				seats += s.seat() ? 1 : 0;
				pews += s.seat() && house == null ? 1 : 0;
			}
			posts += place.posts().size();
			desks += (int) place.posts().stream().filter(Premises.Spot::seat).count();
			Monument monument = Monument.ofBuilding(data, poi.building());
			if (monument != null && poi.kind() != PoiKind.PLACE_OF_WORSHIP) {
				// a building drawn by hand: its own plan says what is there
				for (Premises.Spot s : all) {
					Column c = monument.plan(s.x(), s.z(), new Column());
					String at = c.solid(1) ? c.get(1) : null, where = s + " of " + poi.kind() + " in " + monument.name() + ": " + at;
					if (!c.solid(0) || c.solid(2) || s.seat() && (at == null || seat(at) <= 0 || !at.contains("facing=" + List.of("north", "east", "south", "west").get(s.way()))) || !s.seat() && at != null) {
						wrong.add(where);
					}
				}
				continue;
			}
			if (house == null) {
				continue; // a church
			}
			for (Premises.Spot s : all) {
				Building building = data.buildings().get(poi.building());
				int lot = building.lots().indexOf(Houses.nearestDoor(building, poi.blockX(), poi.blockZ()));
				Interior in = house.lot(lot).at(s.x(), s.z());
				String at = in == null ? "minecraft:stone" : in.block(s.x(), s.z(), 1);
				String where = s + " of " + poi.kind() + ": " + at;
				if (s.y() != CityTerrain.lotY(data, city.index(), poi.building(), lot) + 1) {
					wrong.add("height " + where);
				}
				if (s.seat() ? at == null || seat(at) <= 0 || !at.contains("facing=" + List.of("north", "east", "south", "west").get(s.way())) : at != null) { // who works at a desk sits on its chair, and does not stand on it
					wrong.add(where);
				}
			}
		}
		System.out.println(places + " places, " + kept + " with somebody who serves, " + posts + " posts, " + desks + " at a desk, " + seats + " seats of which " + pews + " in church; wrong " + wrong.size() + " " + wrong.stream().limit(6).toList());
		assertTrue(desks > 30, desks + " of those who work sit at a desk");
		assertTrue(places > 600 && kept > 560, places + " places, " + kept + " kept");
		assertTrue(seats > 2500 && pews > 1000, seats + " seats, " + pews + " in church");
		assertTrue(wrong.size() * 200 < posts + seats, wrong.size() + " wrong: " + wrong.stream().limit(10).toList());
	}
}
