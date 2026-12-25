package it.trapanimafia.events.chiesa;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Messe.Comunita;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The larder of the parishes (phase 23): nothing goes out that has not come in, and who helps makes a difference. */
class CaritasTest {
	@Test
	void whatGoesOutHasComeIn() {
		double alone = 0, helped = 0;
		int parishes = 200;
		for (long c = 1; c <= parishes; c++) {
			long parish = c * 7_919L;
			Dispensa a = Dispensa.nuova(parish, 28), b = a;
			double start = a.scorte();
			for (long d = 29; d < 28 + 56; d++) {
				a = a.fino(parish, d);
				b = b.entra(d % 2 == 0 ? 3 * Dispensa.CASSETTA : 1).fino(parish, d);
				assertTrue(a.scorte() >= -1e-9 && b.scorte() >= -1e-9);
				assertEquals(start + a.entrati(), a.scorte() + a.dati(), 1e-6, "nothing is lost, nothing is made of nothing");
				if (Dispensa.distribuisce(d)) {
					alone += a.ultima() / parishes / 16;
					helped += b.ultima() / parishes / 16;
				}
			}
		}
		System.out.println("  dispensa: da sola copre " + Math.round(alone * 100) + "%, con una mano " + Math.round(helped * 100) + "%");
		assertTrue(alone > 0.6 && alone < 0.95 && helped > alone + 0.05);
	}

	@Test
	void theRound() {
		Giro g = new Giro("invenduto", 1, List.of(new Giro.Tappa("A", 0, 0), new Giro.Tappa("B", 50, 0), new Giro.Tappa("chiesa", 100, 0)), 0, 900, 0);
		assertEquals(-1, g.arrivato(100, 0), "not to the parish with empty hands");
		assertEquals(1, g.arrivato(52, 1));
		g = g.senza(1).senza(0);
		assertEquals(2, g.raccolte());
		assertEquals(0, g.arrivato(101, 1));
		assertNull(g.senza(0));
		assertEquals(g, Giro.CODEC.parse(JsonOps.INSTANCE, Giro.CODEC.encodeStart(JsonOps.INSTANCE, g).getOrThrow()).getOrThrow());
	}

	@Test
	void theBoard() throws java.io.IOException {
		CityRepository.Loaded city = CityRepository.get();
		var people = it.trapanimafia.residents.gen.CensusGenerator.generate(city.data(), it.trapanimafia.residents.sim.PlaceBook.get(), 42L, 2500);
		it.trapanimafia.residents.sim.Programme.census(() -> people);
		Map<String, Pagina> out = new LinkedHashMap<>();
		int found = 0, rounds = 0;
		for (var p : city.data().pois()) {
			var c = p.kind() == PoiKind.PLACE_OF_WORSHIP ? Parrocchie.di(city, p) : null;
			if (c == null || c.comunita() != Comunita.PARROCCHIA) {
				continue;
			}
			found++;
			rounds += Banco.tappe(c, 40).size() >= 2 ? 1 : 0;
			for (long d = 28; d < 56; d += 3) {
				for (double h : new double[] {11, 18.7}) {
					for (Pagina.Voce v : PaginaParrocchia.di(c, Dispensa.nuova(c.ref(), d), null, d % 2 == 0, (int) d % 3, d % 2 == 0 ? null : new Sacrestia(c.ref(), d, List.of("aprire"), 1), FoglioSettimana.di(c, d), d, h).voci()) {
						PagineScritte.testo(v.testo());
						PagineScritte.testo(v.valore());
					}
				}
			}
			if (c.nome().equals("San Pietro")) {
				out.put("festa", PaginaParrocchia.di(c, new Dispensa(40, 39, 0, 0, 1), null, false, 0, null, List.of(), 28 + Math.max(12, Patroni.giorno(c.nome())) - 3, 10));
				out.put("bacheca", PaginaParrocchia.di(c, new Dispensa(9, 39, 0, 0, 1), null, false, 3, null, FoglioSettimana.di(c, 39), 39, 18.7));
				out.put("ascolto", PaginaParrocchia.di(c, new Dispensa(2, 39, 0, 0, 1), new Giro("invenduto", c.ref(), List.of(new Giro.Tappa("A", 0, 0), new Giro.Tappa("B", 0, 0), new Giro.Tappa(c.nome(), 0, 0)), 1, 0, 0), true, 0, null, List.of(), 39, 18.7));
				out.put("ascolto_vie", PaginaAscolto.di(null, true, true, 39));
				out.put("ascolto_passo", PaginaAscolto.di(new Ascolto(Ascolto.Via.PAROLE, 37, 1), false, false, 42));
				out.put("sacrestia", PaginaParrocchia.di(c, new Dispensa(40, 39, 0, 0, 1), null, false, 0, new Sacrestia(c.ref(), 38, List.of("aprire", "spazzare"), 3), List.of(), 38, 8.8));
			}
		}
		System.out.println("  parrocchie " + found + ", col giro dell'invenduto " + rounds);
		assertTrue(found > 40 && rounds > found / 3);
		PagineScritte.scrive("parrocchia", out);
		it.trapanimafia.residents.sim.Programme.census(() -> null);
		Clero.dimentica();
	}
}
