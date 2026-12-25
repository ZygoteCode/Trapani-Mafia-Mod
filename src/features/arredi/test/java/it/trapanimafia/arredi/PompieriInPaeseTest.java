package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.pompieri.CalataTorre;
import it.trapanimafia.provincia.pompieri.CampoProve;
import it.trapanimafia.provincia.pompieri.Capannone;
import it.trapanimafia.provincia.pompieri.Capannoni;
import it.trapanimafia.provincia.pompieri.Caso;
import it.trapanimafia.provincia.pompieri.InScuola;
import it.trapanimafia.provincia.pompieri.Modulo;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.provincia.pompieri.ProvaScuola;
import it.trapanimafia.provincia.pompieri.Ricostruzione;
import it.trapanimafia.provincia.pompieri.Scena;
import it.trapanimafia.provincia.pompieri.Sedi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the fire brigade and those it has helped need stands there for real (phase 26): on the ground and on the walls as the generator makes them. */
class PompieriInPaeseTest {
	@BeforeAll
	static void start() throws Exception {
		GameBlocks.containers();
	}

	/** The course at the tower of Milo, the harness, the two ropes, who hangs on the second one: each of them is up, and the ropes go all the way. */
	@Test
	void theTower() throws Exception {
		Town town = new Town(5664, 800, 5760, 890);
		List<SetUps.SetUp> all = new ArrayList<>(CampoProve.cose());
		all.addAll(CalataTorre.cose());
		for (SetUps.SetUp s : all) {
			assertTrue(town.raise(s), s.id());
		}
		for (int[] rope : new int[][] {{5694, 840, 109, 117}, {5694, 842, 100, 109}}) {
			for (int y = rope[2]; y <= rope[3]; y++) {
				assertTrue(town.getBlockState(new BlockPos(rope[0], y, rope[1])).is(it.trapanimafia.world.live.Pieces.block("corda_torre")), rope[1] + " " + y);
			}
		}
	}

	/** What stops a thing from going up: what is in its cells, or no ground under them. */
	static String ferma(Town town, Map<BlockPos, net.minecraft.world.level.block.state.BlockState> blocks) {
		Map<String, Integer> why = new TreeMap<>();
		int low = blocks.keySet().stream().mapToInt(BlockPos::getY).min().orElse(0);
		blocks.forEach((at, b) -> {
			var there = town.getBlockState(at);
			if (!there.canBeReplaced() && !b.isAir()) {
				why.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(there.getBlock()).getPath() + " a +" + (at.getY() - low), 1, Integer::sum);
			}
			if (at.getY() == low && !town.getBlockState(at.below()).isFaceSturdy(town, at.below(), net.minecraft.core.Direction.UP)) {
				why.merge("sotto " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(town.getBlockState(at.below()).getBlock()).getPath(), 1, Integer::sum);
			}
		});
		return why.toString();
	}

	/** Every cabin of the brigade, every carpenter's shed at each of its stages, the sign and the door of every school. */
	@Test
	void whatIsBuilt() throws Exception {
		List<String> none = new ArrayList<>();
		int cabins = 0, sheds = 0, schools = 0;
		Town town = new Town(Map.of());
		List<Sedi.Sede> stations = new ArrayList<>(Sedi.fisse());
		stations.addAll(it.trapanimafia.provincia.pompieri.Presidi.tutti());
		for (Sedi.Sede s : stations) {
			Modulo.Dove at = Modulo.di(s);
			if (at != null) {
				cabins++;
				if (CampagnaInPaeseTest.posto(CityRepository.at(at.x(), at.z()), town, new SetUps.SetUp("m", at.x(), at.z(), 0, 24, () -> Modulo.blocchi(at))) == null) {
					none.add("modulo " + s.id());
					System.out.println("FERMA modulo " + s.id() + " " + ferma(town, Modulo.blocchi(at)));
				}
			}
		}
		for (Capannone c : Capannoni.tutti()) {
			for (int step = -2; step <= 3; step++) {
				int now = step;
				Ricostruzione.Fase f = step == -2 ? Ricostruzione.Fase.INTERO : step == -1 ? Ricostruzione.Fase.BRUCIATO : Ricostruzione.Fase.CANTIERE;
				if (CampagnaInPaeseTest.posto(CityRepository.at(c.x(), c.z()), town, new SetUps.SetUp("c", c.x(), c.z(), 0, 24, () -> c.blocchi(f, Math.max(0, now)))) == null) {
					none.add("capannone " + c.comune() + " " + step);
					System.out.println("FERMA capannone " + c.comune() + " " + step + " " + ferma(town, c.blocchi(f, Math.max(0, now))));
				}
			}
			sheds++;
		}
		for (Comuni.Profilo c : Comuni.all()) {
			ProvaScuola.Luogo l = ProvaScuola.trova(c.id());
			if (l != null) {
				schools++;
				for (SetUps.SetUp s : InScuola.cose(l)) {
					if (CampagnaInPaeseTest.posto(CityRepository.at(l.mx(), l.mz()), town, s) == null) {
						none.add(s.id());
						System.out.println("FERMA " + s.id() + " " + ferma(town, s.blocks().get()));
					}
				}
			}
		}
		System.out.println("pompieri in paese: " + cabins + " moduli, " + sheds + " capannoni per 6 stadi, " + schools + " scuole; non ci stanno: " + none);
		assertEquals(List.of(), none);
	}

	/** The garages of the towns too (phase 7), chosen in the same way. */
	@Test
	void theGarages() throws Exception {
		List<String> none = new ArrayList<>();
		Town town = new Town(Map.of());
		for (it.trapanimafia.provincia.Officine.Officina o : it.trapanimafia.provincia.Officine.tutte().values()) {
			if (CampagnaInPaeseTest.posto(CityRepository.at(o.x(), o.z()), town, new SetUps.SetUp("o", o.x(), o.z(), 0, 24, () -> it.trapanimafia.provincia.Officine.blocchi(o))) == null) {
				none.add(o.comune());
				System.out.println("FERMA officina " + o.comune() + " " + ferma(town, it.trapanimafia.provincia.Officine.blocchi(o)));
			}
		}
		System.out.println("officine: " + it.trapanimafia.provincia.Officine.tutte().size() + ", non ci stanno: " + none);
		assertEquals(List.of(), none);
	}

	/** The cracked house and the search at sea, in the towns: of what a scene needs, how much finds its place. */
	@Test
	void theNewScenes() throws Exception {
		Map<String, int[]> up = new TreeMap<>();
		int scenes = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			int[] m = Piazze.centro(c.id());
			Sedi.Sede s = Sedi.vicina(m[0], m[1]);
			for (Caso what : new Caso[] {Caso.CREPA, Caso.FONDALE}) {
				for (int k = 0; k < 2; k++) {
					CityRepository.Loaded data = CityRepository.at(m[0], m[1]);
					Posto p = Posto.cerca(data, what, m[0] + k * 90, m[1] - k * 70, new int[] {s.x(), s.z()}, 11L + k);
					if (p == null) {
						continue;
					}
					scenes++;
					Town town = new Town(Map.of());
					for (SetUps.SetUp one : Scena.cose("vvf", Scena.tutte(p))) {
						String name = one.id().split("/")[1];
						int[] n = up.computeIfAbsent(name, q -> new int[2]);
						n[1]++;
						var there = CampagnaInPaeseTest.posto(CityRepository.at(one.x(), one.z()), town, one);
						if (there != null) {
							n[0]++;
							town.mette(there);
						}
					}
				}
			}
		}
		System.out.println("scene nuove: " + scenes);
		up.forEach((name, n) -> System.out.println("  " + name + ": " + n[0] + " su " + n[1]));
		assertTrue(up.get("crepa_facciata")[0] == up.get("crepa_facciata")[1], "there is no crack");
		up.forEach((name, n) -> assertTrue(n[0] >= n[1] * 0.75, name));
	}
}
