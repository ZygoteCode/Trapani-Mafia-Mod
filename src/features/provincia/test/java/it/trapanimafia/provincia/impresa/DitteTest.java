package it.trapanimafia.provincia.impresa;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The other firms: they win, they grow, they shut and others open; the shadows are found out; a player has a fair chance against them, and who arranges a tender pays for it. */
class DitteTest {
	@BeforeAll
	static void game() {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
	}

	@AfterEach
	void nobody() {
		Ditte.prova(List.of());
	}

	@Test
	void theyLiveOnTenders() {
		List<Ditte.Ditta> all = Ditte.nuove(42, 0);
		assertEquals(40, all.size());
		assertEquals(40, all.stream().map(d -> d.nome).distinct().count(), "nobody has the name of another");
		assertTrue(all.stream().allMatch(d -> Comuni.of(d.comune) != null));
		Set<String> seen = new HashSet<>();
		int shut = 0, shadows = 0, least = 99, most = 0;
		for (long t = 0; t < 48; t++) { // twenty-four years
			Set<Ditte.Ditta> before = new HashSet<>(all);
			Ditte.quindicina(all, t);
			for (Ditte.Ditta d : before) {
				if (!all.contains(d)) {
					shut++;
					shadows += d.ombra ? 1 : 0;
				}
			}
			assertEquals(40, all.size());
			for (Ditte.Ditta d : all) {
				seen.add(d.nome);
				least = Math.min(least, d.mani);
				most = Math.max(most, d.mani);
				assertTrue(d.mani >= 1 && d.fama >= 0 && d.fama <= 100 && d.ribasso >= 1 && d.ribasso <= 45, d.nome + " " + d.mani + " " + d.fama + " " + d.ribasso);
			}
		}
		System.out.printf("in 24 anni: %d chiusure, di cui %d ombre fermate; da %d a %d persone; %d nomi%n", shut, shadows, least, most, seen.size());
		assertTrue(shut > 20 && shut < 400 && shadows > 0 && most >= 12, shut + " " + shadows + " " + most);
	}

	@Test
	void aPlayerHasAChance() {
		Ditte.prova(Ditte.nuove(7, 0));
		int[] won = new int[4], all = new int[4];
		int[] off = {5, 12, 20, 30};
		for (Comuni.Profilo c : Comuni.all()) {
			for (long t = 0; t < 12; t++) {
				Gara g = Gara.aperta(c.id(), t * Gara.OGNI);
				assertNotNull(g);
				for (int k = 0; k < off.length; k++) {
					Gara mine = g.offre(off[k], t * Gara.OGNI + 1);
					String how = mine.esito(c.id(), 50, false);
					all[k]++;
					won[k] += how.equals("vinta") ? 1 : 0;
					if (how.equals("persa")) {
						assertFalse(mine.altri.isEmpty(), "one reads who has won");
						assertTrue(mine.altriRibasso >= off[k]);
					}
					if (off[k] == 30) {
						assertEquals("anomala", how);
					}
				}
			}
		}
		System.out.printf("gare vinte su %d: al 5%% %d, al 12%% %d, al 20%% %d%n", all[0], won[0], won[1], won[2]);
		assertTrue(won[0] < won[1] && won[1] < won[2] && won[1] > all[1] / 5 && won[2] < all[2], won[0] + " " + won[1] + " " + won[2]);
	}

	private static Impresa pronta(int who, long day) {
		Impresa i = Impresa.nuova("prova" + who, "Prova", Forma.SRL, "marsala", day - 1);
		i.passi = Impresa.PASSI.length;
		i.aperta = i.annoDal = day - 1;
		i.giorno = day - 1;
		i.cassa = 3_000_000;
		i.dipendenti = 2;
		i.lista = true;
		i.fama = 50;
		return i;
	}

	@Test
	void whoArrangesATenderPaysForIt() {
		Ditte.prova(Ditte.nuove(7, 0));
		int asked = 0, out = 0, work = 0;
		for (int who = 0; who < 200; who++) {
			Impresa i = pronta(who, 28), honest = pronta(who, 28);
			i.fino(28);
			honest.fino(28);
			assertEquals(i.proposta, honest.proposta);
			if (i.proposta < 0) {
				continue;
			}
			asked++;
			assertTrue(i.notizie.stream().anyMatch(n -> n.startsWith("cartello|")));
			i.patto(28);
			assertEquals(2, i.gareTurno, "this one is theirs");
			long till = i.cassa;
			i.fino(28 + 30);
			if (i.notizie.contains("turbativa")) {
				out++;
				assertTrue(!i.lista && i.cassa < till - Forma.cents("turbativa_euro") / 2);
			}
			String told = honest.riferisce(28);
			assertNotNull(told);
			assertTrue(honest.fama > 50);
			honest.gara = Gara.aperta("marsala", 28).offre(5, 28);
			honest.fino(28 + Gara.BUSTE);
			assertTrue(honest.notizie.contains("gara_vinta"), "without them even five in a hundred is enough");
			honest.fino(28 + 40);
			assertFalse(honest.notizie.contains("turbativa"), "who tells is never fined");
			work++;
		}
		System.out.println("proposte " + asked + ", scoperte " + out);
		assertTrue(asked > 20 && out > asked / 3 && out < asked && work == asked, asked + " " + out);
	}

	@Test
	void theDaysGivenByOthers() {
		Ditte.prova(Ditte.nuove(7, 0));
		int offered = 0;
		for (int who = 0; who < 120; who++) {
			Impresa i = pronta(who, 28);
			i.gara = Gara.aperta("marsala", 28).offre(1, 27);
			i.fino(30);
			if (i.subappalto < 0) {
				continue;
			}
			offered++;
			long in = i.ricavi, daily = i.subCents;
			assertTrue(i.accettaSubappalto(30) && i.gara != null && i.gara.vinta);
			assertEquals(daily, i.gara.alGiorno(), 20);
			i.fino(30 + 9);
			assertTrue(i.gara == null, "three working days, and it is done");
			assertEquals(3 * daily, i.ricavi - in, 100);
		}
		assertTrue(offered > 10, offered + " times");
	}

	@Test
	void itIsAllWritten() throws java.io.IOException {
		List<Ditte.Ditta> all = Ditte.nuove(7, 0);
		all.get(3).fermata = 1;
		Ditte.prova(all);
		Map<String, Pagina> pages = new LinkedHashMap<>();
		pages.put("ditte", PaginaImpresa.ditte(all, "trapani", 29));
		Impresa i = pronta(1, 28);
		i.proposta = 28;
		i.cartello = "Subito Vinto";
		i.subappalto = 28;
		i.subOggetto = "verde";
		i.subCents = 15_000;
		i.vincitrice = "Siepe Dritta";
		i.vincitriceRibasso = 14;
		pages.put("impresa", PaginaImpresa.di(i, 0, 0, 29));
		PagineScritte.scrive("ditte", pages);
		for (String key : List.of("gara_persa_da", "subappalto", "cartello", "turbativa")) {
			PagineScritte.testo(PaginaImpresa.t("sms." + key, "Prova", "Siepe Dritta", 14));
		}
		for (String how : List.of("cresce", "tira", "stenta")) {
			for (int k = 0; k < 2; k++) {
				PagineScritte.testo(net.minecraft.network.chat.Component.translatable("trapani_mafia.ditte." + how + "." + k, "Siepe Dritta", 4, "Enza Cusenza"));
			}
		}
	}
}
