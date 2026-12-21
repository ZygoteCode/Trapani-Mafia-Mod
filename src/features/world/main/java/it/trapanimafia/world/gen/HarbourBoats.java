package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Fishing boats moored along the real piers of the harbour and in the marinas (OpenStreetMap), created with the
 * chunk as real boats: on the water beside a pier every few blocks, parallel to it, the painted gozzi of Trapani.
 * Deterministic: the same boats in the same places in every world.
 */
public final class HarbourBoats {
	/**
	 * The gozzi of the furniture (E-57), one kind for each colour, looked up by name; the boats of the game without them.
	 * Not a static field: the mooring spots must be computable without the game registries, in tests.
	 */
	private static EntityType<?>[] kinds() {
		List<EntityType<?>> gozzi = new ArrayList<>();
		for (String colour : new String[] {"azzurro", "rosso", "verde", "giallo"}) {
			net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(it.trapanimafia.core.TrapaniIds.id("gozzo_" + colour)).ifPresent(gozzi::add);
		}
		return gozzi.isEmpty() ? new EntityType<?>[] {EntityTypes.BIRCH_BOAT, EntityTypes.SPRUCE_BOAT, EntityTypes.CHERRY_BOAT} : gozzi.toArray(EntityType<?>[]::new);
	}
	private static final double SPACING = 6.0;

	private HarbourBoats() {
	}

	/** Mooring spots (x, z, yaw) whose cell lies in the chunk. Pure apart from the water check done by the caller. */
	public static List<double[]> spots(CityData data, it.trapanimafia.world.CityIndex index, int x0, int z0) {
		List<double[]> out = new ArrayList<>();
		for (int ri : index.roads(x0 - 12, z0 - 12, x0 + 27, z0 + 27)) {
			Road r = data.roads().get(ri);
			if (r.kind() != RoadKind.PIER || r.line().size() < 2) {
				continue;
			}
			Polyline2 l = r.line();
			double side = HarbourWorks.floating(r) ? HarbourWorks.BERTH : Math.max(1.0, r.widthDm() / 20.0) + 1.6;
			int k = 0;
			for (int i = 1; i < l.size(); i++) {
				double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, bx = l.x(i) / 10.0, bz = l.z(i) / 10.0;
				double len = Math.hypot(bx - ax, bz - az);
				if (len < 1e-6) {
					continue;
				}
				double ux = (bx - ax) / len, uz = (bz - az) / len;
				for (double s = SPACING / 2; s < len; s += SPACING, k++) {
					for (int sign : new int[]{1, -1}) {
						// about half of the berths are taken
						if (CityHash.at((int) r.osmRef() + k, sign, 4071) % 100 >= 50) {
							continue;
						}
						double x = ax + ux * s - uz * side * sign, z = az + uz * s + ux * side * sign;
						if (x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16 && free(data, x, z, ux, uz)) {
							out.add(new double[]{x, z, Math.toDegrees(Math.atan2(-ux, uz))});
						}
					}
				}
			}
		}
		for (int pi : index.pois(x0 - 14, z0 - 14, x0 + 29, z0 + 29)) {
			Poi p = data.pois().get(pi);
			if (p.kind() != PoiKind.MARINA) {
				continue;
			}
			for (int n = 0; n < 8; n++) {
				double a = Math.toRadians(n * 45 + 10), d = 5 + (n % 3) * 3;
				double x = p.blockX() + Math.cos(a) * d, z = p.blockZ() + Math.sin(a) * d;
				if (x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16) {
					out.add(new double[]{x, z, n * 45.0});
				}
			}
		}
		// along the quays of the small ports of the province (phase 20 [PV-37])
		if (Porti.at(x0 + 8, z0 + 8) != null || Porti.at(x0, z0) != null || Porti.at(x0 + 15, z0 + 15) != null) {
			for (Porti.Ormeggio o : Porti.barche(data, index).gozzi()) {
				if (o.x() >= x0 && o.x() < x0 + 16 && o.z() >= z0 && o.z() < z0 + 16) {
					out.add(new double[]{o.x(), o.z(), o.yaw()});
				}
			}
		}
		return out;
	}

	/** Whether a hull five blocks long along (ux, uz) has only water under it: no quay, no boards, no pile of another pontoon. */
	private static boolean free(CityData data, double x, double z, double ux, double uz) {
		HarbourWorks works = HarbourWorks.of(data);
		for (double along = -2.5; along <= 2.5; along += 1.25) {
			for (double across = -0.9; across <= 0.9; across += 0.9) {
				int bx = (int) Math.floor(x + ux * along - uz * across), bz = (int) Math.floor(z + uz * along + ux * across);
				if (data.landMask().isLand(bx, bz) || works.floor(bx, bz) > 0 || works.pile(bx, bz)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Adds the boats of the region's centre chunk. */
	static void spawn(WorldGenRegion region) {
		ChunkPos c = region.getCenter();
		int x0 = c.getMinBlockX(), z0 = c.getMinBlockZ();
		CityRepository.Loaded city = CityRepository.at(x0, z0);
		if (city == null) {
			return;
		}
		int i = 0;
		for (double[] s : spots(city.data(), city.index(), x0, z0)) {
			BlockPos water = BlockPos.containing(s[0], TrapaniGrid.SEA_SURFACE_Y, s[1]);
			if (!region.getBlockState(water).is(Blocks.WATER) || !region.getBlockState(water.above()).isAir()) {
				continue;
			}
			EntityType<?>[] kinds = kinds();
			EntityType<?> kind = kinds[Math.floorMod(CityHash.at(water.getX(), water.getZ(), 77), kinds.length)];
			net.minecraft.world.level.ServerLevelAccessor accessor = region;
			Entity boat = kind.create(accessor.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
			if (boat == null) {
				continue;
			}
			boat.snapTo(water.getX() + 0.5, TrapaniGrid.SEA_SURFACE_Y + 1, water.getZ() + 0.5, (float) s[2], 0f);
			region.addFreshEntity(boat);
			i++;
		}
		if (i > 0) {
			GenerationStats.boats.addAndGet(i);
		}
	}
}
