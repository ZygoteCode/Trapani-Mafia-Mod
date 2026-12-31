package it.trapanimafia.world.live;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * What is put up in the streets for some hours and taken away (NC-17): the stalls of the Thursday market, the stands of the feasts,
 * the stage of a concert, the chairs before the doors of a summer evening. A thing goes up only where a player is near enough to
 * see it, only on free ground, whole or not at all; it comes down at its hour, taking away only its own blocks that are still as it
 * put them, and whoever has broken or changed one keeps it so. What is up is written in the world's save: after a stop, a crash or a
 * jump of the clock it still comes down. Server thread only.
 */
public final class SetUps {
	/**
	 * One thing to put up on a day.
	 *
	 * @param id     its name, the same every day it is there
	 * @param x      about where it is
	 * @param from   from which hour to which (the day ends at 24)
	 * @param blocks its blocks in the world, asked for only when it goes up
	 * @param others where else it may stand, in order, when its place is taken by a tree or a pole
	 * @param loose  whether it has no shape of its own, like earth that has slid or water that stands: the blocks that do not find their room are left out
	 */
	public record SetUp(String id, int x, int z, double from, double to, Supplier<Map<BlockPos, BlockState>> blocks, List<Supplier<Map<BlockPos, BlockState>>> others, boolean loose) {
		public SetUp(String id, int x, int z, double from, double to, Supplier<Map<BlockPos, BlockState>> blocks) {
			this(id, x, z, from, to, blocks, List.of());
		}

		public SetUp(String id, int x, int z, double from, double to, Supplier<Map<BlockPos, BlockState>> blocks, List<Supplier<Map<BlockPos, BlockState>>> others) {
			this(id, x, z, from, to, blocks, others, false);
		}

		/** Something with no shape of its own: it goes where there is room (phase 20 [PV-7]). */
		public static SetUp loose(String id, int x, int z, double from, double to, Supplier<Map<BlockPos, BlockState>> blocks) {
			return new SetUp(id, x, z, from, to, blocks, List.of(), true);
		}

		/** The same thing, that where it finds no room goes where another one would. */
		public SetUp oppure(SetUp other) {
			List<Supplier<Map<BlockPos, BlockState>>> all = new ArrayList<>(others);
			all.add(other.blocks);
			all.addAll(other.others);
			return new SetUp(id, x, z, from, to, blocks, List.copyOf(all), loose);
		}

		/** The same as it is, some steps this way or that where its own place is taken by a tree or a pole, on ground a block higher or lower too: the nearest first. For what does not stand by a street. */
		public SetUp vicino(int reach) {
			List<int[]> steps = new ArrayList<>();
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					if (dx * dx + dz * dz <= reach * reach) {
						for (int dy : new int[] {0, 1, -1}) {
							if (dx != 0 || dz != 0 || dy != 0) {
								steps.add(new int[] {dx, dy, dz});
							}
						}
					}
				}
			}
			steps.sort(java.util.Comparator.comparingInt((int[] d) -> d[0] * d[0] + 2 * d[1] * d[1] + d[2] * d[2]).thenComparingInt(d -> d[0]).thenComparingInt(d -> d[2]).thenComparingInt(d -> d[1]));
			List<Supplier<Map<BlockPos, BlockState>>> more = new ArrayList<>(others);
			for (int[] d : steps) {
				more.add(() -> {
					Map<BlockPos, BlockState> out = new LinkedHashMap<>();
					blocks.get().forEach((at, state) -> out.put(at.offset(d[0], d[1], d[2]), state));
					return out;
				});
			}
			return new SetUp(id, x, z, from, to, blocks, List.copyOf(more), loose);
		}

		/** Its blocks at the first of its places that is free, among those that can be looked at now; null where none is. */
		public Map<BlockPos, BlockState> fitting(BlockGetter world, java.util.function.Predicate<Map<BlockPos, BlockState>> loaded) {
			Map<BlockPos, BlockState> first = blocks.get();
			if (loose) {
				Map<BlockPos, BlockState> some = adapted(world, first);
				return some.size() * 3 >= first.size() && !some.isEmpty() ? some : null;
			}
			if (!first.isEmpty() && fits(world, first)) {
				return first;
			}
			for (Supplier<Map<BlockPos, BlockState>> other : others) {
				Map<BlockPos, BlockState> there = other.get();
				if (!there.isEmpty() && loaded.test(there) && fits(world, there)) {
					return there;
				}
			}
			return null;
		}
	}

	/** Who has things to put up: those of a day. */
	@FunctionalInterface
	public interface Provider {
		List<SetUp> of(long day);
	}

	/** Who has things to put up all over the province: asked for a square of the world when a player gets near it. Null when it cannot say yet: it is asked again (phase 20 [PV-7]). */
	@FunctionalInterface
	public interface Around {
		List<SetUp> of(long day, int x0, int z0, int side);
	}

	/** One block that was put there; and, where it took the place of something (the ground of a street, a slope, some grass), what there was. */
	record Placed(long pos, BlockState state, java.util.Optional<BlockState> was) {
		static final Codec<Placed> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("p").forGetter(Placed::pos), BlockState.CODEC.fieldOf("s").forGetter(Placed::state),
				BlockState.CODEC.optionalFieldOf("w").forGetter(Placed::was)).apply(i, Placed::new));

		Placed(long pos, BlockState state) {
			this(pos, state, java.util.Optional.empty());
		}
	}

	/** Whether a block of an open shop takes the place of the rolling shutter that hides it at night (phase 22): when it goes the shutter is down again. */
	private static boolean apre(BlockState there, BlockState state) {
		return nome(there).equals("serranda") && nome(state).startsWith("bottega_aperta_");
	}

	private static String nome(BlockState s) {
		return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	/** Whether a block of a thing takes the place of the carriageway itself: a hole, asphalt laid again (phase 19 [UL-19]). */
	private static boolean digs(BlockState there, BlockState state) {
		return apre(there, state) || state.hasProperty(StradaBlock.ALTEZZA) && there.hasProperty(StradaBlock.ALTEZZA) && !StradaBlock.slope(there);
	}

	/** Whether the carriageway comes up to what stands on it; not to the water, that fills it to the kerbs. */
	public static boolean lifts(SetUp s, BlockState state) {
		return !s.loose() || !state.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
	}

	/** The blocks of a thing without a shape that find their room, from the ground up: earth lies on the pieces of a slope too, and on the earth under it. */
	static Map<BlockPos, BlockState> adapted(BlockGetter world, Map<BlockPos, BlockState> blocks) {
		Map<BlockPos, BlockState> out = new LinkedHashMap<>();
		blocks.entrySet().stream().sorted(java.util.Comparator.comparingInt(e -> e.getKey().getY())).forEach(e -> {
			BlockPos at = e.getKey(), under = at.below();
			BlockState there = world.getBlockState(at), state = e.getValue();
			if (digs(there, state)) {
				out.put(at, state);
			} else if ((there.canBeReplaced() && there.getFluidState().isEmpty() || StradaBlock.slope(there) && state.isCollisionShapeFullBlock(world, at))
					&& (out.containsKey(under) || world.getBlockState(under).isFaceSturdy(world, under, Direction.UP))) {
				out.put(at, state);
			}
		});
		return out;
	}

	/** What is up: on which day, until when, with which blocks. */
	record Up(long day, double from, double to, List<Placed> blocks) {
		static final Codec<Up> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("day").forGetter(Up::day), Codec.DOUBLE.fieldOf("from").forGetter(Up::from),
				Codec.DOUBLE.fieldOf("to").forGetter(Up::to), Placed.CODEC.listOf().fieldOf("blocks").forGetter(Up::blocks)).apply(i, Up::new));

		boolean due(long today, double hour) {
			return today != day || hour >= to || hour < from - 0.02;
		}

		/** Whether it is there from midnight to midnight. */
		boolean sempre() {
			return from <= 0 && to >= 24;
		}
	}

	/** What is saved with the world; apart, because it can be registered only inside the game. */
	private static final class Saved {
		static final AttachmentType<Map<String, Up>> STANDING = AttachmentRegistry.create(TrapaniIds.id("set_ups"),
				builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Up.CODEC)));
	}

	/** How near a player must be for a thing to go up, and how many go up in a tenth of a second. */
	private static final double NEAR = 110;
	private static final int AT_ONCE = 3;

	private static final List<Provider> PROVIDERS = new CopyOnWriteArrayList<>();
	private static final List<Around> AROUND = new CopyOnWriteArrayList<>();
	/** The things of today of who is asked square by square, as far as they have been asked for. */
	private static final Map<Long, List<SetUp>> found = new HashMap<>();
	/** Whether some square about a player is still to be asked for. */
	private static boolean asking;
	private static Map<String, Up> standing;
	/** The things of today by the square of the city they are in: only those about the players are looked at. */
	private static Map<Long, List<SetUp>> today = Map.of();
	private static final int CELL = 128;
	/** The things of today by their name. */
	private static Map<String, SetUp> names = new HashMap<>();
	private static long day = Long.MIN_VALUE;
	/** What found its place taken today: not asked again. */
	private static final Set<String> refused = new HashSet<>();
	/** What has found no place yet, because the ground about it had not come: when it is tried again, and how many times it has been. Who arrives all at once found the street empty for the whole day (phase 33). */
	private static final Map<String, int[]> aspetta = new HashMap<>();
	private static final int RIPROVA = 20, VOLTE = 30;
	private static int ticks;
	private static java.util.concurrent.CompletableFuture<Void> ready = java.util.concurrent.CompletableFuture.completedFuture(null);

	/** For the autotest: how many things have gone up and come down since the server started. */
	public static long raised, removed;

	private SetUps() {
	}

	public static void register(Provider provider) {
		if (!PROVIDERS.contains(provider)) { // a feature that starts twice, as in the tests, does not put everything up twice
			PROVIDERS.add(provider);
		}
	}

	/** Whoever has things all over the province; their names begin with {@link #FAR}. */
	public static void register(Around provider) {
		if (!AROUND.contains(provider)) {
			AROUND.add(provider);
		}
	}

	/** How the names of the things of an {@link Around} begin. */
	public static final String FAR = "~";

	public static void init() {
		TrapaniMafiaMod.LOGGER.debug("Allestimenti salvati in {}", Saved.STANDING.identifier());
		// the first time the doors, the beaches and the streets of the whole city are gone through: half a second, not in a tick of the game
		ServerLifecycleEvents.SERVER_STARTING.register(server -> ready = java.util.concurrent.CompletableFuture.runAsync(() -> of(0), net.minecraft.util.Util.backgroundExecutor()));
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && ++ticks % 2 == 0) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			standing = null;
			today = Map.of();
			found.clear();
			day = raccolta = Long.MIN_VALUE;
			refused.clear();
			aspetta.clear();
			raised = removed = 0;
		});
	}

	/** The things of a day of the whole city, once everybody has said what there is; null before that. For the reviews in the game. */
	public static List<SetUp> oggi(long now) {
		return day != now ? null : today.values().stream().flatMap(List::stream).toList();
	}

	/** Whether a thing is one of today's: what depends on how the town is may be over since somebody asked for it. */
	public static boolean previsto(String id) {
		return names.containsKey(id);
	}

	/** Whether a thing is up now. */
	public static boolean up(String id) {
		return standing != null && standing.containsKey(id);
	}

	/** Where a thing that is up has its first block, or null: it may have found its room a little farther than where it was meant to be. */
	public static BlockPos dove(String id) {
		Up up = standing == null ? null : standing.get(id);
		return up == null || up.blocks().isEmpty() ? null : BlockPos.of(up.blocks().getFirst().pos());
	}

	/** The names of what is up now, for the tests in the game. */
	public static java.util.Set<String> nomi() {
		return standing == null ? java.util.Set.of() : java.util.Set.copyOf(standing.keySet());
	}

	/** How many of the things whose name begins so are up. */
	public static int count(String prefix) {
		return standing == null ? 0 : (int) standing.keySet().stream().filter(k -> k.startsWith(prefix)).count();
	}

	/** Something more for today, that nobody had foreseen this morning: it goes up as soon as a player is near. */
	public static void add(SetUp s) {
		if (raccolta != Long.MIN_VALUE) {
			raccolte.add(s);
		}
		if (today instanceof HashMap<Long, List<SetUp>> some && names.putIfAbsent(s.id(), s) == null) {
			some.computeIfAbsent(cell(Math.floorDiv(s.x(), CELL), Math.floorDiv(s.z(), CELL)), k -> new ArrayList<>()).add(s);
		}
	}

	/** What was added is over before its hour: it comes down within the second. */
	public static void toglie(String id) {
		if (names.remove(id) != null && today instanceof HashMap<Long, List<SetUp>> some) {
			some.values().forEach(l -> l.removeIf(s -> s.id().equals(id)));
			if (id.startsWith(FAR)) { // one of those asked for square by square: the mud somebody has shovelled away
				found.values().forEach(l -> l.removeIf(s -> s.id().equals(id)));
			}
		}
		refused.remove(id);
	}

	/** Everything of today is asked for again: an event has been forced. */
	public static void again() {
		day = raccolta = Long.MIN_VALUE;
	}

	/** The day whose things are being gathered; who has still to be asked; what the others have said. */
	private static long raccolta = Long.MIN_VALUE;
	private static int prossimo;
	private static List<SetUp> raccolte = new ArrayList<>();
	/** How long one goes on asking in a tick, and beyond how long an answer is worth a line in the log: nobody is to feel that it is midnight. */
	private static final long AL_PASSO = 3_000_000L, LENTO = 20_000_000L;

	/** Asks some more of those who put things up for those of a day. @return whether everybody has answered */
	private static boolean raccogli(long now) {
		if (raccolta != now) {
			raccolta = now;
			prossimo = 0;
			raccolte = new ArrayList<>();
		}
		long began = System.nanoTime();
		while (prossimo < PROVIDERS.size() && System.nanoTime() - began < AL_PASSO) {
			Provider p = PROVIDERS.get(prossimo++);
			long t = System.nanoTime();
			String who = p.getClass().getName().replaceAll("^.*\\.|\\$\\$Lambda.*$", "");
			try {
				raccolte.addAll(p.of(now));
			} catch (RuntimeException e) {
				TrapaniMafiaMod.LOGGER.error("Allestimenti del giorno {}: {}", now, who, e);
			}
			if (System.nanoTime() - t > LENTO) {
				TrapaniMafiaMod.LOGGER.warn("Allestimenti del giorno {}: {} ms per {}", now, (System.nanoTime() - t) / 1_000_000, who);
			}
		}
		return prossimo >= PROVIDERS.size();
	}

	/** The things of a day, whoever puts them up. */
	public static List<SetUp> of(long day) {
		List<SetUp> out = new ArrayList<>();
		long start = System.nanoTime(), last = start;
		Map<String, Long> slow = new HashMap<>();
		for (Provider p : PROVIDERS) {
			out.addAll(p.of(day));
			long now = System.nanoTime();
			if (now - last > 5_000_000L) {
				slow.merge(p.getClass().getName().replaceAll("^.*\\.|\\$\\$Lambda.*$", ""), (now - last) / 1_000_000, Long::sum);
			}
			last = now;
		}
		if (last - start > 60_000_000L) { // all in one tick: who takes that long is to be known
			TrapaniMafiaMod.LOGGER.warn("Allestimenti del giorno {}: {} ms, {} cose; i piu' lenti {}", day, (last - start) / 1_000_000, out.size(), slow);
		}
		return out;
	}

	private static void tick(ServerLevel city) {
		if (!ready.isDone()) {
			return;
		}
		if (standing == null) {
			Map<String, Up> saved = city.getServer().overworld().getAttached(Saved.STANDING);
			standing = new LinkedHashMap<>(saved == null ? Map.of() : saved);
		}
		long clock = city.getOverworldClockTime(), now = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (now != day) {
			if (!raccogli(now)) {
				return; // for a second what is there stays as it is
			}
			day = now;
			raccolta = Long.MIN_VALUE;
			refused.clear();
			aspetta.clear();
			List<SetUp> all = raccolte;
			names = new HashMap<>();
			for (SetUp s : all) {
				names.putIfAbsent(s.id(), s);
			}
			today = cells(all);
			found.clear();
			asking = !AROUND.isEmpty();
		}
		if (ticks % 20 == 0) {
			RoadWorks.update(now, hour);
		}
		boolean changed = false;
		// what must come down
		if (ticks % 20 == 0) {
			for (Iterator<Map.Entry<String, Up>> it = standing.entrySet().iterator(); it.hasNext(); ) {
				Map.Entry<String, Up> e = it.next();
				if (!qui(city, e.getValue())) {
					continue; // left behind in another town: it waits there as it is
				}
				if (e.getValue().day() != now && e.getValue().sempre()) { // midnight: what is there day and night stays, if today it is the same
					if (asking && e.getKey().startsWith(FAR) && !names.containsKey(e.getKey())) {
						continue; // nobody has said yet what is there today
					}
					if (ancora(city, e.getKey(), e.getValue())) {
						e.setValue(new Up(now, e.getValue().from(), e.getValue().to(), e.getValue().blocks()));
						changed = true;
						continue;
					}
				}
				if (e.getValue().due(now, hour) || !names.containsKey(e.getKey()) && !(asking && e.getKey().startsWith(FAR))) {
					List<Placed> left = takeDown(city, e.getValue().blocks());
					if (left.isEmpty()) {
						it.remove();
						removed++;
						changed = true;
					} else if (left.size() != e.getValue().blocks().size()) {
						e.setValue(new Up(e.getValue().day(), e.getValue().from(), e.getValue().to(), left));
						changed = true;
					}
				}
			}
		}
		// what must go up
		int n = 0;
		for (SetUp s : about(city)) {
			if (n >= AT_ONCE) {
				break;
			}
			if (hour < s.from() || hour >= s.to() || standing.containsKey(s.id()) || refused.contains(s.id()) || !near(city, s)
					|| !it.trapanimafia.world.Arrivo.ce(city, s.x(), s.z())) {
				continue;
			}
			int[] again = aspetta.get(s.id());
			if (again != null && ticks < again[0]) {
				continue;
			}
			Map<BlockPos, BlockState> blocks = s.blocks().get();
			if (!loaded(city, blocks)) {
				continue;
			}
			n++;
			boolean[] away = new boolean[1];
			blocks = s.fitting(city, m -> {
				boolean here = loaded(city, m);
				away[0] |= !here;
				return here;
			});
			if (blocks == null) {
				if (away[0] && (again == null || again[1] < VOLTE)) {
					aspetta.put(s.id(), new int[] {ticks + RIPROVA, again == null ? 1 : again[1] + 1}); // some of its places cannot be looked at yet
				} else if (!cede(standing, names.keySet(), s.blocks().get().keySet(), now, hour)) {
					refused.add(s.id());
				}
				continue;
			}
			aspetta.remove(s.id());
			if (inTheWay(city, blocks)) {
				continue; // somebody stands there: as soon as they move
			}
			List<Placed> placed = new ArrayList<>();
			blocks.forEach((at, state) -> {
				BlockState there = city.getBlockState(at);
				if (state.isAir() && !libera(there)) {
					return; // somebody has put something of their own in the room: it stays
				}
				if (digs(there, state) || StradaBlock.slope(there)) {
					city.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					placed.add(new Placed(at.asLong(), state, java.util.Optional.of(there)));
					return;
				}
				BlockPos under = at.below();
				BlockState ground = city.getBlockState(under);
				if (StradaBlock.low(ground) && lifts(s, state)) {
					// on a carriageway the ground comes up to what stands on it; written down as it was, to be put back
					city.setBlock(under, StradaBlock.at(ground, StradaBlock.WHOLE), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					placed.add(new Placed(under.asLong(), ground));
				}
				city.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				placed.add(new Placed(at.asLong(), state, there.isAir() ? java.util.Optional.empty() : java.util.Optional.of(there)));
			});
			standing.put(s.id(), new Up(now, s.from(), s.to(), List.copyOf(placed)));
			raised++;
			changed = true;
		}
		if (changed) {
			city.getServer().overworld().setAttached(Saved.STANDING, new HashMap<>(standing));
		}
	}

	/** Whether what is in the way is another thing of ours whose hour is over, or that has been taken away to put this one in its place (the target that falls, phase 28): it comes down within the second, and then there is room. The night leaf of a gate follows that of the evening, the notice of a shop the one before it. */
	static boolean cede(Map<String, Up> standing, Set<String> names, Set<BlockPos> cells, long now, double hour) {
		for (Map.Entry<String, Up> e : standing.entrySet()) {
			Up up = e.getValue();
			if ((up.due(now, hour) || !names.contains(e.getKey())) && up.blocks().stream().anyMatch(b -> cells.contains(BlockPos.of(b.pos())))) {
				return true;
			}
		}
		return false;
	}

	/** Things by the square they are in. */
	static Map<Long, List<SetUp>> cells(List<SetUp> all) {
		Map<Long, List<SetUp>> out = new HashMap<>();
		for (SetUp s : all) {
			out.computeIfAbsent(cell(Math.floorDiv(s.x(), CELL), Math.floorDiv(s.z(), CELL)), k -> new ArrayList<>()).add(s);
		}
		return out;
	}

	private static long cell(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** The things of today in the squares about the players: in a city of ten thousand doors, a few dozen. */
	private static List<SetUp> about(ServerLevel city) {
		Set<Long> squares = new java.util.LinkedHashSet<>();
		for (ServerPlayer p : city.players()) {
			int x = Math.floorDiv(p.getBlockX(), CELL), z = Math.floorDiv(p.getBlockZ(), CELL);
			for (int dz = -1; dz <= 1; dz++) {
				for (int dx = -1; dx <= 1; dx++) {
					squares.add(cell(x + dx, z + dz));
				}
			}
		}
		List<SetUp> out = new ArrayList<>();
		boolean wait = false, done = false;
		for (long square : squares) {
			out.addAll(today.getOrDefault(square, List.of()));
			if (AROUND.isEmpty()) {
				continue;
			}
			List<SetUp> far = found.get(square);
			if (far == null) {
				far = done ? null : ask(square); // one square at a time
				done |= far != null;
				wait |= far == null;
			}
			if (far != null) {
				out.addAll(far);
			}
		}
		asking = wait;
		return out;
	}

	/** Asks for what is in a square today; null when somebody cannot say yet. */
	private static List<SetUp> ask(long square) {
		List<SetUp> out = new ArrayList<>();
		for (Around a : AROUND) {
			List<SetUp> theirs;
			try {
				theirs = a.of(day, (int) (square >> 32) * CELL, (int) square * CELL, CELL);
			} catch (RuntimeException e) {
				TrapaniMafiaMod.LOGGER.error("Allestimenti della zona non riusciti", e);
				theirs = List.of();
			}
			if (theirs == null) {
				return null;
			}
			out.addAll(theirs);
		}
		out.forEach(s -> names.put(s.id(), s));
		found.put(square, out);
		return out;
	}

	/** The things of a day in a rectangle that are asked for square by square, for the previews and the tests. */
	public static List<SetUp> around(long day, int x0, int z0, int x1, int z1) {
		List<SetUp> out = new ArrayList<>();
		for (int cx = Math.floorDiv(x0, CELL); cx <= Math.floorDiv(x1, CELL); cx++) {
			for (int cz = Math.floorDiv(z0, CELL); cz <= Math.floorDiv(z1, CELL); cz++) {
				for (Around a : AROUND) {
					List<SetUp> theirs = a.of(day, cx * CELL, cz * CELL, CELL);
					out.addAll(theirs == null ? List.of() : theirs);
				}
			}
		}
		return out;
	}

	/** Whether there is anything of it to be looked at now. In a long life one leaves hundreds of things behind, all over the province, and they are gone through every second. */
	private static boolean qui(ServerLevel city, Up up) {
		return up.blocks().isEmpty() || it.trapanimafia.world.Arrivo.ce(city, BlockPos.of(up.blocks().getFirst().pos())) || it.trapanimafia.world.Arrivo.ce(city, BlockPos.of(up.blocks().getLast().pos()));
	}

	/** Whether something that stands since yesterday is, block by block, what is to stand there today; and nobody has broken it. */
	private static boolean ancora(ServerLevel city, String id, Up up) {
		SetUp s = names.get(id);
		if (s == null || s.loose() || s.from() != up.from() || s.to() != up.to()) {
			return false;
		}
		for (Placed p : up.blocks()) {
			BlockPos at = BlockPos.of(p.pos());
			if (city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) == null) {
				return false;
			}
			if (!(p.state().getBlock() instanceof StradaBlock) && !p.state().isAir() && !city.getBlockState(at).is(p.state().getBlock())) { // a door may have been left open
				return false;
			}
		}
		Map<Long, BlockState> put = new HashMap<>();
		up.blocks().forEach(p -> put.put(p.pos(), p.state()));
		return stesso(put, s.blocks().get()) || s.others().stream().anyMatch(other -> stesso(put, other.get()));
	}

	/** Whether what was put is what is to be put; the ground of a street that came up under it does not count, nor the empty cells where somebody has put something of their own. */
	public static boolean stesso(Map<Long, BlockState> there, Map<BlockPos, BlockState> blocks) {
		int found = 0;
		for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
			BlockState s = there.get(e.getKey().asLong());
			if (s == null ? !e.getValue().isAir() : s != e.getValue()) {
				return false;
			}
			found += s == null ? 0 : 1;
		}
		int streets = (int) there.entrySet().stream().filter(e -> e.getValue().getBlock() instanceof StradaBlock && !blocks.containsKey(BlockPos.of(e.getKey()))).count();
		return found > 0 && found + streets == there.size();
	}

	private static boolean near(ServerLevel city, SetUp s) {
		for (ServerPlayer p : city.players()) {
			double dx = p.getX() - s.x(), dz = p.getZ() - s.z();
			if (dx * dx + dz * dz < NEAR * NEAR) {
				return true;
			}
		}
		return false;
	}

	private static boolean loaded(ServerLevel city, Map<BlockPos, BlockState> blocks) {
		for (BlockPos at : blocks.keySet()) {
			if (!it.trapanimafia.world.Arrivo.ce(city, at.getX() - 1, at.getZ() - 1, at.getX() + 1, at.getZ() + 1)) { // what it leans on may be of the next piece
				return false;
			}
		}
		return true;
	}

	/** Whether a thing has its room: nothing in its cells but air, grass or a piece of the slope a pavement climbs by, which comes back after it, and ground under what stands on the ground; a gangway may reach out over the water. */
	public static boolean fits(BlockGetter world, Map<BlockPos, BlockState> blocks) {
		int low = blocks.keySet().stream().mapToInt(BlockPos::getY).min().orElse(0), stands = 0, hangs = 0;
		boolean floats = galleggia(world, blocks, low), deck = floats || !blocks.isEmpty() && blocks.values().stream().allMatch(s -> s.is(it.trapanimafia.world.Colture.PONTE_NAVE)); // under the deck of a ship there is only the sea (phase 28)
		boolean rooms = blocks.values().stream().anyMatch(BlockState::isAir); // a house has empty cells of its own: the vines that grew there go, and the branches that hung over it (phase 25)
		for (BlockPos at : blocks.keySet()) {
			BlockState there = world.getBlockState(at);
			if (digs(there, blocks.get(at))) {
				stands++;
				continue;
			}
			if (rooms && blocks.get(at).isAir() && !(there.getBlock() instanceof net.minecraft.world.level.block.RotatedPillarBlock)) {
				continue; // an empty cell takes what it finds, but no trunk may stand in a room
			}
			if (!there.canBeReplaced() && !(there.getBlock() instanceof net.minecraft.world.level.block.FlowerBlock) && !stuoia(there) && !StradaBlock.slope(there) && !(rooms ? libera(there) : there.getBlock() instanceof it.trapanimafia.world.ColturaBlock crop && crop.bassa()) || !there.getFluidState().isEmpty() && !(floats && at.getY() == low) && !sommerso(there, blocks.get(at))) {
				return false;
			}
			if (deck) {
				stands++;
			} else if (at.getY() == low) {
				BlockPos under = at.below();
				if (world.getBlockState(under).isFaceSturdy(world, under, Direction.UP) || world.getBlockState(under).is(net.minecraft.world.level.block.Blocks.DIRT_PATH)) {
					stands++;
				} else if ((blocks.size() == 1 || blocks.get(at).getCollisionShape(world, at).isEmpty()) && hangs(world, at, blocks.get(at))) {
					stands++; // a branch out of a trunk, a sign on a wall, a rope down it
				} else if (world.getBlockState(under).getFluidState().isEmpty() && world.getBlockState(under.below()).getFluidState().isEmpty()) {
					return false;
				} else {
					hangs++;
				}
			}
		}
		return hangs < stands;
	}

	/** Whether it floats (phase 31): a hull whose whole bottom lies in the water, wide enough not to be a post somebody has driven in; what is made for the bottom of the sea does not. */
	private static boolean galleggia(BlockGetter world, Map<BlockPos, BlockState> blocks, int low) {
		int cells = 0;
		for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
			if (e.getKey().getY() == low) {
				if (e.getValue().hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED) || !world.getBlockState(e.getKey()).getFluidState().is(net.minecraft.world.level.material.Fluids.WATER)) {
					return false;
				}
				cells++;
			}
		}
		return cells >= 12;
	}

	/** A doormat, that is taken in for as long as something else hangs at the door; a line painted on the ground, that is under what stands on it. Both are there again afterwards. */
	private static boolean stuoia(BlockState there) {
		String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(there.getBlock()).getPath();
		return name.startsWith("zerbino") || name.equals("riga_campo");
	}

	/** Whether a house may take the place of what is there: air, grass, a crop however high, the branches that hang over it. */
	private static boolean libera(BlockState there) {
		return there.canBeReplaced() || there.getBlock() instanceof net.minecraft.world.level.block.FlowerBlock || there.getBlock() instanceof it.trapanimafia.world.ColturaBlock || there.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock;
	}

	/** Whether a piece may stand in the water that is there: those made for the bottom of the sea, that keep it round them. */
	private static boolean sommerso(BlockState there, BlockState state) {
		return there.getFluidState().is(net.minecraft.world.level.material.Fluids.WATER) && state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
				&& state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED);
	}

	/** Whether a piece of one block has something behind it to hang on. */
	private static boolean hangs(BlockGetter world, BlockPos at, BlockState state) {
		var facing = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
		BlockPos behind = state.hasProperty(facing) ? at.relative(state.getValue(facing).getOpposite()) : null;
		return behind != null && !world.getBlockState(behind).getCollisionShape(world, behind).isEmpty();
	}

	/** Whether a player stands where it would be. */
	private static boolean inTheWay(ServerLevel city, Map<BlockPos, BlockState> blocks) {
		for (BlockPos at : blocks.keySet()) {
			if (blocks.get(at).isAir()) {
				continue; // one can well be in a room
			}
			for (ServerPlayer p : city.players()) {
				if (p.getBoundingBox().intersects(at.getX(), at.getY(), at.getZ(), at.getX() + 1, at.getY() + 1, at.getZ() + 1)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Takes away the blocks that are still as they were put. @return those that cannot be looked at now */
	/** Where something of today stands, by its name: its first block; null when it is not up. Server thread. */
	public static BlockPos posto(String id) {
		Up up = standing == null ? null : standing.get(id);
		return up == null || up.blocks().isEmpty() ? null : BlockPos.of(up.blocks().getFirst().pos());
	}

	/** The first block of something of today as it was put, by its name; null when it is not up: it says which way the thing looks. Server thread. */
	public static BlockState primo(String id) {
		Up up = standing == null ? null : standing.get(id);
		return up == null || up.blocks().isEmpty() ? null : up.blocks().getFirst().state();
	}

	/** The same cell of another piece of the same size: turned the same way, the same part of it. The parts of two pieces are not the same property, only the same name. */
	public static BlockState come(Block block, BlockState as) {
		BlockState out = block.defaultBlockState();
		for (net.minecraft.world.level.block.state.properties.Property<?> mine : out.getProperties()) {
			for (net.minecraft.world.level.block.state.properties.Property<?> theirs : as.getProperties()) {
				if (mine.getName().equals(theirs.getName())) {
					out = copia(out, mine, valore(as, theirs));
				}
			}
		}
		return out;
	}

	private static <T extends Comparable<T>> String valore(BlockState s, net.minecraft.world.level.block.state.properties.Property<T> p) {
		return p.getName(s.getValue(p));
	}

	private static <T extends Comparable<T>> BlockState copia(BlockState s, net.minecraft.world.level.block.state.properties.Property<T> p, String value) {
		return p.getValue(value).map(v -> s.setValue(p, v)).orElse(s);
	}

	/** Changes the look of a block that something of today has put there, so that it still goes away with it. */
	public static void cambia(ServerLevel city, BlockPos at, BlockState state) {
		if (standing == null) {
			return;
		}
		for (Map.Entry<String, Up> e : standing.entrySet()) {
			List<Placed> blocks = e.getValue().blocks();
			for (int k = 0; k < blocks.size(); k++) {
				Placed p = blocks.get(k);
				if (p.pos() == at.asLong()) {
					List<Placed> now = new ArrayList<>(blocks);
					now.set(k, new Placed(p.pos(), state, p.was()));
					e.setValue(new Up(e.getValue().day(), e.getValue().from(), e.getValue().to(), List.copyOf(now)));
					city.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					city.getServer().overworld().setAttached(Saved.STANDING, new HashMap<>(standing));
					return;
				}
			}
		}
	}

	private static List<Placed> takeDown(ServerLevel city, List<Placed> blocks) {
		List<Placed> left = new ArrayList<>();
		for (Placed p : blocks) {
			BlockPos at = BlockPos.of(p.pos());
			if (city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) == null) {
				left.add(p);
			} else if (p.was().isPresent()) {
				if (city.getBlockState(at).is(p.state().getBlock())) {
					city.setBlock(at, p.was().get(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			} else if (StradaBlock.low(p.state())) {
				if (city.getBlockState(at).is(p.state().getBlock())) {
					city.setBlock(at, p.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			} else if (city.getBlockState(at).is(p.state().getBlock())) {
				city.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
		return left;
	}

	/** Takes everything down at once, for the autotest and for who switches it off. */
	public static void clear(ServerLevel city) {
		if (standing != null) {
			standing.values().removeIf(up -> takeDown(city, up.blocks()).isEmpty());
			city.getServer().overworld().setAttached(Saved.STANDING, new HashMap<>(standing));
		}
	}
}
