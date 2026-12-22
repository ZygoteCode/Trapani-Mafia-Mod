package it.trapanimafia.world.live;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.AccendibileBlock;
import it.trapanimafia.arredi.ArredoBlock;
import it.trapanimafia.arredi.BandieraBlock;
import it.trapanimafia.arredi.InsegnaBlock;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.PavimentoBlock;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Space;
import it.trapanimafia.world.live.LotLife.Moment;
import it.trapanimafia.world.live.LotLife.Piece;
import it.trapanimafia.world.live.LotLife.Tenants;
import it.trapanimafia.world.live.LotLife.Thing;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Function;

/**
 * The houses round the players live by themselves (NC-15, NC-16): in the evening the windows light up one family at a time, the
 * rolling shutters come down for the controra and go up again at half past four, the washing is taken in when it rains. Each tick
 * it looks at some hundred things of the houses nearby, the nearest first, and puts right the few that are not as they should be
 * ({@link LotLife#wanted}): a street changes in some seconds, never in one tick. What a player has opened or turned on with
 * their hands stays as it is until the next day, and so do the houses that belong to players. Nothing is saved: the world keeps
 * the blocks, and whoever comes back later finds them put right. Server thread only.
 */
public final class TownLife {
	/** Things looked at in a tick. */
	private static final int CHECKS = 700;
	private static final int PLANS = 1600;

	/** Whether a lot is somebody's: the property of a player. */
	@FunctionalInterface
	public interface Owned {
		boolean test(net.minecraft.server.MinecraftServer server, long buildingRef, int lot);
	}

	private static final TownLife INSTANCE = new TownLife();
	private static volatile Tenants tenants;
	private static volatile Owned owned = (server, ref, lot) -> false;

	private final Map<Long, LotLife> plans = new LinkedHashMap<>(256, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, LotLife> eldest) {
			return size() > PLANS;
		}
	};
	private final Set<Long> asked = new HashSet<>();
	private final Queue<Map.Entry<Long, LotLife>> arrived = new ConcurrentLinkedQueue<>();
	private final List<Map.Entry<LotLife, Double>> near = new ArrayList<>();
	private final Set<String> present = new HashSet<>();
	/** What a player has touched, and on which day. */
	private final Map<Long, Long> hands = new HashMap<>();
	private int house, piece, round;
	/** Where the players were when one last looked in which dwelling they are, and whether the answer is still to come. */
	private List<BlockPos> looked = List.of();
	private boolean looking;
	private long ticks;

	/** For the autotest and the telemetry: how many things have changed since the server started, and the time of the last tick. */
	public long changes, lastNanos, maxNanos;

	private TownLife() {
	}

	public static TownLife get() {
		return INSTANCE;
	}

	/** Who knows the families of the census. */
	public static void tenants(Tenants t) {
		tenants = t;
	}

	/** Who knows which houses belong to players: those are left alone. */
	public static void owned(Owned o) {
		owned = o;
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && TrapaniConfig.get().townLife.enabled) {
				INSTANCE.tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> INSTANCE.clear());
		ArredoBlock.TOUCHED.add((level, pos) -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				INSTANCE.hands.put(pos.asLong(), CityCalendar.day(level.getOverworldClockTime()));
			}
		});
	}

	private void clear() {
		plans.clear();
		asked.clear();
		arrived.clear();
		near.clear();
		present.clear();
		hands.clear();
		looked = List.of();
		looking = false;
		changes = 0;
	}

	public static Moment moment(ServerLevel city) {
		long clock = city.getOverworldClockTime();
		return new Moment(CityCalendar.day(clock), CityCalendar.hour(clock), city.isRaining());
	}

	private void tick(ServerLevel city) {
		if (CityRepository.get() == null || city.players().isEmpty()) {
			return;
		}
		long t0 = System.nanoTime();
		for (Map.Entry<Long, LotLife> a = arrived.poll(); a != null; a = arrived.poll()) {
			asked.remove(a.getKey());
			if (a.getValue() != null) {
				plans.put(a.getKey(), a.getValue());
			}
		}
		if (ticks % 30 == 0) {
			round(city);
		}
		if (ticks % 10 == 0) {
			inhabited(city);
		}
		ticks++;
		TrapaniConfig.TownLife cfg = TrapaniConfig.get().townLife;
		Moment now = moment(city);
		int left = round < 2 ? cfg.changesPerTick * 4 : cfg.changesPerTick; // whoever has just arrived finds the street put right at once
		for (int n = 0; n < CHECKS && left > 0 && !near.isEmpty(); n++) {
			if (house >= near.size()) {
				house = 0;
				piece = 0;
				round++;
			}
			LotLife life = near.get(house).getKey();
			if (piece >= life.pieces.size()) {
				house++;
				piece = 0;
				continue;
			}
			Piece p = life.pieces.get(piece++);
			if (p.shown == 2 || !p.thing.far() && near.get(house).getValue() > cfg.radius / 2.0) {
				continue;
			}
			boolean wanted = life.wanted(p, now, tenants, present.contains(life.key + "/" + p.unit));
			if (p.shown != (wanted ? 1 : 0) && put(city, p, wanted, now.day())) {
				left--;
				changes++;
			}
		}
		lastNanos = System.nanoTime() - t0;
		maxNanos = Math.max(maxNanos, lastNanos);
	}

	/** The houses round the players, the nearest first; the plans that are missing are made on another thread. */
	private void round(ServerLevel city) {
		int r = TrapaniConfig.get().townLife.radius;
		Map<Long, Double> wanted = new HashMap<>();
		Map<Integer, CityRepository.Loaded> places = new HashMap<>();
		for (ServerPlayer p : city.players()) {
			int px = p.getBlockX(), pz = p.getBlockZ();
			CityRepository.Loaded loaded = CityRepository.at(px, pz);
			if (loaded == null) {
				continue; // at sea
			}
			places.put(loaded.data().kept().number, loaded);
			for (int b : loaded.index().buildings(px - r, pz - r, px + r, pz + r)) {
				Building bd = loaded.data().buildings().get(b);
				if (!Facades.grammar(bd.kind())) {
					continue;
				}
				for (int li = 0; li < Math.max(1, bd.lots().size()); li++) {
					Lot l = bd.lots().isEmpty() ? null : bd.lots().get(li);
					double x = l == null ? (bd.shape().minX + bd.shape().maxX) / 20.0 : l.seedXDm() / 10.0, z = l == null ? (bd.shape().minZ + bd.shape().maxZ) / 20.0 : l.seedZDm() / 10.0;
					double d = Math.hypot(x - px, z - pz);
					if (d <= r) {
						wanted.merge(LotLife.key(loaded.data(), b, li), d, Math::min);
					}
				}
			}
		}
		LotLife at = house < near.size() ? near.get(house).getKey() : null;
		Set<Long> before = new HashSet<>();
		for (Map.Entry<LotLife, Double> e : near) {
			before.add(e.getKey().key);
		}
		near.clear();
		List<Map.Entry<Long, Double>> order = new ArrayList<>(wanted.entrySet());
		order.sort(Comparator.comparingDouble(Map.Entry::getValue));
		int fresh = 0;
		for (Map.Entry<Long, Double> e : order) {
			long key = e.getKey();
			int b = (int) (key >> 20 & 0xFFFFF), li = (int) (key & 0xFFFFF);
			CityRepository.Loaded loaded = places.get((int) (key >> 40));
			LotLife life = plans.get(key);
			if (life == null) {
				if (asked.size() < 64 && asked.add(key)) {
					Util.backgroundExecutor().execute(() -> {
						LotLife made = null;
						try {
							made = LotLife.of(loaded.data(), loaded.index(), b, li);
						} catch (RuntimeException x) {
							TrapaniMafiaMod.LOGGER.error("Vita delle case: lotto {} dell'edificio {}", li, b, x);
						} finally {
							arrived.add(new java.util.AbstractMap.SimpleEntry<>(key, made));
						}
					});
				}
				continue;
			}
			fresh += before.contains(key) ? 0 : 1;
			if (!life.pieces.isEmpty() && !owned.test(city.getServer(), life.ref, li)) {
				near.add(Map.entry(life, e.getValue()));
			}
		}
		if (fresh > 12) {
			round = 0; // somewhere else: the nearest houses first, and quickly
			house = 0;
			piece = 0;
		} else if (at != null) {
			// go on from the house one was looking at
			for (int k = 0; k < near.size(); k++) {
				if (near.get(k).getKey() == at) {
					house = k;
				}
			}
		}
		long today = CityCalendar.day(city.getOverworldClockTime());
		hands.values().removeIf(day -> day != today);
	}

	/**
	 * In which dwellings the players are. The plan of a house may have to be made again for it, so it is asked on another thread and
	 * the answer comes a moment later.
	 */
	private void inhabited(ServerLevel city) {
		if (looking) {
			return;
		}
		List<BlockPos> where = city.players().stream().map(ServerPlayer::blockPosition).toList();
		if (where.equals(looked)) {
			return;
		}
		looked = where;
		looking = true;
		java.util.concurrent.CompletableFuture.supplyAsync(() -> {
			Set<String> out = new HashSet<>();
			for (BlockPos at : where) {
				CityRepository.Loaded loaded = CityRepository.at(at.getX(), at.getZ());
				if (loaded == null) {
					continue;
				}
				for (int b : loaded.index().buildings(at.getX(), at.getZ(), at.getX(), at.getZ())) {
					Building bd = loaded.data().buildings().get(b);
					if (!bd.shape().containsBlock(at.getX(), at.getZ())) {
						continue;
					}
					int li = Math.max(0, bd.lotAt(at.getX(), at.getZ()));
					House house = Houses.of(loaded.data(), loaded.index(), b);
					Interior in = house == null ? null : house.lot(li).at(at.getX(), at.getZ());
					int storey = in == null ? -1 : in.storeyAt(at.getY() - CityTerrain.lotY(loaded.data(), loaded.index(), b, li));
					Space s = storey < 0 ? null : in.at(at.getX(), at.getZ(), storey);
					out.add(LotLife.key(loaded.data(), b, li) + "/" + (s == null ? 0 : s.unit));
				}
			}
			return out;
		}, Util.backgroundExecutor()).whenCompleteAsync((found, error) -> {
			looking = false;
			if (found != null) {
				present.clear();
				present.addAll(found);
			}
		}, city.getServer());
	}

	/** Puts a thing as it should be. @return whether a block of the world has changed */
	private boolean put(ServerLevel city, Piece p, boolean wanted, long day) {
		if (city.getChunkSource().getChunkNow(p.x >> 4, p.z >> 4) == null) {
			return false;
		}
		BlockPos pos = new BlockPos(p.x, p.y, p.z);
		if (hands.containsKey(pos.asLong())) {
			return false;
		}
		Map<BlockPos, BlockState> changes = changes(city::getBlockState, p, wanted);
		if (changes == null) {
			p.shown = 2; // taken away, or never there: a lantern had its place
			return false;
		}
		p.shown = (byte) (wanted ? 1 : 0);
		if (changes.isEmpty()) {
			return false;
		}
		changes.forEach((at, state) -> city.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		if (p.thing == Thing.ROLLER || p.thing == Thing.SHUTTERS || p.thing == Thing.WASHING) {
			sound(city, pos, p.thing, p.thing == Thing.WASHING ? !wanted : wanted);
		}
		return true;
	}

	/**
	 * The blocks that change for a thing to be as it should, all the parts of a big piece together: none when it already is, null when
	 * what stands there is no longer it.
	 */
	public static Map<BlockPos, BlockState> changes(Function<BlockPos, BlockState> world, Piece p, boolean wanted) {
		BlockPos pos = new BlockPos(p.x, p.y, p.z);
		BlockState state = world.apply(pos);
		if (!is(state, p.thing)) {
			return null;
		}
		boolean value = p.thing == Thing.WASHING ? !wanted : wanted; // for the washing "open" is the bare rack
		var property = switch (p.thing) {
			case SHUTTERS, ROLLER, WASHING -> BlockStateProperties.OPEN;
			default -> state.hasProperty(BlockStateProperties.LIT) ? BlockStateProperties.LIT : PavimentoBlock.Lastra.LUCE;
		};
		if (state.getValue(property) == value) {
			return Map.of();
		}
		if (!(state.getBlock() instanceof MultiArredoBlock piece)) {
			return Map.of(pos, state.setValue(property, value));
		}
		Map<BlockPos, BlockState> out = new HashMap<>();
		Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
		for (int k = 0; k < piece.parts(); k++) {
			BlockPos at = piece.partPos(pos, facing, k);
			BlockState part = world.apply(at);
			if (part.is(piece)) {
				out.put(at, part.setValue(property, value));
			}
		}
		return out;
	}

	private static boolean is(BlockState state, Thing thing) {
		if (!(state.getBlock() instanceof ArredoBlock) && !state.hasProperty(PavimentoBlock.Lastra.LUCE)) {
			return false;
		}
		return switch (thing) {
			case LAMP -> state.getBlock() instanceof AccendibileBlock || state.hasProperty(PavimentoBlock.Lastra.LUCE);
			case SCREEN, BEDSIDE, MIRROR -> state.getBlock() instanceof AccendibileBlock;
			case SIGN -> state.getBlock() instanceof InsegnaBlock || state.getBlock() instanceof BandieraBlock;
			case GLOW -> state.hasProperty(BlockStateProperties.LIT) && !(state.getBlock() instanceof AccendibileBlock)
					&& (!(state.getBlock() instanceof MultiArredoBlock m) || state.getValue(m.partProperty()) == 0);
			case SHUTTERS, ROLLER, WASHING -> state.hasProperty(BlockStateProperties.OPEN) && state.hasProperty(HorizontalDirectionalBlock.FACING)
					&& (!(state.getBlock() instanceof MultiArredoBlock m) || m.openable() && state.getValue(m.partProperty()) == 0);
		};
	}

	/** One hears the neighbours: the rolling shutter of the shop from the other side of the street, the louvres from below. */
	private static void sound(ServerLevel city, BlockPos pos, Thing thing, boolean open) {
		double reach = thing == Thing.ROLLER ? 26 : 14;
		for (ServerPlayer p : city.players()) {
			if (p.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) < reach * reach) {
				SoundEvent s = thing == Thing.ROLLER ? open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE
						: thing == Thing.WASHING ? open ? SoundEvents.BUNDLE_REMOVE_ONE : SoundEvents.BUNDLE_INSERT : open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE;
				city.playSound(null, pos, s, SoundSource.BLOCKS, thing == Thing.ROLLER ? 0.7f : 0.35f, 0.85f + city.getRandom().nextFloat() * 0.2f);
				return;
			}
		}
	}

	/** How many houses are being looked after, for the autotest. */
	public int houses() {
		return near.size();
	}

	/** Whether everything nearby has been looked at twice since the player arrived. */
	public boolean settled() {
		return round >= 2;
	}
}
