package it.trapanimafia.quotidiano.voci;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Carrozzine;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.ATerra;
import it.trapanimafia.world.live.SensiAlternati;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Whoever has time looks at the works (phase 32 [NC3-128]): at each building site in the street, in the morning, two or three men with their hands behind their back, on the pavement and never on the road; what they say is about what is being done
 * there. They go home when it is hot, when it rains, and at the hour of lunch. Server thread.
 */
final class Curiosi {
	private static final double DA = 9, A = 12, VICINO = 52;
	static final int BATTUTE = 4;
	private static final Map<Integer, int[][]> POSTI = new HashMap<>();
	private static long giorno = -1;

	private Curiosi() {
	}

	static void clear() {
		POSTI.clear();
		giorno = -1;
	}

	/** Whether it is a morning for it: neither wet, nor hot, nor with an alert. Pure. */
	static boolean mattina(long day, double hour) {
		Tempo.Giorno t = Tempo.di(day);
		return hour >= DA && hour < A && CityCalendar.weekday(day) < 6 && !CityCalendar.holiday(day) && t.pioggia() < 2 && t.massima() < 33 && !Allerte.di(day).almeno(Allerte.Livello.GIALLA);
	}

	static void secondo(ServerLevel city, long day, double hour) {
		if (giorno != day) {
			giorno = day;
			POSTI.clear();
		}
		if (!mattina(day, hour)) {
			return;
		}
		for (SensiAlternati.Sito s : SensiAlternati.today(day)) {
			double x = s.tratto().x(), z = s.tratto().z();
			if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < VICINO)) {
				continue;
			}
			int[][] places = POSTI.computeIfAbsent(s.tratto().road(), k -> cerca(city, s));
			if (places.length == 0) { // no room yet, or the street is not there yet: one looks again
				POSTI.remove(s.tratto().road());
			}
			for (int k = 0; k < places.length; k++) {
				int[] at = places[k];
				CittadinoEntity e = Custodi.tiene(city, "curioso/" + s.tratto().road() + "/" + k, 420, r -> r.faction.isEmpty() && r.identity().age() >= 66 && r.identity().age() <= 88 && !Carrozzine.usa(r), at[0], at[1], at[2], at[3], null, it.trapanimafia.personaggi.Accessorio.COPPOLA, null,
						k == 1 ? Gesto.BRACCIA_CONSERTE : Gesto.MANI_DIETRO);
				if (e != null && !e.speaking() && city.getRandom().nextInt(26) == 0) {
					if (city.getRandom().nextInt(4) == 0) {
						e.gesture(Gesto.INDICA);
					}
					boolean common = city.getRandom().nextInt(3) == 0;
					Vita.dice(e, common ? "curiosi.sempre." + city.getRandom().nextInt(BATTUTE) : "curiosi." + s.lavoro().name().toLowerCase(java.util.Locale.ROOT) + "." + city.getRandom().nextInt(BATTUTE));
				}
			}
		}
	}

	/** Three places on the pavement beside the closed half, that look at it: {x, y, z, way}. */
	private static int[][] cerca(ServerLevel city, SensiAlternati.Sito s) {
		SensiAlternati.Tratto t = s.tratto();
		CityRepository.Loaded data = CityRepository.ready((int) t.x(), (int) t.z());
		List<int[]> out = new java.util.ArrayList<>();
		double rx = -t.uz() * s.side(), rz = t.ux() * s.side(); // towards the pavement of the closed half
		int way = Math.abs(rx) > Math.abs(rz) ? rx > 0 ? 3 : 1 : rz > 0 ? 0 : 2; // back at the road
		for (int k = -4; data != null && k <= 4 && out.size() < 3; k++) {
			for (double off = 3.4; off <= 7; off += 0.8) {
				int x = (int) Math.floor(t.x() + t.ux() * k * 1.3 + rx * off), z = (int) Math.floor(t.z() + t.uz() * k * 1.3 + rz * off);
				BlockPos at = ATerra.cella(city, x, z);
				var hit = it.trapanimafia.world.CityLocator.nearestStreet(data, x + 0.5, z + 0.5, 12);
				if (at != null && hit != null && hit.distance() > 3 && out.stream().noneMatch(o -> Math.abs(o[0] - x) + Math.abs(o[2] - z) < 2)) {
					out.add(new int[] {x, at.getY(), z, way});
					break;
				}
			}
		}
		return out.toArray(int[][]::new);
	}
}
