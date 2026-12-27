package it.trapanimafia.sanita;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.arredi.Town;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.sanita.Cup.Classe;
import it.trapanimafia.sanita.Cup.Impegnativa;
import it.trapanimafia.sanita.Cup.Offerta;
import it.trapanimafia.sanita.Cup.Prenotazione;
import it.trapanimafia.sanita.Cup.Servizio;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import it.trapanimafia.world.live.SetUps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The care near home (phase 27 [OS-33…OS-38]): who receives when, how long one waits for a visit, the blood, the treatments, the volunteers. */
class CuraTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void theLettersSayHowLongOneWaits() {
		int places = 0;
		for (Servizio s : Cup.servizi()) {
			for (Classe c : Classe.values()) {
				for (long day = 0; day < 120; day++) {
					List<Offerta> all = Cup.offerte(s, c, 420, 60, day, 0, false);
					assertTrue(all.size() >= (s.esame() ? 1 : 2) && all.size() <= 3, s.id());
					assertEquals(Presidio.TRAPANI, all.getFirst().presidio(), "the nearest first");
					for (Offerta o : all) {
						places++;
						assertTrue(o.giorno() > day && Territorio.feriale(o.giorno()), s.id() + " " + c + " on a day the offices are shut");
						assertTrue(o.ora() >= 8 && o.ora() <= 18.5);
						// Saturday, Sunday and the holidays in a row may push it on
						assertTrue(o.giorno() - day <= c.giorni()[1] + s.attesa() + 6, s.id() + " " + c + " waits " + (o.giorno() - day));
					}
				}
			}
			assertNotNull(Cup.servizio(s.id()));
		}
		double[] mean = new double[4];
		for (Classe c : Classe.values()) {
			for (long day = 0; day < 280; day++) {
				mean[c.ordinal()] += (Cup.primo(Cup.servizi().getFirst(), c, Presidio.TRAPANI, day, 0) - day) / 280.0;
			}
		}
		System.out.printf("CUP attese medie in giorni di gioco U %.1f B %.1f D %.1f P %.1f, %d posti%n", mean[0], mean[1], mean[2], mean[3], places);
		assertTrue(mean[0] < mean[1] && mean[1] < mean[2] && mean[2] < mean[3]);
		assertTrue(Cup.esente(1_000) && !Cup.esente(5_000_000));
		for (Condizione c : Condizione.tutte()) { // whoever has been in a bed is seen again
			assertEquals(c.livello() <= 3 && !c.rete().equals("ostetricia"), Cup.controllo(c) != null, c.id());
		}
	}

	@Test
	void oneTurnsUpInTime() {
		Prenotazione b = new Prenotazione("cardiologia", Presidio.TRAPANI, 10, 9.5, 0);
		assertFalse(Cup.adesso(b, 9, 12));
		assertTrue(Cup.adesso(b, 10, 8) && Cup.adesso(b, 10, 10.2) && !Cup.adesso(b, 10, 11.5));
		assertTrue(Cup.persa(b, 10, 11.5) && !Cup.persa(b, 10, 10));
		Libretto l = Libretto.NUOVO.conImpegnativa(new Impegnativa("cardiologia", "D", 1)).conImpegnativa(new Impegnativa("analisi", "D", 1));
		assertEquals(2, l.impegnative().size());
		l = l.prenota(b);
		assertNull(l.impegnativa("cardiologia"), "the letter has been handed in");
		assertEquals(1, l.togli(b, null, true).saltate());
		l = l.togli(b, null, false).conImpegnativa(new Impegnativa("cardiologia", "D", 10)).referta(new Libretto.Referto("cardiologia", Presidio.TRAPANI, 10, 1));
		assertTrue(l.prenotazioni().isEmpty() && l.impegnativa("cardiologia") == null && l.seguito(12) && !l.seguito(30));
		assertEquals(l, Libretto.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, Libretto.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, l).getOrThrow()).getOrThrow());
		assertEquals(Libretto.NUOVO, Libretto.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, new com.google.gson.JsonObject()).getOrThrow());
	}

	@Test
	void somebodyIsThereAtNight() {
		for (long day = 0; day < 56; day++) {
			for (double hour = 0; hour < 24; hour += 0.5) {
				boolean own = Territorio.medicoRiceve(day, hour), night = Territorio.guardiaAperta(day, hour);
				assertFalse(own && night, "both at " + day + " " + hour);
				if (hour < 8 || hour >= 20) {
					assertTrue(night);
				}
			}
		}
		assertTrue(Territorio.guardiaAperta(5, 11) && !Territorio.guardiaAperta(1, 11) || CityCalendar.holiday(1) || CityCalendar.holiday(2), "on Saturdays from ten");
		for (Territorio.Punto p : Territorio.punti()) {
			assertNotNull(p.porta(), p.id());
			if (!p.presidio().isEmpty()) {
				assertNotNull(GuardiaMedica.stanza(Presidio.di(p.presidio())) == null ? cerca(Presidio.di(p.presidio())) : "ok", p.id());
			}
		}
		assertEquals("san_vito", Territorio.vicino(19_700, -16_500, 14, 11).id(), "in July the holidaymakers have theirs by day too");
		assertNull(Territorio.vicino(-16_274, 9_617, 1, 12), "at noon of a working day Favignana has its own doctor");
		assertEquals("favignana", Territorio.vicino(-16_274, 9_617, 1, 22).id());
	}

	/** The rooms of a hospital, read here and now. */
	private static List<Reparti.Sala> cerca(Presidio p) {
		return Reparti.cerca(p);
	}

	@Test
	void everyServiceHasItsSurgery() {
		for (Presidio p : Presidio.tutti()) {
			List<Reparti.Sala> rooms = cerca(p);
			List<Reparti.Sala> surgeries = rooms.stream().filter(s -> s.stanza() == Stanza.AMBULATORIO && s.primo("lettino_medico") != null).toList();
			assertFalse(surgeries.isEmpty(), p.id());
			List<Reparti.Sala> booked = Personale.visite(rooms), receives = Personale.tutti(rooms).stream().filter(a -> a.ruolo() == Personale.Ruolo.SPECIALISTA).map(Personale.Addetto::sala).toList();
			assertTrue(!booked.isEmpty() && booked.size() <= Personale.SPECIALISTI && receives.containsAll(booked), p.id() + " " + booked.size());
			assertTrue(booked.stream().allMatch(s -> s.piano() == 0 && s.reparto().equals("servizi")) || booked.stream().allMatch(s -> s.piano() > 0), p.id() + ": nobody who has booked ends up in a ward of the ground floor");
			for (Reparti.Sala s : receives) { // the others are one for each ward where nobody sleeps
				assertTrue(booked.contains(s) || rooms.stream().noneMatch(o -> o.reparto().equals(s.reparto()) && o.stanza() == Stanza.DEGENZA) && receives.stream().filter(o -> o.reparto().equals(s.reparto())).count() == 1, p.id() + " " + s.reparto());
			}
			assertTrue(rooms.stream().anyMatch(s -> s.stanza() == Stanza.PRELIEVI && s.primo("poltrona_prelievi") != null), p.id() + " has nowhere for the tests");
			System.out.println("ambulatori " + p.id() + " " + surgeries.size() + " specialisti " + booked.size() + " e " + (receives.size() - booked.size()) + " nei reparti di giorno, poltrone " + rooms.stream().filter(s -> s.stanza() == Stanza.DIALISI || s.stanza() == Stanza.DAY_HOSPITAL).mapToInt(s -> s.pezzi("poltrona_prelievi").size()).sum());
		}
	}

	@Test
	void oneGivesBloodFourTimesAYear() {
		List<Long> done = new ArrayList<>();
		int times = 0;
		for (long day = 0; day < CityCalendar.CYCLE * 3L; day++) {
			if (Donazione.quando(done, day) == day) {
				done.addFirst(day);
				times++;
			}
		}
		assertEquals(12, times, "four a year for three years");
		assertEquals(4, Donazione.soste().size());
		for (long day = 0; day < 200; day++) {
			assertTrue(Donazione.prossima(day) - day < 14);
			int used = Donazione.usata(day);
			assertTrue(used >= 2 && used <= 5);
		}
		assertEquals(0, Donazione.tappa(1));
		assertEquals(-1, Donazione.tappa(2));
	}

	@Test
	void theTreatmentsComeBack() {
		int people = 60_000, dialysis = 0, cures = 0;
		java.util.Random rng = new java.util.Random(5);
		for (int k = 0; k < people; k++) {
			TerapiaPeriodica t = TerapiaPeriodica.di(new UUID(rng.nextLong(), rng.nextLong()), 20 + rng.nextInt(65));
			if (t == null) {
				continue;
			}
			int week = 0;
			for (long day = 0; day < 7; day++) {
				week += t.oggi(day) ? 1 : 0;
			}
			assertEquals(t.tipo() == TerapiaPeriodica.Tipo.DIALISI ? 3 : 1, week);
			assertFalse(t.oggi(6), "never on Sunday");
			dialysis += t.tipo() == TerapiaPeriodica.Tipo.DIALISI ? 1 : 0;
			cures += t.tipo() == TerapiaPeriodica.Tipo.CURE ? 1 : 0;
		}
		System.out.println("terapie: dialisi " + dialysis + ", cure " + cures + " su " + people);
		assertTrue(dialysis > 200 && dialysis < 400 && cures > 200 && cures < 420);
	}

	@Test
	void theirPlacesStand() {
		Town town = new Town(Map.of());
		List<SetUps.SetUp> all = new ArrayList<>(VentoAmico.sede(0));
		all.addAll(Serd.sede(0));
		for (long day = 0; day < CityCalendar.CYCLE; day++) {
			all.addAll(Donatori.banco(day));
		}
		for (SetUps.SetUp s : all) {
			CityRepository.Loaded d = CityRepository.over(s.x() - 24, s.z() - 24, s.x() + 24, s.z() + 24);
			boolean fits = town.ciSta(d, s.blocks().get()) || s.others().stream().anyMatch(o -> town.ciSta(d, o.get()));
			assertTrue(fits, s.id() + " has no room at " + s.x() + "," + s.z());
		}
		for (Donazione.Sosta s : Donazione.soste()) { // the mobile unit stands on the street, not in a house
			CityRepository.Loaded d = CityRepository.at((int) s.x(), (int) s.z());
			for (double ahead = -2.6; ahead <= 2.6; ahead += 1.3) {
				for (double side = -1; side <= 3.2; side += 1) {
					double[] at = Donatori.accanto(s, side, ahead);
					assertFalse(CityTerrain.built(d.data(), d.index(), (int) Math.floor(at[0]), (int) Math.floor(at[1])), s.id() + " is in a house at " + (int) at[0] + "," + (int) at[1]);
				}
			}
		}
	}

	/** Every sentence that is put together from pieces is there, in all three languages. */
	@Test
	void nothingIsLeftUnsaid() {
		Set<String> keys = new HashSet<>();
		String c = "trapani_mafia.cura.", v = "trapani_mafia.vento.", o = "trapani_mafia.ospedale.";
		Cup.servizi().forEach(s -> keys.add(s.key()));
		Cup.servizi().stream().filter(s -> !s.esame()).forEach(s -> keys.add(o + "cup.visita." + s.id()));
		for (Classe k : Classe.values()) {
			keys.add(k.key());
		}
		for (int k = 0; k < 5; k++) {
			keys.addAll(List.of(c + "analisi.esito." + k, c + "sangue.tappa." + k, c + "sangue.donatore." + k));
		}
		for (int k = 0; k < 4; k++) {
			keys.addAll(List.of(c + "visita.esito." + k, c + "parente." + k, c + "sangue.scena." + k));
			for (int j = 0; j < 3; j++) {
				keys.add(c + "compagnia." + k + "." + j);
			}
		}
		for (int k = 0; k < 3; k++) {
			keys.addAll(List.of(c + "notte." + k, c + "sangue.perche." + k, c + "serd.dice." + k, c + "app.organi." + k, o + "cup.visita.dopo." + k, v + "sale." + k, v + "piano." + k, v + "domanda." + k, v + "giusta." + k, v + "grazie." + k));
			for (int j = 0; j < 3; j++) {
				keys.add(v + "domanda." + k + "." + j);
			}
		}
		for (int k = 0; k < Passaggio.CHIACCHIERE; k++) {
			keys.add(v + "parla." + k);
		}
		for (String s : new String[] {"gia", "sano", "chiusa", "lontana", "curato"}) {
			keys.add(c + "guardia.no." + s);
		}
		for (String s : new String[] {"sano", "grave", "invio", "curato"}) {
			keys.add(c + "medico.dice." + s);
		}
		for (String s : new String[] {"estate", "inverno", "mezza"}) {
			keys.addAll(List.of(c + "medico.consiglio." + s + ".0", c + "medico.consiglio." + s + ".1"));
		}
		for (String s : new String[] {"ora", "malato", "gia", "presto"}) {
			keys.add(o + "dona.no." + s);
		}
		for (String s : new String[] {"corso", "in_corso", "gia", "ora", "patente", "fuori", "mezzo"}) {
			keys.add(v + "no." + s);
		}
		for (String s : new String[] {"fine.niente", "fine.bene", "fine.scosso", "grazie.liscio", "grazie.bene", "grazie.scosso", "chiama.andata", "chiama.ritorno", "meta.prendi", "meta.ospedale", "meta.casa", "meta.sede", "verso.ospedale", "verso.casa", "dice.chi.0", "dice.chi.1"}) {
			keys.add(v + s);
		}
		for (String s : PaginaCura.PARTI) {
			keys.add(c + "app.parte." + s);
		}
		keys.addAll(List.of(c + "serd.uscito.0", c + "serd.uscito.1", c + "sangue.pieno", c + "medico.privata", c + "medico.privata.no", o + "ruolo.specialista"));
		for (String key : keys) {
			for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
				assertFalse(ModLang.text(language, key).equals(key), key + " in " + language);
			}
		}
	}

	@Test
	void thePages() throws Exception {
		Libretto none = Libretto.NUOVO, some = none.conMedico(UUID.nameUUIDFromBytes("x".getBytes()).toString(), "Rosaria Adragna").conImpegnativa(new Impegnativa("oculistica", "D", 20)).conImpegnativa(new Impegnativa("analisi", "D", 22))
				.referta(new Libretto.Referto("analisi", "", 14, 3)).referta(new Libretto.Referto("ortopedia", Presidio.TRAPANI, 18, 1)).prenota(new Prenotazione("cardiologia", Presidio.TRAPANI, 26, 9.5, 0)).dona(12).dona(20).vaccinato(21).certificato(40).conOrgani(1);
		Map<String, Pagina> all = new LinkedHashMap<>();
		all.put("indice", PaginaCura.indice(false));
		all.put("medico", PaginaCura.medico(some, false, Territorio.punti().getFirst(), 1.4, "", 23));
		all.put("medico_nessuno", PaginaCura.medico(none, false, null, 0, "chiusa", 23));
		all.put("cup", PaginaCura.cup(some, 23));
		all.put("sangue", PaginaCura.sangue(some, 24, Donazione.oggi(24), 24));
		all.put("vento", PaginaCura.vento(new Libretto.Vento(3, 4, 6, 17), 74_300, VentoAmico.meta()));
		all.put("serd", PaginaCura.serd(true));
		PagineScritte.scrive("cura", all);
	}
}
