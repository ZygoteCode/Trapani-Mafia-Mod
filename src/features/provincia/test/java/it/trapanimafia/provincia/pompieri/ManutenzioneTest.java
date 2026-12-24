package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Manutenzione.Lettura;
import it.trapanimafia.provincia.pompieri.Manutenzione.Voce;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.Monument;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How the trucks are looked after (phase 26 [VF-41]): the sheet of the morning, the workshop. */
class ManutenzioneTest {
	@AfterEach
	void nobodyHasFoundAnything() {
		Manutenzione.segnalati(Map.of());
	}

	@Test
	void theSheetOfTheMorning() {
		int[] how = new int[3];
		Set<Voce> seen = EnumSet.noneOf(Voce.class), wrong = EnumSet.noneOf(Voce.class);
		for (long day = 0; day < 1_000; day++) {
			List<Lettura> sheet = Manutenzione.foglio("marsala", day);
			assertEquals(Manutenzione.LETTURE, sheet.stream().map(Lettura::voce).distinct().count());
			Set<Voce> bad = Manutenzione.guasti(sheet);
			how[bad.size()]++;
			sheet.forEach(l -> seen.add(l.voce()));
			wrong.addAll(bad);
			for (Lettura l : sheet) {
				assertTrue(l.decimi() > 0 && (!l.voce().unita.equals("%") || l.decimi() <= 1_000), l.toString());
				// what is wrong is wrong by enough to be read, not by a hair
				assertTrue(l.bene() || l.decimi() <= l.voce().da - 2 || l.decimi() >= l.voce().a + 2, l.toString());
			}
		}
		System.out.println("  controlli: niente da dire " + how[0] / 10 + "%, un guasto " + how[1] / 10 + "%, due " + how[2] / 10 + "%");
		assertEquals(Voce.values().length, seen.size());
		assertEquals(Voce.values().length, wrong.size());
		assertTrue(how[0] > 350 && how[0] < 500 && how[1] > 300 && how[2] > 100, how[0] + " " + how[1] + " " + how[2]);
	}

	@Test
	void theWorkshop() {
		StringBuilder said = new StringBuilder();
		for (Sedi.Sede s : Sedi.all()) {
			int days = 0;
			for (long day = 0; day < 1_000; day++) {
				int k = Manutenzione.officina(s, day);
				days += k >= 0 ? 1 : 0;
				assertTrue(k != 0, "the pumper stays, unless somebody finds something: " + s.id());
				assertTrue(k < Flotta.di(s).size());
			}
			said.append(' ').append(s.id()).append(' ').append(days / 10).append('%');
			assertTrue(Flotta.di(s).size() > 1 ? days > 90 && days < 300 : days == 0, s.id() + " " + days);
		}
		System.out.println("  in officina, giorni su cento:" + said);
		// somebody has found something wrong with the pumper of Marsala
		Sedi.Sede marsala = Sedi.di("marsala");
		assertEquals(1, Rimessa.presenze(marsala, 40).stream().map(Rimessa.Presenza::x).distinct().count());
		Manutenzione.segnalati(Map.of("marsala", 40L));
		assertEquals(VehicleType.AUTOPOMPA, Manutenzione.fermo(marsala, 40).tipo());
		assertTrue(Rimessa.presenze(marsala, 40).isEmpty(), "its place before the station is empty");
		assertTrue(Rimessa.assenze(marsala, 40).stream().noneMatch(a -> a.posto() == 0));
		assertFalse(Rimessa.presenze(marsala, 41).isEmpty(), "and the day after it is back");
	}

	/** At Milo one sees the truck that is mended, where there is room for it. */
	@Test
	void atMiloOneSeesIt() {
		Sedi.Sede milo = Sedi.di("comando");
		int seen = 0;
		Set<VehicleType> kinds = EnumSet.noneOf(VehicleType.class);
		for (long day = 0; day < 400; day++) {
			Flotta.Mezzo m = Manutenzione.fermo(milo, day);
			List<Rimessa.Presenza> in = Rimessa.presenze(milo, day);
			List<Rimessa.Presenza> there = in.stream().filter(p -> p.x() == Manutenzione.PONTE[0] && p.z() == Manutenzione.PONTE[1]).toList();
			assertTrue(there.size() <= 1);
			if (!there.isEmpty()) {
				seen++;
				kinds.add(m.tipo());
				assertEquals(m.tipo(), there.getFirst().tipo());
				List<Flotta.Sosta> bays = Flotta.fuori(milo).stream().filter(b -> b.tipo() == m.tipo()).toList();
				assertFalse(bays.isEmpty());
				Flotta.Sosta bay = bays.getFirst();
				assertTrue(in.stream().noneMatch(p -> p.x() == bay.x() && p.z() == bay.z()), "not in two places on day " + day);
			}
		}
		System.out.println("  nell'officina di Milo: " + seen + " giorni su 400, " + kinds);
		assertTrue(seen > 30 && kinds.size() >= 5, seen + " " + kinds);
		CityRepository.Loaded data = CityRepository.over(5640, 780, 5760, 890);
		Monument house = Monument.all(data.data()).stream().filter(m -> m.name().equals("caserma_milo")).findFirst().orElseThrow();
		Column c = new Column();
		for (int x = 5707; x <= 5709; x++) {
			for (int z = 787; z <= 801; z++) {
				house.plan(x, z, c);
				for (int y = 1; y <= 4; y++) {
					assertTrue(c.get(y) == null || c.get(y).equals(Column.AIR), x + "," + y + "," + z + ": " + c.get(y));
				}
			}
		}
	}

	@Test
	void theWords() throws java.io.IOException {
		Map<String, it.trapanimafia.realestate.compra.Pagina> all = new LinkedHashMap<>();
		List<Lettura> sheet = new ArrayList<>();
		long day = 0;
		while (Manutenzione.guasti(Manutenzione.foglio("comando", day)).size() != 1) {
			day++;
		}
		sheet.addAll(Manutenzione.foglio("comando", day));
		all.put("foglio", PaginaOfficina.di(sheet, Manutenzione.guasti(sheet), null, "€ 9,00"));
		for (String how : new String[] {"bene", "trovato", "troppo", "sfuggito"}) {
			all.put(how, PaginaOfficina.di(sheet, Set.of(), how, "€ 9,00"));
		}
		Sedi.Sede milo = Sedi.di("comando");
		long broken = 0;
		while (Manutenzione.fermo(milo, broken) == null) {
			broken++;
		}
		assertNotNull(Manutenzione.fermo(milo, broken));
		all.put("bacheca", PaginaSede.di(milo, broken, 9, Map.of(), new PaginaSede.Chi(new Volontario(4, 1, 13), "a", false, null, true, 2), List.of(), null));
		PagineScritte.scrive("vvf_officina", all);
		for (Voce v : Voce.values()) {
			PagineScritte.testo(net.minecraft.network.chat.Component.translatable(Pompieri.K + "controlli.era", net.minecraft.network.chat.Component.translatable(Pompieri.K + "controlli.voce." + v.id())));
		}
	}
}
