package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.provincia.Isole;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.ScuolaInStrada;
import it.trapanimafia.provincia.ScuolaPlan;
import it.trapanimafia.provincia.ScuolaPlan.Fermata;
import it.trapanimafia.provincia.ScuolaPlan.Giro;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.live.SetUps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentSkipListMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** School, chemist, shops and crates of the towns on the real streets (phase 20 [PV-29, 30, 36]). */
class ServiziDiPaeseTest {
	@BeforeAll
	static void load() throws Exception {
		CaseEuroTest.load();
	}

	@Test
	void theRoundOfTheSchoolBus() {
		Map<String, Giro> rounds = new ConcurrentSkipListMap<>();
		Comuni.all().parallelStream().filter(c -> !c.id().equals("trapani")).forEach(c -> {
			Giro g = ScuolaPlan.trova(c.id());
			if (g != null) {
				rounds.put(c.id(), g);
			}
		});
		int sheets = 0;
		List<String> none = new ArrayList<>(Comuni.IDS);
		none.removeAll(rounds.keySet());
		for (Giro g : rounds.values()) {
			assertTrue(g.fermate().size() >= 3 && g.fermate().size() <= 4, g.comune());
			assertTrue(g.metri() > 900 && g.metri() < 12_000, g.comune() + " " + g.metri());
			for (Fermata f : g.fermate()) {
				assertTrue(!f.via().isBlank() && Math.hypot(f.x() - g.scuola().x(), f.z() - g.scuola().z()) >= 200, g.comune() + " " + f);
			}
			boolean fits = false;
			if (!g.muri().isEmpty()) {
				CaseEuroTest.Quartiere q = new CaseEuroTest.Quartiere(g.scuolaX(), g.scuolaZ(), 90);
				fits = ScuolaInStrada.cosa(g).fitting(q.town, m -> m.keySet().stream().allMatch(p -> q.town.has(p.getX(), p.getZ()))) != null;
			}
			sheets += fits ? 1 : 0;
			System.out.printf("%s: %d m, %d fermate (%s), muri %d, striscione %s, scuola %d,%d%n", g.comune(), g.metri(), g.fermate().size(), g.fermate().getFirst().via(), g.muri().size(), fits ? "sì" : "no", g.scuolaX(), g.scuolaZ());
		}
		System.out.println("senza: " + none);
		assertTrue(rounds.size() >= 14, "rounds: " + rounds.keySet());
		assertTrue(sheets >= rounds.size() * 0.7, "sheets: " + sheets + " of " + rounds.size());
	}

	/** One can come near enough to the counters where the errands send. */
	@Test
	void theDoorsOfTheErrands() {
		Map<String, String> out = new TreeMap<>();
		int far = 0, all = 0, without = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			int[] at = Piazze.centro(c.id());
			CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
			List<Poi> green = Luoghi.vicini(data, at[0], at[1], 1_700, k -> k == PoiKind.PHARMACY);
			List<Poi> shops = Luoghi.vicini(data, at[0], at[1], 1_400, k -> k == PoiKind.CONVENIENCE || k == PoiKind.SUPERMARKET || k == PoiKind.GREENGROCER || k == PoiKind.BAKERY);
			without += green.isEmpty() ? 1 : 0;
			List<Poi> both = new ArrayList<>(green);
			both.addAll(shops);
			double worst = 0;
			for (Poi p : both) {
				int[] door = Luoghi.davanti(p, at[0], at[1]);
				double near = Math.hypot(door[0] - p.blockX(), door[1] - p.blockZ());
				all++;
				if (CityTerrain.built(data.data(), data.index(), door[0], door[1])) {
					System.out.println("senza uscita " + c.id() + " " + p.kind() + " " + p.name() + " " + p.blockX() + "," + p.blockZ());
				}
				far += CityTerrain.built(data.data(), data.index(), door[0], door[1]) ? 1 : 0;
				worst = Math.max(worst, near);
			}
			out.put(c.id(), green.size() + " farmacie, " + shops.size() + " negozi, il più interno a " + Math.round(worst) + " blocchi");
		}
		out.forEach((k, v) -> System.out.println(k + ": " + v));
		System.out.println("senza uscita: " + far + " su " + all + "; comuni senza farmacia sulla mappa: " + without);
		assertEquals(0, far, "with no way out, of " + all);
	}

	/** The notice of the protected sea stands on the quay of each of the three islands (phase 20 [NC3-120]). */
	@Test
	void theNoticeOfTheEgadi() {
		var all = it.trapanimafia.provincia.PescaEgadi.cartelli();
		assertEquals(3, all.size());
		for (SetUps.SetUp s : all) {
			CaseEuroTest.Quartiere q = new CaseEuroTest.Quartiere(s.x(), s.z(), 26);
			var where = s.fitting(q.town, m -> true);
			System.out.println(s.id() + ": " + (where == null ? null : where.keySet().iterator().next()));
			assertTrue(where != null, s.id());
		}
	}

	@Test
	void theCratesOnTheQuay() {
		for (String island : List.of("favignana", "pantelleria")) {
			Fermate.Fermata f = Fermate.all().stream().filter(q -> q.comune().equals(island) && q.mezzo() == Fermate.Mezzo.NAVE).findFirst().orElseThrow();
			CaseEuroTest.Quartiere q = new CaseEuroTest.Quartiere(f.x(), f.z(), 26);
			long fit = Isole.casse(island, f.x(), f.z()).stream().filter((SetUps.SetUp s) -> s.fitting(q.town, m -> true) != null).count();
			System.out.println(island + " " + f.nome() + " " + f.x() + "," + f.z() + ": casse " + fit + " su 7");
			assertTrue(fit >= 5, island + " " + fit);
		}
		double last = -1;
		for (int days = 0; days <= 5; days++) {
			assertTrue(Isole.quota(days) > last && Isole.quota(days) <= 1);
			last = Isole.quota(days);
		}
		assertEquals(1, Isole.quota(6));
	}
}
