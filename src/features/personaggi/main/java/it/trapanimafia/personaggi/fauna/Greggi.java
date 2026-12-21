package it.trapanimafia.personaggi.fauna;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.Campagna;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The flocks of the province (phase 20 [PV-38]): some twenty ewes of the Belice valley with their lambs, a ram, a dog and a shepherd, in one pasture in the morning and in
 * another in the afternoon. In between, at eleven and at half past four, they go from one to the other, by a way that crosses a road when there is one: the cars wait. In the
 * heat they lie down; at night they are in the fold.
 * <p>
 * Which pastures there are follows from the map; only the flocks near a player exist, the rest is in the hour of the day.
 */
public final class Greggi {
	/** A square of country with its flock: the pasture of the morning, that of the afternoon, how far apart they are. */
	public record Gregge(long id, double ax, double az, double bx, double bz, boolean road, int many) {
		double length() {
			return Math.hypot(bx - ax, bz - az);
		}
	}

	private static final int SQUARE = 1500, NEAR = 112, FAR = 150;
	/** The hours: out of the fold, off to the other pasture, down in the heat, up again, home. */
	static final double OUT = 6.6, DOWN = 11.4, UP = 15.6, HOME = 18.8, FIRST = 10.6, SECOND = 16.4;
	/** How fast a flock goes, in blocks a tick. */
	static final double PACE = 0.055;
	private static final Map<Long, Gregge> KNOWN = new java.util.concurrent.ConcurrentHashMap<>();
	/** The squares that are being looked at, aside. */
	private static final java.util.Set<Long> ASKED = java.util.concurrent.ConcurrentHashMap.newKeySet();
	private static final Gregge NONE = new Gregge(0, 0, 0, 0, 0, false, 0);

	private static final class Animal {
		final AnimaleEntity seen;
		final int number;
		/** Its place in the flock while it grazes and while it walks: ahead and to the side, in blocks. */
		double x, z, ox, oz, tx, tz;
		int busy;

		Animal(AnimaleEntity seen, int number) {
			this.seen = seen;
			this.number = number;
		}
	}

	private static final class Alive {
		final Gregge of;
		final List<Animal> animals = new ArrayList<>();
		double x, z;
		UUID shepherd;

		Alive(Gregge of) {
			this.of = of;
		}
	}

	private static final Map<Long, Alive> ALIVE = new HashMap<>();
	/** Who keeps a flock today: he has a stick in his hand. */
	private static final Map<UUID, Long> SHEPHERDS = new HashMap<>();

	private Greggi() {
	}

	public static void register() {
		var before = CitizenAccessories.part;
		CitizenAccessories.part = id -> SHEPHERDS.containsKey(id) ? new Accessorio[] {Accessorio.COPPOLA, Accessorio.BASTONE} : before.apply(id);
	}

	public static void clear() {
		ALIVE.values().forEach(a -> a.animals.forEach(n -> n.seen.discard()));
		ALIVE.clear();
		SHEPHERDS.clear();
		KNOWN.clear();
	}

	// ------------------------------------------------------------------ where they are

	/** The flock of a square of the country, or null: one square in three has pastures good for one. The map is read aside, once for each: null until it has been. */
	public static Gregge of(int cx, int cz) {
		long id = (long) cx << 32 | cz & 0xFFFFFFFFL;
		Gregge g = KNOWN.get(id);
		if (g == null && ASKED.add(id)) {
			net.minecraft.util.Util.backgroundExecutor().execute(() -> {
				KNOWN.put(id, look(cx, cz));
				ASKED.remove(id);
			});
		}
		return g == NONE ? null : g;
	}

	/** Looks for the pastures of a square; the one without any is {@link #NONE}. Pure, but for the map it reads. */
	static Gregge look(int cx, int cz) {
		int h = CityHash.at(cx, cz, 0x6EC6);
		CityRepository.Loaded data = CityRepository.at(cx * SQUARE + SQUARE / 2, cz * SQUARE + SQUARE / 2);
		if (data == null || h % 100 >= 46) {
			return NONE;
		}
		Gregge best = NONE;
		for (int n = 0; n < 60; n++) {
			int r = CityHash.at(cx * 61 + n, cz, 0x6EC7);
			int ax = cx * SQUARE + 60 + (r & 0xFFFF) % (SQUARE - 120), az = cz * SQUARE + 60 + (r >>> 12 & 0xFFFF) % (SQUARE - 120);
			if (!pasture(ax, az)) {
				continue;
			}
			for (int w = 0; w < 6; w++) {
				double a = Math.toRadians((r >>> 5) % 360 + w * 60), d = 70 + (r >>> 9) % 70;
				int bx = (int) (ax + Math.cos(a) * d), bz = (int) (az + Math.sin(a) * d);
				Boolean road = pasture(bx, bz) ? way(data, ax, az, bx, bz) : null;
				if (road != null && (best == NONE || road && !best.road)) {
					best = new Gregge((long) cx << 32 | cz & 0xFFFFFFFFL, ax, az, bx, bz, road, 12 + (h >>> 8) % 11);
					if (road) {
						return best;
					}
				}
			}
			if (best != NONE && n > 30) {
				break;
			}
		}
		return best;
	}

	/** Open ground, with grass on it, some ten blocks across. */
	private static boolean pasture(int x, int z) {
		for (int[] d : new int[][] {{0, 0}, {7, 0}, {-7, 0}, {0, 7}, {0, -7}}) {
			CityRepository.Loaded data = CityRepository.at(x + d[0], z + d[1]);
			if (data == null || !Campagna.grass(data.data(), data.index(), x + d[0], z + d[1])) {
				return false;
			}
		}
		return Math.abs(CityTerrain.streetY(x - 7, z) - CityTerrain.streetY(x + 7, z)) < 5 && Math.abs(CityTerrain.streetY(x, z - 7) - CityTerrain.streetY(x, z + 7)) < 5;
	}

	/** Whether the way between two pastures is free (null when it is not), and whether it crosses a road for cars. */
	private static Boolean way(CityRepository.Loaded data, int ax, int az, int bx, int bz) {
		boolean road = false;
		double d = Math.hypot(bx - ax, bz - az);
		for (double s = 0; s <= d; s += 2) {
			int x = (int) Math.floor(ax + (bx - ax) * s / d), z = (int) Math.floor(az + (bz - az) * s / d);
			if (!data.data().landMask().isLand(x, z) || data.index().buildings(x - 3, z - 3, x + 3, z + 3).length > 0 || data.index().barriers(x - 2, z - 2, x + 2, z + 2).length > 0) {
				return null;
			}
			for (int r : data.index().roads(x - 1, z - 1, x + 1, z + 1)) {
				Road way = data.data().roads().get(r);
				if (way.kind() == RoadKind.MOTORWAY || way.kind() == RoadKind.TRUNK || way.kind() == RoadKind.RAIL) {
					return null;
				}
				road |= (way.kind() == RoadKind.SECONDARY || way.kind() == RoadKind.TERTIARY || way.kind() == RoadKind.UNCLASSIFIED) && way.line().distance(x * 10 + 5, z * 10 + 5) < 25;
			}
		}
		return road;
	}

	/** Where along its way a flock is at an hour: 0 in the pasture of the morning, 1 in the other; and whether it is on the way. Pure. */
	static double[] along(Gregge g, double hour) {
		double hours = g.length() / PACE / 1000; // a thousand ticks an hour
		if (hour >= FIRST && hour < FIRST + hours) {
			return new double[] {(hour - FIRST) / hours, 1};
		}
		if (hour >= SECOND && hour < SECOND + hours) {
			return new double[] {1 - (hour - SECOND) / hours, 1};
		}
		return new double[] {hour >= FIRST + hours && hour < SECOND ? 1 : 0, 0};
	}

	// ------------------------------------------------------------------ the day of a flock

	/** Every tick of the city. */
	public static void tick(ServerLevel city) {
		if (city.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		double hour = CityCalendar.hour(city.getOverworldClockTime());
		boolean out = hour >= OUT && hour < HOME && TrapaniConfig.get().population.maxActive > 0 && !city.isRaining();
		if (city.getGameTime() % 40 == 21) {
			for (ServerPlayer p : city.players()) {
				int px = Math.floorDiv(p.getBlockX(), SQUARE), pz = Math.floorDiv(p.getBlockZ(), SQUARE);
				for (int cx = px - 1; cx <= px + 1 && out; cx++) {
					for (int cz = pz - 1; cz <= pz + 1; cz++) {
						if (Math.abs((cx + 0.5) * SQUARE - p.getX()) > SQUARE * 0.5 + 200 || Math.abs((cz + 0.5) * SQUARE - p.getZ()) > SQUARE * 0.5 + 200) {
							continue;
						}
						Gregge g = of(cx, cz);
						if (g != null && !ALIVE.containsKey(g.id)) {
							double t = along(g, hour)[0], x = g.ax + (g.bx - g.ax) * t, z = g.az + (g.bz - g.az) * t;
							if (Math.hypot(x - p.getX(), z - p.getZ()) < NEAR && city.getChunkSource().getChunkNow((int) x >> 4, (int) z >> 4) != null) {
								ALIVE.put(g.id, born(city, g, x, z, hour));
							}
						}
					}
				}
			}
		}
		ALIVE.values().removeIf(a -> {
			boolean gone = !out || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - a.x, p.getZ() - a.z) < FAR);
			if (gone) {
				a.animals.forEach(n -> n.seen.discard());
				SHEPHERDS.remove(a.shepherd);
			} else {
				live(city, a, hour);
			}
			return gone;
		});
	}

	private static Alive born(ServerLevel city, Gregge g, double x, double z, double hour) {
		Alive a = new Alive(g);
		a.x = x;
		a.z = z;
		for (int n = 0; n <= g.many; n++) {
			boolean dog = n == g.many;
			AnimaleEntity e = (dog ? PersonaggiFeature.CANE_MANNARA : PersonaggiFeature.PECORA).create(city, EntitySpawnReason.EVENT);
			if (e == null) {
				continue;
			}
			int h = CityHash.at((int) g.id + n, (int) (g.id >> 32), 0x6EC8);
			// three lambs, the ram, a bell on one in five
			e.look(h % 4 | (n >= 1 && n <= 3 ? AnimaleEntity.LAMB : 0) | (n == 0 ? AnimaleEntity.RAM : 0) | (!dog && n > 3 && h % 5 == 0 ? AnimaleEntity.BELL : 0));
			Animal one = new Animal(e, n);
			place(one, g, city.getRandom());
			one.x = x + one.ox;
			one.z = z + one.oz;
			e.snapTo(one.x, CityTerrain.surfaceY(city, one.x, one.z), one.z, city.getRandom().nextFloat() * 360, 0);
			if (city.addFreshEntity(e)) {
				a.animals.add(one);
			}
		}
		return a;
	}

	/** Another place in the flock: the ewes spread over some ten blocks, the lambs by them, the dog at the edge. */
	private static void place(Animal n, Gregge g, RandomSource random) {
		double r = n.number == g.many ? 9.5 : 1.5 + Math.sqrt(random.nextDouble()) * 7.5, a = random.nextDouble() * Math.PI * 2;
		n.ox = Math.cos(a) * r;
		n.oz = Math.sin(a) * r;
	}

	private static void live(ServerLevel city, Alive a, double hour) {
		Gregge g = a.of;
		double[] where = along(g, hour);
		boolean walking = where[1] > 0, back = hour >= SECOND, lying = hour >= DOWN && hour < UP && !walking;
		a.x = g.ax + (g.bx - g.ax) * where[0];
		a.z = g.az + (g.bz - g.az) * where[0];
		double l = g.length(), ux = (g.bx - g.ax) / l * (back ? -1 : 1), uz = (g.bz - g.az) / l * (back ? -1 : 1);
		RandomSource random = city.getRandom();
		for (Animal n : a.animals) {
			boolean dog = n.number == g.many;
			AnimaleEntity e = n.seen;
			if (walking) {
				// a column four abreast, the lambs behind, the dog that runs along it
				int row = n.number / 4;
				double side = (n.number % 4 - 1.5) * 1.15 + Math.sin(n.number * 2.1) * 0.35, ahead = 5 - row * 1.5 + Math.sin(n.number * 5.7) * 0.4;
				if (dog) {
					double t = city.getGameTime() * 0.025;
					side = 4.2 * Math.signum(Math.sin(t * 0.37));
					ahead = Math.sin(t) * 6;
				}
				n.tx = a.x + ux * ahead - uz * side;
				n.tz = a.z + uz * ahead + ux * side;
				n.busy = 0;
			} else if (--n.busy <= 0) {
				n.busy = lying ? 900 + random.nextInt(900) : 120 + random.nextInt(260);
				if (random.nextInt(lying ? 6 : 3) == 0) {
					place(n, g, random);
				}
				n.tx = a.x + n.ox;
				n.tz = a.z + n.oz;
				int act = random.nextInt(10);
				e.act(dog ? act < 3 ? Atto.BELA : act < 7 ? Atto.SDRAIATA : Atto.RIPOSO : lying ? act < 7 ? Atto.SDRAIATA : Atto.RIPOSO : act < 7 ? Atto.BRUCA : act < 9 ? Atto.RIPOSO : Atto.BELA);
				if (e.act() == Atto.BELA) {
					city.playSound(null, e.getX(), e.getY() + 0.6, e.getZ(), dog ? PersonaggiFeature.ABBAIO : SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 0.8f, e.is(AnimaleEntity.LAMB) ? 1.5f : 0.9f + random.nextFloat() * 0.2f);
				}
			}
			double dx = n.tx - n.x, dz = n.tz - n.z, d = Math.hypot(dx, dz);
			double pace = Math.min(d, dog && walking ? 0.16 : d > 4 ? PACE * 2 : walking ? PACE * 1.25 : PACE * 0.6);
			float yaw = e.getYRot();
			if (d > 0.12) {
				n.x += dx / d * pace;
				n.z += dz / d * pace;
				yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
				if (e.act() != Atto.RIPOSO && (walking || d > 1)) {
					e.act(Atto.RIPOSO);
				}
				if (e.is(AnimaleEntity.BELL) && random.nextInt(26) == 0) {
					city.playSound(null, e.getX(), e.getY() + 0.5, e.getZ(), PersonaggiFeature.CAMPANACCIO, SoundSource.NEUTRAL, 0.5f, 0.92f + e.getId() % 7 * 0.03f);
				}
			} else if (walking) {
				yaw = (float) Math.toDegrees(Math.atan2(-ux, uz));
			}
			e.keep(n.x, CityTerrain.surfaceY(city, n.x, n.z), n.z, yaw, 9);
		}
		if (city.getGameTime() % 30 == 0) {
			shepherd(city, a, ux, uz, walking);
		}
	}

	/** Somebody of the nearest town who works the land keeps the flock today: behind it on the way, at its edge when it grazes. */
	private static void shepherd(ServerLevel city, Alive a, double ux, double uz, boolean walking) {
		var director = ResidentsFeature.director();
		Resident r = a.shepherd == null ? null : Paesani.get(a.shepherd);
		if (r == null || !r.alive) {
			r = Paesani.nearest(Profession.CONTADINO, a.x, a.z, 3_000, x -> !SHEPHERDS.containsKey(x.id()) && director.entityOf(x.id()) == null);
			if (r == null) {
				return;
			}
			SHEPHERDS.remove(a.shepherd);
			a.shepherd = r.id();
			SHEPHERDS.put(r.id(), a.of.id);
		}
		double back = walking ? -9 : 0, side = walking ? 1.5 : 9;
		double x = a.x + ux * back - uz * side, z = a.z + uz * back + ux * side;
		CittadinoEntity e = director.materializeAt(city, r, BlockPos.containing(x, CityTerrain.standY(x, z), z), 200);
		if (e != null) {
			e.setTarget((int) Math.floor(x), (int) Math.floor(z), it.trapanimafia.residents.model.Activity.CAMPI, 1);
		}
	}

	/** How many flocks there are about now (for the autotest). */
	public static int about() {
		return ALIVE.size();
	}
}
