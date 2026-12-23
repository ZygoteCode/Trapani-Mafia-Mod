package it.trapanimafia.events.chiesa;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The threads of a neighbourhood, the games, the school, the cold nights (phase 23). */
class SolidaleTest {
	@Test
	void theThreadsSlackenByThemselves() {
		long parish = 77;
		Rete alone = Rete.nuova(28), helped = alone;
		for (long d = 29; d < 28 + 56; d++) {
			alone = alone.fino(parish, d);
			helped = helped.fino(parish, d);
			for (Rete.Filo f : Rete.Filo.values()) {
				helped = d % 2 == 0 ? helped.con(parish, f, 5) : helped;
				assertTrue(helped.di(parish, f) <= 100);
			}
		}
		System.out.println("  rete: da sola " + alone.viva(parish) + ", con una mano un giorno si' e uno no " + helped.viva(parish) + " " + helped.fili());
		assertTrue(alone.viva(parish) <= 1 && helped.viva(parish) >= 2 && helped.viva(parish) < 4, "one player alone does not hold everything");
		Rete after = helped.fino(parish, 28 + 56 + 60);
		assertEquals(alone.viva(parish), after.viva(parish), "nothing is won for ever");
		assertEquals(helped, Rete.CODEC.parse(JsonOps.INSTANCE, Rete.CODEC.encodeStart(JsonOps.INSTANCE, helped).getOrThrow()).getOrThrow());
	}

	@Test
	void theTableFootball() {
		Random rng = new Random(5);
		int[] won = new int[2];
		for (int who = 0; who < 2; who++) { // who watches the ball, and who shoots when it comes
			for (int n = 0; n < 400; n++) {
				long now = 100 + n;
				Balilla b = Balilla.nuova(now);
				while (!b.finita()) {
					now += 8 + rng.nextInt(10);
					if (who == 0) {
						while (Math.abs(b.palla(now)) > 0.7) {
							now++;
						}
						now += rng.nextInt(6) - 2; // the hand is not always in time
					}
					assertTrue(Math.abs(b.palla(now)) <= Balilla.LARGO + 1e-6);
					assertEquals(2 * Balilla.LARGO + 3, b.campo(now).length());
					b = b.tiro(now, rng.nextInt(100));
				}
				won[who] += b.mie() > b.sue() ? 1 : 0;
			}
		}
		System.out.println("  calcio balilla: vince " + won[0] / 4 + "% chi guarda la palla, " + won[1] / 4 + "% chi tira a caso");
		assertTrue(won[0] > won[1] * 2 && won[0] < 396 && won[1] > 4);
	}

	@Test
	void theSchool() throws java.io.IOException {
		for (long seed = 0; seed < 90; seed++) {
			ScuolaItaliano s = ScuolaItaliano.nuova(seed);
			Set<Integer> seen = new HashSet<>();
			while (!s.finita()) {
				assertTrue(seen.add(s.frase()), "never the same twice");
				ScuolaItaliano wrong = s.risponde((s.giusta() + 1) % 3);
				assertTrue(wrong.sbagliata() && wrong.numero() == s.numero());
				for (Pagina.Voce v : wrong.pagina().voci()) {
					PagineScritte.testo(v.testo());
				}
				s = s.risponde(s.giusta());
			}
			assertEquals(ScuolaItaliano.QUANTE, s.giuste());
			for (Pagina.Voce v : s.pagina().voci()) {
				PagineScritte.testo(v.testo());
			}
		}
	}

	@Test
	void theDaysAndTheSheet() throws java.io.IOException {
		CityRepository.Loaded city = CityRepository.get();
		int courts = 0, lunches = 0, schools = 0, grest = 0, cold = 0;
		for (long d = 28; d < 56; d++) {
			grest += Oratorio.grest(d) ? 1 : 0;
			cold += Notti.fredda(d) ? 1 : 0;
			assertTrue(!Oratorio.grest(d) || Oratorio.aperto(d, 10));
		}
		Map<String, Pagina> out = new LinkedHashMap<>();
		for (var p : city.data().pois()) {
			var c = p.kind() == PoiKind.PLACE_OF_WORSHIP ? Parrocchie.di(city, p) : null;
			if (c == null) {
				continue;
			}
			courts += Oratorio.ha(c) ? 1 : 0;
			schools += ScuolaItaliano.ha(c) ? 1 : 0;
			lunches += Oratorio.tavolata(c, 28 + Oratorio.TAVOLATA) ? 1 : 0;
			for (long d = 28; d < 56; d++) {
				for (Pagina.Voce v : PaginaRete.di(c, Rete.nuova(d).con(c.ref(), Rete.Filo.CIBO, d * 2), (int) d % 3, Notti.PERSONE.subList(0, (int) d % 4), false, d % 3 == 0 ? null : new Compagnia(d - 9, (int) d % 7, d - 1, d % 3 == 1 ? 1 : -1, -1), d, d % 2 == 0 ? 19.2 : 13).voci()) {
					PagineScritte.testo(v.testo());
				}
			}
			if (ScuolaItaliano.ha(c) && Oratorio.ha(c)) {
				out.put("rete", PaginaRete.di(c, Rete.nuova(28).con(c.ref(), Rete.Filo.CIBO, 50).con(c.ref(), Rete.Filo.BAMBINI, 30), 2, List.of("nunzio", "saro"), false, new Compagnia(2, 9, 27, 1, 0), 28, 19.6));
				out.put("scuola", new ScuolaItaliano(1, 0, 4, true).pagina());
			}
		}
		PagineScritte.scrive("rete", out);
		System.out.println("  oratori " + courts + ", tavolate " + lunches + ", scuole di italiano " + schools + ", giorni di Grest " + grest + ", notti fredde " + cold);
		assertTrue(courts > 25 && lunches >= 3 && lunches < 20 && schools > 8 && grest >= 3 && cold >= 3 && cold <= 10);
		Map<String, Integer> evenings = new HashMap<>();
		int nights = 0;
		while (!Notti.fuori(evenings).isEmpty()) {
			assertTrue(Notti.fuori(evenings).size() <= Notti.INSIEME);
			Notti.fuori(evenings).forEach(w -> evenings.merge(w, 1, Integer::sum));
			nights++;
		}
		assertEquals(2 * Notti.SERE, nights, "after some evenings nobody we know is outside");
		for (String who : Notti.PERSONE) {
			assertNotNull(Notti.posto(city, who), who);
			for (int k = 0; k < Notti.SERE; k++) {
				PagineScritte.testo(net.minecraft.network.chat.Component.translatable("trapani_mafia.rete.notte." + who + "." + k));
			}
		}
		assertEquals(6, CityCalendar.weekday(Oratorio.TAVOLATA), "a Sunday");
	}
}
