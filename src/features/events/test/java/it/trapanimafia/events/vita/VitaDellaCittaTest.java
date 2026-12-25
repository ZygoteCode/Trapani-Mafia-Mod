package it.trapanimafia.events.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Eta;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The life of the town that goes by: the children's parties, the friendships and the quarrels, the groups of the phone, the diary. */
class VitaDellaCittaTest {
	private static Census census;

	@BeforeAll
	static void town() {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
		census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 3600);
	}

	@Test
	void everyDaySomeChildHasAParty() {
		int all = 0, guests = 0, least = 99;
		for (long day = 0; day < CityCalendar.CYCLE; day++) {
			List<Festicciola.Festa> feste = Festicciola.di(census, day);
			assertEquals(feste, Festicciola.di(census, day), "always the same for the same day");
			if (CityCalendar.quiet(day)) {
				assertTrue(feste.isEmpty(), "none on the day of remembrance");
				continue;
			}
			Set<UUID> busy = new HashSet<>();
			for (Festicciola.Festa f : feste) {
				Resident kid = census.get(f.chi());
				assertTrue(Eta.compie(kid.id(), day) && kid.identity().age() >= 3 && kid.identity().age() < 12);
				assertTrue(busy.add(kid.id()) && f.famiglia().stream().allMatch(busy::add) && f.amici().stream().allMatch(busy::add), "nobody is at two parties");
				assertTrue(f.famiglia().size() + f.amici().size() >= 3);
				guests += f.famiglia().size() + f.amici().size();
			}
			if (day == 10) {
				feste.forEach(f -> System.out.println("festa a " + f.x() + "," + f.z() + " " + it.trapanimafia.residents.gen.Quartiere.at(f.x(), f.z()) + " " + census.get(f.chi()).fullName() + " " + census.get(f.chi()).identity().age()));
			}
			all += feste.size();
			least = Math.min(least, feste.size());
		}
		System.out.println("feste in un ciclo: " + all + ", invitati in media " + guests / Math.max(1, all) + ", il giorno con meno: " + least);
		assertTrue(all >= 60 && least >= 1, all + " and " + least);
	}

	@Test
	void eachHasTheirPlaceBeforeTheTable() {
		for (Direction looks : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
			Set<Long> taken = new HashSet<>();
			for (int k = 0; k <= 12; k++) {
				int[] at = Festicciola.posto(100, 200, looks, k, 12);
				int front = (at[0] - 100) * looks.getStepX() + (at[1] - 200) * looks.getStepZ();
				assertTrue(front >= 0, "nobody stands behind the table: " + looks + " " + k);
				taken.add((long) at[0] << 32 ^ at[1] & 0xFFFFFFFFL);
			}
			assertTrue(taken.size() >= 10, looks + ": " + taken.size() + " places for thirteen");
		}
	}

	@Test
	void thePiecesOfThePartyAreThere() throws java.io.IOException {
		String all = java.nio.file.Files.readString(java.nio.file.Path.of("src/features/arredi/main/resources/data/trapani_mafia/arredi/interni.json"));
		for (String piece : List.of("tavolo_festa", "torta_compleanno", "palloncini_festa", "regali_festa", "festone_compleanno")) {
			assertTrue(all.contains("\"" + piece + "\""), piece);
		}
		assertEquals(1, Festicciola.lungo(0)[0], "from behind a table that looks north, the right is the east");
		assertEquals(1, Festicciola.lungo(1)[1]);
	}

	@Test
	void friendshipsAndQuarrelsComeAndGo() {
		Census c = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 7L, 2400);
		List<Legami.Lite> now = List.of();
		int begun = 0, most = 0, made = 0;
		Set<Integer> reasons = new HashSet<>();
		for (long day = 0; day < CityCalendar.CYCLE * 3L; day++) {
			List<Legami.Lite> next = Legami.liti(c, now, day);
			Set<UUID> in = new HashSet<>();
			for (Legami.Lite l : next) {
				assertNotEquals(l.a(), l.b());
				assertTrue(in.add(l.a()) && in.add(l.b()), "one quarrel at a time");
				assertFalse(c.get(l.a()).family().isRelative(l.b()), "not within a family");
				assertTrue(l.fine() > day && l.fine() - l.giorno() <= Legami.FINO);
				reasons.add(l.motivo());
				begun += l.giorno() == day ? 1 : 0;
			}
			most = Math.max(most, next.size());
			made += Legami.amicizie(c, next, day);
			now = next;
		}
		System.out.println("in tre cicli: " + begun + " liti, al massimo " + most + " insieme, " + made + " amicizie nuove, motivi " + reasons.size());
		assertTrue(begun > 30 && most <= Legami.INSIEME && reasons.size() >= 8 && made > 100);
		for (Resident r : c.residents()) {
			assertTrue(r.family().friends().size() <= Legami.AMICI + 1, r.fullName() + " " + r.family().friends().size());
			assertEquals(new HashSet<>(r.family().friends()).size(), r.family().friends().size(), "nobody is a friend twice");
		}
	}

	@Test
	void everyWordIsWritten() {
		for (String code : List.of("it_it", "en_us", "scn_it")) {
			for (int k = 0; k < Legami.MOTIVI; k++) {
				for (String key : List.of("lite.per." + k, "lite." + k + ".a", "lite." + k + ".b")) {
					scritto(code, "trapani_mafia." + key);
				}
			}
			for (int age : new int[] {8, 22, 44, 80}) {
				for (int k = 0; k < 2; k++) {
					scritto(code, "trapani_mafia.compleanno." + Compleanni.parole(age) + "." + k);
				}
			}
			for (Copione c : Copione.TUTTI) {
				for (int k = 0; k < c.voci().length(); k++) {
					scritto(code, c.chiave(Integer.toString(k)));
				}
				for (int k = 0; k < c.repliche().length(); k++) {
					scritto(code, c.chiave("r" + k));
					scritto(code, c.chiave("e" + k));
				}
			}
			for (long d = 0; d < CityCalendar.CYCLE; d++) {
				String festa = PaginaAgenda.festa(d);
				if (!festa.isEmpty() && !festa.equals("memoria")) {
					scritto(code, "trapani_mafia.agenda.festa." + festa);
				}
			}
		}
	}

	private static void scritto(String code, String key) {
		String text = ModLang.text(code, key);
		assertFalse(text.isEmpty() || text.equals(key), code + ": " + key);
	}

	@Test
	void theFamilyWritesEveryDayAndNeverTheSameThing() {
		UUID who = new UUID(12345, 6789);
		List<String> done = new ArrayList<>();
		int days = 0;
		for (long day = 0; day < 28; day++) {
			Copione said = null;
			for (double h = 6; h < 24 && said == null; h += 0.1) {
				said = Gruppi.scelto(Gruppi.FAMIGLIA, who, day, h, done);
			}
			if (CityCalendar.quiet(day)) {
				assertNull(said);
				continue;
			}
			assertNotNull(said, "day " + day);
			assertFalse(done.contains(said.nome()));
			assertTrue(said.giorno() < 0 || said.giorno() == CityCalendar.weekday(day), said.nome());
			done.add(said.nome());
			while (done.size() > 8) {
				done.removeFirst();
			}
			days++;
		}
		assertEquals(27, days);
	}

	@Test
	void theDiaryAndThePages() throws java.io.IOException {
		double[] hour = {-1};
		Map<String, Pagina> pages = new LinkedHashMap<>();
		List<Agenda.Impegno> all = List.of(new Agenda.Impegno(12, -1, Agenda.Tipo.FESTA, Component.translatable("trapani_mafia.agenda.festa.porte_aperte")),
				new Agenda.Impegno(12, 16.5, Agenda.Tipo.IMPEGNO, Component.translatable("trapani_mafia.agenda.cerimonia.matrimonio", "Rosalia", "Vito", "San Pietro")),
				new Agenda.Impegno(12, -1, Agenda.Tipo.PERSONE, Component.translatable("trapani_mafia.agenda.compleanno", "Concetta", 50)),
				new Agenda.Impegno(12, 18.5, Agenda.Tipo.NOTA, Component.literal("dal barbiere, che mi aspetta da marzo"), 3),
				new Agenda.Impegno(13, -1, Agenda.Tipo.SCADENZA, Component.translatable("trapani_mafia.agenda.rogito", "Via Garibaldi 14")),
				new Agenda.Impegno(13, 18.5, Agenda.Tipo.IMPEGNO, Component.translatable("trapani_mafia.agenda.pace", "Peppe", "Turi")),
				new Agenda.Impegno(16, -1, Agenda.Tipo.FESTA, Component.translatable("trapani_mafia.agenda.festa.sant_alberto")));
		pages.put("agenda", PaginaAgenda.giorni(12, all, 9));
		pages.put("compleanno", PaginaAgenda.compleanno(9, 12));
		pages.put("vuota", PaginaAgenda.giorni(12, List.of(), -1));
		List<Gruppi.Riga> lines = new ArrayList<>();
		Copione lunch = Copione.di(Gruppi.FAMIGLIA, "pranzo");
		Map<Character, String> who = Map.of('M', "trapani_mafia.gruppi.mamma", 'P', "trapani_mafia.gruppi.papa", 'F', "Giuseppina");
		for (int k = 0; k < lunch.voci().length(); k++) {
			lines.add(new Gruppi.Riga(who.get(lunch.voci().charAt(k)), lunch.chiave("" + k), 13, 9));
		}
		pages.put("famiglia", Gruppi.chat(Component.translatable("trapani_mafia.gruppi.famiglia", "Culcasi"), lines, lunch, "gruppi/famiglia"));
		lines.add(new Gruppi.Riga("trapani_mafia.gruppi.tu", lunch.chiave("r0"), 13, 9));
		lines.add(new Gruppi.Riga("trapani_mafia.gruppi.mamma", lunch.chiave("e0"), 13, 9));
		pages.put("risposta", Gruppi.chat(Component.translatable("trapani_mafia.gruppi.famiglia", "Culcasi"), lines, null, "gruppi/famiglia"));
		Gruppi.Gruppo g = new Gruppi.Gruppo(1, "Quelli del molo", List.of(new Gruppi.Membro("a", "Totò"), new Gruppi.Membro("b", "Nina")),
				List.of(new Gruppi.Riga("Totò", "Stasera al faro?", 12, 17), new Gruppi.Riga("Nina", "Porto le panelle", 12, 17)), 2);
		pages.put("gruppo", Gruppi.gruppo(g, List.of(new Gruppi.Membro("c", "Pino"))));
		pages.put("lista", Gruppi.lista(List.of(new Gruppi.Voce(Component.translatable("trapani_mafia.gruppi.famiglia", "Culcasi"), 4, Component.literal("Mamma: Tu non trovi mai posto. Lo trova il pane."), "gruppi:apri/famiglia"),
				new Gruppi.Voce(Component.literal("Quelli del molo"), 0, Component.literal("Nina: Porto le panelle"), "gruppi:apri/1"))));
		pages.put("pizzini", Cassetto.foto(List.of(new Cassetto.Foto("Trovati a la statua dû pisci, e nun parrari cu li gabbiani.", "Fatti trovare alla statua del pesce, e non parlare con i gabbiani.", 5))));
		PagineScritte.scrive("telefono", pages);
		assertEquals("agenda", pages.get("agenda").id());
		assertTrue(pages.get("compleanno").id().contains("/"), "the arrow goes back from it");
		assertEquals(2, pages.get("famiglia").voci().stream().filter(v -> v.tipo() == Pagina.Tipo.TASTO).count(), "two answers");
		assertEquals(0, pages.get("risposta").voci().stream().filter(v -> v.tipo() == Pagina.Tipo.TASTO).count());
		assertEquals(27, pages.get("compleanno").voci().stream().filter(v -> v.tipo() == Pagina.Tipo.TASTO).count(), "the other twenty-seven days");
		pages.values().forEach(p -> assertTrue(p.voci().size() < Pagina.MASSIMO, p.id() + " " + p.voci().size()));
		assertEquals(-1, hour[0]);
	}
}
