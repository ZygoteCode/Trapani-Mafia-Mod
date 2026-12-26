package it.trapanimafia.armi;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The boards on their poles along the borders of the reserves (phase 29 [AR-24]): one every eighty steps, looking outwards, where there is ground to plant them in. They go up as one comes near, like everything the town puts out. The places are pure.
 */
final class Tabelle {
	/** How many blocks from one to the next: the law wants to see from each the one after it. */
	static final int PASSO = 80;

	/** One of them: which, where, the way it looks: 0 north, 1 east, 2 south, 3 west. */
	record Tabella(String nome, String pezzo, int x, int z, int way) {
	}

	private Tabelle() {
	}

	static void register() {
		SetUps.register((day, x0, z0, side) -> {
			List<SetUp> out = new ArrayList<>();
			if (Parte.CACCIA.acceso()) {
				for (Tabella t : in(x0, z0, side)) {
					CityRepository.Loaded l = CityRepository.ready(t.x, t.z);
					if (l == null) {
						return null; // asked again when the map of that square has been read
					}
					if (libero(l, t.x, t.z)) {
						out.add(new SetUp(t.nome, t.x, t.z, 0, 24, () -> pezzi(t)).vicino(3));
					}
				}
			}
			return out;
		});
	}

	/** Those of a square of the world. Pure. */
	static List<Tabella> in(int x0, int z0, int side) {
		List<Tabella> out = new ArrayList<>();
		List<Zone.Riserva> all = Zone.riserve();
		for (int n = 0; n < all.size(); n++) {
			Zone.Riserva r = all.get(n);
			if (r.x1() < x0 || r.x0() > x0 + side || r.z1() < z0 || r.z0() > z0 + side) {
				continue;
			}
			String piece = r.aMano() || r.nome().startsWith("Bosco") ? "tabella_oasi" : "tabella_riserva";
			for (int a = 0; a < r.anelli().size(); a++) {
				int[] ring = r.anelli().get(a);
				double left = PASSO / 2.0;
				int k = 0;
				for (int i = 0; i < ring.length; i += 2) {
					int j = (i + 2) % ring.length;
					double dx = ring[j] - ring[i], dz = ring[j + 1] - ring[i + 1], long_ = Math.hypot(dx, dz), at = left;
					for (; at < long_; at += PASSO, k++) {
						double x = ring[i] + dx * at / long_, z = ring[i + 1] + dz * at / long_;
						if (x >= x0 && x < x0 + side && z >= z0 && z < z0 + side) {
							double ox = dz / long_, oz = -dx / long_; // one of the two sides: the one that is outside
							if (r.contiene(x + ox * 4, z + oz * 4)) {
								ox = -ox;
								oz = -oz;
							}
							int way = Math.abs(ox) > Math.abs(oz) ? ox > 0 ? 1 : 3 : oz > 0 ? 2 : 0;
							out.add(new Tabella("riserva/" + n + "/" + a + "/" + k, piece, (int) Math.floor(x + ox * 1.5), (int) Math.floor(z + oz * 1.5), way));
						}
					}
					left = at - long_;
				}
			}
		}
		return out;
	}

	/** Whether a pole may stand there: land, no house, no road. */
	static boolean libero(CityRepository.Loaded l, int x, int z) {
		if (!l.data().landMask().isLand(x, z) || CityTerrain.built(l.data(), l.index(), x, z)) {
			return false;
		}
		for (int w : l.index().roads(x - 2, z - 2, x + 2, z + 2)) {
			var way = l.data().roads().get(w);
			if (way.kind().carriesCars() && way.line().distance(x * 10 + 5, z * 10 + 5) < way.widthDm() / 2.0 + 8) {
				return false;
			}
		}
		return true;
	}

	private static Map<BlockPos, BlockState> pezzi(Tabella t) {
		Map<BlockPos, BlockState> out = new LinkedHashMap<>();
		Block b = ArrediInterni.all().get(t.pezzo);
		if (b instanceof MultiArredoBlock m) {
			BlockPos foot = new BlockPos(t.x, CityTerrain.standY(t.x, t.z), t.z);
			Direction facing = Direction.from2DDataValue(t.way + 2 & 3);
			for (int part = 0; part < m.parts(); part++) {
				out.put(m.partPos(foot, facing, part), m.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing).setValue(m.partProperty(), part));
			}
		}
		return out;
	}
}
