package it.trapanimafia.provincia.pompieri;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.provincia.pompieri.Grazie.Dono;
import it.trapanimafia.provincia.pompieri.Grazie.Tipo;
import it.trapanimafia.provincia.pompieri.Rapporto.Natura;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What people send to who has given a hand (phase 26 [VF-45]). */
class GrazieTest {
	@Test
	void theThanksOfAYear() {
		Grazie g = Grazie.NIENTE;
		Map<Tipo, Integer> all = new EnumMap<>(Tipo.class);
		long day = 0;
		for (int n = 1; n <= 80; n++) {
			Caso what = Caso.values()[n * 7 % Caso.values().length];
			int before = g.attesa().size();
			g = g.aiuta(what, "marsala", day);
			assertEquals(n, g.aiuti());
			if (g.attesa().size() > before) {
				Dono d = g.attesa().getLast();
				assertEquals(Rapporto.natura(what), d.natura());
				assertFalse(g.pronti(day).contains(d), "it takes a night");
				assertTrue(g.pronti(day + 1).contains(d));
				all.merge(d.tipo(), 1, Integer::sum);
				if (n > 10) {
					g = g.prende(d);
				}
			}
			day += n % 3 == 0 ? 1 : 0;
		}
		System.out.println("  ringraziamenti in 80 interventi: " + all);
		assertEquals(Tipo.values().length, all.size(), all.toString());
		assertEquals(1, all.get(Tipo.TARGA));
		assertEquals(1, all.get(Tipo.DISEGNO));
		assertTrue(all.get(Tipo.TORTA) >= 3 && all.values().stream().mapToInt(Integer::intValue).sum() <= 14, "not one after every call: " + all);
		assertEquals(Tipo.BIGLIETTO, Grazie.dopo(1), "the first time somebody says it at once");
		// as it is saved
		JsonElement saved = Grazie.CODEC.encodeStart(JsonOps.INSTANCE, g).getOrThrow();
		assertEquals(g, Grazie.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
	}

	/** Never money: neither in the code of the thanks nor in its words. */
	@Test
	void neverMoney() throws java.io.IOException {
		Path here = Path.of("src/features/provincia/main/java/it/trapanimafia/provincia/pompieri");
		for (String name : new String[] {"Grazie", "Ringraziamenti", "PaginaGrazie"}) {
			String code = Files.readString(here.resolve(name + ".java"));
			assertFalse(code.contains("EconomyService") || code.contains("Money"), name);
		}
	}

	@Test
	void everythingHasItsWords() throws java.io.IOException {
		Map<String, Pagina> all = new LinkedHashMap<>();
		Grazie g = new Grazie(13, List.of(new Dono(Tipo.BIGLIETTO, Natura.ANIMALE, "marsala", 3), new Dono(Tipo.TORTA, Natura.PERSONA, "erice", 4), new Dono(Tipo.LETTERA, Natura.STRADA, "alcamo", 5), new Dono(Tipo.DISEGNO, Natura.ANIMALE, "paceco", 6), new Dono(Tipo.TARGA, Natura.ACQUA, "salemi", 7)));
		all.put("bacheca", PaginaGrazie.di(g, 9));
		all.put("niente", PaginaGrazie.di(Grazie.NIENTE, 9));
		for (Natura n : Natura.values()) {
			for (Tipo t : new Tipo[] {Tipo.BIGLIETTO, Tipo.LETTERA}) {
				all.put(t.id() + "_" + n.name().toLowerCase(java.util.Locale.ROOT), PaginaGrazie.letto(new Dono(t, n, "castelvetrano", 3)));
			}
		}
		PagineScritte.scrive("vvf_grazie", all);
		for (Tipo t : Tipo.values()) {
			PagineScritte.testo(Component.translatable(PaginaGrazie.K + "sms." + t.id()));
		}
		for (String key : new String[] {"disegno", "targa", "torta", "torta.gia", "torta.bis", "tasto"}) {
			PagineScritte.testo(Component.translatable(PaginaGrazie.K + key));
		}
		for (String key : new String[] {"torta.tagliata", "torta.fetta", "preso.disegno", "preso.targa", "bacheca", "bacheca_uno"}) {
			PagineScritte.testo(Component.translatable(PaginaGrazie.K + key, "Marsala"));
		}
	}
}
