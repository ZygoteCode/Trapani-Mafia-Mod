package it.trapanimafia.arredi;

import it.trapanimafia.provincia.impresa.Ufficio;
import it.trapanimafia.realestate.bottega.Contratto;
import it.trapanimafia.realestate.bottega.Serrande;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Restituiti;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The offices of the enterprises behind the empty shops (phase 25 [IT-38]): on the real houses the shutter gives its place to the window, the plate finds a wall, the rooms get their desks. */
class UfficiInCittaTest {
	@BeforeAll
	static void start() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void behindTheEmptyShops() throws Exception {
		int free = 0, windows = 0, plates = 0, desks = 0, rooms = 0;
		for (int[] at : new int[][] {{0, 0}, {640, 0}, {1_152, -128}, {384, 256}, {896, 128}, {-640, 128}}) {
			CityRepository.Loaded city = CityRepository.at(at[0] + 64, at[1] + 64);
			Town town = new Town(Map.of());
			java.util.List<Fronte> all = new java.util.ArrayList<>(Serrande.vetrine(city, at[0], at[1], 128));
			all.addAll(Serrande.garage(city, at[0], at[1], 128));
			for (Fronte f : all) {
				if (Serrande.chi(f, 40) != null || f.saracinesche().isEmpty() || free >= 60) {
					continue;
				}
				free++;
				int metres = Contratto.metri(f.metri(), f.alto());
				Ufficio u = Ufficio.di(f, metres, Contratto.canone(metres, 9), 40);
				assertTrue(u.posto() >= 1 && u.posto() <= Ufficio.SCRIVANIE && u.canone > 0);
				for (SetUps.SetUp s : u.cose(42)) { // a Monday
					Map<BlockPos, BlockState> stands = CampagnaInPaeseTest.posto(city, town, s);
					if (s.id().endsWith("/targa")) {
						plates += stands != null ? 1 : 0;
					} else if (s.id().endsWith("/9")) {
						windows += stands != null ? 1 : 0;
					}
				}
				var lot = city.data().buildings().get(u.edificio).lots().get(u.lotto);
				Restituiti.Piano plan = Restituiti.plan(city.data(), city.index(), new Restituiti.Bene(u.edificio, u.lotto, lot.doorX(), lot.doorZ(), Trade.OFFICE));
				rooms += plan.cells().size() > 10 ? 1 : 0;
				desks += plan.people().posts().isEmpty() ? 0 : 1;
			}
		}
		System.out.println("uffici: " + free + " tra locali vuoti e garage, vetrina in " + windows + ", targa in " + plates + ", stanze da arredare in " + rooms + ", con almeno una scrivania " + desks);
		assertTrue(free >= 15 && windows >= free * 0.9 && plates >= free * 0.7 && desks >= free * 0.7);
	}
}
