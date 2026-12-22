package it.trapanimafia.arredi;

import it.trapanimafia.realestate.compra.Vendesi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.guide.Facciate.Fronte;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The boards of the homes for sale (phase 21): some in every quarter, each beside its door, others the week after. */
class VendesiTest {
	@Test
	void someInEveryQuarter() {
		CityRepository.Loaded city = CityRepository.get();
		int all = 0, squares = 0;
		for (int[] at : new int[][] {{-200, 0}, {400, 300}, {1600, 300}, {2400, 900}, {3000, 1600}}) {
			List<Fronte> now = Vendesi.fronti(city, 30, at[0], at[1], 256);
			Set<String> doors = new HashSet<>();
			for (Fronte f : now) {
				assertTrue(doors.add(f.id()));
				assertEquals(1, Math.abs(f.dx()) + Math.abs(f.dz()));
				var board = Vendesi.cartello(city, f, 30);
				assertTrue(Math.hypot(board.x() - f.ingresso().x(), board.z() - f.ingresso().z()) <= 4.5, "beside the door");
			}
			System.out.println("  vendesi a " + at[0] + "," + at[1] + ": " + now.size() + (now.isEmpty() ? "" : " " + now.getFirst().via() + " " + now.getFirst().ingresso().x() + "," + now.getFirst().ingresso().z()));
			all += now.size();
			squares++;
		}
		assertTrue(all >= squares && all < squares * 25, all + " boards in " + squares + " squares");
	}

	@Test
	void theyChangeEveryWeek() {
		int first = 0, both = 0;
		for (int n = 0; n < 40_000; n++) {
			String key = "lot/" + n * 7_919L + "/" + n % 6;
			boolean now = Vendesi.cartello(key, 30);
			assertEquals(now, Vendesi.cartello(key, 33), "all week long");
			first += now ? 1 : 0;
			both += now && Vendesi.cartello(key, 40) ? 1 : 0;
		}
		System.out.println("  vendesi: " + first + " su 40000, " + both + " anche dieci giorni dopo");
		assertTrue(first > 700 && first < 1_100 && both < first / 8);
	}
}
