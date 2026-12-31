package it.trapanimafia.viaggi;

import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.core.provincia.Fermate.Mezzo;
import it.trapanimafia.world.Arrivo;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.mare.Navigazione;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/** Where one sets foot at the end of a trip in the province (phase 20): the free spot of the pavement, of the quay, of the square of the station nearest to the stop. */
final class Arrivi {
	private Arrivi() {
	}

	/** Takes a player to the stop of a place, and says the name of the stop. */
	static String porta(ServerPlayer p, String place, Mezzo mezzo) {
		ServerLevel level = TrapaniWorld.level(p.level().getServer());
		Fermate.Fermata f = place.equals(Rotte.TRAPANI) ? null : Fermate.of(place, mezzo);
		if (f == null) {
			Vec3 at = switch (mezzo) {
				case CORRIERA -> Provincia.terminal();
				case TRENO -> Gite.station();
				case NAVE -> Gite.quay(Navigazione.HYDROFOIL_A);
			};
			Arrivo.quando(p, level, at.x, at.z, q -> q.teleportTo(level, at.x, at.y, at.z, Set.of(), 90f, 0f, true));
			return switch (mezzo) {
				case CORRIERA -> "Terminal";
				case TRENO -> "Stazione";
				case NAVE -> "Porto";
			};
		}
		Arrivo.quando(p, level, f.x(), f.z(), q -> {
			Vec3 at = spot(level, f.x(), f.z());
			q.teleportTo(level, at.x, at.y, at.z, Set.of(), f.yaw(), 0f, true);
		});
		return f.nome();
	}

	/** The stops one is at, there. */
	static java.util.List<Rotte.Luogo> qui(String place, Mezzo mezzo) {
		Fermate.Fermata f = Fermate.of(place, mezzo);
		return f == null ? java.util.List.of() : Rotte.qui(f.x() + 0.5, f.z() + 0.5);
	}

	/** Somebody is on the way there: the place begins to be made. */
	static void prepara(ServerPlayer p, String place, Mezzo mezzo) {
		Fermate.Fermata f = place.equals(Rotte.TRAPANI) ? null : Fermate.of(place, mezzo);
		ServerLevel level = TrapaniWorld.level(p.level().getServer());
		if (f != null && level != null) {
			Arrivo.prepara(level, f.x(), f.z());
		}
	}

	/** The columns about a stop: the blocks, and the first free one over the highest thing that stops who walks. */
	interface Colonne {
		int alto(int x, int z);

		BlockState blocco(BlockPos at);
	}

	/** The nearest free spot under the open sky, on something dry: loads the ground there. */
	static Vec3 spot(ServerLevel level, int x, int z) {
		int[] at = posto(new Colonne() {
			@Override
			public int alto(int cx, int cz) {
				level.getChunk(cx >> 4, cz >> 4);
				return level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
			}

			@Override
			public BlockState blocco(BlockPos at) {
				return level.getBlockState(at);
			}
		}, level, x, z);
		double cx = at[0] + 0.5, cz = at[1] + 0.5;
		return new Vec3(cx, at[0] == x && at[1] == z ? CityTerrain.standY(cx, cz) : CityTerrain.surfaceY(level, cx, cz), cz);
	}

	/** The column of that spot, {x, z}; the stop itself when there is none for twenty blocks. */
	static int[] posto(Colonne world, net.minecraft.world.level.BlockGetter level, int x, int z) {
		for (int r = 0; r <= 22; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int cx = x + dx, cz = z + dz, top = world.alto(cx, cz);
					if (Math.abs(top - 1 - CityTerrain.streetY(cx, cz)) > 1) {
						continue; // a roof, a wall, a boat shed
					}
					BlockPos at = new BlockPos(cx, top, cz);
					BlockState ground = world.blocco(at.below());
					if (ground.getFluidState().isEmpty() && !ground.getCollisionShape(level, at.below()).isEmpty() && world.blocco(at).getCollisionShape(level, at).isEmpty()
							&& world.blocco(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
						return new int[] {cx, cz};
					}
				}
			}
		}
		return new int[] {x, z};
	}
}
