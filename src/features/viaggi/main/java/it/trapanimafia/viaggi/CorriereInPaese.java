package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Corriere;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.core.provincia.Fermate.Mezzo;
import it.trapanimafia.core.provincia.Pendolari;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.vehicles.LineBuses;
import it.trapanimafia.vehicles.PathDriver;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.signals.Linee;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The coaches as one sees them in the towns (phase 20 [PV-6]): at the hour of the timetable, late as the roads make them today, the coach comes in by the street of Trapani,
 * draws up at the stop, opens its doors and goes on towards the next town, or turns back where the line ends. Who gets on pays aboard and leaves with it. They are there
 * only while somebody is near the stop, as the buses of the city.
 */
public final class CorriereInPaese {
	/** From how far one sees it come: it starts so many blocks before the stop; how fast it goes; how long, at least, it stays with the doors open, in ticks. */
	private static final double FROM = 105, HIDDEN = 58, SIGHT = 190;
	private static final float SPEED = 0.42f;
	private static final int DWELL = 150;
	/** The ticks of a minute of the town, and in how many of them it gets from there to the stop. */
	private static final double MINUTE = 1000 / 60.0;
	static final int LEAD = (int) Math.ceil(FROM / SPEED / MINUTE) + 1;

	/** A run as it goes by a stop: on the way out from Trapani or on the way back; when it is due there, late as it is, in minutes from midnight. */
	record Passaggio(Fermate.Fermata fermata, Corriere.Linea linea, boolean andata, int passa) {
		/** Where one gets with it: the next town, or the end of its way home. */
		String verso() {
			List<Corriere.Tappa> t = linea.tappe();
			int k = t.indexOf(linea.tappa(fermata.comune()));
			return andata ? k + 1 < t.size() ? t.get(k + 1).comune() : "" : k > 0 ? t.get(k - 1).comune() : Rotte.TRAPANI;
		}
	}

	private static final class Pullman {
		final VehicleEntity entity;
		final Passaggio run;
		final PathDriver driver = new PathDriver();
		int dwell = -1;

		Pullman(VehicleEntity entity, Passaggio run) {
			this.entity = entity;
			this.run = run;
		}
	}

	private static final Map<UUID, Pullman> COACHES = new HashMap<>();
	/** The runs that have been seen today: the day, the line, the stop, the hour. */
	private static final Map<String, Long> SEEN = new HashMap<>();

	private CorriereInPaese() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			COACHES.clear();
			SEEN.clear();
		});
		LineBuses.elsewhere = CorriereInPaese::aboard;
	}

	/** The runs that go by a stop on a day, by when they are due. Pure, but for how late the roads make them. */
	static List<Passaggio> passaggi(Fermate.Fermata f, long day) {
		List<Passaggio> out = new ArrayList<>();
		if (f.mezzo() != Mezzo.CORRIERA || Linee.sciopero(day)) {
			return out;
		}
		int late = Pendolari.ritardo.applyAsInt(f.comune());
		for (Corriere.Linea l : Corriere.all()) {
			Corriere.Tappa t = l.tappa(f.comune());
			if (t == null || !f.giri().containsKey(l.codice())) {
				continue;
			}
			for (int leaves : l.partenze(day)) {
				out.add(new Passaggio(f, l, true, leaves + t.minuti() + late));
				out.add(new Passaggio(f, l, false, leaves + l.giro() - t.minuti()));
			}
		}
		out.sort(java.util.Comparator.comparingInt(Passaggio::passa));
		return out;
	}

	private static void tick(ServerLevel city) {
		if (city.getGameTime() % 20 == 9) {
			comes(city);
		}
		Iterator<Pullman> it = COACHES.values().iterator();
		while (it.hasNext()) {
			Pullman b = it.next();
			if (b.entity.isRemoved() || !drives(city, b)) {
				b.entity.ejectPassengers();
				b.entity.discard();
				it.remove();
			}
		}
	}

	private static double nearest(ServerLevel city, double x, double z) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : city.players()) {
			best = Math.min(best, Math.hypot(p.getX() - x, p.getZ() - z));
		}
		return best;
	}

	/** Lets the coaches come that are due where somebody is. */
	private static void comes(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double now = CityCalendar.hour(clock) * 60;
		for (Fermate.Fermata f : Fermate.all()) {
			if (f.mezzo() != Mezzo.CORRIERA || nearest(city, f.x(), f.z()) > 150) {
				continue;
			}
			for (Passaggio p : passaggi(f, day)) {
				double left = p.passa() - now;
				String key = day + p.linea().codice() + f.comune() + p.passa() + p.andata();
				if (left < 0.5 || left > LEAD || SEEN.containsKey(key)) {
					continue;
				}
				Fermate.Giri g = f.giri().get(p.linea().codice());
				List<double[]> way = tail(p.andata() ? g.arriva() : g.torna(), Math.max(HIDDEN, left * MINUTE * SPEED));
				double[] at = way.getFirst();
				if (nearest(city, at[0], at[1]) < HIDDEN * 0.8 || city.getChunkSource().getChunkNow((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[1]) >> 4) == null) {
					continue; // it would come out of nothing
				}
				VehicleEntity e = VehiclesFeature.type(VehicleType.CORRIERA).create(city, EntitySpawnReason.EVENT);
				if (e == null) {
					return;
				}
				e.setTraffic(true);
				e.setColor(LineBuses.livery(p.linea().codice()));
				double[] next = way.get(1);
				float yaw = (float) Math.toDegrees(Math.atan2(-(next[0] - at[0]), next[1] - at[1]));
				e.snapTo(at[0], CityTerrain.surfaceY(city, at[0], at[1]), at[1], yaw, 0f);
				e.setYBodyRot(yaw);
				e.setYHeadRot(yaw);
				if (city.addFreshEntity(e)) {
					Pullman b = new Pullman(e, p);
					b.driver.follow(way);
					b.driver.lane(Math.clamp(f.ferma()[4] / 2 - 1.45, 0.4, 1.6));
					COACHES.put(e.getUUID(), b);
					SEEN.put(key, day);
				}
			}
		}
		SEEN.values().removeIf(d -> d < day);
	}

	/** The last so many blocks of a way. */
	static List<double[]> tail(List<double[]> way, double length) {
		List<double[]> out = new ArrayList<>();
		double left = length;
		out.add(way.getLast());
		for (int i = way.size() - 1; i > 0 && left > 0; i--) {
			double[] b = way.get(i), a = way.get(i - 1);
			double d = Math.hypot(a[0] - b[0], a[1] - b[1]);
			double t = d <= left || d < 1e-6 ? 1 : left / d;
			out.addFirst(new double[] {b[0] + (a[0] - b[0]) * t, b[1] + (a[1] - b[1]) * t});
			left -= d;
		}
		return out;
	}

	/** One tick of a coach: to the stop, the doors, on its way. False when it is gone. */
	private static boolean drives(ServerLevel city, Pullman b) {
		if (b.dwell < 0) {
			if (b.driver.step(city, b.entity, SPEED, SPEED * 0.85f, false, false)) {
				b.dwell = 0;
			}
			return nearest(city, b.entity.getX(), b.entity.getZ()) < SIGHT + 60;
		}
		if (b.dwell >= 0 && b.dwell < Integer.MAX_VALUE) {
			b.dwell++;
			double now = CityCalendar.hour(city.getOverworldClockTime()) * 60;
			if (b.dwell < DWELL || now < b.run.passa() + 1) {
				return true;
			}
			leaves(city, b);
			Fermate.Giri g = b.run.fermata().giri().get(b.run.linea().codice());
			b.driver.follow(b.run.andata() ? g.prosegue() : g.rientra());
			b.dwell = Integer.MAX_VALUE;
			return true;
		}
		boolean end = b.driver.step(city, b.entity, SPEED, SPEED * 0.85f, false, false);
		double away = nearest(city, b.entity.getX(), b.entity.getZ());
		return !end && away < SIGHT || away < HIDDEN && b.driver.done(); // one that has come to the end of its streets waits to be out of sight
	}

	/** Leaves with who is aboard. */
	private static void leaves(ServerLevel city, Pullman b) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		for (Entity who : List.copyOf(b.entity.getPassengers())) {
			if (who instanceof ServerPlayer p) {
				Rotte.Corsa c = destination(p, b.run, day);
				p.stopRiding();
				if (c != null) {
					Provincia.sell(p, day, c);
				}
			}
		}
	}

	private static final Map<UUID, String> ABOARD = new HashMap<>();

	/** The run as a ticket, for who is aboard: where they said, or the end of its way. */
	private static Rotte.Corsa destination(ServerPlayer p, Passaggio run, long day) {
		String to = ABOARD.remove(p.getUUID());
		if (to == null) {
			return null;
		}
		double now = CityCalendar.hour(p.level().getOverworldClockTime()) * 60;
		return Rotte.corse(new Rotte.Luogo(run.fermata().comune(), Mezzo.CORRIERA), to, day).stream().filter(c -> c.codice().equals(run.linea().codice()))
				.min(java.util.Comparator.comparingDouble(c -> Math.abs(c.parte() - now))).map(c -> new Rotte.Corsa(c.da(), c.a(), c.mezzo(), c.codice(), (int) now, (int) now + c.minuti(), c.prezzo())).orElse(null);
	}

	/** Somebody gets on: the driver says where it goes and takes the fare. */
	private static void aboard(VehicleEntity e, ServerPlayer p) {
		Pullman b = COACHES.get(e.getUUID());
		if (b == null) {
			return;
		}
		String to = b.run.andata() ? b.run.verso() : Rotte.TRAPANI;
		if (to.isEmpty()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.corriera.capolinea", b.run.linea().codice()).withStyle(ChatFormatting.YELLOW));
			p.stopRiding();
			return;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Provincia.Biglietto had = Provincia.ticketOf(p.getUUID());
		boolean paid = had != null && had.corsa().codice().equals(b.run.linea().codice()) && had.corsa().da().equals(b.run.fermata().comune());
		if (paid) {
			to = had.corsa().a();
		} else {
			String where = to;
			long fare = Rotte.corse(new Rotte.Luogo(b.run.fermata().comune(), Mezzo.CORRIERA), where, day).stream().filter(c -> c.codice().equals(b.run.linea().codice())).mapToLong(Rotte.Corsa::prezzo).findFirst().orElse(200);
			if (!EconomyService.pay(p, fare, "trapani_mafia.ledger.provincia", where)) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				p.stopRiding();
				return;
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.corriera.a_bordo", b.run.linea().codice(), Rotte.nome(where), Money.format(fare)).withStyle(ChatFormatting.AQUA));
		}
		ABOARD.put(p.getUUID(), to);
	}

	/** How many coaches are in the towns now, and where the one of a line is (for the autotest). */
	public static int count() {
		return COACHES.size();
	}
}
