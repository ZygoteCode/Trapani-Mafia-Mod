package it.trapanimafia.arredi;

import it.trapanimafia.provincia.pompieri.Edifici;
import it.trapanimafia.provincia.pompieri.Sedi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Caserma;
import it.trapanimafia.world.gen.interior.Caserma.Stanza;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Space;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stations of the fire brigade the map has, besides the headquarters [VF-32]: one goes in, and finds what a station has. */
class CasermeTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void whatTheyHave() throws InterruptedException {
		for (String id : List.of("porto", "birgi", "marsala", "castelvetrano")) {
			Sedi.Sede s = Sedi.di(id);
			CityRepository.Loaded d = CityRepository.at(s.x(), s.z());
			int b = Edifici.di(d, s);
			assertTrue(b >= 0, id + ": no station on the map");
			House house = Houses.of(d.data(), d.index(), b);
			assertNotNull(house, id);
			Map<Stanza, Integer> rooms = new TreeMap<>();
			Map<String, Integer> pieces = new TreeMap<>();
			int posts = 0;
			for (Interior in : house.lot(0).inside()) {
				for (Map.Entry<Space, Stanza> e : Caserma.stanze(in).entrySet()) {
					rooms.merge(e.getValue(), 1, Integer::sum);
				}
				for (String name : in.blocks.names()) {
					if (name != null && name.startsWith("trapani_mafia:")) {
						pieces.merge(name.replaceAll("^trapani_mafia:|\\[.*$", ""), 1, Integer::sum);
					}
				}
				posts += in.posts.size();
				if (System.getenv("TRAPANI_PIANTE") != null) {
					for (int k = 0; k < in.plot.levels; k++) {
						System.out.println("  " + id + " piano " + k + " da " + in.plot.x0 + "," + in.plot.z0);
						for (String row : in.drawing(k)) {
							System.out.println("    " + row);
						}
					}
					Caserma.stanze(in).forEach((r, w) -> System.out.println("  " + id + " " + w + " piano " + r.storey + " " + r.size() + " colonne, da " + java.util.Arrays.toString(r.columns(in).getFirst())));
				}
			}
			System.out.println("  " + id + ": " + rooms + ", posti " + posts);
			for (Stanza want : new Stanza[] {Stanza.INGRESSO, Stanza.ATTREZZI, Stanza.MENSA, Stanza.CAMERATA}) {
				assertTrue(rooms.containsKey(want), id + " has no " + want + ": " + rooms);
			}
			List<String> all = List.of("banco_piantone", "letto_castello", "armadietti_vvf", "divise_appese", "rastrelliera_bombole", "scaffale_manichette", "tavolo_lungo", "bacheca_pompieri", "gong_caserma", "consolle_operativa", "frigorifero");
			List<String> missing = all.stream().filter(piece -> !pieces.containsKey(piece)).toList();
			System.out.println("  " + id + " non ha: " + missing);
			// the crooked little one of Castelvetrano has no room for everything
			assertTrue(missing.size() <= (id.equals("castelvetrano") ? 3 : 0) && pieces.containsKey("banco_piantone") && pieces.containsKey("letto_castello"), id + " has no " + missing);
			assertTrue(posts > 0, id + ": nobody can work there");
			var places = Edifici.posti(s);
			for (int k = 0; k < 400 && places.isEmpty(); k++) { // worked out aside
				Thread.sleep(25);
				places = Edifici.posti(s);
			}
			System.out.println("  " + id + " al piano terra: " + places);
			assertTrue(places.stream().anyMatch(o -> o.stanza() == Stanza.INGRESSO) && places.stream().allMatch(o -> Edifici.dentro(s, o.x(), o.z())), id + " " + places);
		}
	}
}
