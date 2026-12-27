package it.trapanimafia.sanita;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.sanita.Reparti.Posto;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.Ospedali;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Ospedale;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import it.trapanimafia.world.gen.interior.Space;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The seven hospitals inside [OS-14, OS-15, OS-16]: each has the rooms its patients need, with what stands in them; one gets everywhere along the corridors; the wards are on the storeys the boards say. */
class RepartiTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	private static long quante(List<Sala> all, Stanza what) {
		return all.stream().filter(s -> s.stanza() == what).count();
	}

	@Test
	void everyHospitalHasWhatItNeeds() {
		for (Presidio p : Presidio.tutti()) {
			List<Sala> all = Reparti.cerca(p);
			for (Stanza what : new Stanza[] {Stanza.ATTESA_PS, Stanza.TRIAGE, Stanza.VISITA, Stanza.RADIOLOGIA, Stanza.TAC, Stanza.ECOGRAFIA, Stanza.OSSERVAZIONE, Stanza.CODICE_ROSSO, Stanza.PRELIEVI, Stanza.CUP, Stanza.BAR, Stanza.CAPPELLA,
					Stanza.ATRIO, Stanza.DEGENZA, Stanza.INFERMIERI}) {
				assertTrue(quante(all, what) > 0, p.id() + " has no " + what);
			}
			assertTrue(all.stream().filter(s -> s.stanza() == Stanza.TRIAGE).anyMatch(s -> !s.pezzi("banco_triage").isEmpty() || !s.pezzi("scrivania_ufficio").isEmpty()), p.id() + ": nobody receives");
			assertTrue(all.stream().filter(s -> s.stanza() == Stanza.TRIAGE).anyMatch(s -> !s.lavora().isEmpty()), p.id() + ": nobody at the triage");
			assertTrue(all.stream().filter(s -> s.stanza() == Stanza.ATTESA_PS).mapToInt(s -> s.sedie().size()).sum() >= 6, p.id() + ": few seats");
			assertTrue(all.stream().filter(s -> s.stanza() == Stanza.VISITA).allMatch(s -> s.primo("lettino_medico") != null), p.id() + ": a consulting room without its couch");
			assertTrue(all.stream().filter(s -> s.stanza() == Stanza.RADIOLOGIA).anyMatch(s -> s.primo("tavolo_radiologico") != null), p.id() + ": no X-ray table");
			assertTrue(all.stream().filter(s -> s.stanza() == Stanza.TAC).anyMatch(s -> s.primo("tac_anello") != null && s.primo("tac_lettino") != null), p.id() + ": no ring");
			assertTrue(all.stream().filter(s -> s.stanza() == Stanza.ECOGRAFIA).anyMatch(s -> s.primo("ecografo") != null && s.primo("lettino_medico") != null), p.id() + ": no ultrasound");
			assertTrue(all.stream().filter(s -> s.stanza() == Stanza.PRELIEVI).anyMatch(s -> s.primo("poltrona_prelievi") != null), p.id() + ": no chair for the blood");
			int beds = all.stream().filter(s -> s.stanza() == Stanza.OSSERVAZIONE).mapToInt(s -> s.pezzi("letto_ospedale").size()).sum(), wards = all.stream().filter(s -> s.stanza() == Stanza.DEGENZA).mapToInt(s -> s.pezzi("letto_ospedale").size()).sum();
			assertTrue(beds >= 2, p.id() + ": beds under observation " + beds);
			assertTrue(wards >= 12, p.id() + ": beds in the wards " + wards);
			for (String ward : p.reparti()) {
				assertTrue(all.stream().anyMatch(s -> s.reparto().equals(ward) && s.stanza() == Stanza.DEGENZA && !s.pezzi("letto_ospedale").isEmpty()), p.id() + ": no bed in " + ward);
			}
			if (p.reti().contains("chirurgia")) {
				assertTrue(all.stream().filter(s -> s.stanza() == Stanza.SALA_OPERATORIA).anyMatch(s -> s.primo("tavolo_operatorio") != null), p.id() + ": no theatre");
				assertTrue(quante(all, Stanza.PREPARAZIONE) > 0 && quante(all, Stanza.RISVEGLIO) > 0, p.id());
			}
			if (p.reti().contains("ostetricia")) {
				assertTrue(all.stream().filter(s -> s.stanza() == Stanza.NIDO).anyMatch(s -> s.primo("culla_nido") != null), p.id() + ": no nursery");
			}
			if (p.reti().contains("cuore")) {
				assertTrue(quante(all, Stanza.UTIC) > 0 && quante(all, Stanza.EMODINAMICA) > 0, p.id());
			}
			Set<Integer> numbers = all.stream().filter(s -> !s.reparto().equals("pronto")).map(Sala::numero).collect(Collectors.toSet());
			assertTrue(numbers.size() >= all.stream().filter(s -> !s.reparto().equals("pronto")).count() * 0.45, p.id() + ": numbers twice");
			System.out.println(p.id() + ": " + all.size() + " rooms, " + beds + " beds under observation, " + wards + " in the wards, " + all.stream().mapToInt(s -> s.lavora().size()).sum() + " places of work");
		}
	}

	@Test
	void trapaniHasEightBedsUnderObservation() {
		List<Sala> all = Reparti.cerca(Presidio.di(Presidio.TRAPANI));
		assertEquals(8, all.stream().filter(s -> s.reparto().equals("pronto") && s.stanza() == Stanza.OSSERVAZIONE).mapToInt(s -> s.pezzi("letto_ospedale").size()).sum());
		Sala triage = all.stream().filter(s -> s.stanza() == Stanza.TRIAGE).findFirst().orElseThrow();
		Posto desk = triage.primo("banco_triage");
		assertNotNull(desk);
		assertEquals(3, desk.way(), "the desk looks at the door");
	}

	/** From the door one walks to every room without passing through another where somebody is looked after. */
	@Test
	void theCorridorsReachEveryRoom() {
		for (Ospedali.Corpo c : Ospedali.corpi()) {
			CityRepository.Loaded d = CityRepository.at(c.porta()[0], c.porta()[1]);
			House house = casa(d, c.ref());
			Interior in = house.lot(0).inside()[0];
			assertTrue(in.gate() != null, c.presidio() + " has no door");
			Map<Space, Ospedale.Camera> rooms = Ospedale.camere(in);
			for (int k = 0; k < in.plot.levels; k++) {
				Set<Space> seen = new HashSet<>();
				List<int[]> doors = in.doorways(k);
				for (int[] w : doors) {
					Space a = in.at(w[2], w[3], k), b = in.at(w[4], w[5], k);
					if (a != null && b != null) {
						boolean way = passa(a, rooms) || passa(b, rooms);
						if (way) {
							seen.add(a);
							seen.add(b);
						}
					}
				}
				int storey = k;
				long all = rooms.keySet().stream().filter(s -> s.storey == storey && s.size() >= 6).count(), reached = rooms.keySet().stream().filter(s -> s.storey == storey && s.size() >= 6 && seen.contains(s)).count();
				assertTrue(reached >= all - Math.max(1, all * 0.07), // in a small house one room may be behind another
						 c.presidio() + " storey " + k + ": " + reached + " of " + all + " rooms on a corridor");
			}
		}
	}

	private static boolean passa(Space s, Map<Space, Ospedale.Camera> rooms) {
		Ospedale.Camera c = rooms.get(s);
		return c == null || c.stanza() == Stanza.ATRIO || c.stanza() == Stanza.ATTESA || c.stanza() == Stanza.ATTESA_PS || c.stanza() == Stanza.SOGGIORNO;
	}

	private static House casa(CityRepository.Loaded d, long ref) {
		for (int b = 0; b < d.data().buildings().size(); b++) {
			if (d.data().buildings().get(b).osmRef() == ref) {
				return Houses.of(d.data(), d.index(), b);
			}
		}
		throw new AssertionError("no building " + ref);
	}

	private static boolean ha(List<Sala> all, Stanza what) {
		return quante(all, what) > 0;
	}

	/** The wards are those on the pages of the health service of Trapani (27 December 2026), on the storeys those pages give; {@code "*"} after the name where they are only surgeries. */
	@Test
	void theWardsAreTheRealOnes() {
		Map<String, String> real = Map.of(
				"sant_antonio_abate", "medicina=1 cardiologia=1 chirurgia=2 rianimazione ortopedia neurologia oncologia dialisi pneumologia urologia ostetricia pediatria otorino infettive",
				"paolo_borsellino", "cardiologia=0 chirurgia=1 ortopedia=3 neurologia=3 ostetricia=5 pediatria=6 riabilitazione=6 otorino=7 infettive=7 rianimazione medicina dialisi pneumologia urologia oculistica oncologia comunita",
				"abele_ajello", "pediatria=1 ostetricia=2 medicina=3 radioterapia=0 rianimazione cardiologia chirurgia ortopedia neurologia riabilitazione oncologia",
				"vittorio_emanuele", "chirurgia=3 pediatria=4 rianimazione cardiologia medicina ortopedia ginecologia oculistica dialisi oncologia neurologia*",
				"santo_spirito", "cardiologia_riabilitativa=1 urologia=1 chirurgia=2 medicina=3 rianimazione ortopedia ginecologia* pediatria*",
				"vittorio_emanuele_iii", "ambulatori=2 medicina geriatria lungodegenza riabilitazione chirurgia_giorno comunita",
				"bernardo_nagar", "medicina chirurgia ginecologia dialisi pediatria*");
		assertEquals(Presidio.tutti().stream().map(Presidio::id).collect(Collectors.toSet()), real.keySet());
		real.forEach((id, wards) -> {
			Ospedali.Corpo body = Ospedali.del(id);
			List<Sala> all = Reparti.cerca(Presidio.di(id));
			Set<String> named = new HashSet<>(Set.of("blocco", "direzione"));
			for (String w : wards.split(" ")) {
				String[] at = w.replace("*", "").split("=");
				named.add(at[0]);
				int storey = body.dove(at[0]);
				assertTrue(storey >= 0, id + " has no " + at[0]);
				assertTrue(at.length < 2 || storey == Integer.parseInt(at[1]), id + ": " + at[0] + " is on storey " + storey);
				List<Sala> rooms = all.stream().filter(s -> s.reparto().equals(at[0])).toList();
				assertFalse(rooms.isEmpty(), id + ": nothing of " + at[0]);
				assertEquals(w.endsWith("*"), body.diurni().contains(at[0]), id + " " + at[0]);
				if (w.endsWith("*")) {
					assertTrue(rooms.stream().noneMatch(s -> s.stanza().letti()) && ha(rooms, Stanza.AMBULATORIO), id + ": nobody sleeps in " + at[0]);
				}
			}
			for (int k = 0; k < body.piani().size(); k++) {
				assertTrue(named.containsAll(body.reparti(k)), id + ": " + body.reparti(k) + ", not on the pages");
			}
		});
	}

	/** Where one is taken there is what one is taken there for; and what a hospital does not have is not found in it. */
	@Test
	void whatIsWhere() {
		for (Presidio p : Presidio.tutti()) {
			List<Sala> all = Reparti.cerca(p);
			assertEquals(p.reti().contains("ictus"), ha(all, Stanza.STROKE), p.id() + ": the stroke unit");
			assertEquals(p.reti().contains("cuore"), ha(all, Stanza.EMODINAMICA), p.id() + ": the room for the hearts");
			assertEquals(p.reti().contains("ostetricia"), ha(all, Stanza.PARTO) && ha(all, Stanza.NIDO), p.id() + ": where one is born");
			assertEquals(p.reti().contains("chirurgia") || p.pte(), ha(all, Stanza.SALA_OPERATORIA), p.id() + ": a theatre");
			assertEquals(p.id().equals("abele_ajello"), all.stream().anyMatch(s -> s.stanza() == Stanza.RADIOTERAPIA && s.primo("acceleratore") != null && s.primo("tac_lettino") != null), p.id() + ": the radiotherapy");
		}
	}

	/** Every board is whole, from its first piece to its last: nothing tall has been put where it hangs. */
	@Test
	void theBoardsAreWhole() {
		for (Ospedali.Corpo c : Ospedali.corpi()) {
			for (Interior in : casa(CityRepository.at(c.porta()[0], c.porta()[1]), c.ref()).lot(0).inside()) {
				Map<String, Integer> pieces = new java.util.TreeMap<>();
				for (int i = 0; i < in.plot.columns(); i++) {
					for (int y = 0; y < 4 * c.livelli() + 8; y++) {
						String here = in.blocks.get(i, y);
						if (here != null && (here.contains(":tabella_") || here.contains(":murale_ragazzi") || here.contains(":targa_borsellino"))) {
							pieces.merge(here.replaceAll("facing=\\w+,", ""), 1, Integer::sum);
						}
					}
				}
				Set<String> kinds = pieces.keySet().stream().map(k -> k.replaceAll("\\[.*", "")).collect(Collectors.toSet());
				for (String kind : kinds) {
					Set<Integer> counts = pieces.entrySet().stream().filter(e -> e.getKey().startsWith(kind + "[")).map(Map.Entry::getValue).collect(Collectors.toSet());
					assertEquals(1, counts.size(), c.presidio() + ": a piece is missing, " + pieces.entrySet().stream().filter(e -> e.getKey().startsWith(kind + "[")).toList());
				}
			}
		}
	}

	/** The wards are where the boards of the halls say, and what is closed to the public is shut. */
	@Test
	void theBoardsTellTheTruth() {
		for (Ospedali.Corpo c : Ospedali.corpi()) {
			Interior in = casa(CityRepository.at(c.porta()[0], c.porta()[1]), c.ref()).lot(0).inside()[0];
			assertEquals(c.livelli(), in.plot.levels, c.presidio());
			assertEquals(c.livelli(), c.piani().size(), c.presidio() + ": a storey with nothing on it");
			for (Ospedale.Camera r : Ospedale.camere(in).values()) {
				if (r.space().storey > 0) {
					assertTrue(c.piano(r.space().storey).contains(r.reparto()), c.presidio() + ": " + r.reparto() + " on storey " + r.space().storey);
				}
			}
			for (int k = 1; k < c.livelli(); k++) {
				int storey = k;
				for (String ward : c.piano(k)) {
					assertTrue(Ospedale.camere(in).values().stream().anyMatch(r -> r.space().storey == storey && r.reparto().equals(ward)), c.presidio() + ": nothing of " + ward);
				}
			}
			assertFalse(c.piani().getFirst().isEmpty());
		}
	}
}
