package it.trapanimafia.silvestro;

import it.trapanimafia.events.processioni.Percorso;
import it.trapanimafia.provincia.pompieri.Appartamento;
import it.trapanimafia.silvestro.Ordinanza.Regola;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.live.OpenGround;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The same on the real map (phase 31): the corner of the dog, the ways that are swept, the tables in the flats, the barge, the lanterns, the shops. */
class SilvestroMappaTest {
	private static CityRepository.Loaded qui(int x, int z, int r) {
		CityRepository.Loaded l = CityRepository.over(x - r, z - r, x + r, z + r);
		assertNotNull(l, x + ", " + z);
		return l;
	}

	private static List<Lot> porte(CityRepository.Loaded l, int x, int z, int r, int many) {
		List<Lot> out = new ArrayList<>();
		for (int b : l.index().buildings(x - r, z - r, x + r, z + r)) {
			Building house = l.data().buildings().get(b);
			if (!house.lots().isEmpty() && house.kind() != BuildingKind.SCHOOL && house.kind() != BuildingKind.HOSPITAL) {
				for (Lot lot : house.lots()) {
					if (lot.doorX() != Integer.MIN_VALUE && CityTerrain.doorSide(l.data(), l.index(), lot.doorX(), lot.doorZ()) != null && out.size() < many) {
						out.add(lot);
					}
				}
			}
		}
		return out;
	}

	/** Whatever door it has run from, one can always walk to it, and it is some streets away. */
	@Test
	void theDogIsAlwaysFound() {
		int all = 0, corner = 0;
		for (int[] at : new int[][] {{-300, 150}, {900, -120}, {60, 290}, {2600, 500}, it.trapanimafia.provincia.Piazze.centro("marsala"), it.trapanimafia.provincia.Piazze.centro("erice")}) {
			CityRepository.Loaded l = qui(at[0], at[1], 300);
			for (Lot lot : porte(l, at[0], at[1], 120, 14)) {
				int[] q = Nascondiglio.cerca(l.data(), l.index(), lot.doorX(), lot.doorZ(), lot.doorX() * 31L + lot.doorZ());
				double far = Math.hypot(q[0] - lot.doorX(), q[1] - lot.doorZ());
				all++;
				assertTrue(far <= Nascondiglio.A + 10, far + "");
				if (far >= Nascondiglio.DA - 1) {
					assertTrue(OpenGround.free(l.data(), l.index(), q[0], q[1], OpenGround.Where.PEOPLE) && Nascondiglio.raggiunge(l.data(), l.index(), q[0], q[1]), q[0] + ", " + q[1]);
					corner += Nascondiglio.muri(l.data(), l.index(), q[0], q[1]) >= 2 ? 1 : 0;
				} else {
					assertTrue(far < 4, "neither far nor at home: " + far);
				}
			}
		}
		assertTrue(all > 50 && corner > all * 0.7, corner + " of " + all + " in a corner");
	}

	@Test
	void theWaysThatAreSwept() {
		CityRepository.Loaded l = CityRepository.get();
		Mattino.VIE.forEach((name, steps) -> {
			Percorso way = Percorso.lungo(l, steps);
			assertNotNull(way, name);
			assertTrue(way.length() > 350 && way.length() < 2_600, name + " " + way.length());
			int asked = Resto.quanti(way.length(), Regola.SCOPPI, false, 0);
			List<Resto> all = Mattino.lungo(l, name, way, asked, 3);
			System.out.println(name + ": " + Math.round(way.length()) + " blocks, " + all.size() + " of " + asked + " leftovers");
			assertTrue(all.size() > asked * 0.6, name + ": " + all.size() + " of " + asked);
			for (Resto r : all) {
				assertTrue(OpenGround.free(l.data(), l.index(), r.x(), r.z(), OpenGround.Where.PEOPLE) && r.da() < 2 && r.fino() > Resto.SPAZZANO && r.fino() <= Resto.PULITO, r.toString());
			}
		});
	}

	/** Flats that are really there, and a table with at least four chairs in one of their rooms. */
	@Test
	void aTableInTheFlats() {
		int flats = 0, laid = 0;
		for (int[] at : new int[][] {{1200, 300}, {-300, 150}, {900, -150}}) {
			CityRepository.Loaded l = qui(at[0], at[1], 220);
			for (Lot lot : porte(l, at[0], at[1], 160, 40)) {
				int[] out = CityTerrain.doorSide(l.data(), l.index(), lot.doorX(), lot.doorZ());
				Appartamento a = Appartamento.di(l, lot.doorX(), lot.doorZ(), Integer.signum(out[0] - lot.doorX()), Integer.signum(out[1] - lot.doorZ()), new SplittableRandom(lot.doorX() * 73_856_093L ^ lot.doorZ() * 19_349_663L));
				if (a == null) {
					continue;
				}
				flats++;
				laid += Cenone.sale(a).stream().anyMatch(s -> Apparecchia.cerca(s.colonne(), (x, z) -> s.colonne().stream().anyMatch(c -> c[0] == x && c[1] == z)) != null) ? 1 : 0;
			}
		}
		System.out.println("tables: " + laid + " in " + flats + " flats");
		assertTrue(flats > 15 && laid > flats * 0.4, laid + " of " + flats);
	}

	/** Out at sea, with nobody near it, and yet one sees it from the walls. */
	@Test
	void theBarge() {
		CityRepository.Loaded l = CityRepository.get();
		double shore = 1e9;
		for (int dx = -260; dx <= 260; dx += 2) {
			for (int dz = -260; dz <= 260; dz += 2) {
				if (l.data().landMask().isLand(Barca.X + dx, Barca.Z + dz)) {
					shore = Math.min(shore, Math.hypot(dx, dz));
				}
			}
		}
		System.out.println("the barge is " + Math.round(shore) + " blocks from the shore");
		assertTrue(shore >= 140 && shore <= 240, "from the shore: " + shore);
		assertTrue(Math.hypot(Barca.X - Cordone.X, Barca.Z - Cordone.Z) < 230, "one sees it from the walls");
		int[] square = Palchi.luogo(Piazza.di("trapani"));
		if (square != null) {
			System.out.println("the square is at " + square[0] + ", " + square[1] + ", " + Math.round(Math.hypot(square[0] - Barca.X, square[1] - Barca.Z)) + " blocks from it");
		}
	}

	/** On the walls, on firm ground, with the sea before it. */
	@Test
	void theLine() {
		CityRepository.Loaded l = CityRepository.get();
		int free = 0;
		for (int k = -4; k <= 4; k++) {
			free += OpenGround.free(l.data(), l.index(), Cordone.X + 2 * k, Cordone.Z, OpenGround.Where.ANYWHERE) ? 1 : 0;
		}
		int sea = 0;
		while (sea < 200 && l.data().landMask().isLand(Cordone.X, Cordone.Z - sea)) {
			sea++;
		}
		System.out.println("the line: " + free + " of 9 free, the sea " + sea + " blocks before it");
		assertTrue(free >= 7 && sea > 2 && sea < 60, free + " " + sea);
	}

	/** Where somebody stands or walks about: on dry land, where there is room; the ships are in the water. */
	@Test
	void wherePeopleAre() {
		CityRepository.Loaded l = CityRepository.get();
		for (int[][] all : new int[][][] {Ronda.GIRO, Bambini.TRAPANI}) {
			for (int[] at : all) {
				int free = 0;
				for (int dx = -9; dx <= 9; dx++) {
					for (int dz = -9; dz <= 9; dz++) {
						free += OpenGround.free(l.data(), l.index(), at[0] + dx, at[1] + dz, OpenGround.Where.PEOPLE) ? 1 : 0;
					}
				}
				System.out.println("people at " + at[0] + ", " + at[1] + ": " + free + " free");
				assertTrue(free > 60, at[0] + ", " + at[1] + ": " + free);
			}
		}
		for (int[] ship : Mezzanotte.NAVI) {
			assertFalse(l.data().landMask().isLand(ship[0], ship[1]), ship[0] + ", " + ship[1]);
		}
	}

	@Test
	void theQuarterThatSpeaksSoftly() {
		CityRepository.Loaded l = CityRepository.get();
		List<int[]> lamps = Comitato.lanterne(l);
		assertTrue(lamps.size() >= 10, lamps.size() + " lanterns");
		for (int[] q : lamps) {
			assertTrue(OpenGround.free(l.data(), l.index(), q[0], q[1], OpenGround.Where.PEOPLE) && q[2] >= 0 && q[2] < 4);
		}
		int[] wall = Comitato.muro(l);
		assertNotNull(wall);
		int bx = wall[2] == 1 ? -1 : wall[2] == 3 ? 1 : 0, bz = wall[2] == 2 ? -1 : wall[2] == 0 ? 1 : 0;
		assertTrue(CityTerrain.built(l.data(), l.index(), wall[0] + bx, wall[1] + bz) && !CityTerrain.built(l.data(), l.index(), wall[0], wall[1]));
	}

	/** On the sand, a few steps from the open sea; and in it only as far as the waist. */
	@Test
	void theFirstSwim() {
		CityRepository.Loaded l = qui(Tuffo.X, Tuffo.Z, 700);
		int[] shore = Tuffo.cerca(l, Tuffo.X, Tuffo.Z);
		assertNotNull(shore);
		System.out.println("the shore of Tre Fontane: " + shore[0] + ", " + shore[1] + ", the sea " + shore[2] + " " + shore[3]);
		assertTrue(l.data().landMask().isLand(shore[0], shore[1]) && !l.data().landMask().isLand(shore[0] + shore[2] * 12, shore[1] + shore[3] * 12));
		int dry = 0, wet = 0;
		for (int k = 0; k < Tuffo.QUANTI; k++) {
			int[] before = Tuffo.posto(shore, k, Tuffo.RITROVO), in = Tuffo.posto(shore, k, Tuffo.VIA + 0.1), after = Tuffo.posto(shore, k, Tuffo.FINE - 0.05);
			dry += l.data().landMask().isLand(before[0], before[1]) && l.data().landMask().isLand(after[0], after[1]) ? 1 : 0;
			wet += l.data().landMask().isLand(in[0], in[1]) ? 0 : 1;
			if (!l.data().landMask().isLand(in[0], in[1])) {
				assertTrue(CityTerrain.fondale(l.data(), in[0], in[1], 0) >= it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y - 5, "too deep to stand: " + CityTerrain.fondale(l.data(), in[0], in[1], 0));
			}
		}
		assertTrue(dry >= 10 && wet >= 8, dry + " on the sand, " + wet + " in the water");
	}

	@Test
	void theShops() {
		assertEquals(3, Bottega.TUTTE.size());
		for (Bottega.Una b : Bottega.TUTTE) {
			qui(b.x(), b.z(), 200);
			assertNotNull(Bottega.luogo(b), b.nome());
			int[] out = Bottega.fuori(b);
			assertNotNull(out, b.nome());
			System.out.println(b.nome() + ": " + out[0] + ", " + out[1]);
			assertFalse(Luogo.isolato(out[0], out[1]), b.nome());
		}
	}

	/** Nowhere near a church, a school or a hospital, and never in front of somebody's door more than elsewhere. */
	@Test
	void theOneWithTheBag() {
		CityRepository.Loaded l = CityRepository.get();
		for (long year = 0; year < 4; year++) {
			int[] at = Abusivo.dove(27 + 28 * year);
			int free = 0;
			for (int dx = -12; dx <= 12; dx++) {
				for (int dz = -12; dz <= 12; dz++) {
					free += OpenGround.free(l.data(), l.index(), at[0] + dx, at[1] + dz, OpenGround.Where.PEOPLE) ? 1 : 0;
				}
			}
			System.out.println("the bag " + year + ": " + at[0] + ", " + at[1] + ", " + free + " free, " + Luogo.di(at[0], at[1], false));
			assertTrue(free > 20, at[0] + ", " + at[1] + ": " + free);
			assertEquals(Luogo.Che.LIBERO, Luogo.di(at[0], at[1], false));
		}
	}
}
