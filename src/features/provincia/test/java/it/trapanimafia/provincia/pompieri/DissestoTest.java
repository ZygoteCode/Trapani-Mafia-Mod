package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.pompieri.Dissesto.Alloggio;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cracked house and the thing on the sea bed (phase 26 [VF-27, VF-29]). */
class DissestoTest {
	@Test
	void nothingProtectedAndABedForEverybody() {
		int houses = 0;
		for (BuildingKind k : BuildingKind.values()) {
			houses += Dissesto.protetto(k) ? 0 : 1;
			assertTrue(!k.isReligious() || Dissesto.protetto(k), k.name());
		}
		assertEquals(5, houses, "only where people live");
		for (BuildingKind k : List.of(BuildingKind.SCHOOL, BuildingKind.HOSPITAL, BuildingKind.CASTLE, BuildingKind.FORTIFICATION, BuildingKind.GOVERNMENT, BuildingKind.HOTEL)) {
			assertTrue(Dissesto.protetto(k), k.name());
		}
		Map<Alloggio, Integer> beds = new EnumMap<>(Alloggio.class);
		for (long home = 0; home < 2_000; home++) {
			beds.merge(Dissesto.alloggio(home, true), 1, Integer::sum);
			assertTrue(Dissesto.alloggio(home, false) != Alloggio.ALBERGO, "no hotel where there is none");
		}
		System.out.println("alloggi: " + beds);
		assertEquals(4, beds.size());
		Dissesto.Casa h = new Dissesto.Casa();
		h.dal = 40;
		assertTrue(h.attiva(40) && h.attiva(49) && !h.attiva(50) && !h.attiva(39));
		h.x = 100;
		h.z = 200;
		h.wz = 1;
		h.comune = "trapani";
		h.via = "Via del Melograno";
		List<it.trapanimafia.world.live.SetUps.SetUp> things = Dissesto.cose(h);
		assertTrue(things.size() >= 5 && things.stream().map(s -> s.id()).distinct().count() == things.size());
		assertTrue(things.stream().noneMatch(s -> s.id().contains("valigie")), "the suitcases have gone with who had them");
		Pagina board = PaginaSede.di(Sedi.di("comando"), 44, 11, Map.of(), new PaginaSede.Chi(null, "a", false, "corso"), List.of(), null);
		Pagina with = Sgomberi.righe(board, List.of(h), 44);
		with.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
		});
		assertTrue(with.voci().size() > board.voci().size());
	}

	/** Off the towns by the sea the divers have where to look: neither a puddle nor an abyss, and one swims there. */
	@Test
	void theSeaBedIsThere() {
		int asked = 0, found = 0, towns = 0;
		Map<RicercaFondo.Cosa, Integer> what = new EnumMap<>(RicercaFondo.Cosa.class);
		for (String town : new String[] {"trapani", "marsala", "castellammare_del_golfo", "san_vito_lo_capo", "mazara_del_vallo", "favignana", "petrosino", "pantelleria"}) {
			int[] mid = town.equals("favignana") ? new int[] {-16630, 9328} : Piazze.centro(town);
			Sedi.Sede s = Sedi.vicina(mid[0], mid[1]);
			int here = 0;
			for (int k = 0; k < 24; k++) {
				double a = k * 0.7, far = 60 + k * 55;
				int x = (int) (mid[0] + Math.cos(a) * far), z = (int) (mid[1] + Math.sin(a) * far);
				CityRepository.Loaded data = CityRepository.over(x - 150, z - 150, x + 150, z + 150);
				Posto p = data == null ? null : Posto.cerca(data, Caso.FONDALE, x, z, new int[] {s.x(), s.z()}, k * 31L);
				asked++;
				if (p == null) {
					continue;
				}
				found++;
				here++;
				RicercaFondo r = RicercaFondo.di(Posto.fondo(data), p.x(), p.z(), Posto.seme(p.x(), p.z()));
				what.merge(r.cosa, 1, Integer::sum);
				int deep = TrapaniGrid.SEA_SURFACE_Y - CityTerrain.fondale(data.data(), r.ox, r.oz, -60);
				assertEquals(deep, r.profondo);
				assertTrue(deep >= RicercaFondo.BASSO && deep <= RicercaFondo.ALTO, town + " " + deep);
				assertTrue(r.dentro(r.ox, r.oz) && Math.hypot(r.x - p.x(), r.z - p.z()) < 80);
				assertEquals(4, r.indizio(r.ox + 0.5, r.oz + 0.5, true));
				assertEquals(1, r.indizio(r.ox + 0.5, r.oz + 0.5, false), "from the surface one does not find it");
				assertEquals(0, r.indizio(r.ox + 12, r.oz, true));
			}
			towns += here > 0 ? 1 : 0;
		}
		System.out.println("fondali: " + found + " su " + asked + ", paesi " + towns + " su 8, " + what);
		assertTrue(towns >= 5, "" + towns);
		assertNull(RicercaFondo.di((x, z) -> 0, 0, 0, 1), "not on land");
		assertNull(RicercaFondo.di((x, z) -> 40, 0, 0, 1), "nor in the deep");
		assertFalse(Comuni.of("salemi").costa());
	}
}
