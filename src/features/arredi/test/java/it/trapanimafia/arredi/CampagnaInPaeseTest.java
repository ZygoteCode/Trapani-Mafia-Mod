package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.attrezzi.ConsorzioAgrario;
import it.trapanimafia.provincia.impresa.Laboratorio;
import it.trapanimafia.provincia.impresa.Settore;
import it.trapanimafia.provincia.orto.Lotti;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the land needs in the towns stands there for real (phase 25): on the ground as the generator lays it, with its trees and its walls, each thing finds one of its places. */
class CampagnaInPaeseTest {
	@BeforeAll
	static void start() throws Exception {
		GameBlocks.containers();
	}

	/** Its blocks at the first of its places that fits, building only the chunks one has to look at; null for none. */
	static Map<BlockPos, BlockState> posto(CityRepository.Loaded city, Town town, SetUps.SetUp s) throws Exception {
		List<Supplier<Map<BlockPos, BlockState>>> all = new ArrayList<>(List.of(s.blocks()));
		all.addAll(s.others());
		for (Supplier<Map<BlockPos, BlockState>> one : all) {
			Map<BlockPos, BlockState> blocks = one.get();
			town.prepara(city, blocks.keySet());
			if (!blocks.isEmpty() && SetUps.fits(town, blocks)) {
				return blocks;
			}
		}
		return null;
	}

	/** On the bare land of every town, islands too, the trees one plants find their place, whatever their age; and so do the board and the wild herbs. */
	@Test
	void theOrchards() throws Exception {
		int holes = 0, trees = 0, big = 0, boards = 0, herbs = 0, tufts = 0;
		List<String> poor = new ArrayList<>();
		for (it.trapanimafia.provincia.podere.Appezzamento a : it.trapanimafia.provincia.podere.Appezzamento.tutti()) {
			if (a.numero() > 0) {
				continue; // one a town is enough to look at
			}
			CityRepository.Loaded city = CityRepository.at(a.x(), a.z());
			Town town = new Town(Map.of());
			int here = 0;
			for (int k = 0; k < it.trapanimafia.provincia.podere.Frutteto.POSTI; k++) {
				holes++;
				here += posto(city, town, it.trapanimafia.provincia.podere.Chioma.albero(a, k, k % 2 == 0 ? "limone/1/verde" : "fico/2/verde")) != null ? 1 : 0;
				big += posto(city, town, it.trapanimafia.provincia.podere.Chioma.albero(a, k, new String[] {"gelso/4/frutti", "mandorlo/4/fiori", "ficodindia/4/frutti", "arancio/3/verde"}[k % 4])) != null ? 1 : 0;
			}
			trees += here;
			boards += posto(city, town, it.trapanimafia.provincia.podere.Chioma.cose(a, null, 40).getFirst()) != null ? 1 : 0;
			for (SetUps.SetUp s : it.trapanimafia.provincia.podere.Campo.erbe(a, 39)) {
				tufts++;
				herbs += posto(city, town, s) != null ? 1 : 0;
			}
			if (here < 9) {
				poor.add(a.id() + " " + here);
			}
		}
		System.out.println("frutteti: " + trees + " piantine e " + big + " alberi grandi su " + holes + " posti, " + boards + " cartelli, erbe " + herbs + " su " + tufts + "; stretti: " + poor);
		assertTrue(poor.size() <= 3, poor.toString());
		assertTrue(big > holes * 0.8 && boards >= 23 && herbs > tufts * 0.6);
	}

	/** At the gate of every farm the board, the gate, the shed, the crates, and of a vineyard the cellar. */
	@Test
	void theFarms() throws Exception {
		Map<String, int[]> up = new java.util.TreeMap<>();
		List<String> none = new ArrayList<>();
		for (it.trapanimafia.provincia.podere.Particella q : it.trapanimafia.provincia.podere.Particella.tutte()) {
			CityRepository.Loaded city = CityRepository.at(q.cx(), q.cz());
			Town town = new Town(Map.of());
			for (SetUps.SetUp s : it.trapanimafia.provincia.podere.Campo.podere(q, 40)) {
				String what = s.id().substring(s.id().indexOf('/', s.id().indexOf(q.id()) + q.id().length()) + 1).replaceAll("/.*", "").replaceAll("_(vite|olivo|agrumi|nome)$", "");
				int[] n = up.computeIfAbsent(what, k -> new int[2]);
				n[1]++;
				Map<BlockPos, BlockState> stands = posto(city, town, s);
				if (stands != null) {
					n[0]++;
					town.mette(stands); // the next thing has to find another place
				} else if (!what.startsWith("telo") && !what.startsWith("scala")) {
					none.add(q.id() + " " + what);
				}
			}
		}
		up.forEach((k, n) -> System.out.println("  " + k + ": " + n[0] + " su " + n[1]));
		System.out.println("poderi, senza posto: " + none);
		assertTrue(up.get("cantina_podere")[0] >= up.get("cantina_podere")[1] * 0.9, "cellars");
		assertTrue(up.get("casotto_attrezzi")[0] >= up.get("casotto_attrezzi")[1] * 0.9, "sheds");
	}

	@Test
	void theWorkshopsAndTheConsortium() throws Exception {
		List<String> none = new ArrayList<>();
		int shops = 0, things = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			if (Lotti.di(c).isEmpty()) {
				continue;
			}
			int[] plot = Lotti.di(c).getFirst();
			CityRepository.Loaded city = CityRepository.at(plot[0], plot[1]);
			Town town = new Town(Map.of());
			SetUps.SetUp shop = ConsorzioAgrario.di(c.id());
			Map<BlockPos, BlockState> stands = shop == null ? null : posto(city, town, shop);
			if (stands == null) {
				none.add(c.id() + " spaccio");
			} else {
				shops++;
				System.out.println("spaccio di " + c.id() + " a " + stands.keySet().iterator().next().toShortString());
			}
			for (Settore s : Settore.del(c.id())) {
				things++;
				if (posto(city, town, Laboratorio.di(c.id(), s)) == null) {
					none.add(c.id() + " " + s.id());
				}
			}
		}
		System.out.println("spacci " + shops + ", laboratori " + things + ", senza posto: " + none);
		assertTrue(none.size() <= 3, none.toString());
	}
}
