package it.trapanimafia.ombre;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.Lucidita.Esito;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.sanita.Condizione;
import it.trapanimafia.sanita.Malori;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bad turn, the night and the morning, the numbers that are real, the line that listens, the sounds (phase 30 [DD-4, DD-12, DD-13, DD-19, DD-20]). */
class MaloreTest {
	private static final long GIORNO = 24_000;

	@BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
	}

	/** It may be any time, the first with the others: no page and no number ever says that once is nothing. */
	@Test
	void itMayBeAnyTime() {
		assertEquals(Allarme.SEMPRE, Allarme.rischio(Stato.MAI, 40 * GIORNO, 40));
		assertTrue(Allarme.SEMPRE > 0);
		Stato s = Stato.MAI;
		int before = 0;
		for (int n = 0; n < 5; n++) { // one after the other, in one night
			long now = 40 * GIORNO + n * 6_000;
			int r = Allarme.rischio(s, now, 40);
			assertTrue(r > before || r == Allarme.MASSIMO, n + ": " + r);
			before = r;
			s = s.passa(now, 40, false).usa(Catalogo.di("zagara_nera"), now, 40);
		}
		assertTrue(before >= 40, "the fifth in a night: " + before);
		assertTrue(Allarme.rischio(s, 40 * GIORNO + 24_600, 40) >= Allarme.MASSIMO - Allarme.GIU);
		int firsts = 0;
		for (long k = 0; k < 20_000; k++) {
			firsts += Allarme.tocca(k * 7919, Allarme.SEMPRE) ? 1 : 0;
		}
		assertTrue(firsts > 20_000 * 3 / 100 && firsts < 20_000 * 5 / 100, firsts + "");
		for (var what : Catalogo.tutte()) {
			for (int k = 0; k < 50; k++) {
				int at = Allarme.quando(what, k * 31L);
				assertTrue(at >= what.dura() / 2 && at < Effetto.lungo(what), what.id() + " " + at);
			}
		}
		assertTrue(Allarme.SEGNI >= 30 * 20, "there is time to call");
	}

	@Test
	void theHospitalKnowsThem() {
		Condizione c = Condizione.di(Malori.MALORE), g = Condizione.di(Malori.GRAVE);
		assertTrue(c.livello() == 2 && g.livello() == 1 && g.giorni() > 0, "when help is late it is longer");
		assertEquals(Malori.GRAVE, it.trapanimafia.sanita.Salute.SANA.ammala(Malori.MALORE, 10).ammala(Malori.GRAVE, 11).condizione());
		Richiami r = Richiami.NESSUNO.riposa(41);
		assertTrue(r.recenti(41) == 0 && r.esito(41) == Esito.BENE && r.riposo() == 41, "to have been ill is no reproach");
		assertEquals(41, r.sbaglia(44).riposo());
	}

	/** Only what somebody has looked up, with the day on which they did; and no number of that kind anywhere else in the module. */
	@Test
	void theRealNumbers() throws Exception {
		List<Elenco.Numero> all = Elenco.numeri();
		assertEquals(List.of("emergenza", "dipendenze", "telefono_verde", "gioco", "internet", "alcol"), all.stream().map(Elenco.Numero::id).toList());
		for (Elenco.Numero n : all) { // whoever does not always answer says when
			assertTrue(n.id().equals("emergenza") ? n.dalle().isEmpty() && n.alle().isEmpty() : (n.dalle() + n.alle()).matches("(\\d\\d:\\d\\d){2}") && n.dalle().compareTo(n.alle()) < 0, n.id());
			assertEquals(!List.of("emergenza", "dipendenze").contains(n.id()), n.linea(), n.id());
		}
		all.forEach(n -> assertTrue(n.data().matches("20\\d\\d-\\d\\d-\\d\\d") && n.visto().matches("\\d\\d/\\d\\d/20\\d\\d"), n.id()));
		JsonObject file = JsonParser.parseString(Files.readString(Path.of("src/features/ombre/main/resources/data/trapani_mafia/ombre/servizi.json"))).getAsJsonObject();
		file.getAsJsonArray("numeri").get(3).getAsJsonObject().addProperty("verificato", false);
		assertEquals(all.stream().filter(n -> n != all.get(3)).toList(), Elenco.numeri(file), "one that nobody has looked up may be written there: it is not shown");
		file.getAsJsonArray("numeri").forEach(e -> e.getAsJsonObject().addProperty("verificato", false));
		assertTrue(Elenco.numeri(file).isEmpty());
		Set<String> shown = new HashSet<>();
		all.forEach(n -> shown.add(n.numero()));
		Pattern free = Pattern.compile("\\b800[ .]?\\d{3}[ .]?\\d{3}\\b");
		for (String l : List.of("it_it", "en_us", "scn_it")) {
			var m = free.matcher(Files.readString(Path.of("src/features/ombre/main/lang/" + l + ".json")));
			while (m.find()) {
				assertTrue(shown.contains(m.group()), l + ": " + m.group());
			}
		}
		assertTrue(PaginaAiuto.numeri(List.of(), false).voci().stream().noneMatch(v -> v.testo().getString().contains("numeri.veri")));
	}

	/** Twenty-seven ways through a call: none is wrong, and each of them ends with a hand held out. */
	@Test
	void everyWayEndsWithAHand() {
		int ways = 0;
		for (int a = 0; a < 3; a++) {
			for (int b = 0; b < 3; b++) {
				for (int c = 0; c < 3; c++) {
					Linea l = Linea.PRONTO.dice(a).dice(7).dice(b).dice(c).dice(0);
					assertEquals(Linea.FINE, l.domanda());
					assertEquals(a == 2, l.altro());
					assertEquals(c, l.passo());
					Pagina p = PaginaLinea.di(l, false);
					String hand = a == 2 ? "linea.serd.altro" : "linea.serd";
					assertTrue(p.voci().stream().anyMatch(v -> v.testo().getContents().toString().contains(hand)), a + " " + b + " " + c);
					assertTrue(p.voci().stream().anyMatch(v -> v.azione().equals("linea_ascolto:numeri")));
					ways++;
				}
			}
		}
		assertEquals(27, ways);
		assertTrue(Linea.aperta(18) && Linea.aperta(23.9) && !Linea.aperta(3) && !Linea.aperta(12));
		// whoever is not well has the ambulance before the questions
		assertTrue(PaginaLinea.di(Linea.PRONTO, true).voci().stream().anyMatch(v -> v.azione().equals("aiuto:118")));
		assertFalse(PaginaLinea.di(Linea.PRONTO, false).voci().stream().anyMatch(v -> v.azione().equals("aiuto:118")));
	}

	/** At school one finds the numbers and what to do for a friend, and nothing about oneself. */
	@Test
	void atSchool() {
		Pagina school = PaginaAiuto.indice(true, false), home = PaginaAiuto.indice(false, false), bad = PaginaAiuto.indice(false, true);
		assertTrue(school.voci().stream().noneMatch(v -> v.azione().equals("aiuto:come")) && home.voci().stream().anyMatch(v -> v.azione().equals("aiuto:come")));
		assertEquals("aiuto:adesso", bad.voci().stream().map(Pagina.Voce::azione).filter(a -> !a.isEmpty()).findFirst().orElse(""), "first this, then the rest");
		assertTrue(PaginaAiuto.numeri(Elenco.numeri(), true).voci().stream().noneMatch(v -> v.azione().equals("aiuto:linea")));
	}

	@Test
	void theSounds() throws Exception {
		JsonObject table = JsonParser.parseString(Files.readString(Path.of("src/features/personaggi/client/resources/assets/trapani_mafia/sounds.json"))).getAsJsonObject();
		Map<?, ?> it = new Gson().fromJson(Files.readString(Path.of("src/features/ombre/main/lang/it_it.json")), Map.class);
		int n = 0;
		try (var all = Files.list(Path.of("src/features/ombre/client/resources/assets/trapani_mafia/sounds/ombre"))) {
			for (Path p : (Iterable<Path>) all::iterator) {
				String name = p.getFileName().toString().replace(".ogg", "");
				n++;
				assertTrue(table.has(name) && it.containsKey("subtitles.trapani_mafia." + name), name);
				float[] peak = {0};
				int[] count = {0};
				try (var in = Files.newInputStream(p); var stream = new net.minecraft.client.sounds.JOrbisAudioStream(in)) {
					assertEquals(1, stream.getFormat().getChannels(), name);
					while (stream.readChunk(v -> {
						peak[0] = Math.max(peak[0], Math.abs(v));
						count[0]++;
					})) {
						assertTrue(count[0] < 1_000_000, name);
					}
				}
				assertTrue(peak[0] > 0.2 && peak[0] < 0.995 && count[0] > 44_100, name + ": " + peak[0] + " " + count[0]);
			}
		}
		assertEquals(10, n);
	}

	@Test
	void thePages() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		all.put("adesso", PaginaMalore.adesso(false));
		all.put("adesso_arrivano", PaginaMalore.adesso(true));
		all.put("amico", PaginaMalore.amico());
		all.put("dimissione", PaginaMalore.dimissione("Ospedale Sant'Antonio Abate", false, -1));
		all.put("dimissione_si", PaginaMalore.dimissione("Ospedale Sant'Antonio Abate", false, 1));
		all.put("dimissione_grave", PaginaMalore.dimissione("Ospedale Sant'Antonio Abate", true, 0));
		all.put("indice", PaginaAiuto.indice(false, false));
		all.put("indice_male", PaginaAiuto.indice(false, true));
		all.put("numeri", PaginaAiuto.numeri(Elenco.numeri(), false));
		all.put("dove", PaginaAiuto.dove(it.trapanimafia.sanita.Serd.sedi()));
		all.put("linea_chiusa", PaginaLinea.chiusa());
		for (int a = 0; a < 3; a++) {
			Linea l = Linea.PRONTO;
			for (int q = 0; q <= Linea.FINE; q++) {
				all.put("linea_" + a + "_" + q, PaginaLinea.di(l, a == 0));
				l = l.dice(a);
			}
		}
		all.forEach((name, p) -> {
			assertNotNull(p, name);
			assertTrue(p.id().length() <= 32 && p.voci().size() < Pagina.MASSIMO && p.voci().stream().allMatch(v -> v.azione().length() <= 64), name);
		});
		PagineScritte.scrive("ombre_aiuto", all);
	}
}
