package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Estinguente.Classe;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Interior;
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

/** The flat on fire (phase 26 [VF-9, VF-20, VF-21]): real flats of real houses, everybody in there can be reached before the air ends, the smoke comes and goes, and what puts out what. */
class AppartamentoTest {
	/** Some places of Trapani and the middle of five towns. */
	private static final int[][] DOVE = {{1200, 300}, {2600, 500}, {-300, -150}, {3500, 1200}, piazza("marsala"), piazza("mazara_del_vallo"), piazza("alcamo"), piazza("castelvetrano"), piazza("trapani")};

	private static int[] piazza(String town) {
		return it.trapanimafia.provincia.Piazze.centro(town);
	}

	static List<Posto> posti() {
		List<Posto> out = new ArrayList<>();
		for (int[] at : DOVE) {
			CityRepository.Loaded data = CityRepository.over(at[0] - 200, at[1] - 200, at[0] + 200, at[1] + 200);
			for (int k = 0; k < 6 && data != null; k++) {
				Posto p = Posto.cerca(data, Caso.APPARTAMENTO, at[0], at[1], new int[] {5738, 825}, 40 + k * 17);
				if (p != null) {
					out.add(p);
				}
			}
		}
		return out;
	}

	@Test
	void thereAreFlatsToSave() {
		List<Posto> all = posti();
		Map<Classe, Integer> what = new EnumMap<>(Classe.class);
		Set<String> places = new HashSet<>();
		int farthest = 0;
		for (Posto p : all) {
			Appartamento a = p.casa();
			assertNotNull(a);
			places.add(p.x() + "," + p.z() + "," + a.piano());
			what.merge(a.classe(), 1, Integer::sum);
			assertTrue(a.piano() >= 1 && a.piano() <= Appartamento.PIANI && a.stanze().size() >= Appartamento.STANZE);
			assertTrue(a.soffitto() - a.suolo() >= 2 && a.soffitto() - a.suolo() <= 6, a.suolo() + " " + a.soffitto());
			assertEquals(-1, a.stanze().getFirst().da(), "the first room is the one behind the door");
			for (int k = 1; k < a.stanze().size(); k++) {
				assertTrue(a.stanze().get(k).da() >= 0 && a.stanze().get(k).da() < a.stanze().size() && a.stanze().get(k).da() != k);
			}
			assertEquals(0, a.stanza(a.soglia()[0] + 0.5, a.suolo(), a.soglia()[1] + 0.5));
			assertEquals(-1, a.stanza(a.fuori()[0] + 0.5, a.suolo(), a.fuori()[1] + 0.5), "the landing is not in it");
			assertTrue(a.stanza(a.fuoco()[0] + 0.5, a.suolo(), a.fuoco()[1] + 0.5) == a.inizio());
			for (int[] q : a.persone()) {
				int room = a.stanza(q[0] + 0.5, a.suolo(), q[1] + 0.5);
				assertTrue(room >= 0 && room != a.inizio(), "nobody is in the room that burns");
				farthest = Math.max(farthest, a.stanze().get(room).passi());
			}
			// the window is on the street, before the wall, at the height of the flat; and the ladder gets there
			assertTrue(a.finestra()[1] >= a.suolo() && a.finestra()[1] < a.soffitto());
			assertTrue((a.finestra()[0] - p.x()) * p.wx() + (a.finestra()[2] - p.z()) * p.wz() >= -3);
			assertNotNull(Scena.mira(p));
			// where one stands there is nothing in the way
			CityRepository.Loaded data = CityRepository.over(p.x() - 60, p.z() - 60, p.x() + 60, p.z() + 60);
			int b = CityLocator.buildingAt(data, p.x(), p.z());
			Building bd = data.data().buildings().get(b);
			for (int lot = 0; lot < bd.lots().size(); lot++) {
				if (bd.lots().get(lot).doorX() == p.x() && bd.lots().get(lot).doorZ() == p.z()) {
					Interior in = Houses.of(data.data(), data.index(), b).lot(lot).at(p.x() - p.wx(), p.z() - p.wz());
					int floor = in.plot.floors[a.piano()];
					assertEquals(a.suolo(), CityTerrain.lotY(data.data(), data.index(), b, lot) + floor + 1);
					for (int[] q : a.persone()) {
						assertTrue(Appartamento.libera(in, q[0], q[1], floor));
					}
					if (System.getenv("TRAPANI_CASA") != null) {
						System.out.println("CASA " + p.x() + "," + p.z() + " " + p.via() + " piano " + a.piano() + " suolo " + a.suolo() + " " + a.classe() + " fuoco " + a.fuoco()[0] + "," + a.fuoco()[1] + " soglia " + a.soglia()[0] + "," + a.soglia()[1] + " persone "
								+ a.persone().stream().map(q -> q[0] + "," + q[1]).toList() + " finestra " + a.finestra()[0] + "," + a.finestra()[1] + "," + a.finestra()[2] + "\n  " + String.join("\n  ", in.drawing(a.piano())));
					}
				}
			}
		}
		System.out.println("  appartamenti: " + places.size() + " in " + DOVE.length + " luoghi, " + what + "; la persona più lontana a " + farthest + " passi dalla porta");
		assertTrue(places.size() >= 14, places.size() + " flats");
		// in and out, twice: with the smoke one takes two steps a second
		assertTrue(farthest * 2 / 2.0 * 2 < InCasa.ARIA - InCasa.ALLARME, "there is air enough: " + farthest);
	}

	/** The sheet before one goes in has all its words, whatever burns. */
	@Test
	void whatOneIsAskedAtTheDoor() throws java.io.IOException {
		var words = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of("src/features/provincia/main/lang/it_it.json"))).getAsJsonObject();
		Map<String, it.trapanimafia.realestate.compra.Pagina> pages = new java.util.TreeMap<>();
		for (Posto p : posti()) {
			assertTrue(words.has(Pompieri.K + "casa.stanza." + p.casa().stanze().get(p.casa().inizio()).uso().name().toLowerCase(java.util.Locale.ROOT)), p.casa().stanze().get(p.casa().inizio()).uso() + "");
			pages.putIfAbsent(p.casa().classe().name().toLowerCase(java.util.Locale.ROOT), PaginaInCasa.di(p.casa(), p.casa().persone().size()));
		}
		for (Classe c : Classe.values()) {
			assertTrue(words.has(Pompieri.K + "casa.brucia." + c.name().toLowerCase(java.util.Locale.ROOT)) && words.has(Pompieri.K + "casa.sbagliato." + c.name().toLowerCase(java.util.Locale.ROOT)));
			if (c == Classe.OLIO || c == Classe.LEGNO || c == Classe.ELETTRICO) {
				assertTrue(PaginaInCasa.SCELTE.contains(Estinguente.giusto(c)), "what it takes for " + c + " is among what one may take");
			}
		}
		assertTrue(pages.containsKey("olio"));
		it.trapanimafia.realestate.compra.PagineScritte.scrive("vvf_dentro", pages);
	}

	@Test
	void theSmokeComesAndGoes() {
		for (Posto p : posti()) {
			Fumo s = new Fumo(p.casa());
			int n = p.casa().stanze().size();
			for (int t = 0; t < 120; t++) {
				s.secondo(1, false);
				for (int k = 0; k < n; k++) {
					assertTrue(s.in(k) >= 0 && s.in(k) <= 1);
				}
			}
			assertTrue(s.in(p.casa().inizio()) > 0.75, "it is thick where it burns: " + s.in(p.casa().inizio()));
			for (int k = 0; k < n; k++) {
				assertTrue(s.in(k) > 0.25, "it gets everywhere: " + k + " " + s.in(k));
			}
			int left = 0;
			for (; s.massimo() > 0.08 && left < 200; left++) {
				s.secondo(0, true);
			}
			assertTrue(left > 8 && left < 45, "the fan takes it out in " + left);
			for (int t = 0; t < 60; t++) {
				s.secondo(1, false);
			}
			for (left = 0; s.massimo() > 0.1 && left < 2_000; left++) {
				s.secondo(0, false);
			}
			assertTrue(left < 900, "and it goes by itself: " + left);
		}
		assertTrue(Fumo.vista(0, false) > 15 && Fumo.vista(1, false) < 2 && Fumo.vista(1, true) > Fumo.vista(1, false) * 1.8, "on one's knees one sees better");
	}

	@Test
	void whatPutsOutWhat() {
		for (Classe c : Classe.values()) {
			for (Estinguente e : Estinguente.values()) {
				assertTrue(e.vale(c) >= -1 && e.vale(c) <= 1);
			}
			assertTrue(c == Classe.GAS || Estinguente.giusto(c).vale(c) >= 0.9, c + "");
		}
		assertEquals(Estinguente.ACQUA, Estinguente.giusto(Classe.LEGNO));
		assertEquals(Estinguente.COPERTA, Estinguente.giusto(Classe.OLIO));
		assertEquals(Estinguente.POLVERE, Estinguente.giusto(Classe.ELETTRICO));
		assertEquals(Estinguente.SCHIUMA, Estinguente.giusto(Classe.LIQUIDO));
		assertTrue(Estinguente.ACQUA.vale(Classe.OLIO) <= -0.9 && Estinguente.ACQUA.vale(Classe.ELETTRICO) < -0.5, "water on oil, or on the current: never");
	}

	/** The step they are at is never left backwards, and a flare costs some seconds, not the whole work. */
	@Test
	void aFlareIsNotTheEnd() {
		Lavoro w = new Lavoro(Caso.APPARTAMENTO);
		while (w.passo() == 0) {
			w.secondo();
		}
		assertEquals(1, w.passo());
		w.avanza(10);
		assertTrue(w.delPasso() > 0.15);
		w.avanza(-30);
		assertEquals(1, w.passo());
		assertEquals(0, w.delPasso(), 1e-9);
		w.avanza(1_000);
		assertEquals(2, w.passo(), "one step at a time");
		assertEquals(0, w.delPasso(), 1e-9);
	}

	@Test
	void theHydrantsAreFound() {
		int found = 0;
		for (int[] at : DOVE) {
			CityRepository.Loaded data = CityRepository.over(at[0] - 200, at[1] - 200, at[0] + 200, at[1] + 200);
			int[] h = Idranti.vicino(data, at[0], at[1]);
			found += h != null ? 1 : 0;
			assertTrue(h == null || Math.hypot(h[0] - at[0], h[1] - at[1]) <= Idranti.LONTANO + 1);
		}
		assertTrue(found >= DOVE.length - 1, found + " places with a hydrant");
		assertEquals(0, Idranti.verso(0, -10));
		assertEquals(2, Idranti.verso(10, 0));
		assertEquals(4, Idranti.verso(0, 10));
		assertEquals(7, Idranti.verso(-10, -10));
	}
}
