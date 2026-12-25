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

	/** The stand at the gate of every farm and of every orchard, the chairs of the assembly in every town with a shop of the consortium. */
	@Test
	void theStandsAndTheAssembly() throws Exception {
		int stands = 0, all = 0, chairs = 0, towns = 0;
		List<String> none = new ArrayList<>();
		List<String> places = new ArrayList<>();
		it.trapanimafia.provincia.podere.Particella.tutte().stream().filter(p -> p.numero() < 2).forEach(p -> places.add("podere/" + p.id()));
		it.trapanimafia.provincia.podere.Appezzamento.tutti().stream().filter(a -> a.numero() == 0).forEach(a -> places.add("frutteto/" + a.id()));
		for (String place : places) {
			var land = place.startsWith("podere/") ? it.trapanimafia.provincia.podere.Particella.di(place.substring(7)) : null;
			var bare = land == null ? it.trapanimafia.provincia.podere.Appezzamento.di(place.substring(9)) : null;
			CityRepository.Loaded city = CityRepository.at(land != null ? land.cx() : bare.cx(), land != null ? land.cz() : bare.cz());
			all++;
			SetUps.SetUp s = it.trapanimafia.provincia.vendita.Posa.banchetto(place, "banchetto_podere_2");
			if (s != null && posto(city, new Town(Map.of()), s) != null) {
				stands++;
			} else {
				none.add(place);
			}
		}
		for (Comuni.Profilo c : Comuni.all()) {
			if (Lotti.di(c).isEmpty()) {
				continue;
			}
			int[] at = Lotti.di(c).getFirst();
			CityRepository.Loaded city = CityRepository.at(at[0], at[1]);
			towns++;
			Town town = new Town(Map.of());
			Map<BlockPos, BlockState> shop = posto(city, town, ConsorzioAgrario.di(c.id()));
			if (shop != null) {
				town.mette(shop);
			}
			SetUps.SetUp s = it.trapanimafia.provincia.vendita.Posa.assemblea(c.id());
			if (s != null && posto(city, town, s) != null) {
				chairs++;
			} else {
				none.add("assemblea " + c.id());
			}
		}
		System.out.println("banchetti " + stands + " su " + all + ", assemblee " + chairs + " su " + towns + "; senza posto: " + none);
		assertTrue(stands >= all * 0.95 && chairs >= towns * 0.9, "" + none);
	}

	/** What stands day and night is the same thing at midnight only when it is the same block by block; what a player has put in a room does not count. */
	@Test
	void theSameHouseTomorrow() {
		int[] at = it.trapanimafia.provincia.vendita.CasaColonica.posti("alcamo/0").getFirst();
		var plain = new it.trapanimafia.provincia.vendita.CasaColonica.Aspetto(1, true, false);
		Map<BlockPos, BlockState> house = it.trapanimafia.provincia.vendita.CasaColonica.blocchi(at[0], at[1], at[2], plain);
		Map<Long, BlockState> put = new java.util.HashMap<>();
		house.forEach((p, s) -> put.put(p.asLong(), s));
		assertTrue(SetUps.stesso(put, it.trapanimafia.provincia.vendita.CasaColonica.blocchi(at[0], at[1], at[2], plain)));
		assertTrue(!SetUps.stesso(put, it.trapanimafia.provincia.vendita.CasaColonica.blocchi(at[0], at[1], at[2], new it.trapanimafia.provincia.vendita.CasaColonica.Aspetto(2, true, false))));
		BlockPos empty = house.entrySet().stream().filter(e -> e.getValue().isAir()).findFirst().orElseThrow().getKey();
		put.remove(empty.asLong());
		assertTrue(SetUps.stesso(put, house), "somebody has put a chest there");
		put.remove(house.entrySet().stream().filter(e -> !e.getValue().isAir()).findFirst().orElseThrow().getKey().asLong());
		assertTrue(!SetUps.stesso(put, house));
	}

	/** The farmhouse with the rooms to let has its room near the gate of nearly every farm that is for sale; with TRAPANI_CASE=1 the places are looked for on the map and written down. */
	@Test
	void theFarmhouses() throws Exception {
		var farms = it.trapanimafia.provincia.podere.Particella.tutte().stream().filter(p -> p.come() == it.trapanimafia.provincia.podere.Particella.Come.VENDITA).toList();
		if ("1".equals(System.getenv("TRAPANI_CASE"))) {
			StringBuilder out = new StringBuilder("{");
			for (var p : farms) {
				CityRepository.Loaded city = CityRepository.at(p.cx(), p.cz());
				Town town = new Town(Map.of());
				List<int[]> some = new ArrayList<>();
				int looked = 0;
				for (int[] s : it.trapanimafia.provincia.vendita.CasaColonica.trova(p)) { // where no tree stands
					if (some.size() >= 3 || looked++ > 900) {
						break;
					}
					if (some.stream().anyMatch(o -> Math.hypot(o[0] - s[0], o[1] - s[1]) < 5)) {
						continue;
					}
					Map<BlockPos, BlockState> blocks = it.trapanimafia.provincia.vendita.CasaColonica.blocchi(s[0], s[1], s[2], new it.trapanimafia.provincia.vendita.CasaColonica.Aspetto(3, true, true));
					town.prepara(city, blocks.keySet());
					if (SetUps.fits(town, blocks)) {
						some.add(s);
					}
				}
				out.append(out.length() > 1 ? "," : "").append("\n  \"").append(p.id()).append("\": [").append(some.stream().map(s -> "[" + s[0] + ", " + s[1] + ", " + s[2] + "]").collect(java.util.stream.Collectors.joining(", "))).append("]");
				System.out.println("  " + p.id() + ": " + some.size() + " posti, guardati " + looked);
			}
			java.nio.file.Files.writeString(java.nio.file.Path.of("src/features/provincia/main/resources/data/trapani_mafia/podere/case.json"), out.append("\n}\n"));
			System.out.println("case coloniche scritte: " + farms.size());
			return;
		}
		int up = 0, tall = 0;
		List<String> none = new ArrayList<>();
		for (var p : farms) {
			CityRepository.Loaded city = CityRepository.at(p.cx(), p.cz());
			SetUps.SetUp house = it.trapanimafia.provincia.vendita.CasaColonica.cosa(p.id(), new it.trapanimafia.provincia.vendita.CasaColonica.Aspetto(3, true, true));
			Map<BlockPos, BlockState> stands = house == null ? null : posto(city, new Town(Map.of()), house);
			if (stands == null) {
				none.add(p.id() + (house == null ? " (mappa)" : " (suolo)"));
				if (house != null && System.getenv("TRAPANI_PERCHE") != null) {
					Town t = new Town(Map.of());
					Map<String, Integer> why = new java.util.TreeMap<>();
					List<Supplier<Map<BlockPos, BlockState>>> all = new ArrayList<>(List.of(house.blocks()));
					all.addAll(house.others());
					for (var one : all) {
						Map<BlockPos, BlockState> b = one.get();
						t.prepara(city, b.keySet());
						int low = b.keySet().stream().mapToInt(BlockPos::getY).min().orElse(0);
						for (BlockPos at : b.keySet()) {
							BlockState there = t.getBlockState(at);
							if (!there.canBeReplaced() && !(there.getBlock() instanceof it.trapanimafia.world.ColturaBlock) && !(there.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock)) {
								why.merge("occupato da " + there.getBlock(), 1, Integer::sum);
							}
							if (at.getY() == low && !t.getBlockState(at.below()).isFaceSturdy(t, at.below(), net.minecraft.core.Direction.UP)) {
								why.merge("sotto " + t.getBlockState(at.below()).getBlock(), 1, Integer::sum);
							}
						}
					}
					System.out.println("   " + p.id() + " " + why);
				}
				continue;
			}
			up++;
			tall = Math.max(tall, stands.size());
			// the works before it have their room in the same place
			assertTrue(!it.trapanimafia.provincia.vendita.CasaColonica.cosa(p.id(), new it.trapanimafia.provincia.vendita.CasaColonica.Aspetto(1, false, false)).blocks().get().isEmpty());
		}
		System.out.println("case coloniche: " + up + " su " + farms.size() + ", fino a " + tall + " blocchi; senza posto: " + none);
		assertTrue(up >= farms.size() * 0.8, "" + none);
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
