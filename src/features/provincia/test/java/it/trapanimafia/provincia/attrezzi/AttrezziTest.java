package it.trapanimafia.provincia.attrezzi;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.impresa.Laboratorio;
import it.trapanimafia.provincia.orto.Lotti;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tools of the land (phase 25 [IT-5, IT-54]): how long they last, what it costs to mend them, the shed, the shop of the consortium in every town. */
class AttrezziTest {
	@Test
	void theyWearOut() {
		for (Attrezzo a : Attrezzo.values()) {
			assertTrue(a.usi() >= 30 && a.prezzo() > 0, a.id);
			assertFalse(a.rotto(a.usi() - 1), a.id);
			assertTrue(a.rotto(a.usi()), a.id);
			assertEquals(0, a.riparazione(0));
			assertTrue(a.riparazione(1) >= 200 && a.riparazione(a.usi()) <= 800, a.id + " from two euros to eight");
			assertTrue(a.riparazione(a.usi()) < a.prezzo() || a == Attrezzo.GUANTI, a.id + ": mending it costs less than another");
			assertEquals(a, Attrezzo.di(a.id));
			assertFalse(a.tipo().buono, a.id);
		}
		assertNull(Attrezzo.di("annaffiatoio"));
		int good = 0, plain = 0;
		for (int k = 0; k < 60; k++) {
			good += Attrezzo.ZAPPA_BUONA.vale(k);
			plain += Attrezzo.ZAPPA.vale(k);
		}
		assertEquals(60, plain);
		assertTrue(good >= 66 && good <= 72, "between a tenth and a fifth faster: " + good);
		assertTrue(Attrezzo.ZAPPA_BUONA.usi() == 2 * Attrezzo.ZAPPA.usi());
	}

	/** What the hardware shop asks is what the data of the land say: the shops are of another feature. */
	@Test
	void theSamePriceEverywhere() {
		for (Attrezzo a : List.of(Attrezzo.ZAPPA, Attrezzo.VANGA, Attrezzo.RASTRELLO, Attrezzo.FORBICI, Attrezzo.CESTO, Attrezzo.GUANTI)) {
			assertEquals(a.prezzo(), ShopCatalog.valore("trapani_mafia:" + a.id), a.id);
		}
		assertEquals(Tabella.cents("orto_casa.cassone"), ShopCatalog.valore("trapani_mafia:cassone_terra"));
	}

	@Test
	void theShed() {
		Capanno c = new Capanno();
		for (int k = 0; k < Capanno.POSTI; k++) {
			assertTrue(c.mette(Attrezzo.values()[k], k));
		}
		assertFalse(c.mette(Attrezzo.ZAPPA, 0), "there is no more room");
		Capanno back = new Gson().fromJson(new Gson().toJson(c), Capanno.class);
		assertEquals(c.dentro, back.dentro);
		assertEquals(new Capanno.Voce(Attrezzo.values()[3], 3), back.prende(3));
		assertEquals(Capanno.POSTI - 1, back.dentro.size());
		assertNull(back.prende(40));
		assertNull(back.prende(-1));
	}

	@Test
	void everyNumberSaysWhetherItHasBeenChecked() throws java.io.IOException {
		try (var r = new InputStreamReader(AttrezziTest.class.getResourceAsStream("/data/trapani_mafia/terra/regole.json"), StandardCharsets.UTF_8)) {
			assertTrue(foglie("", JsonParser.parseReader(r)) > 20);
		}
	}

	private static int foglie(String path, JsonElement e) {
		if (!e.isJsonObject()) {
			assertTrue(path.endsWith("/nota"), path + " is a bare value");
			return 0;
		}
		JsonObject o = e.getAsJsonObject();
		if (o.has("valore")) {
			assertTrue(o.has("verificato") && o.get("verificato").getAsJsonPrimitive().isBoolean(), path);
			return 1;
		}
		return o.entrySet().stream().mapToInt(x -> foglie(path + "/" + x.getKey(), x.getValue())).sum();
	}

	/** There is a shop in every town with garden plots, on none of them, and not where a workshop would go. */
	@Test
	void theShopOfEveryTown() {
		int shops = 0;
		StringBuilder few = new StringBuilder();
		for (Comuni.Profilo c : Comuni.all()) {
			if (Lotti.di(c).isEmpty()) {
				continue;
			}
			int[] plot = Lotti.di(c).getFirst();
			CityRepository.at(plot[0], plot[1]);
			List<int[]> spots = Laboratorio.consorzio(c.id());
			if (spots.isEmpty()) {
				few.append(' ').append(c.id());
				continue;
			}
			shops++;
			assertNotNull(ConsorzioAgrario.di(c.id()), c.id());
		}
		System.out.println("spacci: " + shops + "; senza posto:" + few);
		assertTrue(shops >= 20, shops + " shops;" + few);
	}

	@Test
	void theCounterIsOpenInTheDay() {
		int open = 0;
		for (long day = 28; day < 35; day++) {
			open += ConsorzioAgrario.aperto(day, 10) ? 1 : 0;
			assertFalse(ConsorzioAgrario.aperto(day, 14), "they are at table");
			assertFalse(ConsorzioAgrario.aperto(day, 21));
		}
		assertTrue(open >= 4 && open <= 6, "never on Sundays: " + open);
	}

	@Test
	void thePages() throws java.io.IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Capanno c = new Capanno();
		out.put("capanno_vuoto", PaginaAttrezzi.capanno(c, 2));
		c.mette(Attrezzo.ZAPPA, 12);
		c.mette(Attrezzo.VANGA_BUONA, 60);
		c.mette(Attrezzo.FORBICI, 3);
		out.put("capanno", PaginaAttrezzi.capanno(c, 1));
		out.put("ripara", PaginaAttrezzi.ripara(List.of(c.guarda(0), c.guarda(1))));
		out.put("ripara_niente", PaginaAttrezzi.ripara(List.of()));
		for (long day = 28; day < 56; day++) {
			out.put("consorzio", PaginaAttrezzi.consorzio("trapani", day, day % 2 == 0 ? 2 : 0, true));
			prova(out);
		}
		out.put("consorzio_chiuso", PaginaAttrezzi.consorzio("trapani", 30, 0, false));
		for (Attrezzo a : Attrezzo.values()) {
			PagineScritte.testo(net.minecraft.network.chat.Component.translatable("item.trapani_mafia." + a.id));
			PagineScritte.testo(net.minecraft.network.chat.Component.translatable("item.trapani_mafia." + a.id + ".lore"));
		}
		prova(out);
		PagineScritte.scrive("attrezzi", out);
	}

	private static void prova(Map<String, Pagina> pages) {
		pages.values().forEach(p -> p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
			assertTrue(v.azione().length() <= 64, v.azione());
		}));
	}
}
