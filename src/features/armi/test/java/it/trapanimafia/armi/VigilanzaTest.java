package it.trapanimafia.armi;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.armi.ChiPuoPortare.Perche;
import it.trapanimafia.armi.Perquisizione.Cosa;
import it.trapanimafia.armi.Reati.Colpo;
import it.trapanimafia.armi.Reati.Quadro;
import it.trapanimafia.armi.Reati.Violazione;
import it.trapanimafia.armi.Reati.Voce;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.investigation.CaseGenerator;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who watches, what follows, the papers in the hands of a volunteer, the search, the licence that is taken back (phase 29 [AR-28…AR-32]). */
class VigilanzaTest {
	private static final long CYCLE = 28;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static Colpo colpo(Perche carry, Zone.Che where, Calendario.Perche day, boolean hour, boolean marked, Fauna.Stato prey, Carniere.Esito how) {
		return new Colpo(carry, where, false, false, day, hour, marked, prey, how);
	}

	// ------------------------------------------------------------------ what is a crime and what is a ticket

	@Test
	void aShotInOrderCostsNothingAndNothingElseIsFree() {
		assertEquals(Set.of(), Reati.sparo(colpo(Perche.SI, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, Fauna.Stato.CACCIABILE, Carniere.Esito.REGOLARE)));
		assertEquals(Set.of(), Reati.sparo(colpo(Perche.SI, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, null, Carniere.Esito.REGOLARE)));
		int all = 0;
		for (Perche carry : Perche.values()) {
			for (Zone.Che where : Zone.Che.values()) {
				for (Calendario.Perche day : List.of(Calendario.Perche.SI, Calendario.Perche.STAGIONE, Calendario.Perche.SOSPESA, Calendario.Perche.GIORNO)) {
					for (Fauna.Stato prey : new Fauna.Stato[] {null, Fauna.Stato.CACCIABILE, Fauna.Stato.SQUADRA, Fauna.Stato.TUTELATA}) {
						for (int bits = 0; bits < 16; bits++) {
							boolean hour = (bits & 1) != 0, marked = (bits & 2) != 0, houses = (bits & 4) != 0, car = (bits & 8) != 0;
							Carniere.Esito how = prey == Fauna.Stato.SQUADRA ? Carniere.Esito.SQUADRA : prey == Fauna.Stato.TUTELATA ? Carniere.Esito.SPECIE : Carniere.Esito.REGOLARE;
							Set<String> wrong = Reati.sparo(new Colpo(carry, where, houses, car, day, hour, marked, prey, how));
							all++;
							if (prey == Fauna.Stato.TUTELATA) {
								assertTrue(wrong.contains("tutelata"), "whatever else is true");
							}
							if (where == Zone.Che.RISERVA) {
								assertTrue(wrong.contains("riserva"));
							}
							List<Violazione> kept = Reati.principali(wrong);
							assertTrue(kept.size() <= 3 && kept.size() >= Math.min(1, wrong.size()));
							assertTrue(kept.stream().filter(Violazione::penale).count() <= 2 && kept.stream().filter(v -> !v.penale()).count() <= 1);
							if (wrong.stream().anyMatch(w -> Reati.di(w).penale())) {
								int worst = wrong.stream().map(Reati::di).filter(Violazione::penale).mapToInt(v -> v.reato().severity()).max().orElse(0);
								assertEquals(worst, kept.getFirst().reato().severity(), "the gravest is never left out");
							}
						}
					}
				}
			}
		}
		assertTrue(all > 20_000, all + " cases");
		// the law's own division: some of it goes to a judge, some of it to the post office
		for (String crime : List.of("stagione", "tutelata", "riserva", "giorno", "veicolo", "richiamo", "senza_licenza")) {
			assertTrue(Reati.di(crime).penale(), crime);
		}
		for (String ticket : List.of("orario", "segno", "carniere", "senza_tesserino", "senza_assicurazione", "fagotto", "alt")) {
			assertFalse(Reati.di(ticket).penale(), ticket);
		}
		// the gravities of the study
		Map<CrimeKind, Integer> grave = new EnumMap<>(CrimeKind.class);
		grave.put(CrimeKind.OMESSA_DENUNCIA, 1);
		grave.put(CrimeKind.OMESSA_CUSTODIA, 1);
		grave.put(CrimeKind.RICHIAMO_VIETATO, 2);
		for (CrimeKind k : List.of(CrimeKind.PORTO_ABUSIVO, CrimeKind.CESSIONE_ARMA, CrimeKind.SPARO_VIETATO, CrimeKind.CACCIA_CHIUSA, CrimeKind.SPECIE_PROTETTA, CrimeKind.CACCIA_VIETATA)) {
			grave.put(k, 3);
		}
		grave.forEach((k, n) -> assertEquals(n, k.severity(), k.name()));
		for (Violazione v : Reati.tutte()) {
			assertTrue(v.multa() >= 5_000 && v.multa() <= 150_000 && v.dorme() <= 28, v.id());
		}
	}

	@Test
	void somebodyCallsWhenThereIsSomebody() {
		assertEquals(0, Vigilanza.chiama(false, 0, 0, false), "in the middle of nowhere nobody does");
		assertTrue(Vigilanza.chiama(true, 0, 0, false) > 0.6 && Vigilanza.chiama(true, 0, 0, true) > Vigilanza.chiama(true, 0, 0, false), "at night one hears more");
		assertTrue(Vigilanza.chiama(false, 2, 0, false) > 0.6 && Vigilanza.chiama(false, 0, 2, false) > 0.9);
		for (int h = 0; h < 6; h++) {
			for (int p = 0; p < 6; p++) {
				double c = Vigilanza.chiama(false, h, p, false);
				assertTrue(c >= 0 && c < 1 && Vigilanza.chiama(false, h + 1, p, false) >= c && Vigilanza.chiama(false, h, p + 1, false) >= c);
			}
		}
	}

	// ------------------------------------------------------------------ a check

	@Test
	void theWardensLookAtWhatThereIsToLookAt() {
		Quadro fine = new Quadro(true, true, true, true, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, true, 0, 0);
		assertTrue(Reati.esamina(fine).stream().allMatch(Voce::bene) && Reati.esamina(fine).size() == 7);
		Object[][] one = {{new Quadro(false, true, true, true, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, true, 0, 0), "senza_licenza"}, {new Quadro(true, false, true, true, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, true, 0, 0), "senza_tesserino"},
				{new Quadro(true, true, false, true, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, true, 0, 0), "senza_assicurazione"}, {new Quadro(true, true, true, false, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, true, 0, 0), "segno"},
				{new Quadro(true, true, true, true, Zone.Che.RISERVA, Calendario.Perche.SI, true, true, true, 0, 0), "riserva"}, {new Quadro(true, true, true, true, Zone.Che.LIBERA, Calendario.Perche.GIORNO, true, true, true, 0, 0), "giorno"},
				{new Quadro(true, true, true, true, Zone.Che.LIBERA, Calendario.Perche.STAGIONE, true, true, true, 0, 0), "stagione"}, {new Quadro(true, true, true, true, Zone.Che.LIBERA, Calendario.Perche.SI, false, true, true, 0, 0), "orario"},
				{new Quadro(true, true, true, true, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, true, 2, 0), "fagotto"}, {new Quadro(true, true, true, true, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, true, 0, 1), "richiamo"},
				{new Quadro(true, true, true, true, Zone.Che.CASE, Calendario.Perche.SI, true, true, true, 0, 0), "case"}, {new Quadro(true, true, true, true, Zone.Che.LIBERA, Calendario.Perche.SOSPESA, true, true, true, 0, 0), "sospesa"}};
		for (Object[] o : one) {
			List<String> wrong = Reati.esamina((Quadro) o[0]).stream().filter(v -> !v.bene()).map(Voce::male).toList();
			assertEquals(List.of(o[1]), wrong);
			assertNotNull(Reati.di((String) o[1]));
		}
		// with the gun in its case nobody asks what day it is
		Quadro cased = new Quadro(true, false, false, false, Zone.Che.RISERVA, Calendario.Perche.STAGIONE, false, true, false, 0, 0);
		assertTrue(Reati.esamina(cased).stream().allMatch(Voce::bene));
	}

	// ------------------------------------------------------------------ the volunteer

	@Test
	void whatIsWrongWithSomebodyIsOneThingOnly() {
		Map<Verifica.Esito, Integer> how = new EnumMap<>(Verifica.Esito.class);
		int n = 0;
		for (long day = 0; day < CYCLE * 6; day++) {
			if (!Calendario.giornata(day, false).si()) {
				continue;
			}
			for (String district : List.of("tp1", "tp2")) {
				for (long seed = 0; seed < 60; seed++) {
					Verifica.Cacciatore c = Verifica.caso(seed * 7919, district, day);
					Set<Verifica.Esito> wrong = Verifica.sbagli(c, district, day);
					assertEquals(c.giusto() == Verifica.Esito.IN_REGOLA ? Set.of() : Set.of(c.giusto()), wrong, "day " + day + ", " + district + ", " + seed + ": " + c);
					assertEquals(c, Verifica.caso(seed * 7919, district, day), "the same papers for the same person");
					how.merge(c.giusto(), 1, Integer::sum);
					n++;
				}
			}
		}
		assertEquals(Verifica.Esito.values().length, how.size(), how.toString());
		assertTrue(how.get(Verifica.Esito.IN_REGOLA) > n * 0.32 && how.get(Verifica.Esito.IN_REGOLA) < n * 0.5, "most mornings are quiet: " + how);
		System.out.println("documenti in mano: " + n + " " + how);
		// a career
		Vigile v = Vigile.NESSUNO.chiede(10).firmato(13).comincia(20);
		assertTrue(v.inTurno(20) && !v.inTurno(21));
		v = v.controllo(true).controllo(false).controllo(true);
		assertFalse(v.inTurno(20), "three, and home");
		assertTrue(v.servizi() == 1 && v.giusti() == 2 && v.sbagliati() == 1);
		assertEquals(v, Vigile.CODEC.parse(JsonOps.INSTANCE, Vigile.CODEC.encodeStart(JsonOps.INSTANCE, v).getOrThrow()).getOrThrow());
		assertTrue(v.revocato().decreto() < 0 && v.revocato().servizi() == 1);
	}

	// ------------------------------------------------------------------ the box in the stubble

	@Test
	void theNightsOfPoachingAreFewAndAwayFromHouses() {
		int found = 0, squares = 0;
		for (long night = CYCLE * 3; night < CYCLE * 4; night++) {
			int c = CityCalendar.cycleDay(night);
			for (int cx = 28; cx < 40; cx++) {
				for (int cz = 0; cz < 6; cz++) {
					Frodo.Notte n = Frodo.posto(cx, cz, night, (x, z) -> Habitat.di(x, z) != null && Zone.di(x, z).che() != Zone.Che.CASE && Zone.di(x, z).che() != Zone.Che.ABITATO);
					squares++;
					if (n == null) {
						continue;
					}
					found++;
					assertTrue(c >= 17 && !CityCalendar.quiet(night), "not in spring");
					assertTrue(Zone.di(n.x(), n.z()).che() != Zone.Che.CASE);
				}
			}
		}
		assertTrue(found > 20 && found < squares / 10, found + " of " + squares);
		assertEquals(40, Frodo.notte(40, 23));
		assertEquals(40, Frodo.notte(41, 3));
		assertEquals(-1, Frodo.notte(41, 12));
	}

	// ------------------------------------------------------------------ the search

	@Test
	void threeThingsAndNotTwo() {
		Vigilato v = Vigilato.NESSUNO;
		assertFalse(v.elemento("stagione", 5).elemento("stagione", 5).elemento("stagione", 5).basta(5), "one a day of a kind");
		assertFalse(v.elemento("stagione", 5).elemento("tutelata", 5).basta(6));
		Vigilato three = v.elemento("stagione", 5).elemento("tutelata", 9).elemento("riserva", 12);
		assertTrue(three.basta(12));
		assertFalse(three.basta(5 + Vigilato.DURANO), "what is old counts no more");
		Vigilato signed = three.firmata(12);
		assertTrue(signed.perquisizione() == 12 + Vigilato.DOPO && !signed.basta(13), "nobody signs twice");
		assertEquals(Vigilato.NESSUNO, signed.eseguita());
		assertEquals(signed, Vigilato.CODEC.parse(JsonOps.INSTANCE, Vigilato.CODEC.encodeStart(JsonOps.INSTANCE, signed).getOrThrow()).getOrThrow());
		// at home: what is declared and under lock stays, whatever else is true
		for (Custodia.Dove where : Custodia.Dove.values()) {
			for (int bits = 0; bits < 4; bits++) {
				boolean declared = (bits & 1) != 0, cased = (bits & 2) != 0;
				Perquisizione.Esito e = Perquisizione.guarda(new Cosa(7, "fucile_caccia", declared, where, cased));
				assertEquals(!declared ? Perquisizione.Esito.DENUNCIA : where == Custodia.Dove.ARMADIETTO || where == Custodia.Dove.ADDOSSO && cased ? Perquisizione.Esito.BENE : Perquisizione.Esito.CUSTODIA, e, where + " " + bits);
			}
		}
		Cosa good = new Cosa(1, "fucile_caccia", true, Custodia.Dove.ARMADIETTO, false), out = new Cosa(2, "pistola_tiro", true, Custodia.Dove.FUORI, false), hidden = new Cosa(3, "fucile_nonno", false, Custodia.Dove.ARMADIETTO, false);
		assertEquals(List.of(), Perquisizione.capi(List.of(), List.of(good)));
		assertEquals(List.of(CrimeKind.OMESSA_CUSTODIA, CrimeKind.OMESSA_DENUNCIA), Perquisizione.capi(List.of(), List.of(good, out, hidden)));
		List<CrimeKind> all = Perquisizione.capi(three.elementi(), List.of(good, out, hidden));
		assertTrue(all.size() <= 3 && all.contains(CrimeKind.SPECIE_PROTETTA), all.toString());
		assertTrue(Perquisizione.multa(50_000, true) < Perquisizione.multa(50_000, false));
	}

	// ------------------------------------------------------------------ the licence that is taken back

	@Test
	void theSecondTimeItIsTakenBack() {
		for (CrimeKind k : CrimeKind.values()) {
			Revoca.Misura first = Revoca.per(k, 0), second = Revoca.per(k, 1);
			assertTrue(second.ordinal() >= first.ordinal(), k.name());
			switch (k) {
				case AGGRESSIONE, RESISTENZA, OMICIDIO, ESTORSIONE -> assertEquals(Revoca.Misura.REVOCATA, first, "with any violence, at once: " + k);
				case PORTO_ABUSIVO, CESSIONE_ARMA, SPARO_VIETATO, RICHIAMO_VIETATO, CACCIA_CHIUSA, SPECIE_PROTETTA, CACCIA_VIETATA -> assertTrue(first == Revoca.Misura.SOSPESA && second == Revoca.Misura.REVOCATA, k.name());
				default -> assertEquals(Revoca.Misura.NIENTE, second, k.name());
			}
		}
		long day = 100;
		Documenti d = Documenti.NIENTE.rilascia(Documento.PORTO_CACCIA, day).rilascia(Documento.PORTO_SPORTIVO, day).rilascia(Documento.TESSERINO, day).revoca(Revoca.finoA(day));
		assertFalse(d.ha(Documento.PORTO_CACCIA, day) || d.ha(Documento.PORTO_SPORTIVO, day) || d.ha(Documento.TESSERINO, day));
		assertFalse(Pratiche.manca(Documento.PORTO_CACCIA, d, day + 5).isEmpty() && d.divieto() <= day + 5, "nobody gives another before its time");
		assertEquals(day + 3 * CYCLE, d.divieto(), "after some years one may ask again");
	}

	// ------------------------------------------------------------------ the cases

	@Test
	void theCaseHappensInTheCountry() {
		Set<String> towns = new TreeSet<>();
		double far = 0;
		for (long seed = 0; seed < 60; seed++) {
			CaseGenerator.Scena s = Indagini.campagna(seed * 104_729);
			assertNotNull(s, "seed " + seed);
			towns.add(s.luogo());
			assertTrue(Habitat.di(s.x(), s.z()) != null && Zone.di(s.x(), s.z()).che() != Zone.Che.ABITATO && Math.hypot(s.x(), s.z()) < 9_300);
			far += Math.hypot(s.x(), s.z()) / 60;
		}
		assertTrue(towns.size() >= 2, towns.toString());
		assertTrue(far < 5_000, "an outing and not an expedition: " + far);
		System.out.println("campagne dei casi: " + towns + ", in media a " + Math.round(far) + " blocchi");
	}

	// ------------------------------------------------------------------ what one reads

	private static Set<String> scritte(String language) throws Exception {
		Set<String> out = new HashSet<>();
		for (String feature : List.of("armi", "investigation", "justice")) {
			out.addAll(JsonParser.parseString(Files.readString(Path.of("src", "features", feature, "main", "lang", language + ".json"))).getAsJsonObject().keySet());
		}
		return out;
	}

	@Test
	void thePagesAsOneSeesThem() throws Exception {
		long day = 6 * CYCLE + 23;
		Quadro bad = new Quadro(true, true, false, true, Zone.Che.RISERVA, Calendario.Perche.SI, true, true, true, 1, 0);
		List<Voce> fine = Reati.esamina(new Quadro(true, true, true, true, Zone.Che.LIBERA, Calendario.Perche.SI, true, true, true, 0, 0)), wrong = Reati.esamina(bad);
		Set<String> ids = new HashSet<>(wrong.stream().filter(v -> !v.bene()).map(Voce::male).toList());
		ids.add("tutelata");
		Verifica.Cacciatore c = Verifica.caso(3, "tp1", day);
		for (long s = 0; c.giusto() != Verifica.Esito.SPECIE; s++) {
			c = Verifica.caso(s, "tp1", day);
		}
		Vigilato watched = Vigilato.NESSUNO.elemento("stagione", day - 8).elemento("tutelata", day - 6).elemento("riserva", day - 3).firmata(day - 2);
		Map<String, Pagina> shown = new LinkedHashMap<>();
		shown.put("bene", PaginaGuardia.controllo(fine, List.of(), List.of(), false));
		shown.put("male", PaginaGuardia.controllo(wrong, List.of("tutelata"), Reati.principali(ids), false));
		shown.put("richiamo", PaginaGuardia.richiamo());
		shown.put("decreto", PaginaGuardia.decreto(List.of(new Cosa(1, "fucile_caccia", true, Custodia.Dove.ARMADIETTO, false), new Cosa(2, "pistola_tiro", true, Custodia.Dove.FUORI, false)), watched, 1, true, day));
		shown.put("volontari", PaginaGuardia.vigilanza(Vigile.NESSUNO.chiede(day - 9).firmato(day - 5).comincia(day).controllo(true).segnala(), Vigilato.NESSUNO.controllo(true).controllo(true), "", true, day));
		shown.put("domanda", PaginaGuardia.vigilanza(Vigile.NESSUNO, Vigilato.NESSUNO, "", true, day));
		shown.put("verifica", PaginaGuardia.verifica(new Volontari.Fermo(new UUID(1, 2), "Vito Culcasi", "tp1", day, c), day));
		Documenti d = Documenti.NIENTE.prende(4711, "fucile_caccia", day - 30, "").denuncia(day - 29);
		shown.put("consegna", PaginaUffici.licenze(d, Pratiche.NIENTE, Fascicolo.VUOTO, day + 2, day));
		for (String language : List.of("it_it", "en_us", "scn_it")) {
			Set<String> known = scritte(language);
			for (Pagina p : shown.values()) {
				assertTrue(p.id().length() <= 32);
				p.voci().forEach(v -> {
					for (var t : List.of(v.testo(), v.valore())) {
						if (t.getContents() instanceof TranslatableContents x && x.getKey().startsWith("trapani_mafia.armi")) {
							assertTrue(known.contains(x.getKey()), language + ": " + x.getKey());
						}
					}
				});
			}
			for (Violazione v : Reati.tutte()) {
				assertTrue(known.contains(v.key()), v.key());
				assertTrue(v.penale() ? known.contains(v.reato().key()) : known.contains("trapani_mafia.verbali.nuovo.armi_" + v.id()), language + ": " + v.id());
			}
			for (Verifica.Esito e : Verifica.Esito.values()) {
				assertTrue(known.contains(e.key()), e.key());
			}
			for (String key : List.of("guardia.1515.viene", "guardia.1515.niente", "guardia.1515.spento", "guardia.tutelata", "guardia.uccello", "guardia.arrivano", "guardia.buongiorno", "guardia.chiamati", "guardia.bene.0", "guardia.bene.1", "guardia.bene.2", "guardia.bene.3", "guardia.denuncia",
					"guardia.dorme", "guardia.sequestro", "guardia.alt", "frodo.spento", "frodo.preso", "frodo.scappa", "frodo.identificato", "frodo.solo_scatola", "perquisizione.niente", "perquisizione.verbale", "perquisizione.senza_di_te", "perquisizione.suonano", "perquisizione.entrano",
					"perquisizione.avvocato", "volontari.comincia", "volontari.ronda", "volontari.giusto.regola", "volontari.giusto.verbale", "volontari.sbagliato.regola", "volontari.sbagliato.altro", "volontari.sms.decreto", "volontari.sms.revocato", "volontari.sms.fine.0", "volontari.sms.fine.1",
					"volontari.sms.fine.2", "volontari.manca.fedina", "volontari.manca.esame", "revoca.sospesa", "revoca.revocata", "revoca.revocata_consegna", "revoca.ritirate", "revoca.riabilitato", "revoca.consegnate", "uscite.gia_visto")) {
				assertTrue(known.contains("trapani_mafia.armi." + key), language + ": " + key);
			}
			for (String kind : List.of("bracconaggio", "armeria")) {
				assertTrue(known.contains("trapani_mafia.case." + kind));
				for (String lead : List.of("sesso_eta", "mestiere", "via_casa", "iniziali", "bar")) {
					assertTrue(known.contains("trapani_mafia.case.lead." + lead + "." + kind), lead + " " + kind);
				}
			}
		}
		PagineScritte.scrive("vigilanza", shown);
	}
}
