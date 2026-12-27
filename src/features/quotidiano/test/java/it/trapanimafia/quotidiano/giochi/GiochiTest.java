package it.trapanimafia.quotidiano.giochi;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The games of the days (phase 32 [AD-25, AD-42, AD-44, AD-46, AD-47]). */
class GiochiTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	private static String t(String key, Object... args) {
		return PagineScritte.testo(Component.translatable("trapani_mafia.giochi." + key, args));
	}

	// ------------------------------------------------------------------ hopscotch

	/** There and back, never on the stone; heaven once; every step to a square one can reach with a jump. */
	@Test
	void hopscotchGoesThereAndBack() {
		for (int turn = 0; turn < 3; turn++) {
			int stone = 1 + turn * 2;
			List<Integer> road = Campana.strada(stone);
			assertFalse(road.contains(stone));
			assertEquals((Campana.CASELLE.length - 1) * 2 - 1, road.size());
			assertEquals(1, Collections.frequency(road, Campana.CASELLE.length - 1));
			assertEquals(0, road.getFirst());
			assertEquals(0, road.getLast());
			for (int k = 1; k < road.size(); k++) {
				int[] a = Campana.CASELLE[road.get(k - 1)], b = Campana.CASELLE[road.get(k)];
				assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) <= 3.1, "nobody jumps from " + road.get(k - 1) + " to " + road.get(k));
			}
		}
		for (int k = 0; k < Campana.CASELLE.length; k++) {
			assertEquals(k, Campana.casella(Campana.CASELLE[k][0], Campana.CASELLE[k][1]));
		}
		assertEquals(-1, Campana.casella(1, 0));
	}

	// ------------------------------------------------------------------ the numbers

	@Test
	void everyNumberHasItsName() {
		Set<String> names = new HashSet<>();
		List<Integer> bag = new ArrayList<>();
		for (int n : Tombola.NUMERI) {
			assertTrue(n >= 1 && n <= 90);
			assertTrue(names.add(t("tombola." + n)), "two numbers with one name: " + n);
			bag.add(n);
		}
		Random luck = new Random(4);
		int[] at = new int[3];
		for (int n = 0; n < 600; n++) {
			int k = n % bag.size();
			List<Integer> three = Tombola.nomi(bag, k, luck);
			assertEquals(3, new HashSet<>(three).size());
			assertTrue(three.contains(bag.get(k)));
			at[three.indexOf(bag.get(k))]++;
		}
		for (int n : at) {
			assertTrue(n > 140, "the right one is always in the same place: " + at[0] + ", " + at[1] + ", " + at[2]);
		}
		t("tombola.esce", 22, 1, 7);
		t("tombola.fine", 5, 7);
		for (int k = 0; k < 3; k++) {
			t("tombola.si." + k);
			t("tombola.no." + k);
		}
	}

	// ------------------------------------------------------------------ the flamingos

	@Test
	void moreFlamingosInWinter() throws Exception {
		double[] mean = new double[13];
		for (int month = 1; month <= 12; month++) {
			for (int seed = 0; seed < 60; seed++) {
				for (int pond = 0; pond < Fenicotteri.VASCHE; pond++) {
					int n = Fenicotteri.quanti(seed * 977L, pond, month);
					assertTrue(n >= 3 && n <= 36, "in a pond there are " + n);
					mean[month] += n / 180.0;
				}
			}
		}
		assertTrue(mean[1] > mean[4] && mean[4] > mean[7], "January " + mean[1] + ", April " + mean[4] + ", July " + mean[7]);
		assertTrue(Fenicotteri.giusto(20, 21) && Fenicotteri.giusto(20, 19) && !Fenicotteri.giusto(20, 22));
		Map<String, Pagina> out = new LinkedHashMap<>();
		for (int month : new int[] {1, 7}) {
			int many = Fenicotteri.quanti(5, 0, month);
			out.put("m" + month, new Pagina.Penna().titolo(Component.literal(many + "")).disegno(Fenicotteri.vasca(5, 0, many)).pagina("fenicotteri"));
		}
		PagineScritte.scrive("fenicotteri", out);
	}

	// ------------------------------------------------------------------ the stickers

	@Test
	void theRareOneIsRare() {
		Random r = new Random(9);
		int[] got = new int[Figurine.TUTTE];
		int many = 120_000;
		for (int n = 0; n < many; n++) {
			got[Figurine.esce(r)]++;
		}
		double fair = many / (double) Figurine.TUTTE, rare = got[Figurine.RARA] / fair;
		assertTrue(rare > 0.2 && rare < 0.3, "the rare one comes out " + rare + " times as often as another");
		for (int k = 0; k < got.length; k++) {
			assertTrue(k == Figurine.RARA || got[k] > fair * 0.95 && got[k] < fair * 1.15, k + " comes out " + got[k]);
		}
		Set<String> names = new HashSet<>();
		for (int k = 0; k < Figurine.TUTTE; k++) {
			assertTrue(names.add(t("figurine.nome." + k)));
		}
		boolean shown = false;
		for (long day = 0; day < 200; day++) {
			for (int n : Figurine.banco(day)) {
				assertTrue(n >= 0 && n < Figurine.TUTTE);
				shown |= n == Figurine.RARA;
			}
		}
		assertTrue(shown, "nobody ever has the rare one to swap");
	}

	@Test
	void anAlbumIsCounted() {
		Figurine.Album a = Figurine.Album.nuovo().con(3, 1).con(3, 1).con(3, 1).con(7, 1).con(8, -1);
		assertEquals(2, a.diverse());
		assertEquals(2, a.doppie());
		assertEquals(0, a.ho().get(8));
		assertEquals(0, a.oggi(5).scambi());
		assertEquals(1, a.oggi(5).scambiato().oggi(5).scambi());
		assertEquals(0, a.oggi(5).scambiato().oggi(6).scambi(), "tomorrow one may play again");
	}

	// ------------------------------------------------------------------ the marches

	@Test
	void theMarchesGetHarder() {
		int before = 0;
		for (int k = 0; k < Strumento.MARCE.length; k++) {
			boolean[] hits = Strumento.colpi(k);
			assertEquals(Strumento.BATTUTE * 8, hits.length);
			int n = 0;
			for (boolean h : hits) {
				n += h ? 1 : 0;
			}
			assertTrue(hits[0], "a march begins with a stroke");
			assertTrue(n >= before, "march " + k + " is easier than the one before it");
			before = n;
			t("tamburo.marcia." + k);
		}
	}
}
