package it.trapanimafia.realestate.vicini;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.realestate.uso.Eredita;
import it.trapanimafia.realestate.vicini.Vicinato.Via;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The people on the same stairs (phase 21). */
class ViciniTest {
	@Test
	void aYearOnTheStairs() {
		Map<String, Integer> seen = new HashMap<>();
		int buildings = 200;
		for (int n = 0; n < buildings; n++) {
			Vicinato v = Vicinato.NUOVO;
			String key = "lot/" + n * 77L + "/0";
			for (long d = 28; d < 84; d++) {
				var p = v.fino(key, d, true);
				v = p.vicinato();
				p.fatti().forEach(f -> seen.merge(f.split("\\.")[0], 1, Integer::sum));
				if (v.favore() >= 0 && n % 2 == 0) {
					v = v.favoreFatto().vicinato();
				}
				for (Via w : Via.values()) {
					if (v.puo(w)) {
						v = v.prova(key, w, 50).vicinato();
					}
				}
				assertEquals(-1, v.lite(), "every quarrel can be ended");
			}
			assertEquals(n % 2 == 0 && v.fatti() >= 3, v.chiavi());
			assertTrue(Vicinato.NUOVO.fino(key, 60, false).fatti().isEmpty(), "who lives alone has nobody to quarrel with");
		}
		System.out.println("  vicini in due cicli, " + buildings + " palazzi: " + seen);
		assertTrue(seen.get("favore") > buildings * 2 && seen.get("lite") > buildings / 3 && seen.get("lite") < buildings * 2);
	}

	@Test
	void theNoise() {
		assertTrue(Vicinato.silenzio(2) && Vicinato.silenzio(16) && Vicinato.silenzio(23.5) && !Vicinato.silenzio(10) && !Vicinato.silenzio(18));
		var a = Vicinato.NUOVO.rumore(30);
		var b = a.vicinato().rumore(31);
		var c = b.vicinato().rumore(33);
		assertTrue(a.fatti().contains("rumore.bussano") && b.fatti().contains("rumore.amministratore") && c.fatti().contains("rumore.vigili"));
		assertTrue(a.vicinato().rumore(40).fatti().contains("rumore.bussano"), "they forget");
	}

	@Test
	void whoIsEsteemedIsListenedTo() {
		int liked = 0, disliked = 0;
		for (int n = 0; n < 1_000; n++) {
			Vicinato v = new Vicinato(-1, -1, 0, 0, false, 0, -1, 1, 30 + n, 0, 30 + n);
			assertFalse(v.puo(Via.GIUDICE), "the mediation first");
			liked += v.prova("lot/1/" + n, Via.PARLARE, 90).vicinato().lite() < 0 ? 1 : 0;
			disliked += v.prova("lot/1/" + n, Via.PARLARE, 20).vicinato().lite() < 0 ? 1 : 0;
		}
		assertTrue(liked > 500 && disliked < 120, liked + " and " + disliked);
	}

	@Test
	void theHomesOfTheTown() {
		assertFalse(CasaPopolare.spetta(500_000, false));
		assertFalse(CasaPopolare.spetta(1_000, true));
		CasaPopolare poor = CasaPopolare.domanda(5_000, 3, true, 30), other = CasaPopolare.domanda(110_000, 0, false, 30);
		assertTrue(poor.punti() > other.punti() && poor.tocca() < other.tocca());
		assertTrue(poor.davanti(30) > poor.davanti(32) && poor.pronta(poor.tocca()));
	}

	@Test
	void thePages() throws java.io.IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Vicinato v = new Vicinato(40, 2, 39, 4, true, 1, 38, 0, 36, 1, 40);
		out.put("vicini", PaginaVicini.di(v, "Via dei Prova 12", 68, true, true, 40));
		out.put("popolare", PaginaVicini.popolare(CasaPopolare.domanda(30_000, 2, false, 38), true, 40));
		out.put("eredita", Eredita.pagina(Eredita.di("lot/1/1", "Vicolo dei Test 3", 0, 0, 480_000, 38), 40));
		PagineScritte.scrive("vicini", out);
		PagineScritte.testo(PaginaVicini.t("popolare.non_spetta", "x"));
		PagineScritte.testo(PaginaVicini.t("tasto.domanda"));
		for (int n = 0; n < 400; n++) {
			String key = "lot/" + n + "/0";
			Vicinato w = Vicinato.NUOVO;
			for (long d = 28; d < 70; d++) {
				var p = w.fino(key, d, true);
				w = p.vicinato();
				for (String f : p.fatti()) {
					PagineScritte.testo(PaginaVicini.t("sms." + f, "x"));
				}
				for (var q : PaginaVicini.di(w, "Via", n % 100, n % 2 == 0, false, d).voci()) {
					PagineScritte.testo(q.testo());
					PagineScritte.testo(q.valore());
				}
				Via way = Via.values()[(int) (d % 4)];
				if (w.puo(way)) {
					var s = w.prova(key, way, 50);
					s.fatti().forEach(f -> PagineScritte.testo(PaginaVicini.t("sms." + f, "x")));
					w = s.vicinato();
				}
			}
		}
		for (String f : new String[] {"favore.grazie", "favore.chiavi", "rumore.bussano", "rumore.amministratore", "rumore.vigili"}) {
			PagineScritte.testo(PaginaVicini.t("sms." + f, "x"));
		}
		assertEquals(v, Vicinato.CODEC.parse(JsonOps.INSTANCE, Vicinato.CODEC.encodeStart(JsonOps.INSTANCE, v).getOrThrow()).getOrThrow());
		int letters = 0;
		for (int n = 0; n < 1_000; n++) {
			assertFalse(Eredita.arriva("p" + n, 3, 40));
			letters += Eredita.arriva("p" + n, 20, 40) ? 1 : 0;
		}
		assertTrue(letters > 20 && letters < 80);
		assertTrue(Component.literal("").getString().isEmpty());
	}
}
