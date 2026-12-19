package it.trapanimafia.investigation;

import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationCase.Suspect;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The case on a network of the province: what its leads say, who speaks, and what stays hidden from the client. */
class NetworkCaseGeneratorTest {
	private static final List<String> GROUPS = List.of("a", "b", "c", "d", "e", "f", "g");

	private static List<Suspect> cards() {
		List<Suspect> out = new ArrayList<>();
		for (String id : GROUPS) {
			out.add(new Suspect(id, "trapani_mafia.group." + id, 60, false, "trapani_mafia.group." + id + ".business", "trapani_mafia.zone.x", "Capo " + id, ""));
		}
		return out;
	}

	private static List<CaseGenerator.Person> people() {
		List<CaseGenerator.Person> out = new ArrayList<>();
		String[] jobs = {"trapani_mafia.profession.prete", "trapani_mafia.profession.medico", "trapani_mafia.profession.insegnante",
				"trapani_mafia.profession.barista", "trapani_mafia.profession.pescatore", "trapani_mafia.profession.impiegato"};
		for (int i = 0; i < 30; i++) {
			boolean member = i % 5 == 0;
			out.add(new CaseGenerator.Person("p" + i, "Persona " + i, "Persona Numero " + i, 20 + i * 2, i % 2 == 0, jobs[i % jobs.length], false,
					false, "Via " + i, i * 10, i * 5, i % 3 == 0 ? "" : "Bottega " + i, i * 10 + 3, i * 5 + 3, i % 3 != 0, "Via Bar", 0, 0, member, i == 7));
		}
		return out;
	}

	private static List<NetworkCaseGenerator.Place> places() {
		return List.of(new NetworkCaseGenerator.Place(NetworkCaseGenerator.RECORDS, 10, 10),
				new NetworkCaseGenerator.Place(NetworkCaseGenerator.REGISTER, 20, 20),
				new NetworkCaseGenerator.Place(NetworkCaseGenerator.COMPANIES, 30, 30));
	}

	private static InvestigationCase generate(List<String> members, String partner, long seed) {
		return NetworkCaseGenerator.generate("c1", "rete_x", "trapani_mafia.network.rete_x", members, partner, cards(), people(), places(), seed, 5);
	}

	private static InvestigationCase allFound(InvestigationCase c) {
		for (Lead l : c.leads()) {
			c = c.withLead(l.discovered());
		}
		return c;
	}

	@Test
	void fiveLeadsThreeCluesAndTwoWitnesses() {
		InvestigationCase c = generate(List.of("b", "d", "f"), "signori_busta", 7);
		assertNotNull(c);
		assertEquals(NetworkCaseGenerator.KIND, c.kind());
		assertEquals(5, c.leads().size());
		assertEquals(7, c.suspects().size(), "every group of the province is on the board");
		assertEquals(3, c.leads().stream().filter(l -> Lead.CLUE.equals(l.type())).count());
		assertEquals(2, c.leads().stream().filter(l -> Lead.WITNESS.equals(l.type())).count());
		Set<String> ids = new HashSet<>();
		for (Lead l : c.leads()) {
			assertTrue(ids.add(l.id()), "lead ids are unique: " + l.id());
		}
		assertTrue(ids.containsAll(List.of(NetworkCaseGenerator.RECORDS, NetworkCaseGenerator.REGISTER, NetworkCaseGenerator.COMPANIES)));
		assertEquals("b,d,f", c.culprit(), "the members, sorted");
		assertEquals(Set.of("b", "d", "f"), NetworkCaseGenerator.members(c));
		assertEquals("rete_x", c.victimName());
		assertEquals("trapani_mafia.network.rete_x", c.place());
	}

	@Test
	void theThreadsJoinEveryMemberAndOnlyOutsidersAreRuledOut() {
		for (long seed = 0; seed < 40; seed++) {
			InvestigationCase c = allFound(generate(List.of("a", "c", "e"), "signori_busta", seed));
			assertEquals(Set.of("a", "c", "e"), NetworkCaseGenerator.linked(c), "seed " + seed);
			for (String out : NetworkCaseGenerator.ruledOut(c)) {
				assertFalse(List.of("a", "c", "e").contains(out), "a member is never ruled out");
			}
			assertTrue(c.leads().stream().anyMatch(l -> NetworkCaseGenerator.PARTNER.equals(l.attribute())
					&& NetworkCaseGenerator.statement(l)[2].equals("f:signori_busta")), "a lead points to the organisation of Trapani");
		}
	}

	@Test
	void twoMembersWithoutAPartnerLeaveRoomForFourOutsiders() {
		InvestigationCase c = allFound(generate(List.of("g", "a"), "", 3));
		assertEquals(1, c.leads().stream().filter(l -> NetworkCaseGenerator.LINK.equals(l.attribute())).count());
		assertEquals(0, c.leads().stream().filter(l -> NetworkCaseGenerator.PARTNER.equals(l.attribute())).count());
		assertEquals(4, NetworkCaseGenerator.ruledOut(c).size());
	}

	@Test
	void witnessesAreAdultsOutsideTheOrganisationsAndNeverPriestsDoctorsOrTeachers() {
		List<CaseGenerator.Person> people = people();
		for (long seed = 0; seed < 40; seed++) {
			InvestigationCase c = generate(List.of("b", "c"), "", seed);
			for (Lead l : c.leads()) {
				if (Lead.WITNESS.equals(l.type())) {
					CaseGenerator.Person w = people.stream().filter(p -> p.id().equals(l.witness())).findFirst().orElseThrow();
					assertFalse(w.faction() || w.excluded() || w.age() < 25, "witness " + w);
					assertFalse(w.professionKey().endsWith(".prete") || w.professionKey().endsWith(".medico")
							|| w.professionKey().endsWith(".insegnante"), "witness " + w.professionKey());
					assertTrue(l.value().startsWith(NetworkCaseGenerator.WORD + ":"));
				}
			}
		}
	}

	@Test
	void theCardsOfTheProvinceFitTheNetworkCodec() {
		// a leader's name once went into a 16-character field and closed the player's connection
		List<Suspect> cards = NetworkCaseGenerator.provinceCards(java.util.Map.of());
		assertEquals(7, cards.size());
		for (Suspect c : cards) {
			assertTrue(c.id().length() <= 64 && c.name().length() <= 128 && c.professionKey().length() <= 96
					&& c.homeStreet().length() <= 128 && c.initials().length() <= 16 && c.barStreet().length() <= 128, c.toString());
		}
		InvestigationCase c = NetworkCaseGenerator.generate("c99-ffff", "rete_libeccio", "trapani_mafia.network.rete_libeccio",
				List.of("padroni_vento", "marinai_doppio_fondo"), "signori_busta", cards, people(), places(), 9, 3);
		assertNotNull(c);
		for (Lead l : c.leads()) {
			assertTrue(l.id().length() <= 16 && l.attribute().length() <= 16 && l.value().length() <= 128 && l.witness().length() <= 64, l.toString());
		}
		assertTrue(c.kind().length() <= 16 && c.place().length() <= 128 && c.victimName().length() <= 128 && c.id().length() <= 32);
		assertEquals("abc", InvestigationCase.cut("abcdef", 3));
		assertEquals("", InvestigationCase.cut(null, 3));
	}

	@Test
	void aNetworkCaseTravelsToTheClientWhole() {
		// twice the connection fell on a network case: a name too long for its field, then seven cards where the reader took six
		InvestigationCase c = NetworkCaseGenerator.generate("c99-ffff", "rete_libeccio", "trapani_mafia.network.rete_libeccio",
				List.of("padroni_vento", "marinai_doppio_fondo"), "signori_busta", NetworkCaseGenerator.provinceCards(java.util.Map.of()), people(),
				places(), 9, 3);
		c = c.withLead(c.leads().getFirst().discovered());
		net.minecraft.network.RegistryFriendlyByteBuf buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),
				net.minecraft.core.RegistryAccess.EMPTY);
		InvestigationCase.STREAM_CODEC.encode(buf, c);
		InvestigationCase back = InvestigationCase.STREAM_CODEC.decode(buf);
		assertEquals(0, buf.readableBytes(), "every byte read");
		assertEquals(c.suspects(), back.suspects());
		assertEquals(c.leads().size(), back.leads().size());
		assertEquals(c.leads().getFirst(), back.leads().getFirst(), "a found lead arrives as it is");
		assertEquals("", back.leads().get(1).value(), "what a lead says stays on the server until it is found");
		assertEquals("", back.culprit(), "the members stay on the server");
		assertEquals(c.status(), back.status());
	}

	@Test
	void sameSeedSameCaseAndNoCaseWithoutANetwork() {
		assertEquals(generate(List.of("b", "d"), "x", 11), generate(List.of("b", "d"), "x", 11));
		assertNull(generate(List.of("b"), "", 11), "one group is not a network");
		assertNull(NetworkCaseGenerator.generate("c1", "r", "k", List.of("a", "b"), "", cards(), people(), List.of(), 1, 1), "no places");
	}
}
