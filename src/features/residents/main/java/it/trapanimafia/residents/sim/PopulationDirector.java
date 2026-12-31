package it.trapanimafia.residents.sim;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps the virtual population and the visible NPCs in sync, once per second:
 * <ol>
 *   <li>re-plans a slice of residents (activity and target from the clock, or from what the day asks of them: Programme);
 *   who changes place while nobody sees them is on a {@link Journey}, so that everybody is always somewhere, once;</li>
 *   <li>removes NPCs far from every player, or that went back indoors;</li>
 *   <li>materializes outdoor residents near players, at their place or along their way, out of sight, within a per-second budget
 *       and global/per-player caps;</li>
 *   <li>lets idle neighbours talk to each other.</li>
 * </ol>
 * Work is bounded per tick; no full entity scans are performed.
 */
public final class PopulationDirector {
	private static final int CELL = 64;

	private final Map<UUID, CittadinoEntity> active = new HashMap<>();
	private final Map<Long, List<Resident>> outdoorGrid = new HashMap<>();
	/** Time allowed per run for the first planning pass over the census. */
	private static final long INITIAL_PLAN_BUDGET_NANOS = 4_000_000L;
	/** How long the pass that is going on has taken: how many ticks, how much work. */
	private int passTicks;
	private long passNanos;

	private int cursor;
	private int initCursor;
	private boolean planned;
	private long ticks;
	/** The clock at the last run: when it jumps (a night slept through, a command) everybody is already where they have to be. */
	private long lastClock = Long.MIN_VALUE;
	private static final int LEAP = 200;
	/** Whether the clock has leapt, and nobody has been set in their new place yet. */
	private boolean leapt;

	// telemetry
	public long spawned, despawned, lastRunNanos, maxRunNanos, runs, totalRunNanos;
	/** How many of them have taken as long as a step of the game. */
	public long longRuns;

	public int activeCount() {
		return active.size();
	}

	/** The citizens currently materialized (read-only view, server thread only). */
	public java.util.Collection<CittadinoEntity> activeEntities() {
		return java.util.Collections.unmodifiableCollection(active.values());
	}

	public CittadinoEntity entityOf(UUID resident) {
		CittadinoEntity e = active.get(resident);
		return e == null || e.isRemoved() ? null : e;
	}

	public void tick(ServerLevel city, Census census) {
		boolean second = ++ticks % 20 == 0;
		if (census == null || !second && planned && !fresh) {
			return;
		}
		long t0 = System.nanoTime();
		TrapaniConfig.Population cfg = TrapaniConfig.get().population;
		long clock = city.getOverworldClockTime();
		PlaceBook places = PlaceBook.get();
		List<Resident> all = everybody(census, RoutinePlanner.day(clock));
		if (lastClock != Long.MIN_VALUE && (clock < lastClock || clock > lastClock + LEAP)) {
			planned = false;
			initCursor = 0;
			provinceCursor = 0;
			fresh = !province.isEmpty();
			leapt = true;
		}
		lastClock = clock;
		if (!planned) {
			// everybody has to be told what to do now, when the world opens and when the clock leaps (one has slept, a command): a little at
			// every tick, so that none is blocked. Once a second it took minutes, and one woke up in an empty town (phase 33)
			passTicks = initCursor == 0 ? 1 : passTicks + 1;
			passNanos = initCursor == 0 ? 0 : passNanos;
			while (initCursor < all.size()) {
				plan(all.get(initCursor++), clock, places, census, false);
				if (System.nanoTime() - t0 > INITIAL_PLAN_BUDGET_NANOS) {
					break;
				}
			}
			passNanos += System.nanoTime() - t0;
			planned = initCursor >= all.size();
			if (planned) {
				int[] many = {all.size(), passTicks};
				String took = ms(passNanos);
				scrive(() -> it.trapanimafia.TrapaniMafiaMod.LOGGER.info("Popolazione: {} programmi da capo in {} passi, {} ms di lavoro", many[0], many[1], took));
			}
		} else if (second) {
			for (int i = 0; i < cfg.simulationSlice && !all.isEmpty(); i++) {
				plan(all.get(cursor++ % all.size()), clock, places, census, true);
			}
		}
		long t1 = System.nanoTime();
		List<Resident> far = second ? Paesani.near(city) : province;
		if (far != province) {
			province = far;
			provinceCursor = 0;
			fresh = !far.isEmpty(); // those who have just been made are where they have to be, and do not set out for it now
		}
		long t2 = System.nanoTime();
		for (int i = 0; i < (fresh ? far.size() : second ? Math.max(cfg.simulationSlice, far.size() / 8) : 0) && !far.isEmpty(); i++) {
			if (i % 8 == 7 && System.nanoTime() - t2 > INITIAL_PLAN_BUDGET_NANOS) {
				break; // the others at the next second: a town of two thousand is not planned in one go
			}
			Resident r = far.get(provinceCursor++ % far.size());
			Paesani.Gente home = Paesani.of(r.id());
			if (home != null) {
				plan(r, clock, home.places(), home.census(), !fresh);
			} else if (Villeggianti.town(r.id()) != null || Ambulanti.casa(r.id()) != null) {
				plan(r, clock, places, census, !fresh); // the visitors of the towns have their day already
			}
			if (provinceCursor >= far.size()) {
				provinceCursor = 0;
				fresh = false;
			}
		}
		if (!second) {
			return; // a new day has to begin at once, for everybody: that goes on at every tick, the rest once a second
		}
		long t3 = System.nanoTime();
		rebuildGrid(all, far, clock);
		long t4 = System.nanoTime();
		List<ServerPlayer> players = city.players();
		gatherings.clear();
		despawn(city, players, cfg, clock);
		long t5 = System.nanoTime(), t6 = t5, t7 = t5;
		if (!players.isEmpty()) {
			spawn(city, players, cfg, clock);
			slowest(null);
			t6 = System.nanoTime();
			settle(city);
			t7 = System.nanoTime();
			converse(city);
		}
		long dt = System.nanoTime() - t0;
		lastRunNanos = dt;
		longRuns += runs >= 3 && dt > 50_000_000L ? 1 : 0;
		maxRunNanos = runs < 3 ? maxRunNanos : Math.max(maxRunNanos, dt); // the first runs load the classes and the tables, while the world opens
		totalRunNanos += dt;
		runs++;
		TrapaniConfig.Performance perf = TrapaniConfig.get().performance;
		if (dt > perf.tickBudgetWarnMillis * 1_000_000L && ticks - lastBudgetWarning >= 20 * 60) {
			lastBudgetWarning = ticks;
			Object[] said = {ms(dt), perf.tickBudgetWarnMillis, active.size(), ms(t1 - t0), ms(t2 - t1), ms(t3 - t2), ms(t4 - t3), ms(t5 - t4), ms(t6 - t5), ms(t7 - t6), ms(t0 + dt - t7),
					slow == null || slowFor < 3_000_000 ? "" : "; " + ms(slowFor) + " ms solo per " + slow.fullName() + " (" + slow.activity + " a " + slow.targetX + " " + slow.targetZ + (slow.journey == null ? "" : ", in cammino") + ")"};
			scrive(() -> it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Popolazione: esecuzione di {} ms oltre il budget di {} ms ({} cittadini attivi): citta' {}, chi c'e' in provincia {}, i loro piani {}, griglia {}, uscite {}, comparse {}, posti {}, discorsi {}{}", said));
		}
		if (perf.telemetry && runs % 60 == 0) {
			it.trapanimafia.TrapaniMafiaMod.LOGGER.info("Popolazione: {} attivi, media {} ms, max {} ms, {} comparsi, {} rimossi",
					active.size(), String.format(java.util.Locale.ROOT, "%.2f", totalRunNanos / 1e6 / runs),
					String.format(java.util.Locale.ROOT, "%.2f", maxRunNanos / 1e6), spawned, despawned);
		}
	}

	/** The log is written aside: where the disk is busy a line of it held the whole game up for a tenth of a second (phase 33). */
	private static void scrive(Runnable line) {
		Util.backgroundExecutor().execute(line);
	}

	private static String ms(long nanos) {
		return String.format(java.util.Locale.ROOT, "%.1f", nanos / 1e6);
	}

	private long lastBudgetWarning = Long.MIN_VALUE / 2;

	/** Those of the towns of the province who may be met now ({@link Paesani}), and whose turn it is to be planned. */
	private List<Resident> province = List.of();
	private int provinceCursor;
	private boolean fresh;

	private List<Resident> everybody = List.of();
	private Census everybodyOf;
	private List<Resident> visiting;

	/** The citizens and those who are visiting today, one list. */
	private List<Resident> everybody(Census census, long day) {
		List<Resident> visitors = Visitors.of(day);
		if (visitors != visiting || census != everybodyOf || everybody.size() != census.size() + visitors.size()) {
			visiting = visitors;
			everybodyOf = census;
			List<Resident> all = new ArrayList<>(census.residents());
			all.addAll(visitors);
			everybody = all;
		}
		return everybody;
	}

	/** @param walks whether who changes place goes there on foot, and is not there at once */
	private void plan(Resident r, long clock, PlaceBook places, Census census, boolean walks) {
		if (!r.alive) {
			return;
		}
		Programme.Duty duty = Visitors.plan(r.id(), clock);
		if (duty == null) {
			duty = Paesani.of(r.id()) == null ? Programme.of(r, clock) : Paesani.duty(r, clock);
		}
		Activity a = duty != null ? duty.activity() : RoutinePlanner.activity(r, clock);
		boolean first = r.lastPlannedTick == Long.MIN_VALUE;
		if (!first && a == r.activity && (duty == null ? !r.onDuty : r.onDuty && r.targetX == duty.x() && r.targetZ == duty.z())) {
			return;
		}
		int[] t = duty != null ? new int[] {duty.x(), duty.z()} : RoutinePlanner.target(r, a, places, census);
		double[] from = position(r, clock);
		r.activity = a;
		r.onDuty = duty != null;
		r.targetX = t[0];
		r.targetZ = t[1];
		r.lastPlannedTick = clock;
		CittadinoEntity e = entityOf(r.id());
		if (e != null && !it.trapanimafia.world.Arrivo.ce(e.level(), e.blockPosition())) {
			// left behind in a piece of world that is going away: to make them stand up the game would have to bring it back, and everybody would wait
			e.discard();
			Seating.leave(r.id());
			active.remove(r.id());
			e = null;
		}
		if (e != null) {
			e.setTarget(t[0], t[1], a, RoutinePlanner.roamRadius(a));
		}
		r.journey = e != null || first || !walks ? null : Journey.of(from[0], from[1], t[0] + 0.5, t[1] + 0.5, clock);
	}

	/**
	 * Where somebody is now, {x, z} (NC-22): where one sees them; along the streets, when they are on their way; else at the place of
	 * what they do. There is one answer, whoever asks.
	 */
	public double[] position(Resident r, long clock) {
		CittadinoEntity e = entityOf(r.id());
		if (e != null) {
			return new double[] {e.getX(), e.getZ()};
		}
		Journey j = r.journey;
		return j != null && j.going(clock) ? j.at(clock) : new double[] {r.targetX + 0.5, r.targetZ + 0.5};
	}

	/** Whether somebody is on their way now, seen or not. */
	public boolean walking(Resident r, long clock) {
		CittadinoEntity e = entityOf(r.id());
		return e != null ? !e.atTarget(8) : r.journey != null && r.journey.going(clock);
	}

	private void rebuildGrid(List<Resident> all, List<Resident> far, long clock) {
		outdoorGrid.clear();
		place(all, clock);
		place(far, clock);
	}

	private void place(List<Resident> all, long clock) {
		for (Resident r : all) {
			if (!r.alive) {
				continue;
			}
			if (r.journey != null && !r.journey.going(clock)) {
				r.journey = null;
			}
			if (r.journey != null) {
				double[] at = r.journey.at(clock);
				outdoorGrid.computeIfAbsent(key(Math.floorDiv((int) at[0], CELL), Math.floorDiv((int) at[1], CELL)), k -> new ArrayList<>()).add(r);
			} else if (r.activity.outdoors()) {
				outdoorGrid.computeIfAbsent(key(Math.floorDiv(r.targetX, CELL), Math.floorDiv(r.targetZ, CELL)), k -> new ArrayList<>()).add(r);
			}
		}
	}

	private static long key(int cx, int cz) {
		return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
	}

	private void despawn(ServerLevel city, List<ServerPlayer> players, TrapaniConfig.Population cfg, long clock) {
		double maxSq = (double) cfg.despawnRadius * cfg.despawnRadius;
		Iterator<Map.Entry<UUID, CittadinoEntity>> it = active.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, CittadinoEntity> entry = it.next();
			CittadinoEntity e = entry.getValue();
			if (e.isRemoved()) {
				Seating.leave(entry.getKey()); // gone with the piece of world they stood on: their place is free for who has the next shift
				it.remove();
				continue;
			}
			double nearest = nearestPlayerSq(players, e.position());
			Resident r = ResidentsFeature.resident(entry.getKey());
			boolean pinned = e.pinnedUntil > city.getGameTime();
			boolean wentIndoors = !pinned && r != null && !r.activity.outdoors() && e.atTarget(0) && nearest > 36;
			// nobody sees into a shop three streets away: its people leave room for those outdoors
			boolean unseen = !pinned && e.place() != null && nearest > (INDOORS + 16) * (INDOORS + 16) && r != null && gathering(r.targetX, r.targetZ) == null;
			boolean lost = !pinned && e.stuckTicks() > 400 && nearest > (double) cfg.minSpawnDistance * cfg.minSpawnDistance;
			if (nearest > maxSq || wentIndoors || unseen || lost || r == null || !r.alive) {
				if (r != null && r.alive && !lost && !e.atTarget(4)) {
					r.journey = Journey.of(e.getX(), e.getZ(), r.targetX + 0.5, r.targetZ + 0.5, clock); // it goes on, out of sight
				}
				e.discard();
				Seating.leave(entry.getKey());
				it.remove();
				despawned++;
			}
		}
	}

	private static double nearestPlayerSq(List<ServerPlayer> players, Vec3 pos) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : players) {
			best = Math.min(best, p.position().distanceToSqr(pos));
		}
		return best;
	}

	/** From how many blocks in a second somebody has not walked, nor driven: they have been brought there. */
	private static final double BROUGHT = 64;
	/** For how long after that the town may still be setting itself before their eyes, in ticks; from how near; how many people a second. */
	private static final int SETTING = 100, NEAR_YOU = 5, AT_ONCE = 24;
	/** How long the search for who may appear may take in a tick. */
	private static final long SPAWN_BUDGET_NANOS = 6_000_000;
	private final Map<UUID, Vec3> lastSeen = new HashMap<>();
	private final Map<UUID, Long> arrived = new HashMap<>();
	/** The gatherings asked for in this run: a crowd has seventy places, and each of a hundred people asks for them. */
	private final Map<Long, java.util.Optional<Premises.Place>> gatherings = new HashMap<>();

	/** Whether a player has just come from elsewhere all at once: a journey, a door, the world that opens. */
	private boolean justArrived(ServerPlayer p) {
		return p.level().getGameTime() - arrived.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) < SETTING;
	}

	private void arrivals(List<ServerPlayer> players) {
		// a night slept through is a journey, too: when one opens the eyes the town is where it is at that hour
		boolean later = leapt && planned;
		leapt &= !later;
		for (ServerPlayer p : players) {
			Vec3 before = lastSeen.put(p.getUUID(), p.position());
			if (later || before == null || before.distanceToSqr(p.position()) > BROUGHT * BROUGHT) {
				arrived.put(p.getUUID(), p.level().getGameTime());
			}
		}
	}

	private Premises.Place gathering(int x, int z) {
		return gatherings.computeIfAbsent(((long) x << 32) | (z & 0xFFFFFFFFL), k -> java.util.Optional.ofNullable(Premises.gathering(x, z))).orElse(null);
	}

	/** What became of who might have appeared in the last run: how many there were, and why the others did not. For the tests in the game. */
	private int looking, unknown, tooMany, reading, full, nowhere, watched, around;
	private boolean late;

	public String comparse() {
		return looking + " possibili, " + around + " gia' intorno, " + active.size() + " in tutto; per strada senza strada " + unknown + ", venditori di troppo " + tooMany + ", al chiuso o da leggere " + reading
				+ ", senza posto " + full + ", senza terreno " + nowhere + ", davanti agli occhi " + watched + (late ? ", tempo finito" : "") + "; pianificati " + (planned ? "tutti" : initCursor + " di " + everybody.size());
	}

	private void spawn(ServerLevel city, List<ServerPlayer> players, TrapaniConfig.Population cfg, long clock) {
		long began = System.nanoTime();
		looking = unknown = tooMany = reading = full = nowhere = watched = around = 0;
		late = false;
		slow = looked = null;
		slowFor = 0;
		arrivals(players);
		int budget = players.stream().anyMatch(this::justArrived) ? Math.max(AT_ONCE, cfg.spawnPerSecond) : cfg.spawnPerSecond;
		int r = cfg.spawnRadius;
		// who carries a vara, or walks with it, does not take the place of who watches it go by
		int carrying = 0;
		for (CittadinoEntity e : active.values()) {
			carrying += e.getVehicle() instanceof it.trapanimafia.residents.entity.Portata ? 1 : 0;
		}
		for (ServerPlayer player : players) {
			if (budget <= 0 || active.size() - carrying >= cfg.maxActive) {
				return;
			}
			int near = 0, selling = 0;
			for (CittadinoEntity e : active.values()) {
				if (!(e.getVehicle() instanceof it.trapanimafia.residents.entity.Portata) && e.distanceToSqr(player) < (double) cfg.despawnRadius * cfg.despawnRadius) {
					near++;
					selling += e.activity() == Activity.WORK && e.place() != null ? 1 : 0;
				}
			}
			around = near;
			if (near >= cfg.maxActivePerPlayer) {
				continue;
			}
			List<Resident> candidates = new ArrayList<>();
			int pcx = Math.floorDiv(player.getBlockX(), CELL), pcz = Math.floorDiv(player.getBlockZ(), CELL);
			int cells = r / CELL + 1;
			for (int dz = -cells; dz <= cells; dz++) {
				for (int dx = -cells; dx <= cells; dx++) {
					List<Resident> list = outdoorGrid.get(key(pcx + dx, pcz + dz));
					if (list == null) {
						continue;
					}
					for (Resident c : list) {
						double[] at = c.journey == null ? null : c.journey.at(clock);
						double ddx = (at == null ? c.targetX : at[0]) - player.getX(), ddz = (at == null ? c.targetZ : at[1]) - player.getZ();
						if (ddx * ddx + ddz * ddz <= (double) r * r && !active.containsKey(c.id())) {
							candidates.add(c);
						}
					}
				}
			}
			// random order so that every candidate gets a chance over time
			for (int i = candidates.size() - 1; i > 0; i--) {
				int j = city.getRandom().nextInt(i + 1);
				Resident t = candidates.get(i);
				candidates.set(i, candidates.get(j));
				candidates.set(j, t);
			}
			// a stall, or a counter, with nobody behind it is seen at once: who sells comes before who walks by, the nearest first
			candidates.sort(java.util.Comparator.comparingDouble(c -> {
				double far = c.activity == Activity.WORK ? Math.hypot(c.targetX - player.getX(), c.targetZ - player.getZ()) : 1000;
				return c.onDuty || c.work().poiRef() != 0 && far < INDOORS ? far : 1000;
			}));
			looking = candidates.size();
			for (Resident c : candidates) {
				slowest(c);
				if (budget <= 0 || near >= cfg.maxActivePerPlayer || active.size() - carrying >= cfg.maxActive || System.nanoTime() - began > SPAWN_BUDGET_NANOS) {
					late = System.nanoTime() - began > SPAWN_BUDGET_NANOS;
					break; // the others at the next second
				}
				BlockPos pos;
				Premises.Spot spot = null;
				if (c.journey != null) {
					if (!c.journey.known()) {
						c.journey.lookUp(Util.backgroundExecutor());
						unknown++;
						continue;
					}
					double[] at = c.journey.at(clock);
					pos = onTheWay(city, at);
				} else {
					Premises.Place outside = gathering(c.targetX, c.targetZ);
					boolean open = outside != null;
					if (open && c.activity == Activity.WORK && selling >= cfg.maxActivePerPlayer / 2) {
						tooMany++;
						continue; // and there must be somebody who buys
					}
					Premises.Place inside = open ? outside : Seating.placed(c.activity) ? Premises.at(c.targetX, c.targetZ, Util.backgroundExecutor()) : Premises.NOWHERE;
					if (inside == null || !open && !inside.empty() && Math.hypot(c.targetX - player.getX(), c.targetZ - player.getZ()) > INDOORS) {
						reading++;
						continue; // its plan is being read, or nobody would see who is in there
					}
					spot = inside.empty() ? null : open ? Seating.near(inside, c.id(), c.activity, city.getRandom(), player.getX(), player.getZ(), cfg.spawnRadius)
							: Seating.take(inside, c.id(), c.activity, city.getRandom());
					if (open && spot == null && c.activity != Activity.PASSEGGIATA) {
						full++;
						continue; // the stalls are still coming up, or every place is taken
					}
					pos = spot == null ? spawnPosition(city, c) : loaded(city, spot) ? Seating.beside(city, spot) : null;
					if (pos == null && spot != null && spot.seat() && c.activity == Activity.WORK && loaded(city, spot)) {
						pos = new BlockPos(spot.x(), spot.y(), spot.z()); // shut in between the desk and the wall: they are at their place already
					}
				}
				boolean within = spot != null && gathering(c.targetX, c.targetZ) == null;
				boolean seen = pos == null || !unobserved(city, players, pos, within ? DENTRO : cfg.minSpawnDistance);
				if (seen && pos != null && c.journey == null && (spot == null ? c.activity.outdoors() : !within || c.activity == Activity.WORK && Turni.propri(c, RoutinePlanner.day(clock)))) {
					// one already stands before the stage, or at the counter, or looks along the street: who has to be there comes on foot from round the corner
					pos = spot == null ? aside(city, players, c.targetX, c.targetZ, cfg) : aside(city, players, spot.x(), spot.z(), cfg);
					seen = pos == null;
				}
				if (seen) {
					nowhere += pos == null ? 1 : 0;
					watched += pos == null ? 0 : 1;
					Seating.leave(c.id());
					continue;
				}
				CittadinoEntity e = ResidentsFeature.CITTADINO.create(city, EntitySpawnReason.EVENT);
				if (e == null) {
					return;
				}
				e.setUUID(c.id());
				e.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, city.getRandom().nextFloat() * 360f, 0f);
				e.bind(c);
				c.journey = null;
				if (spot != null) {
					e.settle(spot);
					e.movesOnAt = movesOn(city);
				}
				if (city.addFreshEntity(e)) {
					active.put(c.id(), e);
					spawned++;
					budget--;
					near++;
					selling += spot != null && c.activity == Activity.WORK ? 1 : 0;
				}
			}
		}
	}

	/** Who has taken longest to be looked at in this run, and for how long: said with the warning when a run is slow. */
	private Resident looked, slow;
	private long lookedAt, slowFor;

	private void slowest(Resident next) {
		long now = System.nanoTime();
		if (looked != null && now - lookedAt > slowFor) {
			slowFor = now - lookedAt;
			slow = looked;
		}
		looked = next;
		lookedAt = now;
	}

	/** From how far the people inside a shop are worth an entity. */
	private static final double INDOORS = 40;

	private static boolean loaded(ServerLevel city, Premises.Spot s) {
		return city.getChunkSource().getChunkNow(s.x() >> 4, s.z() >> 4) != null;
	}

	/** How long one stands before a stall of the market: from some seconds to half a minute. */
	private static long movesOn(ServerLevel city) {
		return city.getGameTime() + 20L * (9 + city.getRandom().nextInt(24));
	}

	/** Gives who has come to work, to the bar, to church a place of its own there; who is at the market goes from stall to stall. */
	private void settle(ServerLevel city) {
		for (CittadinoEntity e : active.values()) {
			Resident r = e.resident();
			if (e.isRemoved() || r == null || e.following() != null || e.pinnedUntil > city.getGameTime()) {
				continue;
			}
			Premises.Place outside = gathering(r.targetX, r.targetZ);
			boolean open = outside != null;
			if (open && r.activity == Activity.MARKET && e.place() != null && city.getGameTime() > e.movesOnAt && !e.speaking()) {
				e.setTarget(r.targetX, r.targetZ, r.activity, RoutinePlanner.roamRadius(r.activity));
				e.placeSought = Long.MIN_VALUE;
			}
			if (e.place() != null || !Seating.placed(r.activity) && !open
					|| e.target().getX() != r.targetX || e.target().getZ() != r.targetZ || r.lastPlannedTick == e.placeSought) {
				continue;
			}
			Premises.Place inside = open ? outside : Premises.at(r.targetX, r.targetZ, Util.backgroundExecutor());
			if (inside == null) {
				continue;
			}
			Premises.Spot spot = inside.empty() ? null : open ? Seating.near(inside, r.id(), r.activity, city.getRandom(), e.getX(), e.getZ(), 70)
					: Seating.take(inside, r.id(), r.activity, city.getRandom());
			if (!open || spot != null) {
				e.placeSought = r.lastPlannedTick; // once for each thing it does; what is put up in the open may still be coming up
			}
			if (spot != null) {
				e.settle(spot);
				e.movesOnAt = movesOn(city);
			}
		}
	}

	/** A walkable column near the resident's target (with a little jitter for crowded places). */
	private BlockPos spawnPosition(ServerLevel city, Resident c) {
		int roam = RoutinePlanner.roamRadius(c.activity);
		for (int attempt = 0; attempt < 10; attempt++) {
			int jx = attempt == 0 ? 0 : city.getRandom().nextInt(roam * 2 + 1) - roam;
			int jz = attempt == 0 ? 0 : city.getRandom().nextInt(roam * 2 + 1) - roam;
			int px = c.targetX + jx, pz = c.targetZ + jz;
			// the chunk first: the ground of a town that is still being read would keep the whole game waiting
			if (city.getChunkSource().getChunkNow(px >> 4, pz >> 4) == null) {
				return null;
			}
			BlockPos pos = new BlockPos(px, it.trapanimafia.world.CityTerrain.standY(px, pz), pz); // every column has its own ground
			if (walkable(city, pos)) {
				return pos;
			}
		}
		return null;
	}

	/** Where one can stand about a point of a walk, or null: in a bad moment, the next second is another point. */
	private static BlockPos onTheWay(ServerLevel city, double[] at) {
		for (int[] d : new int[][] {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {2, 0}, {0, 2}, {-2, 0}, {0, -2}}) {
			int px = (int) Math.floor(at[0]) + d[0], pz = (int) Math.floor(at[1]) + d[1];
			if (city.getChunkSource().getChunkNow(px >> 4, pz >> 4) == null) {
				return null;
			}
			BlockPos pos = new BlockPos(px, it.trapanimafia.world.CityTerrain.standY(px, pz), pz);
			if (walkable(city, pos)) {
				return pos;
			}
		}
		return null;
	}

	public static boolean walkable(ServerLevel city, BlockPos pos) {
		BlockState below = city.getBlockState(pos.below());
		BlockState feet = city.getBlockState(pos);
		BlockState head = city.getBlockState(pos.above());
		return (below.isSolidRender() || it.trapanimafia.world.StradaBlock.low(below)) && feet.getCollisionShape(city, pos).isEmpty() && head.getCollisionShape(city, pos.above()).isEmpty()
				&& feet.getFluidState().isEmpty();
	}

	/** How near somebody may appear behind a wall, where nobody sees them: who serves in a shop is there when one opens the door. */
	private static final int DENTRO = 6;

	/** Whether one sees somebody who stands there: their chest or their head, through a window too. */
	private static boolean sees(ServerLevel city, Vec3 eye, Vec3 feet) {
		for (double high : new double[] {1.1, 1.7}) {
			if (city.clip(new net.minecraft.world.level.ClipContext(eye, feet.add(0, high, 0), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE,
					net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether somebody can appear there: not before one's eyes, unless one has only just got there oneself, and the town is still being set.
	 *
	 * @param near nearer than this never, if one has been there for a while
	 */
	private boolean unobserved(ServerLevel city, List<ServerPlayer> players, BlockPos pos, int near) {
		Vec3 p = Vec3.atBottomCenterOf(pos);
		for (ServerPlayer player : players) {
			Vec3 eye = player.getEyePosition();
			Vec3 d = p.subtract(eye);
			double dist = d.length();
			boolean setting = justArrived(player);
			if (dist < (setting ? NEAR_YOU : near)) {
				return false;
			}
			boolean before = dist < TrapaniConfig.get().population.minSpawnDistance || player.getLookAngle().dot(d.scale(1.0 / dist)) > 0.55;
			if (!setting && dist < 36 && before && sees(city, eye, p)) {
				return false;
			}
		}
		return true;
	}

	/** A point of a street about a place that nobody has before their eyes, from where one walks to it; null when a few tries find none. */
	private BlockPos aside(ServerLevel city, List<ServerPlayer> players, int x, int z, TrapaniConfig.Population cfg) {
		for (int attempt = 0; attempt < 8; attempt++) {
			double way = city.getRandom().nextDouble() * Math.PI * 2, far = 14 + city.getRandom().nextInt(24);
			int px = x + (int) Math.round(Math.cos(way) * far), pz = z + (int) Math.round(Math.sin(way) * far);
			if (city.getChunkSource().getChunkNow(px >> 4, pz >> 4) == null) {
				continue;
			}
			BlockPos pos = new BlockPos(px, it.trapanimafia.world.CityTerrain.standY(px, pz), pz);
			if (walkable(city, pos) && unobserved(city, players, pos, cfg.minSpawnDistance)) {
				return pos;
			}
		}
		return null;
	}

	private void converse(ServerLevel city) {
		ResidentHooks.AmbientChat chat = ResidentHooks.ambientChat();
		if (chat == null) {
			return;
		}
		long now = city.getGameTime();
		long cooldown = TrapaniConfig.get().dialogue.ambientCooldownSeconds * 20L;
		List<CittadinoEntity> idle = new ArrayList<>();
		for (CittadinoEntity e : active.values()) {
			if (!e.isRemoved() && e.atTarget(1) && !e.speaking() && now - e.lastConversationTick > cooldown) {
				idle.add(e);
			}
		}
		for (int i = 0; i < idle.size(); i++) {
			CittadinoEntity a = idle.get(i);
			if (now - a.lastConversationTick <= cooldown) {
				continue;
			}
			for (int j = i + 1; j < idle.size(); j++) {
				CittadinoEntity b = idle.get(j);
				if (now - b.lastConversationTick > cooldown && a.distanceToSqr(b) < 9 && city.getRandom().nextInt(3) == 0) {
					Resident ra = a.resident(), rb = b.resident();
					if (ra != null && rb != null) {
						a.lastConversationTick = now;
						b.lastConversationTick = now;
						a.getLookControl().setLookAt(b, 30f, 30f);
						b.getLookControl().setLookAt(a, 30f, 30f);
						chat.converse(a, ra, b, rb);
					}
					break;
				}
			}
		}
	}

	/**
	 * Makes a resident appear at (or near) a position for a scripted encounter, keeping them for
	 * {@code pinTicks} even if their routine says they are indoors. Returns the existing NPC if already visible.
	 */
	public CittadinoEntity materializeAt(ServerLevel city, Resident r, BlockPos near, int pinTicks) {
		CittadinoEntity existing = entityOf(r.id());
		if (existing != null) {
			existing.pinnedUntil = city.getGameTime() + pinTicks;
			if (existing.distanceToSqr(Vec3.atBottomCenterOf(near)) > 24 * 24) {
				BlockPos p = walkableNear(city, near);
				if (p != null) {
					existing.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, existing.getYRot(), 0f);
				}
			}
			existing.setTarget(near.getX(), near.getZ(), r.activity, 2);
			return existing;
		}
		BlockPos pos = walkableNear(city, near);
		if (pos == null) {
			return null;
		}
		CittadinoEntity e = ResidentsFeature.CITTADINO.create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		e.setUUID(r.id());
		e.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, city.getRandom().nextFloat() * 360f, 0f);
		e.bind(r);
		e.setTarget(pos.getX(), pos.getZ(), r.activity, 2);
		e.pinnedUntil = city.getGameTime() + pinTicks;
		if (!city.addFreshEntity(e)) {
			return null;
		}
		active.put(r.id(), e);
		spawned++;
		return e;
	}

	/**
	 * Puts somebody who is not about exactly at a place of their own, where no street leads (a balcony), for a while; null when their body is somewhere already.
	 */
	public CittadinoEntity placeAt(ServerLevel city, Resident r, it.trapanimafia.world.signals.Premises.Spot spot, int pinTicks) {
		CittadinoEntity e = entityOf(r.id()) != null ? null : ResidentsFeature.CITTADINO.create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		e.setUUID(r.id());
		double[] at = it.trapanimafia.world.gen.Pieghe.posto(spot, spot.x() + 0.5, spot.z() + 0.5); // a balcony on a wall that runs askew
		e.snapTo(at[0], spot.y(), at[1], spot.yaw(), 0f);
		e.setYHeadRot(spot.yaw());
		e.setYBodyRot(spot.yaw());
		e.bind(r);
		e.settle(spot);
		e.pinnedUntil = city.getGameTime() + pinTicks;
		if (!city.addFreshEntity(e)) {
			return null;
		}
		active.put(r.id(), e);
		spawned++;
		return e;
	}

	/**
	 * Puts somebody who is not about straight on to a vehicle, for a while (who rides a bus that comes from far off); null when their body is somewhere already, or
	 * there is no room.
	 */
	public CittadinoEntity carry(ServerLevel city, Resident r, net.minecraft.world.entity.Entity vehicle, int pinTicks) {
		CittadinoEntity e = entityOf(r.id()) != null ? null : ResidentsFeature.CITTADINO.create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		e.setUUID(r.id());
		e.snapTo(vehicle.getX(), vehicle.getY(), vehicle.getZ(), vehicle.getYRot(), 0f);
		e.bind(r);
		e.pinnedUntil = city.getGameTime() + pinTicks;
		if (!city.addFreshEntity(e)) {
			return null;
		}
		if (!e.startRiding(vehicle, true, true)) {
			e.discard();
			return null;
		}
		active.put(r.id(), e);
		r.journey = null;
		spawned++;
		return e;
	}

	/** The nearest walkable column (spiral search up to 5 blocks), each at its own ground (CityTerrain). */
	public static BlockPos walkableNear(ServerLevel city, BlockPos center) {
		for (int r = 0; r <= 5; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int px = center.getX() + dx, pz = center.getZ() + dz;
					if (city.getChunkSource().getChunkNow(px >> 4, pz >> 4) == null) {
						continue;
					}
					BlockPos p = new BlockPos(px, it.trapanimafia.world.CityTerrain.standY(px, pz), pz);
					if (walkable(city, p)) {
						return p;
					}
				}
			}
		}
		return null;
	}

	/** Removes every NPC (server stopping, player left the city). */
	public void clear() {
		lastClock = Long.MIN_VALUE;
		for (CittadinoEntity e : active.values()) {
			if (!e.isRemoved()) {
				e.discard();
			}
		}
		active.clear();
		Seating.clear();
	}
}
