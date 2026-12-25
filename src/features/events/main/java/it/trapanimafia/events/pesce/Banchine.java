package it.trapanimafia.events.pesce;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Flotta;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Where the fish is sold by auction, and the crates that stand there (phase 19 [UL-28], phase 20 [PV-22]). */
public final class Banchine {
	/**
	 * Where an auction is held.
	 *
	 * @param comune  the town; {@code shift} how many hours after that of Trapani
	 * @param crates  the row: the first crate, the step to the next, how many
	 * @param caller  where the auctioneer stands; {@code buyers} the first of them and the step to the next
	 */
	record Sito(int numero, String comune, double shift, int[] crates, int[] caller, int[] buyers) {
		double from() {
			return AstaPesce.FROM + shift;
		}

		double to() {
			return AstaPesce.TO + shift;
		}

		/** Whether there is an auction on a day: in Trapani when the boats went out (not Sunday, not a holiday, not the maestrale), in Mazara as its fleet says. */
		boolean on(long day) {
			return numero == 1 ? Flotta.asta(day) : CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && CityWeather.of(day) != CityWeather.Wind.MAESTRALE;
		}
	}

	/** On the quay of Via Carolina by the trawlers, the buyers on the side of the street; in Mazara on the north quay of the harbour canal, in the afternoon, when the boats come in. */
	static final Sito TRAPANI = new Sito(0, "trapani", 0, new int[] {-1231, 252, 0, 3, 13}, new int[] {-1228, 270}, new int[] {-1226, 267, 0, 3});
	static final Sito MAZARA = new Sito(1, "mazara_del_vallo", Flotta.ASTA - AstaPesce.FROM, new int[] {5075, 40847, 3, 0, 7}, new int[] {5084, 40845}, new int[] {5079, 40843, 3, 0});
	static final List<Sito> SITI = List.of(TRAPANI, MAZARA);

	private Banchine() {
	}

	/** The crates of the auction of a town on a day, or null: also for the previews. */
	public static SetUps.SetUp cassette(String comune, long day) {
		return SITI.stream().filter(s -> s.comune.equals(comune)).findFirst().map(s -> crates(s, day)).orElse(null);
	}

	static SetUps.SetUp crates(Sito at, long day) {
		Block crate = it.trapanimafia.arredi.ArrediFeature.CASSETTA_PESCE;
		if (!at.on(day) || crate == null) {
			return null;
		}
		int[] c = at.crates;
		return SetUps.SetUp.loose((at == TRAPANI ? "" : SetUps.FAR) + "asta_pesce" + (at == TRAPANI ? "" : "/" + at.comune), c[0] + c[2] * c[4] / 2, c[1] + c[3] * c[4] / 2, at.from() - 0.25, at.to() + 0.4, () -> {
			Map<BlockPos, BlockState> blocks = new HashMap<>();
			CityRepository.Loaded city = CityRepository.at(c[0], c[1]);
			for (int k = 0; k < c[4]; k++) {
				int x = c[0] + c[2] * k, z = c[1] + c[3] * k;
				// on the free paving of the quay, not where a lamp post or a bollard stands
				if (city == null || OpenGround.free(city.data(), city.index(), x, z, OpenGround.Where.ANYWHERE)) {
					blocks.put(new BlockPos(x, CityTerrain.streetY(x, z) + 1, z), crate.defaultBlockState());
				}
			}
			return blocks;
		});
	}
}
