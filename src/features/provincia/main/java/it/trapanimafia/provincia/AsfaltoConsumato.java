package it.trapanimafia.provincia;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The roads of the province as worn as the bulletin says (phase 20 [PV-5]): on a stretch whose surface is under {@link #CONSUMATO} there are holes with the patches of
 * the last repairs round them, the more the worse it is, always at the same places; when the works of the Consorzio have laid it again there is nothing left of them. The
 * cars go slowly over it.
 */
public final class AsfaltoConsumato {
	/** Under this the surface shows it. */
	static final int CONSUMATO = 42;
	/** How many blocks from one group of holes to the next, at most. */
	private static final double OGNI = 13;

	private AsfaltoConsumato() {
	}

	static void register() {
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> {
			StatoProvincia s = ProvinciaServer.seen;
			if (s == null) {
				return List.of();
			}
			CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
			return data == null ? null : buche(s, data, x0, z0, side);
		});
	}

	/** The holes of a square: a thing for each group. */
	public static List<SetUps.SetUp> buche(StatoProvincia s, CityRepository.Loaded data, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int r : data.index().roads(x0, z0, x0 + side, z0 + side)) {
			Road road = data.data().roads().get(r);
			boolean big = road.kind() == RoadKind.PRIMARY || road.kind() == RoadKind.SECONDARY || road.kind() == RoadKind.TERTIARY || road.kind() == RoadKind.UNCLASSIFIED;
			if (!big || road.layer() != 0 || road.hasFlag(CityEnums.FLAG_BRIDGE) || road.hasFlag(CityEnums.FLAG_TUNNEL)) {
				continue;
			}
			Polyline2 l = road.line();
			double half = road.widthDm() / 20.0, left = OGNI / 2;
			for (int i = 0; i + 1 < l.size(); i++) {
				double ax = l.x(i) / 10.0, az = l.z(i) / 10.0, dx = l.x(i + 1) / 10.0 - ax, dz = l.z(i + 1) / 10.0 - az, len = Math.hypot(dx, dz), at = left;
				for (; at < len; at += OGNI) {
					double x = ax + dx * at / len, z = az + dz * at / len;
					int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
					if (cx < x0 || cz < z0 || cx >= x0 + side || cz >= z0 + side) {
						continue;
					}
					Tratte.Tratta t = Tratte.vicina(x, z, 30);
					int surface = t == null ? 100 : s.fondo.getOrDefault(t.id(), 100);
					if (surface >= CONSUMATO || CityHash.at(cx, cz, 0xB0CA) % 100 >= 22 + (CONSUMATO - surface) * 2 || road.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE)) {
						continue;
					}
					double ux = dx / len, uz = dz / len;
					int bad = CONSUMATO - surface;
					out.add(SetUps.SetUp.loose(SetUps.FAR + "buca/" + cx + "," + cz, cx, cz, 0, 24, () -> gruppo(x, z, ux, uz, half, bad)));
				}
				left = at - len;
			}
		}
		return out;
	}

	/** A hole or two, and the patches that were put beside them. */
	private static Map<BlockPos, BlockState> gruppo(double x, double z, double ux, double uz, double half, int bad) {
		Map<BlockPos, BlockState> out = new LinkedHashMap<>();
		int seed = CityHash.at((int) Math.floor(x), (int) Math.floor(z), 0xB0CB), holes = 1 + seed % 100 * bad / 1600, patches = 2 + (seed >> 8) % 4;
		// where the wheels go, on one side or the other
		double lane = ((seed >> 12) % 2 == 0 ? 1 : -1) * half * (0.3 + (seed >> 14) % 100 / 100.0 * 0.45);
		for (int k = 0; k < holes + patches; k++) {
			int h = CityHash.at((int) Math.floor(x), (int) Math.floor(z), 0xB0D0 + k);
			double along = (h % 100 - 50) / 50.0 * (k < holes ? 1.4 : 3.2), across = Math.clamp(lane + ((h >> 8) % 100 - 50) / 50.0 * 1.6, -half + 0.6, half - 0.6);
			int cx = (int) Math.floor(x + ux * along - uz * across), cz = (int) Math.floor(z + uz * along + ux * across);
			BlockPos at = new BlockPos(cx, CityTerrain.streetY(cx, cz), cz);
			out.putIfAbsent(at, k < holes ? StradaBlock.at(Materiali.ASFALTO_BUCA.defaultBlockState(), 2) : StradaBlock.at(Materiali.ASFALTO_RATTOPPO.defaultBlockState(), StradaBlock.LOW));
		}
		return out;
	}

	/** How fast one goes there, of what one would: over the holes, through the water. */
	static float passo(double x, double z, long day, double hour) {
		if (Allagamenti.sotto(x, z, day, hour)) {
			return 0.35f;
		}
		StatoProvincia s = ProvinciaServer.seen;
		Tratte.Tratta t = s == null ? null : Tratte.vicina(x, z, 14);
		return t != null && s.fondo.getOrDefault(t.id(), 100) < Strade.BUCHE ? 0.72f : 1;
	}
}
