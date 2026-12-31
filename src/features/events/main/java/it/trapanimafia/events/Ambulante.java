package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.PathDriver;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.route.RouteFinder;
import it.trapanimafia.world.signals.Premises.Spot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The street vendor with his three-wheeler (P-17): in the morning he goes round the streets at walking pace, crying his fruit through the loudspeaker; he stops where somebody wants something, gets off,
 * fills the basket that comes down from a balcony ({@link Panaru}) and sells to whoever comes near. One for the town, about the players.
 */
public final class Ambulante {
	/** How fast he goes, in blocks a tick, and how far from one stop to the next, in blocks. */
	private static final float PACE = 0.115f;
	private static final double APART = 42;
	private static final int STOP = 20 * 26, LONGEST = 20 * 75, CRY = 20 * 10;

	private static VehicleEntity cart;
	private static PathDriver driver;
	private static Resident who;
	private static CittadinoEntity man;
	private static CompletableFuture<List<double[]>> way;
	/** Ticks since he stopped, or -1 while he goes. */
	private static int stopped = -1;
	private static double gone;
	private static Vec3 last = Vec3.ZERO;
	private static long nextAt, cryAt;

	private Ambulante() {
	}

	static boolean hours(long day, double hour) {
		return CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && !CityCalendar.quiet(day) && CityCalendar.cycleDay(day) != CityCalendar.MISTERI_DAY && CityWeather.of(day) == CityWeather.Wind.CALMO
				&& hour >= 8.6 && hour < 12.5;
	}

	static void clear() {
		if (who != null) {
			EconomyFeature.PEDDLERS.remove(who.id());
		}
		if (cart != null) {
			cart.ejectPassengers();
			cart.discard();
		}
		if (man != null) {
			man.discard();
		}
		cart = null;
		man = null;
		who = null;
		way = null;
		stopped = -1;
	}

	static void tick(ServerLevel city) {
		if (cart != null) {
			if (cart.isRemoved() || man == null || man.isRemoved() || !drive(city)) {
				clear();
				nextAt = city.getGameTime() + 20 * 60 * 4;
			}
			return;
		}
		if (city.getGameTime() % 40 != 17) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (way != null) {
			if (way.isDone()) {
				List<double[]> path = way.join();
				way = null;
				nextAt = city.getGameTime() + 20 * 60;
				if (path.size() > 1) {
					begin(city, path, day);
				}
			}
			return;
		}
		if (city.getGameTime() >= nextAt && hours(day, CityCalendar.hour(clock)) && !city.players().isEmpty()) {
			plan(city, city.players().get(city.getRandom().nextInt(city.players().size())));
		}
	}

	/** Looks for a way that goes by a player: from one side of them, out of sight, to the other. Worked out aside. */
	private static void plan(ServerLevel city, ServerPlayer p) {
		CityRepository.Loaded data = CityRepository.get();
		nextAt = city.getGameTime() + 20 * 20;
		if (data == null || p.isPassenger()) {
			return;
		}
		double behind = Math.atan2(p.getLookAngle().z, p.getLookAngle().x) + Math.PI + (city.getRandom().nextDouble() - 0.5) * 0.8, x = p.getX(), z = p.getZ();
		way = CompletableFuture.supplyAsync(() -> about(data, x, z, behind), Util.backgroundExecutor()).exceptionally(error -> List.of());
	}

	/** The first way there is, of those that come from behind or from a side, out of one's sight: not every street goes straight on. */
	private static List<double[]> about(CityRepository.Loaded data, double x, double z, double behind) {
		for (double off : new double[] {0, 0.6, -0.6, 1.1, -1.1, 1.6, -1.6, 2, -2}) {
			List<double[]> path = round(data, x, z, behind + off);
			if (path.size() > 1) {
				return path;
			}
		}
		return List.of();
	}

	/** A way along the streets that comes from {@code behind} (an angle), passes by the point and goes on; empty where the street is too busy, or there is none. */
	static List<double[]> round(CityRepository.Loaded data, double x, double z, double behind) {
		CityLocator.StreetHit by = CityLocator.nearestStreet(data, x, z, 30);
		if (by == null || !quiet(by.road())) {
			return List.of();
		}
		int[] from = vertex(data, x + Math.cos(behind) * 72, z + Math.sin(behind) * 72), to = vertex(data, x - Math.cos(behind) * 110, z - Math.sin(behind) * 110);
		if (from == null || to == null) {
			return List.of();
		}
		List<double[]> out = new ArrayList<>(RouteFinder.drive(data.data(), data.index(), from[0], from[1], by.x(), by.z()));
		List<double[]> on = out.isEmpty() ? List.of() : RouteFinder.drive(data.data(), data.index(), by.x(), by.z(), to[0], to[1]);
		out.addAll(on);
		return on.isEmpty() || RouteFinder.length(out) > 900 ? List.of() : out;
	}

	/** A street where one hears him and where he is in nobody's way. */
	private static boolean quiet(Road r) {
		RoadKind k = r.kind();
		return k == RoadKind.RESIDENTIAL || k == RoadKind.LIVING_STREET || k == RoadKind.UNCLASSIFIED || k == RoadKind.TERTIARY;
	}

	private static int[] vertex(CityRepository.Loaded data, double x, double z) {
		for (int reach = 20; reach <= 60; reach += 20) {
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, x, z, reach);
			if (hit != null && RouteFinder.drivable(hit.road())) {
				return new int[] {hit.x(), hit.z()};
			}
		}
		return null;
	}

	/** Who goes round today: somebody who sells, always the same on a day. */
	private static Resident choose(long day) {
		var census = ResidentsFeature.census();
		Resident best = null;
		long least = Long.MAX_VALUE;
		for (Resident r : census == null ? List.<Resident>of() : census.residents()) {
			long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 6151) >>> 1;
			if (r.alive && r.faction.isEmpty() && (r.profession() == Profession.COMMERCIANTE || r.profession() == Profession.FRUTTIVENDOLO) && r.identity().age() >= 25 && r.identity().age() < 66 && h < least
					&& ResidentsFeature.director().entityOf(r.id()) == null) {
				least = h;
				best = r;
			}
		}
		return best;
	}

	private static void begin(ServerLevel city, List<double[]> path, long day) {
		double[] a = path.getFirst(), b = path.get(1);
		if (!it.trapanimafia.world.Arrivo.ce(city, (int) Math.floor(a[0]), (int) Math.floor(a[1])) || (who = choose(day)) == null) {
			return;
		}
		cart = VehiclesFeature.type(VehicleType.MOTOCARRO).create(city, EntitySpawnReason.EVENT);
		if (cart == null) {
			return;
		}
		float yaw = (float) (Mth.atan2(-(b[0] - a[0]), b[1] - a[1]) * Mth.RAD_TO_DEG);
		cart.setSeller(true);
		cart.setColor(0);
		cart.snapTo(a[0], CityTerrain.surfaceY(city, a[0], a[1]), a[1], yaw, 0f);
		cart.setYBodyRot(yaw);
		cart.setYHeadRot(yaw);
		man = ResidentsFeature.director().placeAt(city, who, new Spot(Mth.floor(a[0]), Mth.floor(cart.getY()), Mth.floor(a[1]), 0, false), 20 * 60 * 20);
		if (man == null || !city.addFreshEntity(cart)) {
			clear();
			return;
		}
		driver = new PathDriver();
		driver.follow(path);
		gone = 0;
		last = cart.position();
		aboard();
	}

	private static void aboard() {
		stopped = -1;
		EconomyFeature.PEDDLERS.remove(who.id());
		CitizenAccessories.part(man, Abito.AMBULANTE, Accessorio.CAPPELLINO_ROSSO, null, null, null);
		man.setTarget(man.getBlockX(), man.getBlockZ(), Activity.WORK, 0);
		// in the cabin nobody sees him, but one hears him
		man.setInvisible(true);
		man.startRiding(cart, true, true);
	}

	/** One tick of his round; false when it is over. */
	private static boolean drive(ServerLevel city) {
		double near = Double.MAX_VALUE;
		ServerPlayer close = null;
		for (ServerPlayer p : city.players()) {
			double d = p.distanceToSqr(cart);
			if (d < near) {
				near = d;
				close = p;
			}
		}
		if (near > 120 * 120) {
			return false;
		}
		man.pinnedUntil = Math.max(man.pinnedUntil, city.getGameTime() + 400);
		if (city.getGameTime() >= cryAt && near < 60 * 60 && !man.speaking()) {
			cryAt = city.getGameTime() + CRY + city.getRandom().nextInt(80);
			Dialogue.say(man, who, null, "abbanniata_frutta", null);
		}
		if (stopped >= 0) {
			return serve(city, close, near);
		}
		boolean end = driver.step(city, cart, PACE, PACE * 0.8f, false, false);
		gone += cart.position().distanceTo(last);
		last = cart.position();
		if (end) {
			return false;
		}
		if (gone > APART && city.getGameTime() % 10 == 3) {
			boolean basket = Panaru.hours(CityCalendar.day(city.getOverworldClockTime()), 10) && Panaru.start(city, cart.getX(), cart.getZ(), 13, true);
			if (basket || near < 14 * 14) {
				stop(city);
			}
		}
		return true;
	}

	/** He stops at the side, gets off on the pavement's side and stands by the crates. */
	private static void stop(ServerLevel city) {
		stopped = 0;
		gone = 0;
		double rad = Math.toRadians(cart.getYRot()), rx = -Math.cos(rad), rz = -Math.sin(rad), fx = -Math.sin(rad), fz = Math.cos(rad);
		double x = cart.getX() + rx * 1.35 - fx * 0.4, z = cart.getZ() + rz * 1.35 - fz * 0.4;
		man.stopRiding();
		man.setInvisible(false);
		man.snapTo(x, CityTerrain.surfaceY(city, x, z), z, cart.getYRot() - 90, 0f);
		man.setTarget(Mth.floor(x), Mth.floor(z), Activity.WORK, 0);
		man.getNavigation().stop();
		EconomyFeature.PEDDLERS.put(who.id(), "frutta");
	}

	private static boolean serve(ServerLevel city, ServerPlayer close, double near) {
		stopped++;
		man.getNavigation().stop();
		boolean basket = Panaru.busy(cart.position(), 15);
		if (stopped % 60 == 10) {
			man.gesture(basket ? Gesto.SERVE : Gesto.ABBANNIA);
		}
		if (close != null && near < 8 * 8) {
			man.face(close, 20);
		}
		boolean buying = close != null && near < 4.5 * 4.5;
		if (stopped > STOP && !(basket || buying) || stopped > LONGEST) {
			aboard();
		}
		return true;
	}

	/** For operators and the autotest: he comes by now. */
	static boolean now(ServerPlayer p) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (city == null) {
			return false;
		}
		clear();
		plan(city, p);
		return way != null;
	}
}
