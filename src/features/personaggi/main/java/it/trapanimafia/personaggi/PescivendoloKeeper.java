package it.trapanimafia.personaggi;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.FishMarket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Keeps the fishmonger at his place in front of the Mercato del Pesce of the map: when a player comes near the market
 * and nobody is crying fish there, he is put in front of the middle arch of its exedra (FishMarket), his back to the
 * counters under the porch (on the nearest street, if the data have no fountain to find the exedra by); and if a block
 * ends up where he stands (a counter, a crate) he steps to the nearest free place. One for the whole city; he is
 * persistent, so the chunk keeps him when the player goes away, and he is only added once the chunk's entities are
 * loaded, so that he is never doubled.
 */
public final class PescivendoloKeeper {
	/** How often the keeper looks, in ticks. */
	static final int PERIOD = 40;
	/** How near a player must be to the market for the fishmonger to be there. */
	static final double PLAYER_RANGE = 64;
	/** How far an existing fishmonger may be from his place and still count as there. */
	static final double PLACE_RANGE = 32;

	/** The street point in front of the market and the yaw that turns his back to it; null until known. */
	private static volatile Spot spot;
	private static volatile Object spotOf;

	private record Spot(int x, int z, float yaw) {
	}

	private PescivendoloKeeper() {
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % PERIOD != 13) {
			return;
		}
		ServerLevel city = TrapaniWorld.level(server);
		Spot s = spot();
		if (city == null || s == null) {
			return;
		}
		BlockPos place = new BlockPos(s.x(), CityTerrain.standY(s.x(), s.z()), s.z());
		boolean near = false;
		for (ServerPlayer p : city.players()) {
			near |= p.position().distanceToSqr(Vec3.atCenterOf(place)) < PLAYER_RANGE * PLAYER_RANGE;
		}
		if (!near || !city.isPositionEntityTicking(place)) {
			return;
		}
		List<PescivendoloEntity> there = city.getEntitiesOfClass(PescivendoloEntity.class, new AABB(place).inflate(PLACE_RANGE));
		if (there.isEmpty()) {
			BlockPos stand = freeStand(city, place);
			if (stand != null) {
				PersonaggiFeature.summonPescivendolo(city, Vec3.atBottomCenterOf(stand), s.yaw());
			}
			return;
		}
		for (PescivendoloEntity man : there) {
			BlockPos at = man.blockPosition();
			if (!free(city, at)) {
				BlockPos stand = freeStand(city, at);
				if (stand != null) {
					man.snapTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, man.getYRot(), 0f);
				}
			}
		}
	}

	/** The fishmonger's place: the street point in front of the market, facing out of it. */
	public static BlockPos place() {
		Spot s = spot();
		return s == null ? null : new BlockPos(s.x(), CityTerrain.standY(s.x(), s.z()), s.z());
	}

	private static Spot spot() {
		CityRepository.Loaded data = CityRepository.get();
		if (data == null) {
			return null;
		}
		if (spotOf != data) {
			spot = find(data);
			spotOf = data;
		}
		return spot;
	}

	private static Spot find(CityRepository.Loaded data) {
		// in front of the middle arch of the exedra, his back to the counters, looking at the fountain of the square
		FishMarket exedra = FishMarket.of(data.data());
		if (exedra != null) {
			double[] v = exedra.vendor();
			return new Spot((int) Math.floor(v[0]), (int) Math.floor(v[1]), (float) (Mth.atan2(-v[2], v[3]) * Mth.RAD_TO_DEG));
		}
		int[] at = CityLocator.landmarkArrival(data, CityEnums.Landmark.MERCATO_PESCE);
		if (at == null) {
			return null;
		}
		float yaw = 0f;
		for (var b : data.data().buildings()) {
			if (b.landmark() == CityEnums.Landmark.MERCATO_PESCE) {
				Polygon2 shape = b.shape();
				double[] c = shape.centroid();
				// his back to the loggia: he looks from the building out towards the street
				double dx = at[0] + 0.5 - c[0] / 10.0, dz = at[1] + 0.5 - c[1] / 10.0;
				if (dx * dx + dz * dz > 1e-6) {
					yaw = (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
				}
				break;
			}
		}
		return new Spot(at[0], at[1], yaw);
	}

	/** Feet and head in the air, something to stand on underneath. */
	static boolean free(ServerLevel level, BlockPos feet) {
		return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
				&& level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
				&& !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty();
	}

	/** The free place nearest to {@code from}, a step up or down allowed, within four blocks; null if there is none. */
	public static BlockPos freeStand(ServerLevel level, BlockPos from) {
		for (int r = 0; r <= 4; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					for (int dy : new int[] {0, 1, -1}) {
						BlockPos p = from.offset(dx, dy, dz);
						if (free(level, p)) {
							return p;
						}
					}
				}
			}
		}
		return null;
	}
}
