package it.trapanimafia.events.porto;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.events.industria.Capannoni;
import it.trapanimafia.vehicles.PathDriver;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.route.Pesanti;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * The lorries on the way of the heavy vehicles (phase 19 [UL-27], Pesanti): in the afternoon they come from the motorway and from the depot of the industrial
 * zone to the evening ferry, in the morning they go the other way, a few in the hours between; along the large streets, waiting at the lights and at the road
 * works as everybody does. Only where a player is near the way. The signs with the lorry and the arrow stand along it.
 */
public final class MezziPesanti {
	/** How far from the way a player may be; from how far along it a lorry comes; how far it goes on unseen. */
	static final double NEAR = 60, COMES = 92, FAR = 140;
	static final int EACH = 2;
	private static final float CRUISE = 0.32f, STREET = 0.24f;

	/** A lorry on its way. */
	private static final class Viaggio {
		final VehicleEntity lorry;
		final PathDriver driver = new PathDriver();
		int waiting;

		Viaggio(VehicleEntity lorry) {
			this.lorry = lorry;
		}
	}

	private static final List<Viaggio> TRIPS = new CopyOnWriteArrayList<>();
	private static Object waysOf;
	/** The ways to the port: from the motorway and from the depot; and the same back. */
	private static volatile List<List<double[]>> to = List.of(), from = List.of();

	private MezziPesanti() {
	}

	public static void register() {
		SetUps.register(MezziPesanti::signs);
		Riparo.mondo(level -> {
			if (level.dimension() != TrapaniWorld.LEVEL) {
				return;
			}
			drive(level);
			if (level.getGameTime() % 40 == 21) {
				manage(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TRIPS.clear();
			waysOf = null;
		});
	}

	/** How many lorries there are about at an hour, and which way: positive to the port, negative from it. Pure. */
	static int wanted(double hour, int weekday) {
		int some = weekday == 6 ? 1 : EACH;
		if (hour >= 15.2 && hour < TrafficoPorto.BOARD_FROM) {
			return some;
		}
		if (hour >= TrafficoPorto.ARRIVES + 0.1 && hour < 8.5) {
			return -some;
		}
		return weekday < 5 && hour >= 9 && hour < 15.2 ? ((int) hour & 1) == 0 ? 1 : -1 : 0;
	}

	private static synchronized void ways() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || waysOf == city.data()) {
			return;
		}
		waysOf = city.data();
		List<List<double[]>> there = new ArrayList<>(), back = new ArrayList<>();
		int[] depot = Capannoni.grossista();
		for (int[] end : depot == null ? new int[][] {Pesanti.MOTORWAY} : new int[][] {Pesanti.MOTORWAY, depot}) {
			List<double[]> a = Pesanti.route(city.data(), city.index(), end, Pesanti.QUAY), b = Pesanti.route(city.data(), city.index(), Pesanti.QUAY, end);
			if (a.size() > 2) {
				there.add(a);
			}
			if (b.size() > 2) {
				back.add(b);
			}
		}
		cartelli = null;
		to = List.copyOf(there);
		from = List.copyOf(back);
	}

	private static void manage(ServerLevel city) {
		ways();
		for (Viaggio v : TRIPS) {
			if (v.lorry.isRemoved() || city.getNearestPlayer(v.lorry.getX(), v.lorry.getY(), v.lorry.getZ(), FAR, false) == null) {
				v.lorry.discard();
				TRIPS.remove(v);
			}
		}
		long clock = city.getOverworldClockTime();
		int wanted = wanted(CityCalendar.hour(clock), CityCalendar.weekday(CityCalendar.day(clock)));
		if (wanted == 0) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			long near = TRIPS.stream().filter(v -> v.lorry.distanceTo(p) < FAR).count();
			if (near >= Math.abs(wanted)) {
				continue;
			}
			List<List<double[]>> ways = wanted > 0 ? to : from;
			for (int k = 0; k < ways.size(); k++) {
				List<double[]> way = ways.get((k + city.getRandom().nextInt(ways.size())) % ways.size());
				double[] at = Pesanti.nearest(way, p.getX(), p.getZ());
				if (at[1] <= NEAR && at[0] > 20 && start(city, way, Math.max(0, at[0] - COMES - city.getRandom().nextInt(24)))) {
					break;
				}
			}
		}
	}

	/** A lorry on the way from a point of it on; false where the street is not loaded or somebody is there already. */
	private static boolean start(ServerLevel city, List<double[]> way, double s) {
		double[] a = Pesanti.at(way, s);
		double x = a[0] - a[3] * 1.6, z = a[1] + a[2] * 1.6;
		if (city.getChunkSource().getChunkNow((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4) == null || city.getNearestPlayer(x, 65, z, 48, false) != null
				|| TRIPS.stream().anyMatch(v -> Math.hypot(v.lorry.getX() - x, v.lorry.getZ() - z) < 40)) {
			return false;
		}
		VehicleEntity lorry = VehiclesFeature.type(VehicleType.CAMION).create(city, EntitySpawnReason.EVENT);
		if (lorry == null) {
			return false;
		}
		float yaw = (float) Math.toDegrees(Math.atan2(-a[2], a[3]));
		lorry.setTraffic(true);
		lorry.setColor(city.getRandom().nextInt(VehicleType.COLORS));
		lorry.snapTo(x, CityTerrain.surfaceY(city, x, z), z, yaw, 0f);
		lorry.setYBodyRot(yaw);
		lorry.setYHeadRot(yaw);
		if (!city.addFreshEntity(lorry)) {
			return false;
		}
		Viaggio v = new Viaggio(lorry);
		List<double[]> rest = new ArrayList<>();
		rest.add(new double[] {a[0], a[1]});
		double gone = 0;
		for (int i = 1; i < way.size(); i++) {
			gone += Math.hypot(way.get(i)[0] - way.get(i - 1)[0], way.get(i)[1] - way.get(i - 1)[1]);
			if (gone > s + 1) {
				rest.add(way.get(i));
			}
		}
		v.driver.follow(rest);
		TRIPS.add(v);
		return true;
	}

	private static void drive(ServerLevel city) {
		for (Viaggio v : TRIPS) {
			if (v.lorry.isRemoved()) {
				TRIPS.remove(v);
			} else if (v.driver.done() || v.driver.step(city, v.lorry, CRUISE, STREET, false, false)) {
				// arrived: it stands at the gate of the quay, or at the depot, until nobody looks for a while
				if (++v.waiting > 400 || city.getNearestPlayer(v.lorry.getX(), v.lorry.getY(), v.lorry.getZ(), 40, false) == null) {
					v.lorry.discard();
					TRIPS.remove(v);
				}
			}
		}
	}

	// ------------------------------------------------------------------ the signs

	/** The signs of the way to the port: on the right of who drives, at the edge of the pavement, a step on where there is a tree or a pole. */
	private static List<SetUps.SetUp> signs(long day) {
		ways();
		List<SetUps.SetUp> known = cartelli;
		if (known == null) {
			cartelli = known = signs();
		}
		return known;
	}

	/** They are the same every day, as long as the ways are. */
	private static volatile List<SetUps.SetUp> cartelli;

	private static List<SetUps.SetUp> signs() {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (List<double[]> way : to) {
			List<Pesanti.Cartello> signs = new ArrayList<>(Pesanti.signs(way));
			signs.addAll(Pesanti.closed(CityRepository.get().data(), CityRepository.get().index(), way));
			for (Pesanti.Cartello c : signs) {
				List<Supplier<Map<BlockPos, BlockState>>> places = places(c);
				if (!places.isEmpty() && out.stream().noneMatch(o -> Math.hypot(o.x() - c.x(), o.z() - c.z()) < 24)) {
					out.add(new SetUps.SetUp("pesanti/" + out.size(), (int) c.x(), (int) c.z(), 0, 24, places.getFirst(), places.subList(1, places.size())));
				}
			}
		}
		return List.copyOf(out);
	}

	private static List<Supplier<Map<BlockPos, BlockState>>> places(Pesanti.Cartello c) {
		CityRepository.Loaded city = CityRepository.get();
		double half = 3.7;
		for (int r : city.index().roads((int) c.x() - 2, (int) c.z() - 2, (int) c.x() + 2, (int) c.z() + 2)) {
			Road road = city.data().roads().get(r);
			if (road.kind().carriesCars() && road.line().distance(c.x() * 10, c.z() * 10) < 8) {
				half = road.widthDm() / 20.0;
			}
		}
		// it looks at who comes
		int way = Math.abs(c.dx()) > Math.abs(c.dz()) ? c.dx() > 0 ? 3 : 1 : c.dz() > 0 ? 0 : 2;
		String name = c.verso() == Pesanti.Verso.DIVIETO ? "cartello_divieto_camion" : "cartello_porto_" + c.verso().name().toLowerCase(java.util.Locale.ROOT);
		List<Supplier<Map<BlockPos, BlockState>>> out = new ArrayList<>();
		for (double off : new double[] {0.6, 1.4}) {
			for (double step : new double[] {0, -1.5, 1.5, -3, 3, -5}) {
				int x = (int) Math.floor(c.x() + c.dx() * step - c.dz() * (half + off)), z = (int) Math.floor(c.z() + c.dz() * step + c.dx() * (half + off));
				out.add(() -> new Pieces().add(name, x, CityTerrain.streetY(x, z) + 1, z, way).blocks());
			}
		}
		return out;
	}
}
