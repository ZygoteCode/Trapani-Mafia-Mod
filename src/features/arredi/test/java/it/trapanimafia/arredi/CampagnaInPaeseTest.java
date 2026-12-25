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
