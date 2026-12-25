package it.trapanimafia.provincia.pompieri;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The searches for somebody lost (phase 26 [VF-28]): a trail that can be walked in the true country round the towns, its two things on the way, and a map that says where to begin. */
class RicercaTest {
	/** On ground made up for the test: a plain with a long wall, a pond and a hill of steps. */
	private static final Ricerca.Suolo PROVA = (x, z) -> {
		if (z == -14 && x > -30 && x < 8 || Math.hypot(x - 26, z + 30) < 9) {
			return Ricerca.NO;
		}
		double hill = Math.hypot(x + 34, z + 40);
		return 64 + (hill < 12 ? (int) (12 - hill) : 0);
	};

	/** Every step goes to the next column, up or down one at most, and never on what cannot be walked. */
	private static void siCammina(Ricerca r, Ricerca.Suolo ground, String who) {
		assertEquals(Ricerca.TRATTI, r.tratti().size());
		int[] last = null;
		for (List<int[]> leg : r.tratti()) {
			if (last != null) {
				assertEquals(last[0], leg.getFirst()[0], who);
				assertEquals(last[2], leg.getFirst()[2], who);
			}
			for (int n = 0; n < leg.size(); n++) {
				int[] at = leg.get(n);
				assertEquals(at[1], ground.y(at[0], at[2]), who);
				if (n > 0) {
					int[] b = leg.get(n - 1);
					assertTrue(Math.abs(at[0] - b[0]) <= 1 && Math.abs(at[2] - b[2]) <= 1 && Math.abs(at[1] - b[1]) <= 1, who);
				}
			}
			last = leg.getLast();
		}
		double total = r.tutto();
		assertTrue(total >= 60 && total <= 150, who + " " + total);
		// the dog runs along it without a jump, and never under the ground
		double[] before = null;
		for (double s = 0; s <= total; s += 0.25) {
			double[] w = r.dove(s), p = r.punto((int) w[0], w[1]);
			if (before != null) {
				assertTrue(Math.hypot(p[0] - before[0], p[2] - before[2]) < 0.6 && Math.abs(p[1] - before[1]) < 0.75, who + " at " + s + " of " + total);
			}
			before = p;
		}
		// one side is right, and nobody rules it out; the other three are, each for its own reason
		Set<Ricerca.Lato> out = EnumSet.noneOf(Ricerca.Lato.class);
		Set<Integer> why = new HashSet<>();
		r.fatti().forEach(f -> {
			out.add(f.lato());
			why.add(f.perche());
		});
		assertEquals(3, out.size(), who);
		assertEquals(3, why.size(), who);
		assertTrue(!out.contains(r.giusto()), who);
	}

	@Test
	void theTrailGoesRoundWhatIsInTheWay() {
		int found = 0;
		Set<Ricerca.Lato> sides = EnumSet.noneOf(Ricerca.Lato.class);
		for (int k = 0; k < 60; k++) {
			int wx = k % 4 == 0 ? 1 : k % 4 == 1 ? -1 : 0, wz = k % 4 == 2 ? 1 : k % 4 == 3 ? -1 : 0;
			Ricerca r = Ricerca.di(PROVA, 0, 0, wx, wz, k * 977L);
			if (r == null) {
				continue;
			}
			found++;
			sides.add(r.giusto());
			siCammina(r, PROVA, "prova " + k);
			Ricerca same = Ricerca.di(PROVA, 0, 0, wx, wz, k * 977L);
			assertEquals(r.tratti().getLast().getLast()[0], same.tratti().getLast().getLast()[0], "the same for everybody");
		}
		assertTrue(found >= 55, "" + found);
		assertEquals(4, sides.size());
		assertEquals(null, Ricerca.di((x, z) -> Math.hypot(x, z) < 9 ? 64 : Ricerca.NO, 0, 0, 1, 0, 3), "on an islet nobody gets lost");
	}

	/** In the true country: round most towns there is somewhere to get lost, and a way for the trucks. */
	@Test
	void roundTheTowns() {
		int towns = 0, places = 0;
		StringBuilder said = new StringBuilder();
		long spent = 0;
		for (String town : new String[] {"marsala", "salemi", "partanna", "castellammare_del_golfo", "valderice", "mazara_del_vallo", "favignana", "calatafimi_segesta", "vita", "santa_ninfa"}) {
			int[] mid = town.equals("favignana") ? new int[] {-16630, 9328} : Piazze.centro(town);
			Sedi.Sede s = Sedi.vicina(mid[0], mid[1]);
			int here = 0;
			for (int k = 0; k < 12 && here < 3; k++) {
				double a = k * 0.9, far = 260 + k * 80;
				int x = (int) (mid[0] + Math.cos(a) * far), z = (int) (mid[1] + Math.sin(a) * far);
				CityRepository.Loaded data = CityRepository.over(x - 220, z - 220, x + 220, z + 220);
				if (data == null) {
					continue;
				}
				long t = System.nanoTime();
				Posto p = Posto.cerca(data, Caso.DISPERSO, x, z, new int[] {s.x(), s.z()}, k * 31L);
				spent = Math.max(spent, System.nanoTime() - t);
				if (p == null) {
					continue;
				}
				here++;
				Ricerca r = Ricerca.di(Posto.suolo(data), p.x() + 2 * p.wx(), p.z() + 2 * p.wz(), p.wx(), p.wz(), Posto.seme(p.x(), p.z()));
				assertNotNull(r, town);
				siCammina(r, Posto.suolo(data), town + " " + p.x() + "," + p.z());
				for (List<int[]> leg : r.tratti()) {
					assertTrue(Posto.fuorimano(data, leg.getLast()[0], leg.getLast()[2]), town + ": nobody gets lost on a pavement");
				}
				if (System.getenv("TRAPANI_CASA") != null) {
					int[] end = r.tratti().getLast().getLast();
					System.out.println("DISPERSO vvf/disperso/" + x + "/" + z + "/" + k * 31 + " a " + p.x() + "," + p.z() + " parte " + r.giusto() + " indizi " + String.join(" ", r.tratti().stream().map(l -> l.getLast()[0] + "," + l.getLast()[1] + "," + l.getLast()[2]).toList()) + " in linea d'aria "
							+ Math.round(Math.hypot(end[0] - p.x(), end[2] - p.z())));
				}
			}
			towns += here > 0 ? 1 : 0;
			places += here;
			said.append(' ').append(town).append(' ').append(here);
		}
		System.out.println("  dispersi:" + said + "; la ricerca più lunga " + spent / 1_000_000 + " ms");
		assertTrue(towns >= 7, said.toString());
	}

	@Test
	void theMapHasItsWords() throws IOException {
		for (String lang : new String[] {"it_it", "en_us", "scn_it"}) {
			JsonObject words = JsonParser.parseString(Files.readString(Path.of("src/features/provincia/main/lang/" + lang + ".json"))).getAsJsonObject();
			String k = Pompieri.K + "ricerca.";
			for (Ricerca.Chi c : Ricerca.Chi.values()) {
				String id = c.name().toLowerCase(java.util.Locale.ROOT);
				assertEquals(Ricerca.TRATTI - 1, c.indizi.size());
				for (String key : new String[] {"storia." + id, "dice." + id, "trovato." + id + ".0", "trovato." + id + ".1"}) {
					assertTrue(words.has(k + key), lang + " " + key);
				}
			}
			for (int n = 0; n < Ricerca.PERCHE; n++) {
				assertTrue(words.get(k + "fatto." + n).getAsString().contains("%s"), lang + " " + n);
			}
			for (Ricerca.Lato l : Ricerca.Lato.values()) {
				assertTrue(words.has(k + "a." + l.id()) && words.has(k + "lato." + l.id()), lang + " " + l);
			}
			for (int n = 0; n < 8; n++) {
				assertTrue(words.has(Pompieri.K + "verso." + n), lang + " verso " + n);
			}
		}
		assertEquals(Ricerca.Chi.ASPARAGI, Ricerca.Chi.di(4));
		assertEquals(Ricerca.Chi.ORIGANO, Ricerca.Chi.di(7));
		assertEquals(Ricerca.Chi.SENTIERO, Ricerca.Chi.di(11));
		assertTrue(Comuni.all().size() > 20);
		Ricerca r = Ricerca.di(PROVA, 0, 0, 0, 1, 977L);
		PagineScritte.scrive("vvf_ricerca", Map.of("prima", PaginaRicerca.di(Ricerca.Chi.ASPARAGI, "Nicolò Bica", 71, r, false, false), "drone", PaginaRicerca.di(Ricerca.Chi.ASPARAGI, "Nicolò Bica", 71, r, true, false), "pedana", PaginaRicerca.drone()));
	}
}
