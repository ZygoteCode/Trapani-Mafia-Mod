package it.trapanimafia.quotidiano.serate;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Sunday stroll (phase 32 [AD-45]): after mass and before supper, up and down the same street, slowly, greeting everybody, and then again. The people do it by themselves; whoever walks with them is greeted, and after three times up and down belongs
 * to the furniture. Whoever runs or drives is not strolling. Server thread.
 */
final class Vasca {
	/** How many blocks make one «vasca», and how many there are to be done. */
	static final int LUNGA = 230, TANTE = 3, SALUTI = 9;
	private static final double SVELTO = 5.0;

	private static final class Giro {
		long giorno = -1;
		double x, z, fatti;
		int vasche;
		boolean dentro;
		final Set<UUID> salutati = new HashSet<>();
	}

	private static final Map<UUID, Giro> GIRI = new HashMap<>();

	private Vasca() {
	}

	static void clear() {
		GIRI.clear();
	}

	/** Whether it is the hour of it: on Sundays from eleven to one and from six to nine, when it does not pour. Pure. */
	static boolean ora(long day, double hour) {
		return CityCalendar.weekday(day) == 6 && (hour >= 11 && hour < 13 || hour >= 18 && hour < 21) && !Allerte.di(day).almeno(Allerte.Livello.ARANCIONE) && Allerte.piove(day, hour) == 0;
	}

	static void secondo(ServerLevel city, long day, double hour) {
		if (!ora(day, hour)) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			Giro g = GIRI.computeIfAbsent(p.getUUID(), k -> new Giro());
			if (g.giorno != day) {
				g.giorno = day;
				g.fatti = 0;
				g.vasche = 0;
				g.salutati.clear();
			}
			double step = Math.hypot(p.getX() - g.x, p.getZ() - g.z);
			g.x = p.getX();
			g.z = p.getZ();
			CityRepository.Loaded l = CityRepository.ready(p.getBlockX(), p.getBlockZ());
			CityLocator.StreetHit hit = l == null || p.isPassenger() ? null : CityLocator.nearestStreet(l, p.getX(), p.getZ(), 14);
			boolean here = hit != null && PlaceBook.passeggio(hit.name());
			if (!here || step > SVELTO || step < 0.6) {
				g.dentro = here;
				continue;
			}
			if (!g.dentro) {
				g.dentro = true;
				continue;
			}
			g.fatti += step;
			saluto(city, p, g);
			if (g.vasche < TANTE && g.fatti >= LUNGA * (g.vasche + 1)) {
				g.vasche++;
				Vita.scrive(p, g.vasche == TANTE ? ChatFormatting.GOLD : ChatFormatting.AQUA, "vasca.fatta." + g.vasche, g.salutati.size());
				if (g.vasche == TANTE) {
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
				}
			}
		}
	}

	/** Somebody who is strolling too, met for the first time today. */
	private static void saluto(ServerLevel city, ServerPlayer p, Giro g) {
		CittadinoEntity e = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(4.5, 1.5, 4.5), c -> c.resident() != null && c.activity() == Activity.PASSEGGIATA && !c.speaking() && !g.salutati.contains(c.resident().id())).stream().findFirst().orElse(null);
		if (e == null) {
			return;
		}
		g.salutati.add(e.resident().id());
		boolean man = !e.resident().identity().female(), old = e.resident().identity().age() > 60;
		e.face(p, 40);
		e.gesture(man && old ? Gesto.SALUTA_COPPOLA : Gesto.SALUTA);
		if (g.salutati.size() % 3 == 1) {
			Vita.dice(e, "vasca.saluto." + p.getRandom().nextInt(SALUTI));
		}
		if (g.salutati.size() <= 6) {
			Vita.affetto(p, e.resident(), 1);
		}
	}
}
