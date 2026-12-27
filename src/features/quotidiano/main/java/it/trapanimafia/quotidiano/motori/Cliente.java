package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.Carburante;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Somebody who comes to the pump with what they drive, and goes off again (phase 32 [NC3-124]): along the real street from behind the bend, off it beside the pump, a while there, and on. Nobody comes out of nothing: they begin where no player can
 * see them. Server thread.
 */
final class Cliente {
	enum Fa {
		ARRIVA, ASPETTA, PARTE, VIA
	}

	/** The way in and the way out, and where it stands in between: {x, z, yaw}. */
	record Via(Traccia dentro, Traccia fuori, double[] fermo) {
	}

	/** From how far they come, how far they go; how fast on the street and where they turn off; how long the way in must be to be worth it. */
	private static final int LONTANO = 64;
	private static final double SVOLTA = 11, PASSO = 0.3, MINIMA = 24, CORSIA = 1.6;
	private static final VehicleType[] TIPI = {VehicleType.UTILITARIA, VehicleType.MOTORINO, VehicleType.UTILITARIA, VehicleType.MOTOCARRO, VehicleType.UTILITARIA, VehicleType.FUORISTRADA, VehicleType.MOTORINO, VehicleType.TRATTORE};

	final VehicleType tipo;
	final int colore, numero;
	/** How much they ask for, in cents, and how many litres go in. */
	final long chiede;
	final double posto;
	final BlockPos pompa;
	private final Via via;
	private final String chiave;
	VehicleEntity v;
	CittadinoEntity chi;
	Fa fa = Fa.ARRIVA;
	private double fatto;
	/** How long they have been standing there. */
	int aspetta;

	private Cliente(int number, VehicleType kind, int colour, long asks, double room, BlockPos pump, Via via, String key) {
		numero = number;
		tipo = kind;
		colore = colour;
		chiede = asks;
		posto = room;
		pompa = pump;
		this.via = via;
		chiave = key;
	}

	/** What the n-th of a day drives, and what they ask for. Pure: {kind, colour, cents, litres that go in, in tenths}. */
	static int[] chi(long day, int n) {
		SplittableRandom r = new SplittableRandom(day * 7919 + n * 131L + 5);
		int kind = r.nextInt(TIPI.length);
		VehicleType t = TIPI[kind];
		double tank = Carburante.capacity(t), room = tank * (0.55 + 0.4 * r.nextDouble());
		long full = Math.round(room * Carburante.price(day));
		int[] sums = {500, 1_000, 1_500, 2_000, 2_500, 3_000, 4_000, 5_000};
		int most = 0;
		while (most < sums.length - 1 && sums[most + 1] < full * 0.9) {
			most++;
		}
		return new int[] {kind, r.nextInt(VehicleType.COLORS), sums[Math.max(0, most - r.nextInt(3))], (int) Math.round(room * 10)};
	}

	/** The n-th of a day comes to a pump, if there is a way in and room beside it; else null. */
	static Cliente viene(ServerLevel city, BlockPos pump, long day, int n, String key) {
		int[] what = chi(day, n);
		VehicleType kind = TIPI[what[0]];
		CityRepository.Loaded l = CityRepository.ready(pump.getX(), pump.getZ());
		Via way = l == null ? null : via(city, l, pump, kind);
		return way == null ? null : new Cliente(n, kind, what[1], what[2], what[3] / 10.0, pump, way, key + "/" + n % 4);
	}

	/** From the street to the pump and to the street again, the pump on the right hand; null when there is no room beside it, or no street to come from. */
	static Via via(ServerLevel city, CityRepository.Loaded l, BlockPos pump, VehicleType kind) {
		double px = pump.getX() + 0.5, pz = pump.getZ() + 0.5;
		CityLocator.StreetHit hit = CityLocator.nearestStreet(l, px, pz, 34);
		if (hit == null || hit.distance() < 0.5) {
			return null;
		}
		double nx = (px - hit.x()) / hit.distance(), nz = (pz - hit.z()) / hit.distance(), gx = nz, gz = -nx; // the way that has the pump on its right
		double sx = hit.x() + nx * CORSIA, sz = hit.z() + nz * CORSIA;
		double[] a = RoadWalk.along(hit.road(), sx, sz, gx, gz, 0.2), b = RoadWalk.along(hit.road(), sx, sz, gx, gz, 1.2);
		double n = Math.hypot(b[0] - a[0], b[1] - a[1]);
		if (n < 1e-6) {
			return null;
		}
		double hx = (b[0] - a[0]) / n, hz = (b[1] - a[1]) / n;
		if (hx * gx + hz * gz < 0) {
			hx = -hx;
			hz = -hz;
		}
		double[] stand = null;
		for (int side : new int[] {-1, 1}) {
			double off = side * (0.5 + kind.width() / 2 + 0.6), ahead = -Giro.tappo(kind)[2];
			double x = px + nx * off + hx * ahead, z = pz + nz * off + hz * ahead;
			if (libero(city, l, x, z, hx, hz, kind)) {
				stand = new double[] {x, z, Math.toDegrees(Math.atan2(-hx, hz))};
				break;
			}
		}
		if (stand == null) {
			return null;
		}
		List<double[]> in = strada(city, l, hit, sx, sz, -gx, -gz), out = strada(city, l, hit, sx, sz, gx, gz);
		if (in.isEmpty() || out.isEmpty()) {
			return null;
		}
		List<double[]> comes = new ArrayList<>(in.reversed()), goes = new ArrayList<>();
		comes.addAll(Traccia.curva(in.getFirst(), new double[] {hx, hz}, stand, new double[] {hx, hz}));
		goes.addAll(Traccia.curva(stand, new double[] {hx, hz}, out.getFirst(), new double[] {hx, hz}));
		goes.addAll(out);
		Traccia dentro = new Traccia(comes), fuori = new Traccia(goes);
		return dentro.lunga() < MINIMA || fuori.lunga() < MINIMA ? null : new Via(dentro, fuori, stand);
	}

	/** The points of the street from where one turns off, block by block, as far as there is a street and it is loaded. */
	private static List<double[]> strada(ServerLevel city, CityRepository.Loaded l, CityLocator.StreetHit hit, double x, double z, double hx, double hz) {
		List<double[]> out = new ArrayList<>();
		for (double d = SVOLTA; d <= LONTANO; d++) {
			double[] at = RoadWalk.along(hit.road(), x, z, hx, hz, d);
			int bx = (int) Math.floor(at[0]), bz = (int) Math.floor(at[1]);
			if (city.getChunkSource().getChunkNow(bx >> 4, bz >> 4) == null || CityTerrain.built(l.data(), l.index(), bx, bz)) {
				break;
			}
			out.add(new double[] {at[0], at[1]});
		}
		return out;
	}

	/** Whether something as large has room to stand there, on ground that is level enough. */
	private static boolean libero(ServerLevel city, CityRepository.Loaded l, double x, double z, double hx, double hz, VehicleType kind) {
		double half = Giro.lungo(kind) / 2, wide = kind.width() / 2;
		int y = CityTerrain.standY(x, z);
		for (double t = -half; t <= half + 1e-6; t += half / 2) {
			for (double u = -wide; u <= wide + 1e-6; u += wide) {
				double cx = x + hx * t - hz * u, cz = z + hz * t + hx * u;
				if (Math.abs(CityTerrain.standY(cx, cz) - y) > 1 || CityTerrain.built(l.data(), l.index(), (int) Math.floor(cx), (int) Math.floor(cz)) || !city.noCollision(new AABB(cx - 0.2, y + 0.6, cz - 0.2, cx + 0.2, y + 1.4, cz + 0.2))) {
					return false;
				}
			}
		}
		return true;
	}

	/** Every tick. */
	void tick(ServerLevel city) {
		if (fa == Fa.VIA) {
			return;
		}
		if (v == null) {
			comincia(city);
			return;
		}
		if (v.isRemoved()) {
			via();
			return;
		}
		if (city.getGameTime() % 20 == 3) {
			siede(city);
		}
		if (fa == Fa.ASPETTA) {
			aspetta++;
			v.setPos(via.fermo[0], v.getY(), via.fermo[1]);
			return;
		}
		Traccia t = fa == Fa.ARRIVA ? via.dentro : via.fuori;
		double left = t.lunga() - fatto, pace = Math.min(PASSO, fa == Fa.ARRIVA ? 0.04 + left * 0.045 : 0.04 + fatto * 0.03);
		if (!davanti(city, pace)) {
			fatto += pace;
		}
		double[] at = t.a(fatto);
		double y = CityTerrain.surfaceY(city, at[0], at[1]);
		v.setPos(at[0], Math.abs(v.getY() - y) > 2 ? y : v.getY() + (y - v.getY()) * 0.35, at[1]);
		v.setYRot((float) at[2]);
		if (fatto >= t.lunga() - 0.02) {
			if (fa == Fa.ARRIVA) {
				fa = Fa.ASPETTA;
				aspetta = 0;
			} else {
				via();
			}
		}
	}

	/** The first point of the way in that no player can see: from there it comes. */
	private void comincia(ServerLevel city) {
		for (double s = 0; s < via.dentro.lunga() - MINIMA + 4; s += 4) {
			double[] at = via.dentro.a(s);
			boolean seen = city.players().stream().anyMatch(p -> {
				double dx = at[0] - p.getX(), dz = at[1] - p.getZ(), far = Math.hypot(dx, dz), yaw = Math.toRadians(p.getYRot());
				return far < 22 || far < 72 && (dx * -Math.sin(yaw) + dz * Math.cos(yaw)) / far > 0.35;
			});
			if (!seen) {
				VehicleEntity made = VehiclesFeature.type(tipo).create(city, EntitySpawnReason.EVENT);
				if (made == null) {
					return;
				}
				made.setTraffic(true);
				made.setColor(colore);
				made.snapTo(at[0], CityTerrain.surfaceY(city, at[0], at[1]), at[1], (float) at[2], 0);
				city.addFreshEntity(made);
				v = made;
				fatto = s;
				siede(city);
				return;
			}
		}
	}

	/** Who drives it, in their seat. */
	private void siede(ServerLevel city) {
		int age = tipo == VehicleType.MOTORINO ? 18 : 24;
		CittadinoEntity e = Custodi.tiene(city, chiave, 4_000, r -> r.faction.isEmpty() && r.identity().age() >= age && r.identity().age() <= 76 && !it.trapanimafia.residents.model.Carrozzine.usa(r), v.getBlockX(), v.getY(), v.getBlockZ(), 0, null, null, null, null);
		if (e != null && e.getVehicle() != v) {
			e.startRiding(v);
		}
		chi = e;
	}

	/** Whether somebody is in the way. */
	private boolean davanti(ServerLevel city, double pace) {
		double yaw = Math.toRadians(v.getYRot()), ahead = Giro.lungo(tipo) / 2 + 1.1, x = v.getX() - Math.sin(yaw) * ahead, z = v.getZ() + Math.cos(yaw) * ahead;
		return !city.getEntities(v, new AABB(x - 0.8, v.getY(), z - 0.8, x + 0.8, v.getY() + 1.8, z + 0.8), e -> e != chi && e.getVehicle() != v && e instanceof net.minecraft.world.entity.LivingEntity).isEmpty();
	}

	void dice(String key, Object... args) {
		if (chi != null) {
			Vita.dice(chi, key, args);
		}
	}

	/** Where the cap is, on the map: {x, z}. */
	Giro giro() {
		return new Giro(via.fermo[0], via.fermo[1], (float) via.fermo[2], tipo.width(), Giro.lungo(tipo));
	}

	void parte() {
		if (fa == Fa.ASPETTA || fa == Fa.ARRIVA) {
			fa = Fa.PARTE;
			fatto = 0;
		}
	}

	/** It is no more. */
	void via() {
		fa = Fa.VIA;
		if (chi != null && !chi.isRemoved()) {
			chi.stopRiding();
		}
		Custodi.lascia(chiave);
		if (v != null) {
			v.ejectPassengers();
			v.discard();
		}
	}
}
