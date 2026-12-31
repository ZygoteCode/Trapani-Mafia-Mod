package it.trapanimafia.personaggi.fauna;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.Stormi.Posto;
import it.trapanimafia.personaggi.fauna.Stormi.Stormo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.SaltPans;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The life of the birds near the players (E-70, {@link Stormi}). The flamingos of a flock sift the water, walk a few steps, sleep on one
 * leg; when somebody comes near they raise their heads and walk away, and when he comes too near they all take wing, one after the
 * other, and come down again in another basin: one sees them better from the embankment, standing still or sneaking. The gulls go round
 * over the port, come down on the roofs, on the quays and on the water, cry, and leave when one gets too close.
 * <p>
 * Only those near a player exist; the rest is written in the day.
 */
public final class Fauna {
	/** How near a player the birds of a place appear, and how far from everybody they go, in blocks. */
	private static final int NEAR = 104, FAR = 148;

	private static final class Bird {
		final int number;
		final UccelloEntity seen;
		double x, y, z;
		int column = Integer.MIN_VALUE, row;
		float yaw;
		/** In flight: how long after the first it left, its place in the flock when it left and when it lands, how much higher it keeps. */
		int delay;
		double[] from, to;
		double higher;
		/** Until when it walks away from somebody, and which way. */
		int wary;
		double ax, az;

		Bird(int number, UccelloEntity seen) {
			this.number = number;
			this.seen = seen;
		}
	}

	private static final class Flock {
		final Stormo of;
		final long day;
		double x, z;
		final List<Bird> birds = new ArrayList<>();
		Rotta way;
		int since, calm;
		double[] end;

		Flock(Stormo of, long day, double x, double z) {
			this.of = of;
			this.day = day;
			this.x = x;
			this.z = z;
		}
	}

	private static final class Gull {
		final int number;
		final UccelloEntity seen;
		double x, y, z;
		boolean aloft = true, afloat;
		double[] perch;
		int since, cry, crying, scared;

		Gull(int number, UccelloEntity seen) {
			this.number = number;
			this.seen = seen;
		}
	}

	private static final class Colony {
		final Posto of;
		/** The highest thing about the place: they go round over it. */
		final double top;
		final List<Gull> gulls = new ArrayList<>();

		Colony(Posto of, double top) {
			this.of = of;
			this.top = top;
		}
	}

	private static final List<Flock> FLOCKS = new ArrayList<>();
	private static final List<Colony> COLONIES = new ArrayList<>();
	/** Where the flocks that have been made to fly today stand now: number of the flock -> {x, z}. */
	private static final Map<Integer, double[]> MOVED = new HashMap<>();
	private static final Map<UUID, Integer> TOLD = new HashMap<>();
	private static long movedOn = Long.MIN_VALUE;

	private Fauna() {
	}

	/** Forgets everything: the server has stopped. */
	public static void clear() {
		FLOCKS.clear();
		COLONIES.clear();
		MOVED.clear();
		TOLD.clear();
	}

	public static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		CityRepository.Loaded data = city == null ? null : CityRepository.get();
		if (data == null) {
			return;
		}
		int now = server.getTickCount();
		long clock = city.getOverworldClockTime();
		List<ServerPlayer> people = city.players();
		if (now % 20 == 9) {
			refresh(city, data, CityCalendar.day(clock), CityCalendar.hour(clock), now, people);
		}
		double hour = CityCalendar.hour(clock);
		for (int k = FLOCKS.size() - 1; k >= 0; k--) {
			Flock f = FLOCKS.get(k);
			f.birds.removeIf(b -> b.seen.isRemoved());
			if (f.birds.isEmpty()) {
				FLOCKS.remove(k);
			} else if (f.way != null) {
				fly(city, f, now);
			} else {
				wade(city, data, f, now, hour, people);
			}
		}
		for (Colony c : COLONIES) {
			c.gulls.removeIf(g -> g.seen.isRemoved());
			for (Gull g : c.gulls) {
				soar(city, c, g, now, hour, people);
			}
		}
	}

	private static double nearest(List<ServerPlayer> people, double x, double z) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : people) {
			best = Math.min(best, Math.hypot(p.getX() - x, p.getZ() - z));
		}
		return best;
	}

	// ------------------------------------------------------------------ who is there

	private static void refresh(ServerLevel city, CityRepository.Loaded data, long day, double hour, int now, List<ServerPlayer> people) {
		TrapaniConfig.Fauna set = TrapaniConfig.get().fauna;
		if (day != movedOn) {
			movedOn = day;
			MOVED.clear();
		}
		FLOCKS.removeIf(f -> {
			boolean gone = !set.enabled || nearest(people, f.x, f.z) > FAR && (f.end == null || nearest(people, f.end[0], f.end[1]) > FAR);
			if (gone) {
				f.birds.forEach(b -> b.seen.discard());
			}
			return gone;
		});
		COLONIES.removeIf(c -> {
			boolean gone = !set.enabled || nearest(people, c.of.x(), c.of.z()) > FAR;
			if (gone) {
				c.gulls.forEach(g -> g.seen.discard());
			}
			return gone;
		});
		if (!set.enabled || people.isEmpty()) {
			return;
		}
		int flamingos = 0, gulls = 0;
		for (Flock f : FLOCKS) {
			if (f.way == null && f.birds.size() < f.of.birds()) {
				join(city, f, hour, now);
			}
			flamingos += f.birds.size();
		}
		List<Stormo> close = new ArrayList<>();
		List<Stormo> all = new ArrayList<>(Stormi.of(data.data(), day));
		all.addAll(Stormi.altri(data.data(), day));
		if (hour > 21) { // those of tomorrow are placed in the evening, aside: at midnight they are there
			Stormi.of(data.data(), day + 1);
			Stormi.altri(data.data(), day + 1);
		}
		for (Stormo s : all) {
			double[] at = MOVED.getOrDefault(s.number(), new double[] {s.x(), s.z()});
			if (nearest(people, at[0], at[1]) < NEAR && FLOCKS.stream().noneMatch(f -> f.of.number() == s.number() && f.day == day)) {
				close.add(s);
			}
		}
		close.sort(Comparator.comparingDouble(s -> nearest(people, s.x(), s.z())));
		for (Stormo s : close) {
			if (flamingos + s.birds() > set.maxFlamingos) {
				if (s.specie() == Specie.FENICOTTERO) {
					continue; // a smaller group farther away may still find room
				}
				break;
			}
			double[] at = MOVED.getOrDefault(s.number(), new double[] {s.x(), s.z()});
			flamingos += raise(city, s, day, at[0], at[1], hour, now);
		}
		for (Colony c : COLONIES) {
			int wanted = Stormi.gulls(c.of, hour);
			for (Gull g : c.gulls) {
				if (g.number >= wanted && nearest(people, g.x, g.z) > 26) {
					g.seen.discard(); // to the roosts, at dusk
				}
			}
			gulls += c.gulls.size();
		}
		for (Posto p : Stormi.places()) {
			if (nearest(people, p.x(), p.z()) < NEAR) {
				Colony colony = COLONIES.stream().filter(c -> c.of == p).findFirst().orElse(null);
				if (colony == null && city.isPositionEntityTicking(new BlockPos(p.x(), 80, p.z()))) {
					COLONIES.add(colony = new Colony(p, top(city, p)));
				}
				for (int n = 0; colony != null && n < Stormi.gulls(p, hour) && gulls < set.maxGulls; n++) {
					int number = n;
					if (colony.gulls.stream().noneMatch(g -> g.number == number && !g.seen.isRemoved())) {
						gulls += hatch(city, colony, n, now);
					}
				}
			}
		}
	}

	private static UccelloEntity put(ServerLevel city, EntityType<UccelloEntity> kind, double x, double y, double z, float yaw, Atto act, boolean young) {
		if (!city.isPositionEntityTicking(BlockPos.containing(x, y, z))) {
			return null;
		}
		UccelloEntity bird = new UccelloEntity(kind, city);
		bird.snapTo(x, y, z, yaw, 0);
		bird.act(act);
		bird.young(young);
		return city.addFreshEntity(bird) ? bird : null;
	}

	private static int raise(ServerLevel city, Stormo s, long day, double x, double z, double hour, int now) {
		Flock f = new Flock(s, day, x, z);
		join(city, f, hour, now);
		if (!f.birds.isEmpty()) {
			FLOCKS.add(f);
		}
		return f.birds.size();
	}

	/** Puts in their places those of a flock who are not there yet: the pond may come up before one's eyes a piece at a time. */
	private static void join(ServerLevel city, Flock f, double hour, int now) {
		Stormo s = f.of;
		for (int n = 0; n < s.birds(); n++) {
			int number = n;
			if (f.birds.stream().anyMatch(b -> b.number == number)) {
				continue;
			}
			long spell = Stormi.spell(s, n, now);
			double[] at = Stormi.spot(s, n, spell);
			double bx = f.x + at[0], bz = f.z + at[1], by = Stormi.bottom(bx, bz);
			float yaw = it.trapanimafia.world.gen.CityHash.at(n, s.number(), 0x3A) % 360;
			UccelloEntity seen = put(city, PersonaggiFeature.uccello(s.specie()), bx, by, bz, yaw, Stormi.act(s, n, spell, hour), s.specie() == Specie.FENICOTTERO && Stormi.young(s, n, f.day));
			if (seen != null) {
				Bird b = new Bird(n, seen);
				b.x = bx;
				b.y = by;
				b.z = bz;
				b.yaw = yaw;
				f.birds.add(b);
			}
		}
	}

	// ------------------------------------------------------------------ the flamingos

	/** How near one may come before they walk away, and before they fly: less when he sneaks, more when he runs or drives. */
	private static double[] respect(ServerPlayer p) {
		return p.isSpectator() ? new double[] {0, 0} : p.isShiftKeyDown() ? new double[] {8, 4.5} : p.isSprinting() || p.isPassenger() || p.isFallFlying() ? new double[] {20, 12} : new double[] {14, 8};
	}

	private static void wade(ServerLevel city, CityRepository.Loaded data, Flock f, int now, double hour, List<ServerPlayer> people) {
		SaltPans pans = SaltPans.of(data.data());
		boolean look = (now + f.of.number()) % 5 == 0 && nearest(people, f.x, f.z) < f.of.radius() + 30;
		for (Bird b : f.birds) {
			if (look) {
				for (ServerPlayer p : people) {
					double dx = b.x - p.getX(), dz = b.z - p.getZ(), d = Math.hypot(dx, dz);
					double[] respect = respect(p);
					if (d < respect[1] && Math.abs(p.getY() - b.y) < 12) {
						takeOff(city, data, f, now, p, people);
						return;
					}
					if (d < respect[0]) {
						b.wary = now + 50;
						b.ax = dx / Math.max(0.1, d);
						b.az = dz / Math.max(0.1, d);
					}
				}
			}
			long spell = Stormi.spell(f.of, b.number, now);
			Atto act = now < f.calm ? Atto.ALLERTA : Stormi.act(f.of, b.number, spell, hour);
			double[] spot = Stormi.spot(f.of, b.number, spell);
			double tx = f.x + spot[0] - b.x, tz = f.z + spot[1] - b.z, speed = 0.017;
			if (b.wary > now) {
				act = Atto.ALLERTA;
				tx = b.ax;
				tz = b.az;
				speed = 0.05;
			}
			double d = Math.hypot(tx, tz);
			if (d > 0.06) {
				double step = Math.min(d, speed), nx = b.x + tx / d * step, nz = b.z + tz / d * step;
				if (Stormi.water(pans, nx, nz)) {
					b.x = nx;
					b.z = nz;
					b.yaw = heading(tx, tz);
					if (act == Atto.RIPOSO || act == Atto.DORME) {
						act = Atto.PASCOLO; // it gets there first
					}
				}
			}
			int column = Mth.floor(b.x), row = Mth.floor(b.z);
			if (column != b.column || row != b.row) {
				b.column = column;
				b.row = row;
				b.y = Stormi.bottom(b.x, b.z);
			}
			b.seen.act(act);
			b.seen.keep(b.x, b.y, b.z, b.yaw, 6);
		}
		if ((now + f.of.number() * 7) % 20 == 0 && now > f.calm && city.getRandom().nextInt(700) == 0 && hour > 6 && hour < 20) {
			takeOff(city, data, f, now, null, people); // of their own accord, to other waters
		}
	}

	/** Something has banged (phase 31 [CB-22]): the birds on the ground within reach take wing, and stay up for a while. Server thread. @return how many flocks and gulls */
	public static int boato(ServerLevel city, double x, double z, double reach) {
		CityRepository.Loaded data = CityRepository.get();
		int now = city.getServer().getTickCount(), many = 0;
		for (Flock f : data == null ? List.<Flock>of() : FLOCKS) {
			if (f.way == null && Math.hypot(f.x - x, f.z - z) < reach + f.of.radius()) {
				takeOff(city, data, f, now, null, city.players());
				many++;
			}
		}
		for (Colony c : COLONIES) {
			for (Gull g : c.gulls) {
				if (Math.hypot(g.x - x, g.z - z) < reach && g.scared < now + 200) {
					g.scared = now + 700;
					many++;
				}
			}
		}
		return many;
	}

	/** From 0 to 1, gently at both ends. */
	private static double smooth(double t) {
		double u = Math.clamp(t, 0.0, 1.0);
		return u * u * (3 - 2 * u);
	}

	private static float heading(double dx, double dz) {
		return (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
	}

	private static void takeOff(ServerLevel city, CityRepository.Loaded data, Flock f, int now, ServerPlayer by, List<ServerPlayer> people) {
		List<double[]> shy = new ArrayList<>(), others = new ArrayList<>();
		for (ServerPlayer p : people) {
			shy.add(new double[] {p.getX(), p.getZ()});
		}
		for (Flock o : FLOCKS) {
			if (o != f) {
				others.add(o.end == null ? new double[] {o.x, o.z} : o.end);
			}
		}
		double[] to = Stormi.landing(data.data(), f.of, f.x, f.z, shy, others, now);
		RandomSource rng = city.getRandom();
		f.end = to == null ? new double[] {f.x, f.z} : to; // nowhere else to go: a turn in the air, and back
		f.way = new Rotta(f.x, Stormi.bottom(f.x, f.z), f.z, f.end[0], Stormi.bottom(f.end[0], f.end[1]), f.end[1], rng.nextBoolean() ? 1 : -1, 9 + rng.nextInt(6));
		f.since = now;
		double fx = by == null ? f.x : by.getX(), fz = by == null ? f.z : by.getZ();
		List<Bird> order = new ArrayList<>(f.birds);
		order.sort(Comparator.comparingDouble(b -> Math.hypot(b.x - fx, b.z - fz)));
		int lands = now + (int) f.way.ticks();
		for (int k = 0; k < order.size(); k++) {
			Bird b = order.get(k);
			b.delay = k * 3 / 2 + rng.nextInt(6);
			b.from = new double[] {b.x - f.x, b.z - f.z};
			b.to = Stormi.spot(f.of, b.number, Stormi.spell(f.of, b.number, lands + b.delay));
			b.higher = rng.nextDouble() * 3;
		}
		for (int k = 0; k < 4 && k < order.size(); k++) {
			Bird b = order.get(k * order.size() / 4);
			city.playSound(null, b.x, b.y + 1, b.z, SoundEvents.PARROT_FLY, SoundSource.AMBIENT, 1.4f, 0.5f + rng.nextFloat() * 0.2f);
		}
		if (by != null && now - TOLD.getOrDefault(by.getUUID(), -10000) > 2400) {
			TOLD.put(by.getUUID(), now);
			by.sendOverlayMessage(Component.translatable("trapani_mafia.fauna.volo"));
		}
	}

	private static void fly(ServerLevel city, Flock f, int now) {
		double whole = f.way.ticks();
		int down = 0;
		for (Bird b : f.birds) {
			double t = now - f.since - b.delay;
			if (t < 0) {
				b.seen.act(Atto.ALLERTA);
				b.seen.keep(b.x, b.y, b.z, b.yaw, 6);
				continue;
			}
			double[] at = f.way.at(t);
			double s = smooth(t / whole), x = at[0] + Mth.lerp(s, b.from[0], b.to[0]), z = at[2] + Mth.lerp(s, b.from[1], b.to[1]);
			double y = at[1] + b.higher * Math.sin(Math.PI * Math.clamp(t / whole, 0.0, 1.0));
			if (t >= whole) {
				down++;
				b.seen.act(Atto.ALLERTA);
			} else {
				// they beat their wings most of the time, and glide down
				b.seen.act(t > 60 && (y < b.y - 0.03 || (now / 22 + b.number * 5) % 9 == 0) ? Atto.PLANA : Atto.VOLO);
				if (Math.hypot(x - b.x, z - b.z) > 0.02) {
					b.yaw = heading(x - b.x, z - b.z);
				}
				if (t % 24 == 0 && city.getRandom().nextInt(9) == 0) {
					city.playSound(null, x, y, z, SoundEvents.PARROT_FLY, SoundSource.AMBIENT, 1f, 0.5f);
				}
			}
			b.x = x;
			b.y = y;
			b.z = z;
			b.seen.keep(x, y, z, b.yaw, 16);
		}
		if (down == f.birds.size()) {
			f.x = f.end[0];
			f.z = f.end[1];
			f.way = null;
			f.end = null;
			f.calm = now + 140;
			for (Bird b : f.birds) {
				b.column = Integer.MIN_VALUE;
				b.wary = 0;
			}
			if (f.day == movedOn) {
				MOVED.put(f.of.number(), new double[] {f.x, f.z});
			}
		}
	}

	// ------------------------------------------------------------------ the gulls

	/** The highest roof, mast or pole about a place, as far as the gulls go. */
	private static double top(ServerLevel city, Posto p) {
		int top = city.getSeaLevel();
		for (int dz = -32; dz <= 32; dz += 4) {
			for (int dx = -32; dx <= 32; dx += 4) {
				if (it.trapanimafia.world.Arrivo.ce(city, p.x() + dx, p.z() + dz)) {
					top = Math.max(top, city.getHeight(Heightmap.Types.MOTION_BLOCKING, p.x() + dx, p.z() + dz));
				}
			}
		}
		return top;
	}

	private static int hatch(ServerLevel city, Colony c, int number, int now) {
		double[] at = Stormi.ring(c.of, number, now);
		double x = c.of.x() + at[0], y = c.top + at[1], z = c.of.z() + at[2];
		UccelloEntity seen = put(city, PersonaggiFeature.GABBIANO, x, y, z, 0, Atto.PLANA, false);
		if (seen == null) {
			return 0;
		}
		Gull g = new Gull(number, seen);
		g.x = x;
		g.y = y;
		g.z = z;
		g.since = now - 1000;
		g.cry = now + 40 + city.getRandom().nextInt(400);
		c.gulls.add(g);
		return 1;
	}

	/** Somewhere to come down: the edge of a roof or of a quay, a pole, the sand, the water; null when none has been found. */
	private static double[] perch(ServerLevel city, Colony c, List<ServerPlayer> people) {
		RandomSource rng = city.getRandom();
		double[] last = null;
		for (int k = 0; k < 24; k++) {
			double a = rng.nextDouble() * Math.PI * 2, r = 6 + 28 * rng.nextDouble();
			int x = Mth.floor(c.of.x() + r * Math.cos(a)), z = Mth.floor(c.of.z() + r * Math.sin(a));
			if (!it.trapanimafia.world.Arrivo.ce(city, x, z) || nearest(people, x + 0.5, z + 0.5) < 7) {
				continue;
			}
			int h = city.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
			BlockPos under = new BlockPos(x, h - 1, z);
			BlockState state = city.getBlockState(under);
			if (!state.getFluidState().isEmpty() && state.getCollisionShape(city, under).isEmpty()) {
				last = new double[] {x + 0.5, h - 1 + 0.82, z + 0.5, 1};
				continue; // the water, if there is nothing better
			}
			VoxelShape shape = state.getCollisionShape(city, under);
			if (shape.isEmpty() || state.is(BlockTags.LEAVES)) {
				continue;
			}
			double[] on = {x + 0.5, h - 1 + shape.max(Direction.Axis.Y), z + 0.5, 0};
			for (Direction d : Direction.Plane.HORIZONTAL) {
				if (city.getHeight(Heightmap.Types.MOTION_BLOCKING, x + d.getStepX(), z + d.getStepZ()) <= h - 2) {
					return on; // on the edge, where one sees the fish come
				}
			}
			last = on;
		}
		return last;
	}

	private static void soar(ServerLevel city, Colony c, Gull g, int now, double hour, List<ServerPlayer> people) {
		int gone = now - g.since;
		boolean wants = g.scared > now || Stormi.aloft(c.of, g.number, now);
		if (g.aloft && !wants && gone > 200) {
			g.perch = perch(city, c, people);
			if (g.perch != null) {
				g.afloat = g.perch[3] > 0;
				g.aloft = false;
				g.since = now;
			}
		} else if (!g.aloft && gone > 100 && (wants || now % 4 == 0 && nearest(people, g.x, g.z) < 5.5)) {
			if (!wants) {
				g.scared = now + 500;
			}
			g.aloft = true;
			g.since = now;
		}
		gone = now - g.since;
		double[] at = Stormi.ring(c.of, g.number, now);
		double x = c.of.x() + at[0], y = c.top + at[1], z = c.of.z() + at[2];
		Atto act = Atto.PLANA;
		if (g.perch != null && (!g.aloft || gone < 100)) {
			// up at once and then away; down from over the place
			double s = smooth(gone / 100.0), high = g.aloft ? smooth(gone / 60.0) : 1 - smooth((gone - 30) / 70.0);
			double away = g.aloft ? s : 1 - s;
			x = Mth.lerp(away, g.perch[0], x);
			y = Mth.lerp(high, g.perch[1], y);
			z = Mth.lerp(away, g.perch[2], z);
		}
		boolean landed = !g.aloft && gone >= 100;
		if (!landed) {
			act = g.aloft && gone < 70 || !g.aloft && gone > 60 || y > g.y + 0.012 || (now / 18 + g.number * 3) % 11 < 3 ? Atto.VOLO : Atto.PLANA;
		} else {
			act = g.crying > now ? Atto.GRIDO : g.afloat ? Atto.NUOTA : Atto.RIPOSO;
		}
		float yaw = landed || Math.hypot(x - g.x, z - g.z) < 0.02 ? g.seen.getYRot() : heading(x - g.x, z - g.z);
		g.x = x;
		g.y = y;
		g.z = z;
		g.seen.act(act);
		g.seen.keep(x, y, z, yaw, 12);
		if (now >= g.cry) {
			RandomSource rng = city.getRandom();
			g.cry = now + 260 + rng.nextInt(900);
			if (hour > 5.5 && hour < 20.5) {
				g.crying = g.afloat ? 0 : now + 32;
				city.playSound(null, x, y, z, PersonaggiFeature.VERSO_GABBIANO, SoundSource.AMBIENT, 2.2f, 0.92f + rng.nextFloat() * 0.16f);
			}
		}
	}

	// ------------------------------------------------------------------ for the command and the autotest

	/** Where one sees the nearest flock of the day from: dry ground as near to it as it bears, {x, z, yaw}; null when there is none. */
	public static double[] lookout(CityRepository.Loaded data, long day, double x, double z) {
		Stormo best = null;
		for (Stormo s : Stormi.subito(data.data(), day)) {
			best = best == null || Math.hypot(s.x() - x, s.z() - z) < Math.hypot(best.x() - x, best.z() - z) ? s : best;
		}
		if (best == null) {
			return null;
		}
		SaltPans pans = SaltPans.of(data.data());
		for (double r = best.radius() + 12; r < 120; r += 1.5) {
			for (int k = 0; k < 48; k++) {
				double a = k * Math.PI / 24, px = best.x() + r * Math.cos(a), pz = best.z() + r * Math.sin(a);
				SaltPans.Cell cell = pans.at(Mth.floor(px), Mth.floor(pz));
				if (cell != null && cell.bank() && pans.works(data.data()).channel(Mth.floor(px), Mth.floor(pz)) == null) {
					return new double[] {px, pz, heading(best.x() - px, best.z() - pz)};
				}
			}
		}
		return null;
	}

	/** How many flamingos and how many gulls are up now: {flamingos, gulls}. */
	public static int[] up() {
		int flamingos = 0, gulls = 0;
		for (Flock f : FLOCKS) {
			flamingos += f.birds.size();
		}
		for (Colony c : COLONIES) {
			gulls += c.gulls.size();
		}
		return new int[] {flamingos, gulls};
	}

	/** Whether some flock is in the air. */
	public static boolean flying() {
		return FLOCKS.stream().anyMatch(f -> f.way != null);
	}
}
