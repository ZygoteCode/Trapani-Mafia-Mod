package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.CompattatoreEntity;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.route.RouteFinder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The door-to-door collection one sees (phase 19 [UL-1, UL-2]): in the evening, by the front doors near the players, the bin of the day goes out, of
 * the colour of its fraction (RifiutiCalendario); at eight the phone says which one it is; in the hours of the collection — that same evening in the old
 * town, at dawn elsewhere — the green truck goes round along the real streets, stops by the bins and the lifter tips them; what nobody has seen taken is
 * gone at the end of the hours anyway.
 */
final class Rifiuti {
	/** How near a player the bins go out, how many at a time, how near a bin must be to its stop, how far the truck goes at a tick, how long it stops. */
	static final double NEAR = 40, PACE = 0.13, REACH = 6;
	static final int DOORS = 16, STOP = 50, ROUND = 10;

	/** The bins in the street: where, of which quarter, put out on which evening. */
	record Data(long out, List<Long> bins, List<String> quarters) {
		static final Data NONE = new Data(Long.MIN_VALUE, List.of(), List.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.optionalFieldOf("out", Long.MIN_VALUE).forGetter(Data::out),
				Codec.LONG.listOf().optionalFieldOf("bins", List.of()).forGetter(Data::bins),
				Codec.STRING.listOf().optionalFieldOf("quarters", List.of()).forGetter(Data::quarters)
		).apply(i, Data::new));
	}

	/** A round of the truck: the way, how far along it is, where it stops and which bins each stop takes. */
	static final class Giro {
		final List<double[]> path;
		final double[] at;
		final double[] stops;
		final List<List<Long>> bins;
		double done;
		int next;
		long paused = Long.MIN_VALUE;
		CompattatoreEntity truck;

		Giro(List<double[]> path, double[] stops, List<List<Long>> bins) {
			this.path = path;
			this.stops = stops;
			this.bins = bins;
			this.at = new double[path.size()];
			for (int k = 1; k < path.size(); k++) {
				at[k] = at[k - 1] + Math.hypot(path.get(k)[0] - path.get(k - 1)[0], path.get(k)[1] - path.get(k - 1)[1]);
			}
		}

		double length() {
			return at[at.length - 1];
		}
	}

	private static final Set<Long> DONE = new HashSet<>();
	/** The bins the truck has taken today: no second round for them. */
	private static final Set<Long> COLLECTED = new HashSet<>();
	private static final Map<UUID, Long> TOLD = new HashMap<>();
	private static long doorsDay = Long.MIN_VALUE;
	private static Giro giro;
	private static CompletableFuture<Giro> planning;

	private Rifiuti() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != it.trapanimafia.world.TrapaniWorld.LEVEL) {
				return;
			}
			if (giro != null) {
				drive(level);
			}
			if (level.getGameTime() % 40 == 21) {
				tick(level);
			}
		});
	}

	private static Data data(ServerLevel city) {
		return city.getServer().overworld().getAttachedOrElse(CivicFeature.RIFIUTI, Data.NONE);
	}

	private static void save(ServerLevel city, Data d) {
		city.getServer().overworld().setAttached(CivicFeature.RIFIUTI, d);
	}

	/** The quarter of somebody at a place, by name (the calendar is by quarter). */
	static String quarter(double x, double z) {
		return Quartiere.at(x, z).name();
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		remind(city, day, hour);
		Data d = data(city);
		if (hour >= RifiutiCalendario.OUT) {
			d = putOut(city, d, day, hour);
		}
		collect(city, d, day, hour);
	}

	/** At eight in the evening the phone says which bin goes out tonight, by the quarter of home (or where one is). */
	private static void remind(ServerLevel city, long day, double hour) {
		if (hour < RifiutiCalendario.OUT || hour >= RifiutiCalendario.OUT + 1) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (TOLD.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			TOLD.put(p.getUUID(), day);
			double x = p.getX(), z = p.getZ();
			var family = FactionsFeature.profile(p).family();
			Resident mother = family.isEmpty() ? null : ResidentsFeature.resident(family.getFirst());
			if (mother != null && mother.home() != null) {
				x = mother.home().doorX();
				z = mother.home().doorZ();
			}
			String q = quarter(x, z), f = RifiutiCalendario.fraction(q, day);
			if (f != null) {
				PhoneService.notify(p, Component.translatable("trapani_mafia.rifiuti.mittente"), "comune", Component.translatable(RifiutiCalendario.evening(q)
						? "trapani_mafia.rifiuti.stasera_sera" : "trapani_mafia.rifiuti.stasera_alba", Component.translatable("trapani_mafia.rifiuti.frazione." + f)));
			}
		}
	}

	/** The bins of the evening go out by the doors near the players, a few at a time. */
	private static Data putOut(ServerLevel city, Data d, long day, double hour) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return d;
		}
		if (doorsDay != day) {
			doorsDay = day;
			DONE.clear();
			COLLECTED.clear();
		}
		List<Long> bins = new ArrayList<>(d.out() == day ? d.bins() : List.of());
		List<String> quarters = new ArrayList<>(d.out() == day ? d.quarters() : List.of());
		if (d.out() != day && !d.bins().isEmpty()) {
			// yesterday's bins that nobody took: they are gone
			clear(city, d.bins());
		}
		int placed = 0;
		for (ServerPlayer p : city.players()) {
			for (Resident r : census.residents()) {
				if (placed >= DOORS) {
					break;
				}
				if (!r.alive || r.home() == null || Math.abs(r.home().doorX() - p.getX()) > NEAR || Math.abs(r.home().doorZ() - p.getZ()) > NEAR) {
					continue;
				}
				long door = BlockPos.asLong(r.home().doorX(), 0, r.home().doorZ());
				if (!DONE.add(door)) {
					continue;
				}
				String q = quarter(r.home().doorX(), r.home().doorZ()), f = RifiutiCalendario.fraction(q, day);
				if (f == null || !RifiutiCalendario.standing(q, day, day, hour)) {
					continue;
				}
				BlockPos at = place(city, r.home().doorX(), r.home().doorZ(), RifiutiCalendario.colour(f));
				if (at != null) {
					bins.add(at.asLong());
					quarters.add(q);
					placed++;
				}
			}
		}
		Data next = new Data(day, List.copyOf(bins), List.copyOf(quarters));
		if (placed > 0 || d.out() != day) {
			save(city, next);
		}
		return next;
	}

	/** A bin by a door: in the open, on firm ground, not before the door itself. */
	private static BlockPos place(ServerLevel city, int x, int z, String colour) {
		if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return null;
		}
		Block bin = it.trapanimafia.arredi.ArrediInterni.all().get("mastello_" + colour);
		if (bin == null) {
			return null;
		}
		int y = CityTerrain.standY(x, z) + 1;
		for (int r = 1; r <= 2; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					BlockPos cell = new BlockPos(x + dx, y, z + dz);
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r || Math.abs(dx) + Math.abs(dz) < 2 || !city.getBlockState(cell).isAir() || !city.getBlockState(cell.above()).isAir()
							|| !city.canSeeSky(cell) || !city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP)) {
						continue;
					}
					city.setBlock(cell, bin.defaultBlockState(), Block.UPDATE_ALL);
					return cell;
				}
			}
		}
		return null;
	}

	private static void clear(ServerLevel city, List<Long> bins) {
		for (long at : bins) {
			BlockPos pos = BlockPos.of(at);
			if (city.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null
					&& net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(city.getBlockState(pos).getBlock()).getPath().startsWith("mastello_")) {
				city.removeBlock(pos, false);
			}
		}
	}

	/** In the hours of the collection the truck goes round the bins near a player; the bins of quarters whose hours are over are gone. */
	private static void collect(ServerLevel city, Data d, long day, double hour) {
		if (d.bins().isEmpty()) {
			return;
		}
		List<Long> keep = new ArrayList<>(), due = new ArrayList<>(), over = new ArrayList<>();
		List<String> keepQ = new ArrayList<>();
		for (int k = 0; k < d.bins().size(); k++) {
			String q = d.quarters().get(k);
			if (RifiutiCalendario.collecting(q, d.out(), day, hour)) {
				long bin = d.bins().get(k);
				BlockPos pos = BlockPos.of(bin);
				boolean there = city.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null
						|| net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(city.getBlockState(pos).getBlock()).getPath().startsWith("mastello_");
				if (there && !COLLECTED.contains(bin)) {
					due.add(bin);
				}
			} else if (!RifiutiCalendario.standing(q, d.out(), day, hour)) {
				over.add(d.bins().get(k));
				continue;
			}
			keep.add(d.bins().get(k));
			keepQ.add(d.quarters().get(k));
		}
		if (!over.isEmpty()) {
			clear(city, over);
			save(city, new Data(d.out(), List.copyOf(keep), List.copyOf(keepQ)));
		}
		if (planning != null && planning.isDone()) {
			giro = planning.join();
			planning = null;
		}
		if (due.isEmpty() || giro != null || planning != null) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			List<Long> near = due.stream().filter(b -> BlockPos.of(b).distSqr(p.blockPosition()) < 64 * 64).limit(ROUND).toList();
			if (!near.isEmpty()) {
				CityRepository.Loaded data = CityRepository.get();
				double px = p.getX(), pz = p.getZ();
				planning = CompletableFuture.supplyAsync(() -> plan(data, near, px, pz), Util.backgroundExecutor()).exceptionally(e -> null);
				return;
			}
		}
	}

	/** The round for some bins: from a street out of sight, by each bin in turn, nearest first, and away. Worked out aside. */
	static Giro plan(CityRepository.Loaded data, List<Long> bins, double px, double pz) {
		List<int[]> stops = new ArrayList<>();
		List<List<Long>> taken = new ArrayList<>();
		List<Long> left = new ArrayList<>(bins);
		double x = px, z = pz;
		while (!left.isEmpty()) {
			final double fx = x, fz = z;
			long next = left.stream().min(java.util.Comparator.comparingDouble(b -> Math.hypot(BlockPos.of(b).getX() - fx, BlockPos.of(b).getZ() - fz))).orElseThrow();
			left.remove(next);
			BlockPos b = BlockPos.of(next);
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, b.getX(), b.getZ(), 14);
			if (hit == null) {
				continue;
			}
			// bins on the same stretch of street are taken at one stop
			if (!stops.isEmpty() && Math.hypot(stops.getLast()[0] - hit.x(), stops.getLast()[1] - hit.z()) < 4) {
				taken.getLast().add(next);
			} else {
				stops.add(new int[] {hit.x(), hit.z()});
				taken.add(new ArrayList<>(List.of(next)));
			}
			x = b.getX();
			z = b.getZ();
		}
		if (stops.isEmpty()) {
			return null;
		}
		double away = Math.atan2(stops.getFirst()[1] - pz, stops.getFirst()[0] - px);
		CityLocator.StreetHit from = CityLocator.nearestStreet(data, stops.getFirst()[0] + Math.cos(away) * 50, stops.getFirst()[1] + Math.sin(away) * 50, 40);
		CityLocator.StreetHit to = CityLocator.nearestStreet(data, stops.getLast()[0] - Math.cos(away) * 50, stops.getLast()[1] - Math.sin(away) * 50, 40);
		if (from == null || to == null) {
			return null;
		}
		List<double[]> path = new ArrayList<>();
		double[] marks = new double[stops.size()];
		int[] here = {from.x(), from.z()};
		for (int k = 0; k <= stops.size(); k++) {
			int[] there = k < stops.size() ? stops.get(k) : new int[] {to.x(), to.z()};
			List<double[]> leg = RouteFinder.drive(data.data(), data.index(), here[0], here[1], there[0], there[1]);
			if (leg.isEmpty()) {
				return null;
			}
			path.addAll(path.isEmpty() ? leg : leg.subList(1, leg.size()));
			if (k < stops.size()) {
				marks[k] = RouteFinder.length(path);
			}
			here = there;
		}
		return path.size() < 2 || RouteFinder.length(path) > 1200 ? null : new Giro(path, marks, taken);
	}

	/** Every tick: the truck along its way, stopping at the bins. */
	private static void drive(ServerLevel city) {
		Giro g = giro;
		long now = city.getGameTime();
		if (g.paused != Long.MIN_VALUE && now < g.paused) {
			return;
		}
		if (g.paused != Long.MIN_VALUE) {
			g.paused = Long.MIN_VALUE;
			if (g.truck != null) {
				g.truck.open(false);
			}
		}
		g.done += PACE;
		if (g.done >= g.length()) {
			if (g.truck != null) {
				g.truck.discard();
			}
			giro = null;
			return;
		}
		int k = 1;
		while (k < g.at.length - 1 && g.at[k] < g.done) {
			k++;
		}
		double[] a = g.path.get(k - 1), b = g.path.get(k);
		double seg = Math.max(1e-6, g.at[k] - g.at[k - 1]), t = (g.done - g.at[k - 1]) / seg;
		double x = a[0] + (b[0] - a[0]) * t, z = a[1] + (b[1] - a[1]) * t;
		float yaw = (float) Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[1] - a[1]));
		if (g.truck == null || g.truck.isRemoved()) {
			if (city.getChunkSource().getChunkNow((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4) == null) {
				return;
			}
			g.truck = VehiclesFeature.COMPATTATORE.create(city, EntitySpawnReason.EVENT);
			if (g.truck == null) {
				giro = null;
				return;
			}
			g.truck.keep(x, CityTerrain.streetStandY(x, z), z, yaw);
			city.addFreshEntity(g.truck);
		}
		g.truck.keep(x, CityTerrain.streetStandY(x, z), z, yaw);
		// a stop: the lifter tips the bins of this stretch, one sound for each
		if (g.next < g.stops.length && g.done >= g.stops[g.next]) {
			g.truck.open(true);
			g.paused = now + STOP;
			for (long bin : g.bins.get(g.next)) {
				BlockPos pos = BlockPos.of(bin);
				COLLECTED.add(bin);
				if (pos.distSqr(g.truck.blockPosition()) < (REACH + 4) * (REACH + 4)) {
					clear(city, List.of(bin));
					city.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.9f, 0.7f);
				}
			}
			g.next++;
		}
	}
}
