package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.vehicles.CestelloEntity;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Tree;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The crew of the public gardens (phase 19 [UL-35]): on the winter morning of a street (Potature), from eight to noon, when a player is there, the green
 * bucket truck stops by its trees, the chainsaw is heard, a third of the leaves of each crown comes down and the cut branches lie in a heap at the foot of
 * the trunk; before evening the crew has taken the heaps away; twelve days later the crowns are full again.
 */
final class Giardinieri {
	/** A leaf taken by the pruning: where, what it was, the day. */
	record Foglia(long pos, BlockState state, long day) {
		static final Codec<Foglia> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("pos").forGetter(Foglia::pos),
				BlockState.CODEC.fieldOf("state").forGetter(Foglia::state),
				Codec.LONG.fieldOf("day").forGetter(Foglia::day)
		).apply(i, Foglia::new));
	}

	record Data(List<Foglia> leaves, List<Long> heaps) {
		static final Data NONE = new Data(List.of(), List.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Foglia.CODEC.listOf().optionalFieldOf("leaves", List.of()).forGetter(Data::leaves),
				Codec.LONG.listOf().optionalFieldOf("heaps", List.of()).forGetter(Data::heaps)
		).apply(i, Data::new));
	}

	static final int NEAR = 30, FROM = 8, TO = 12, COLLECT = 17, WORK = 1500;

	private static final Set<String> DONE = new HashSet<>();
	private static CestelloEntity truck;
	private static long since;
	private static BlockPos sawing;

	private Giardinieri() {
	}

	static void register() {
		Riparo.mondo(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 100 == 71) {
				tick(level);
			}
		});
	}

	private static Data data(ServerLevel city) {
		return city.getServer().overworld().getAttachedOrElse(CivicFeature.POTATURE, Data.NONE);
	}

	private static void save(ServerLevel city, Data d) {
		city.getServer().overworld().setAttached(CivicFeature.POTATURE, d);
	}

	private static void tick(ServerLevel city) {
		CityRepository.Loaded data = CityRepository.get();
		if (data == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Data d = data(city);
		List<Foglia> leaves = new ArrayList<>(d.leaves());
		List<Long> heaps = new ArrayList<>(d.heaps());
		boolean changed = false;
		if (hour >= FROM && hour < TO) {
			for (ServerPlayer p : city.players()) {
				CityLocator.StreetHit hit = CityLocator.nearestStreet(data, p.getX(), p.getZ(), 12);
				if (hit == null || hit.name() == null || hit.name().isBlank() || !Potature.today(hit.name(), day) || !DONE.add(hit.name() + "@" + day)) {
					continue;
				}
				changed |= prune(city, data, hit, p, day, leaves, heaps);
			}
		}
		if (truck != null) {
			if (city.getGameTime() - since > WORK || truck.isRemoved()) {
				if (!truck.isRemoved()) {
					truck.discard();
				}
				truck = null;
				sawing = null;
			} else {
				truck.keep(truck.getX(), truck.getY(), truck.getZ(), truck.getYRot());
				if (sawing != null && city.getGameTime() % 300 == 71) {
					city.playSound(null, sawing, CivicFeature.MOTOSEGA, SoundSource.NEUTRAL, 1.0f, 1.0f);
				}
			}
		}
		// before evening the crew has taken the heaps away
		if (hour >= COLLECT && !heaps.isEmpty()) {
			for (int k = heaps.size() - 1; k >= 0; k--) {
				BlockPos at = BlockPos.of(heaps.get(k));
				if (city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) != null) {
					if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(city.getBlockState(at).getBlock()).getPath().equals("rami_potati")) {
						city.removeBlock(at, false);
					}
					heaps.remove(k);
					changed = true;
				}
			}
		}
		// twelve days later the crowns are full again
		for (int k = leaves.size() - 1; k >= 0; k--) {
			Foglia f = leaves.get(k);
			BlockPos at = BlockPos.of(f.pos());
			if (Potature.regrown(f.day(), day) && city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) != null) {
				if (city.getBlockState(at).isAir()) {
					city.setBlock(at, f.state(), Block.UPDATE_CLIENTS);
				}
				leaves.remove(k);
				changed = true;
			}
		}
		if (changed) {
			save(city, new Data(List.copyOf(leaves), List.copyOf(heaps)));
		}
	}

	/** The trees of a street near a player: a third of each crown down, a heap of branches at each foot, the truck and the chainsaw. */
	private static boolean prune(ServerLevel city, CityRepository.Loaded data, CityLocator.StreetHit street, ServerPlayer p, long day, List<Foglia> leaves, List<Long> heaps) {
		boolean any = false;
		BlockPos first = null;
		Block heap = ArrediInterni.all().get("rami_potati");
		for (Tree t : data.data().trees()) {
			int x = Math.floorDiv(t.xDm(), 10), z = Math.floorDiv(t.zDm(), 10);
			if (Math.abs(x - p.getX()) > NEAR || Math.abs(z - p.getZ()) > NEAR || !it.trapanimafia.world.Arrivo.ce(city, x - 5, z - 5, x + 5, z + 5)) {
				continue; // the whole crown, and a block beyond it: what one cuts the game looks at from all sides
			}
			CityLocator.StreetHit by = CityLocator.nearestStreet(data, x, z, 12);
			if (by == null || !street.name().equals(by.name())) {
				continue;
			}
			int y0 = CityTerrain.standY(x, z);
			int taken = 0;
			BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
			for (int dx = -4; dx <= 4; dx++) {
				for (int dz = -4; dz <= 4; dz++) {
					for (int y = y0 + 2; y <= y0 + 16; y++) {
						BlockState s = city.getBlockState(at.set(x + dx, y, z + dz));
						if (s.getBlock() instanceof LeavesBlock && Potature.thin(at.asLong())) {
							leaves.add(new Foglia(at.asLong(), s, day));
							city.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
							taken++;
						}
					}
				}
			}
			if (taken == 0) {
				continue;
			}
			any = true;
			first = first == null ? new BlockPos(x, y0, z) : first;
			// the heap of the cut branches at the foot of the trunk
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos cell = new BlockPos(x, y0 + 1, z).relative(side);
				if (heap != null && city.getBlockState(cell).isAir() && city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP)) {
					city.setBlock(cell, heap.defaultBlockState(), Block.UPDATE_ALL);
					heaps.add(cell.asLong());
					break;
				}
			}
		}
		if (first != null && truck == null) {
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, first.getX(), first.getZ(), 10);
			CestelloEntity t = VehiclesFeature.CESTELLO.create(city, EntitySpawnReason.EVENT);
			if (t != null && hit != null) {
				float yaw = (float) Math.toDegrees(Math.atan2(-(first.getX() - hit.x()), first.getZ() - hit.z())) + 90;
				t.keep(hit.x() + 0.5, CityTerrain.streetStandY(hit.x() + 0.5, hit.z() + 0.5), hit.z() + 0.5, yaw);
				t.green(true);
				city.addFreshEntity(t);
				t.open(true);
				truck = t;
				since = city.getGameTime();
				sawing = first.above(5);
				city.playSound(null, sawing, CivicFeature.MOTOSEGA, SoundSource.NEUTRAL, 1.0f, 1.0f);
			}
		}
		return any;
	}
}
