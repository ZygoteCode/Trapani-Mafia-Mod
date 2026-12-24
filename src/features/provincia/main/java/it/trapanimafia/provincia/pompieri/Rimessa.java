package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.pompieri.Uscite.Uscita;
import it.trapanimafia.vehicles.PathDriver;
import it.trapanimafia.vehicles.Precedenza;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * The trucks of a station that go out and come back (phase 26 [VF-1, VF-3]): each call of the day takes away those it needs, from the hour it comes to the hour the register of the board gives. Who stands by hears the gong and sees them
 * set off, through the gate and up the road; who looks from afar finds them there or not. The hours are pure, the rest is of the server.
 */
final class Rimessa {
	/** One place in the garage and from when to when its truck is in it, in hours of the day. */
	record Presenza(VehicleType tipo, double x, double z, float yaw, double dalle, double alle) {
	}

	/** A truck on its way out. */
	private static final class Corsa {
		final VehicleEntity v;
		final PathDriver guida = new PathDriver();
		final long da;
		/** Where the road begins: until there it keeps to the middle, so as not to touch the doors. */
		final double[] cancello;
		boolean strada;

		Corsa(VehicleEntity v, long da, double[] cancello) {
			this.v = v;
			this.da = da;
			this.cancello = cancello;
		}
	}

	private static final double SENTE = 110;
	private static final float PASSO = 0.42f;
	private static final List<Corsa> CORSE = new ArrayList<>();
	private static final Set<String> DETTE = new HashSet<>();
	private static long giorno = Long.MIN_VALUE;

	private Rimessa() {
	}

	static void clear() {
		CORSE.clear();
		DETTE.clear();
		giorno = Long.MIN_VALUE;
	}

	/** The places of a station: that of the pumper, and the others. */
	private static List<Flotta.Sosta> posti(Sedi.Sede s) {
		List<Flotta.Sosta> out = new ArrayList<>();
		out.add(new Flotta.Sosta(VehicleType.AUTOPOMPA, s.mx(), s.mz(), s.yaw()));
		out.addAll(Flotta.fuori(s));
		return out;
	}

	/** One of the trucks away because of a call: which place is empty, from when to when. */
	record Assenza(int posto, double dalle, double alle, String nome, Caso caso) {
	}

	/** Which places are empty on a day, and when: the first truck of the right kind that is in goes. Pure. */
	static List<Assenza> assenze(Sedi.Sede s, long day) {
		record Chiama(double ora, double fine, Caso caso, String nome) {
		}
		List<Chiama> calls = new ArrayList<>();
		for (Comuni.Profilo c : Sedi.zona(s)) {
			int[] at = Piazze.centro(c.id());
			for (Uscita u : Uscite.del(day, c)) {
				calls.add(new Chiama(u.ora(), u.ora() + u.minuti(s.km(at[0], at[1])) / 60.0, u.caso(), Uscite.nome(day, c.id(), u.numero())));
			}
		}
		calls.sort(Comparator.comparingDouble(Chiama::ora));
		List<Flotta.Sosta> places = posti(s);
		double[] back = new double[places.size()];
		int mended = Manutenzione.posto(s, places, day);
		if (mended >= 0) { // the one in the workshop goes nowhere today
			back[mended] = 99;
		}
		List<Assenza> out = new ArrayList<>();
		for (Chiama c : calls) {
			for (VehicleType asked : c.caso.mezzi) {
				boolean gone = false;
				for (VehicleType kind : Flotta.vale(asked)) {
					for (int k = 0; k < back.length && !gone; k++) {
						if (places.get(k).tipo() == kind && back[k] <= c.ora) {
							back[k] = c.fine;
							out.add(new Assenza(k, c.ora, c.fine, c.nome, c.caso));
							gone = true;
						}
					}
				}
			}
		}
		return out;
	}

	/** When each truck is in its place on a day. Pure. */
	static List<Presenza> presenze(Sedi.Sede s, long day) {
		List<Flotta.Sosta> places = posti(s);
		List<Assenza> away = assenze(s, day);
		List<Presenza> out = new ArrayList<>();
		if (s.id().equals("pantelleria") && Rinforzi.presenti(day)) { // the pick-up of the summer crew, behind the pumper
			double a = Math.toRadians(s.yaw());
			out.add(new Presenza(VehicleType.FUORISTRADA_VVF, s.mx() + Math.sin(a) * 9, s.mz() - Math.cos(a) * 9, s.yaw(), 0, 24));
		}
		int mended = Manutenzione.posto(s, places, day);
		for (int k = 0; k < places.size(); k++) {
			Flotta.Sosta p = places.get(k);
			if (k == mended) {
				if (s.id().equals("comando")) { // one sees it, with its nose to the doors
					out.add(new Presenza(p.tipo(), Manutenzione.PONTE[0], Manutenzione.PONTE[1], (float) Manutenzione.PONTE[2], 0, 24));
				}
				continue;
			}
			double from = 0;
			for (Assenza a : away) {
				if (a.posto() == k) {
					if (a.dalle() > from) {
						out.add(new Presenza(p.tipo(), p.x(), p.z(), p.yaw(), from, a.dalle()));
					}
					from = a.alle();
				}
			}
			if (from < 24) {
				out.add(new Presenza(p.tipo(), p.x(), p.z(), p.yaw(), from, 24));
			}
		}
		return out;
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		for (Iterator<Corsa> i = CORSE.iterator(); i.hasNext(); ) {
			Corsa c = i.next();
			boolean unseen = c.v.isRemoved() || city.getNearestPlayer(c.v.getX(), c.v.getY(), c.v.getZ(), 120, false) == null;
			if (!c.strada && Math.hypot(c.v.getX() - c.cancello[0], c.v.getZ() - c.cancello[1]) < 3) {
				c.strada = true;
				c.guida.lane(1.6);
			}
			if (unseen || c.guida.done() || c.guida.step(city, c.v, c.strada ? 0.6f : PASSO, PASSO, false, false) || now - c.da > 1_800) {
				c.v.discard();
				i.remove();
			}
		}
		if (now % 20 != 7) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (day != giorno) {
			giorno = day;
			DETTE.clear();
		}
		for (Sedi.Sede s : Sedi.all()) {
			if (!s.territorio() || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - s.mx(), p.getZ() - s.mz()) < SENTE)) {
				continue;
			}
			for (Assenza a : assenze(s, day)) {
				if (hour >= a.dalle() && hour < a.dalle() + 0.12 && DETTE.add(a.nome() + "/" + a.posto())) {
					esce(city, s, a, now);
				}
			}
		}
	}

	/** The gong, and out they go. */
	private static void esce(ServerLevel city, Sedi.Sede s, Assenza a, long now) {
		Flotta.Sosta place = posti(s).get(a.posto());
		if (DETTE.add(a.nome())) {
			city.playSound(null, net.minecraft.core.BlockPos.containing(s.mx(), 100, s.mz()), VehiclesFeature.GONG_CASERMA, SoundSource.NEUTRAL, 1f, 1f);
		}
		VehicleEntity v = Soste.prendi(place.tipo(), place.x(), place.z());
		List<double[]> way = v == null ? List.of() : via(s, place);
		if (way.size() < 3) {
			if (v != null) {
				v.discard();
			}
			return;
		}
		v.setParked(false);
		v.setTraffic(true);
		Precedenza.accende(v, a.caso().sirena ? 2 : 1);
		Corsa c = new Corsa(v, now, way.get(Math.min(2, way.size() - 1)));
		c.guida.urgent = true;
		c.guida.lane(0);
		c.guida.follow(way);
		CORSE.add(c);
	}

	/** Out of the door, through the gate, then a couple of hundred blocks of road. Pure but for the map. */
	static List<double[]> via(Sedi.Sede s, Flotta.Sosta place) {
		CityRepository.Loaded data = CityRepository.ready((int) s.mx(), (int) s.mz());
		return data == null ? List.of() : via(data, s, place);
	}

	static List<double[]> via(CityRepository.Loaded data, Sedi.Sede s, Flotta.Sosta place) {
		double a = Math.toRadians(place.yaw()), fx = -Math.sin(a), fz = Math.cos(a);
		List<double[]> out = new ArrayList<>();
		out.add(new double[] {place.x(), place.z()});
		// straight ahead as far as the yard goes, then the gate
		boolean milo = s.id().equals("comando");
		double[] ahead = milo ? new double[] {5726, place.z()} : new double[] {place.x() + fx * 6, place.z() + fz * 6};
		out.add(ahead);
		if (milo) {
			out.add(new double[] {5738, 826});
		}
		double[] last = out.getLast();
		var hit = Posto.via(data, last[0], last[1], 140);
		if (hit == null) {
			return List.of();
		}
		out.add(new double[] {hit.x() + 0.5, hit.z() + 0.5});
		// away from here along the streets: the first way that is long enough
		SplittableRandom rng = new SplittableRandom(s.id().hashCode());
		for (int k = 0; k < 12; k++) {
			double t = rng.nextDouble() * Math.PI * 2;
			List<double[]> road = it.trapanimafia.world.route.RouteFinder.drive(data.data(), data.index(), hit.x(), hit.z(), (int) (hit.x() + Math.cos(t) * 170), (int) (hit.z() + Math.sin(t) * 170));
			if (road.size() >= 2 && it.trapanimafia.world.route.RouteFinder.length(road) > 120) {
				out.addAll(road);
				return out;
			}
		}
		return List.of();
	}
}
