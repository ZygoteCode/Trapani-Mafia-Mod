package it.trapanimafia.factions;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.factions.ProvincialGroup.Network;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProvinceWorldTest {
	private static final long SEED = 42;

	private static ProvinceWorld.State with(ProvinceWorld.State s, Map<String, Integer> rel, Map<String, Integer> strength) {
		Map<String, Integer> r = new HashMap<>(s.relations());
		r.putAll(rel);
		Map<String, Integer> st = new HashMap<>(s.strength());
		st.putAll(strength);
		return new ProvinceWorld.State(Map.copyOf(r), s.network(), s.ally(), Map.copyOf(st), s.events(), s.lastDay());
	}

	private static String key(ProvincialGroup a, ProvincialGroup b) {
		return ProvinceWorld.key(ProvinceWorld.g(a), ProvinceWorld.g(b));
	}

	private static String key(ProvincialGroup a, Faction b) {
		return ProvinceWorld.key(ProvinceWorld.g(a), ProvinceWorld.f(b));
	}

	/** A day that is not the day of the operation. */
	private static final long DAY = 30;

	@Test
	void theProvinceStartsAsDocumented() {
		ProvinceWorld.State s = ProvinceWorld.initial(SEED);
		assertEquals(new ProvinceWorld.Stance("alleato", Faction.COMPARI.id()), ProvinceWorld.stance(s, ProvincialGroup.PRIMA_PIETRA));
		assertEquals(new ProvinceWorld.Stance("rete", Network.LIBECCIO.id()), ProvinceWorld.stance(s, ProvincialGroup.PADRONI_VENTO));
		assertEquals(new ProvinceWorld.Stance("rete", Network.LIBECCIO.id()), ProvinceWorld.stance(s, ProvincialGroup.DOPPIO_FONDO));
		assertEquals(new ProvinceWorld.Stance("rete", Network.ENTROTERRA.id()), ProvinceWorld.stance(s, ProvincialGroup.CONTRIBUTO));
		assertEquals(new ProvinceWorld.Stance("rete", Network.ENTROTERRA.id()), ProvinceWorld.stance(s, ProvincialGroup.ASTE));
		assertEquals(new ProvinceWorld.Stance("autonomo", ""), ProvinceWorld.stance(s, ProvincialGroup.SILENZIO));
		assertEquals(new ProvinceWorld.Stance("alleato", Faction.CANNOLO_SOVRANO.id()), ProvinceWorld.stance(s, ProvincialGroup.BONIFICO));
		assertEquals(s, ProvinceWorld.initial(SEED), "the same in every world with the same seed");
		assertNotEquals(CityCalendar.cycleDay(DAY), ProvinceWorld.OPERATION_DAY);
	}

	private static void assertNotEquals(int a, int b) {
		assertTrue(a != b, a + " != " + b);
	}

	@Test
	void aDayIsDeterministicAndKeepsEveryoneInRange() {
		ProvinceWorld.State s = ProvinceWorld.initial(SEED);
		ProvinceWorld.State a = ProvinceWorld.step(s, DAY, SEED), b = ProvinceWorld.step(s, DAY, SEED);
		assertEquals(a, b);
		for (int d = 0; d < 400; d++) {
			s = ProvinceWorld.step(s, d, SEED);
			for (int v : s.relations().values()) {
				assertTrue(v >= -100 && v <= 100);
			}
			for (int v : s.strength().values()) {
				assertTrue(v >= 0 && v <= 100);
			}
			assertTrue(s.events().size() <= ProvinceWorld.MAX_EVENTS);
		}
	}

	@Test
	void aQuarrelBreaksANetworkAndAFriendshipMakesAnAlliance() {
		ProvinceWorld.State s = with(ProvinceWorld.initial(SEED), Map.of(
				key(ProvincialGroup.PADRONI_VENTO, ProvincialGroup.DOPPIO_FONDO), -60,
				key(ProvincialGroup.SILENZIO, Faction.COPPOLA_STORTA), 75), Map.of());
		ProvinceWorld.State next = ProvinceWorld.step(s, DAY, SEED);
		assertTrue(List.of(ProvincialGroup.PADRONI_VENTO, ProvincialGroup.DOPPIO_FONDO).stream()
				.anyMatch(x -> ProvinceWorld.stance(next, x).kind().equals("autonomo") || ProvinceWorld.stance(next, x).kind().equals("alleato")),
				"after the quarrel one of them leaves the network");
		assertEquals(new ProvinceWorld.Stance("alleato", Faction.COPPOLA_STORTA.id()), ProvinceWorld.stance(next, ProvincialGroup.SILENZIO));
		String news = ProvinceWorld.news(next, DAY);
		assertNotNull(news, "the day makes the news");
		assertTrue(news.startsWith("trapani_mafia.news.province."), news);
		assertNull(ProvinceWorld.news(next, DAY + 1));
	}

	@Test
	void anAllianceBreaksWhenTheRelationFalls() {
		ProvinceWorld.State s = with(ProvinceWorld.initial(SEED), Map.of(key(ProvincialGroup.PRIMA_PIETRA, Faction.COMPARI), 5), Map.of());
		ProvinceWorld.State next = ProvinceWorld.step(s, DAY, SEED);
		assertFalse(ProvinceWorld.stance(next, ProvincialGroup.PRIMA_PIETRA).with().equals(Faction.COMPARI.id()));
		assertTrue(next.events().stream().anyMatch(e -> e.contains("ally_broken") && e.contains(ProvincialGroup.PRIMA_PIETRA.nameKey())));
	}

	@Test
	void onceACycleAnOperationHitsTheStrongestNetwork() {
		ProvinceWorld.State s = with(ProvinceWorld.initial(SEED), Map.of(), Map.of(
				ProvincialGroup.PADRONI_VENTO.id(), 90, ProvincialGroup.DOPPIO_FONDO.id(), 90,
				ProvincialGroup.CONTRIBUTO.id(), 40, ProvincialGroup.ASTE.id(), 40));
		long day = ProvinceWorld.OPERATION_DAY;
		ProvinceWorld.State next = ProvinceWorld.step(s, day, SEED);
		assertEquals(91 - ProvinceWorld.HIT, next.strength().get(ProvincialGroup.PADRONI_VENTO.id()), "the network of the coast is hit");
		assertEquals(41, next.strength().get(ProvincialGroup.CONTRIBUTO.id()), "the other one is not");
		String news = ProvinceWorld.news(next, day);
		assertTrue(next.events().stream().anyMatch(e -> e.contains("province.operation|=") && e.contains(Network.LIBECCIO.nameKey())),
				"a named operation against the network: " + next.events() + " / " + news);
	}

	@Test
	void aNetworkOfWeakGroupsDissolves() {
		ProvinceWorld.State s = with(ProvinceWorld.initial(SEED), Map.of(), Map.of(
				ProvincialGroup.CONTRIBUTO.id(), 20, ProvincialGroup.ASTE.id(), 20,
				ProvincialGroup.PADRONI_VENTO.id(), 95, ProvincialGroup.DOPPIO_FONDO.id(), 95));
		ProvinceWorld.State next = ProvinceWorld.operation(s, DAY);
		assertTrue(ProvinceWorld.members(next, Network.ENTROTERRA).isEmpty(), "the inland league is gone");
		assertTrue(next.events().stream().anyMatch(e -> e.contains("province.dissolved|" + Network.ENTROTERRA.nameKey())));
	}

	@Test
	void eachOrganisationWritesToItsNetworkItsAllyOrAFreeGroup() {
		ProvinceWorld.State s = ProvinceWorld.initial(SEED);
		ProvinceWorld.Addressee busta = ProvinceWorld.addressee(s, Faction.BUSTA);
		assertEquals("rete", busta.purpose());
		assertEquals(Network.LIBECCIO.id(), busta.with());
		assertTrue(List.of(ProvincialGroup.PADRONI_VENTO, ProvincialGroup.DOPPIO_FONDO).contains(busta.group()));
		assertEquals(new ProvinceWorld.Addressee(ProvincialGroup.PRIMA_PIETRA, "accordo", Faction.COMPARI.id()), ProvinceWorld.addressee(s, Faction.COMPARI));
		assertEquals(new ProvinceWorld.Addressee(ProvincialGroup.BONIFICO, "accordo", Faction.CANNOLO_SOVRANO.id()),
				ProvinceWorld.addressee(s, Faction.CANNOLO_SOVRANO));
		assertEquals(new ProvinceWorld.Addressee(ProvincialGroup.SILENZIO, "proposta", ""), ProvinceWorld.addressee(s, Faction.COPPOLA_STORTA),
				"the only group in no network and allied with nobody");
	}

	@Test
	void aSealedLetterBringsCloserAnOpenedOneOffends() {
		ProvinceWorld.State s = with(ProvinceWorld.initial(SEED), Map.of(key(ProvincialGroup.SILENZIO, Faction.COPPOLA_STORTA), 10), Map.of());
		ProvinceWorld.State sealed = ProvinceWorld.letterDelivered(s, ProvincialGroup.SILENZIO, Faction.COPPOLA_STORTA, true);
		ProvinceWorld.State opened = ProvinceWorld.letterDelivered(s, ProvincialGroup.SILENZIO, Faction.COPPOLA_STORTA, false);
		assertEquals(10 + ProvinceWorld.LETTER, ProvinceWorld.relation(sealed, ProvincialGroup.SILENZIO, Faction.COPPOLA_STORTA));
		assertEquals(10 - ProvinceWorld.LETTER_OPENED, ProvinceWorld.relation(opened, ProvincialGroup.SILENZIO, Faction.COPPOLA_STORTA));
		assertEquals(s.lastDay(), sealed.lastDay(), "a letter does not play the day");
		// to the network the organisation works with, every member grows a little stronger
		ProvinceWorld.State net = with(ProvinceWorld.initial(SEED), Map.of(), Map.of(ProvincialGroup.PADRONI_VENTO.id(), 50, ProvincialGroup.DOPPIO_FONDO.id(), 50));
		ProvinceWorld.State after = ProvinceWorld.letterDelivered(net, ProvincialGroup.PADRONI_VENTO, Faction.BUSTA, true);
		assertEquals(50 + ProvinceWorld.LETTER_STRENGTH, after.strength().get(ProvincialGroup.DOPPIO_FONDO.id()));
	}

	@Test
	void aLetterHandedToTheCarabinieriHitsTheWholeNetworkAndLeadsTheNews() {
		ProvinceWorld.State s = with(ProvinceWorld.initial(SEED), Map.of(
				key(ProvincialGroup.PADRONI_VENTO, ProvincialGroup.DOPPIO_FONDO), -60), Map.of(
				ProvincialGroup.PADRONI_VENTO.id(), 80, ProvincialGroup.DOPPIO_FONDO.id(), 80));
		ProvinceWorld.State day = ProvinceWorld.step(s, DAY, SEED);
		assertNotNull(ProvinceWorld.news(day, DAY), "the day already has its news");
		// the quarrel may have broken the network: the operation then hits the group alone
		boolean stillTogether = ProvinceWorld.members(day, Network.LIBECCIO).size() >= 2;
		ProvinceWorld.State hit = ProvinceWorld.operationAgainst(day, DAY, ProvincialGroup.DOPPIO_FONDO, "operation_report");
		assertEquals(day.strength().get(ProvincialGroup.DOPPIO_FONDO.id()) - ProvinceWorld.HIT, hit.strength().get(ProvincialGroup.DOPPIO_FONDO.id()));
		assertEquals(stillTogether ? day.strength().get(ProvincialGroup.PADRONI_VENTO.id()) - ProvinceWorld.HIT
				: day.strength().get(ProvincialGroup.PADRONI_VENTO.id()), hit.strength().get(ProvincialGroup.PADRONI_VENTO.id()));
		String news = ProvinceWorld.news(hit, DAY);
		assertTrue(news.startsWith("trapani_mafia.news.province.operation_report|="), "the player's operation is the news of the day: " + news);
		assertTrue(news.endsWith(stillTogether ? Network.LIBECCIO.nameKey() : ProvincialGroup.DOPPIO_FONDO.nameKey()), news);
		assertEquals(day.lastDay(), hit.lastDay());
		String cycleName = ProvinceWorld.operationName(DAY, 0), reportName = ProvinceWorld.operationName(DAY, 3);
		assertFalse(cycleName.equals(reportName), "a different code name from the operation of the cycle");
	}

	@Test
	void anInquiryMakesTheMembersDistrustEachOther() {
		ProvinceWorld.State s = ProvinceWorld.initial(SEED);
		int before = ProvinceWorld.relation(s, ProvincialGroup.CONTRIBUTO, ProvincialGroup.ASTE);
		ProvinceWorld.State after = ProvinceWorld.exposed(s, DAY, Network.ENTROTERRA);
		assertEquals(before - ProvinceWorld.EXPOSED, ProvinceWorld.relation(after, ProvincialGroup.CONTRIBUTO, ProvincialGroup.ASTE));
		assertEquals("trapani_mafia.news.province.inquiry|" + Network.ENTROTERRA.nameKey(), ProvinceWorld.news(after, DAY));
	}

	@Test
	void everyGroupHasAZoneWithRealComuniButNoTwoGroupsShareOne() {
		java.util.Set<ProvincialGroup.Zone> zones = new java.util.HashSet<>();
		for (ProvincialGroup x : ProvincialGroup.values()) {
			assertTrue(zones.add(x.zone()), "one group per zone: " + x.zone());
			assertFalse(x.zone().comuni().isEmpty());
			assertTrue(x.initialAlly() == null || x.initialNetwork() == null, "allied or in a network, not both");
		}
	}
}
