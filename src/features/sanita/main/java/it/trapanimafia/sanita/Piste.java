package it.trapanimafia.sanita;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** What stands on the pads of the helicopter (phase 27 [OS-25], [NC3-233]): the plate with its letter, the lamps where one flies by night, the sleeve that turns with the wind of the day. */
public final class Piste {
	private Piste() {
	}

	/** Which way the sleeve streams: away from where the wind comes from, 0 north … 3 west; on a calm day as it was left. Pure. */
	static int manica(CityWeather.Wind wind) {
		return switch (wind) {
			case MAESTRALE -> 2;
			case SCIROCCO -> 0;
			case CALMO -> 1;
		};
	}

	public static List<SetUps.SetUp> tutte(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		int sleeve = manica(CityWeather.of(day));
		for (Piazzola p : Piazzola.tutte()) {
			out.add(new SetUps.SetUp("118/piazzola/" + p.id(), p.x(), p.z(), 0, 24, () -> lastra(p)));
			if (p.notte()) {
				out.add(SetUps.SetUp.loose("118/piazzola/luci/" + p.id(), p.x(), p.z(), 0, 24, () -> luci(p)));
			}
			int mx = p.x() + (p.way() == 1 || p.way() == 3 ? 0 : 8), mz = p.z() + (p.way() == 1 || p.way() == 3 ? 8 : 0);
			// the name changes with the wind: another day, another way
			out.add(new SetUps.SetUp("118/piazzola/manica/" + sleeve + "/" + p.id(), mx, mz, 0, 24, () -> manica(mx, mz, sleeve), List.of(() -> manica(mx + 1, mz + 1, sleeve), () -> manica(mx - 1, mz + 1, sleeve), () -> manica(mx, mz + 2, sleeve))));
		}
		return out;
	}

	private static Map<BlockPos, BlockState> manica(int x, int z, int way) {
		return new Pieces().add("manica_vento", x, CityTerrain.standY(x, z), z, way).blocks();
	}

	/** The plate, five blocks by five, its letter turned as the helicopter stands. */
	static Map<BlockPos, BlockState> lastra(Piazzola p) {
		// the piece begins at its nearest row, on the left of who looks the way it goes: from there its middle is on the middle of the pad
		int way = p.way(), right = way + 1 & 3;
		int[] dx = {0, 1, 0, -1}, dz = {-1, 0, 1, 0};
		int x = p.x() - dx[right] * 2 - dx[way] * 2, z = p.z() - dz[right] * 2 - dz[way] * 2;
		return new Pieces().add("piazzola_h", x, CityTerrain.standY(p.x(), p.z()), z, way).blocks();
	}

	/** Eight lamps round it. */
	private static Map<BlockPos, BlockState> luci(Piazzola p) {
		Pieces out = new Pieces();
		Block lamp = Pieces.block("luce_piazzola");
		int m = Piazzola.META - 1;
		for (int[] at : new int[][] {{-m, -m}, {0, -m}, {m, -m}, {m, 0}, {m, m}, {0, m}, {-m, m}, {-m, 0}}) {
			int x = p.x() + at[0], z = p.z() + at[1];
			out.add(lamp.defaultBlockState(), x, CityTerrain.standY(x, z), z);
		}
		return out.blocks();
	}
}
