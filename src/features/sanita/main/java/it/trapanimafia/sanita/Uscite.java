package it.trapanimafia.sanita;

import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.sanita.CentraleOperativa.Assegnazione;
import it.trapanimafia.sanita.GeneratoreCasi.Caso;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.route.RouteFinder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The ambulances that go out for somebody no player sees (phase 27 [OS-18]): for so long they are not at their post, and the centre has one less. When their road goes by a player it is a real one that
 * goes by, along the streets of the map, with its siren if it is in a hurry: the traffic makes way, who is on the pavement turns to look. Server thread.
 */
final class Uscite {
	/** One of them: which, until when, from where, for where, to where. */
	private record Uscita(String mezzo, long fine, double[] posto, double[] caso, double[] ospedale, boolean sirena, boolean medico) {
	}

	/** How long one is away; how near its road must pass for one to see it; how much of the road there is on each side; how often at the most. */
	private static final int DURA = 1_300, VICINA = 230, PRIMA = 210, OGNI = 1_500;
	private static final List<Uscita> TUTTE = new ArrayList<>();
	private static Corsa passa;
	private static List<double[]> strada;
	private static CompletableFuture<List<double[]>> cerca;
	private static Uscita quale;
	private static long prossima;
	private static boolean detto;

	private Uscite() {
	}

	static void clear() {
		TUTTE.clear();
		passa = null;
		strada = null;
		cerca = null;
		quale = null;
		prossima = 0;
	}

	/** Which are out now, for the tests and for the centre. */
	static int quante() {
		return TUTTE.size();
	}

	static void parte(ServerLevel city, Caso c, long day, double hour) {
		Condizione what = c.cosa();
		Assegnazione a = CentraleOperativa.assegna(c.x(), c.z(), what.livello(), Soccorsi.fuori(), day, hour);
		if (a == null) {
			return;
		}
		Presidio to = Destinazione.scegli(what, c.x(), c.z(), day).verso();
		Atterraggi.parte(city, c, day, hour);
		TUTTE.add(new Uscita(a.mezzo(), city.getGameTime() + DURA, new double[] {a.da().x(), a.da().z()}, new double[] {c.x(), c.z()}, new double[] {to.x(), to.z()}, a.codice().sirena(), a.medico()));
		Soccorsi.FUORI.add(a.mezzo());
	}

	/** Every tick. */
	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		if (now % 20 == 11) {
			for (Iterator<Uscita> i = TUTTE.iterator(); i.hasNext(); ) {
				Uscita u = i.next();
				if (now > u.fine) {
					Soccorsi.FUORI.remove(u.mezzo);
					i.remove();
				}
			}
			if (passa == null && cerca == null && now > prossima) {
				guarda(city, now);
			}
		}
		if (cerca != null && cerca.isDone()) {
			List<double[]> way = cerca.join();
			cerca = null;
			if (way != null && way.size() > 2) {
				Corsa c = new Corsa(VehicleType.AMBULANZA, quale.medico ? 1 : 0);
				if (c.parte(city, way, 1.3, quale.sirena, quale.medico ? "GCS" : "GC", 78)) {
					passa = c;
					strada = way;
					detto = false;
					prossima = now + OGNI;
				}
			}
		}
		if (passa != null) {
			if (passa.sparita()) {
				passa = null;
				return;
			}
			if (passa.avanza(city) && !passa.sparita()) { // to the end of what was looked for: it goes on, and is gone out of sight
				double[] p = strada.get(strada.size() - 2), q = strada.getLast();
				double n = Math.max(1e-6, Math.hypot(q[0] - p[0], q[1] - p[1]));
				passa.via(city, List.of(new double[] {q[0] + (q[0] - p[0]) / n * 40, q[1] + (q[1] - p[1]) / n * 40}), 1.3);
			}
			if (now % 10 == 0) {
				voltati(city);
			}
		}
	}

	/** Whoever is on the pavement turns to look; sometimes somebody wonders aloud. */
	private static void voltati(ServerLevel city) {
		VehicleEntity v = passa == null ? null : passa.mezzo();
		if (v == null) {
			return;
		}
		for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, new AABB(v.blockPosition()).inflate(15, 5, 15), o -> !o.isPassenger())) {
			e.getLookControl().setLookAt(v);
			if (!detto && quale.sirena && e.occasion() == null && city.getNearestPlayer(e, 24) != null && e.getRandom().nextInt(5) == 0) {
				detto = true;
				Emergenze.dice(e, "trapani_mafia.casi.passa." + e.getRandom().nextInt(5));
			}
		}
	}

	/** Whether the road of one of them goes by a player: then the streets about are looked for, aside. */
	private static void guarda(ServerLevel city, long now) {
		for (Uscita u : TUTTE) {
			for (ServerPlayer p : city.players()) {
				double[][] legs = {u.posto, u.caso, u.ospedale};
				for (int k = 0; k < 2; k++) {
					double[] at = piede(legs[k], legs[k + 1], p.getX(), p.getZ());
					double len = Math.hypot(legs[k + 1][0] - legs[k][0], legs[k + 1][1] - legs[k][1]);
					if (len < 120 || Math.hypot(at[0] - p.getX(), at[1] - p.getZ()) > VICINA) {
						continue;
					}
					double dx = (legs[k + 1][0] - legs[k][0]) / len, dz = (legs[k + 1][1] - legs[k][1]) / len;
					CityRepository.Loaded data = CityRepository.ready(p.getBlockX(), p.getBlockZ());
					int[] from = data == null ? null : asfalto(data, p.getX() - dx * PRIMA, p.getZ() - dz * PRIMA), here = data == null ? null : asfalto(data, p.getX(), p.getZ()), to = data == null ? null : asfalto(data, p.getX() + dx * PRIMA, p.getZ() + dz * PRIMA);
					if (from == null || here == null || to == null) {
						continue;
					}
					quale = u;
					prossima = now + 300; // not looked for again at once when there is no road
					cerca = CompletableFuture.supplyAsync(() -> RouteFinder.route(data.data(), data.index(), List.of(from, here, to)), Util.backgroundExecutor()).exceptionally(e -> List.of());
					return;
				}
			}
		}
	}

	/** The point of a stretch nearest to another. Pure. */
	static double[] piede(double[] a, double[] b, double x, double z) {
		double dx = b[0] - a[0], dz = b[1] - a[1], t = Math.clamp(((x - a[0]) * dx + (z - a[1]) * dz) / Math.max(1e-6, dx * dx + dz * dz), 0, 1);
		return new double[] {a[0] + dx * t, a[1] + dz * t};
	}

	private static int[] asfalto(CityRepository.Loaded data, double x, double z) {
		CityLocator.StreetHit hit = Posto.via(data, x, z, 70);
		return hit == null ? null : new int[] {(int) Math.floor(hit.x()), (int) Math.floor(hit.z())};
	}
}
