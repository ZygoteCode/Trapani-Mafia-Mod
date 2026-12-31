package it.trapanimafia.residents.sim;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.live.Fair;
import it.trapanimafia.world.live.Mercati;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The traders of the markets of the towns (phase 20 [PV-24]) and who goes there to buy. A trader lives in one of the towns and is every working day in another: always the same person at the
 * same stall, that one meets again two towns further on; what a player has been to them is saved as for everybody else. The stall of what the town is known for is kept by somebody of the
 * town. Who buys are the people of the place who have the morning free.
 */
public final class Ambulanti {
	/** One: the company, the number of the stall, the town of the stall that does not move (or null), the town they live in. */
	private record Ambulante(Resident who, int giro, int banco, String fisso, String casa) {
	}

	private static final Map<UUID, Ambulante> BY_ID = new HashMap<>();
	private static final double VICINO = 460;

	private Ambulanti() {
	}

	static void clear() {
		BY_ID.clear();
	}

	/** They exist from the first time somebody asks: a hundred people, the same in every world. */
	private static Map<UUID, Ambulante> tutti() {
		if (BY_ID.isEmpty() && !Mercati.tutti().isEmpty()) {
			List<Comuni.Profilo> towns = Comuni.all().stream().filter(c -> !c.isola()).toList();
			for (int giro = 0; giro < 3; giro++) {
				int g = giro, most = Mercati.tutti().stream().filter(m -> m.giro() == g).mapToInt(m -> m.banchi().size()).max().orElse(0);
				for (int n = 0; n < most; n++) {
					if (n != Mercati.TIPICO) {
						SplittableRandom rng = Visitors.random(n, 200 + giro, 5);
						nuovo(giro, n, null, towns.get(rng.nextInt(towns.size())).id(), rng);
					}
				}
			}
			for (Mercati.Mercato m : Mercati.tutti()) {
				nuovo(m.giro(), Mercati.TIPICO, m.comune(), m.comune(), Visitors.random(Comuni.IDS.indexOf(m.comune()), 210, 5));
			}
			Paesani.ricorda(BY_ID.values().stream().map(Ambulante::who).toList());
		}
		return BY_ID;
	}

	private static void nuovo(int giro, int n, String fisso, String casa, SplittableRandom rng) {
		boolean female = rng.nextInt(5) < 2;
		int age = 24 + rng.nextInt(44);
		var home = Mappa.get().confini(Comuni.of(casa).istat());
		String goods = Mercati.tutti().stream().filter(m -> m.giro() == giro && m.banchi().size() > n).findFirst().map(m -> m.fiera().stalls().get(n).goods()).orElse("");
		Profession job = switch (goods) {
			case "frutta", "verdura" -> Profession.FRUTTIVENDOLO;
			case "pesce" -> Profession.PESCIVENDOLO;
			default -> Profession.COMMERCIANTE;
		};
		Resident who = Visitors.person("ambulante:" + (fisso == null ? giro + ":" + n : fisso), female, age, NameBank.firstName(female, age, rng), NameBank.surname(rng), job, new int[] {home.x(), home.z()}, null, "", 8_000 + BY_ID.size(), rng);
		BY_ID.put(who.id(), new Ambulante(who, giro, n, fisso, casa));
	}

	public static Resident get(UUID id) {
		Ambulante a = BY_ID.get(id);
		return a == null ? null : a.who;
	}

	/** The town one of them lives in, or null for who is not one of them. */
	public static String casa(UUID id) {
		Ambulante a = BY_ID.get(id);
		return a == null ? null : a.casa;
	}

	/** The market one of them is at on a day, or null. */
	public static Mercati.Mercato mercato(UUID id, long day) {
		Ambulante a = BY_ID.get(id);
		if (a == null) {
			return null;
		}
		Mercati.Mercato m = a.fisso == null ? Mercati.giro(a.giro, day) : Mercati.di(a.fisso);
		return m != null && m.oggi(day) && m.banchi().size() > a.banco ? m : null;
	}

	/** What one of them does: at the stall from when it goes up until it is down, before and after nowhere to be seen. */
	static Programme.Duty plan(UUID id, long clock) {
		Ambulante a = BY_ID.get(id);
		if (a == null) {
			return null;
		}
		double hour = it.trapanimafia.core.CityCalendar.hour(clock);
		Mercati.Mercato m = mercato(id, it.trapanimafia.core.CityCalendar.day(clock));
		if (m == null) {
			return new Programme.Duty(Activity.SLEEP, a.who.home().doorX(), a.who.home().doorZ());
		}
		Fair.Stall s = m.fiera().stalls().get(a.banco);
		return new Programme.Duty(hour >= Mercati.APRE - 0.5 && hour < Mercati.CHIUDE + 0.2 ? Activity.WORK : Activity.SLEEP, s.seller().x(), s.seller().z());
	}

	/** Those who are at a market near a place on a day. Server thread. */
	static List<Resident> near(double x, double z, long day) {
		List<Resident> out = new ArrayList<>();
		for (Mercati.Mercato m : Mercati.tutti()) {
			int[] first = m.banchi().getFirst();
			if (m.oggi(day) && Math.abs(first[0] - x) < VICINO && Math.abs(first[2] - z) < VICINO) {
				for (Ambulante a : tutti().values()) {
					if (mercato(a.who.id(), day) == m) {
						out.add(a.who);
					}
				}
			}
		}
		return out;
	}

	static Iterable<Resident> conosciuti() {
		return BY_ID.values().stream().map(Ambulante::who).filter(r -> r.relationCount() > 0).toList();
	}

	/** Those of a market on a day with what they do at an hour: for the previews and the tests. */
	public static Map<Resident, Programme.Duty> intorno(double x, double z, long day, long clock) {
		Map<Resident, Programme.Duty> out = new java.util.LinkedHashMap<>();
		near(x, z, day).forEach(r -> out.put(r, plan(r.id(), clock)));
		return out;
	}

	/** Who of a town is at its market this morning: who does not work, for an hour or more; who works in the afternoon now and then. */
	static Programme.Duty compra(Resident r, long day, double hour) {
		if (hour < Mercati.APRE + 0.4 || hour >= Mercati.CHIUDE || r.identity().age() < 18) {
			return null;
		}
		String town = Paesani.town(r.id());
		Mercati.Mercato m = town == null ? null : Mercati.di(town);
		if (m == null || !m.oggi(day)) {
			return null;
		}
		int[] first = m.banchi().getFirst();
		if (Math.hypot(r.home().doorX() - first[0], r.home().doorZ() - first[2]) > 1_700) {
			return null;
		}
		boolean free = switch (r.profession()) {
			case PENSIONATO, CASALINGO, DISOCCUPATO -> Programme.roll(r, day, 71) < 58;
			default -> r.profession().schedule() == Profession.Schedule.SHOP_EARLY && !Turni.alBanco(r, day, hour) && Programme.roll(r, day, 71) < 40;
		};
		double from = Mercati.APRE + 0.5 + Programme.roll(r, day, 72) / 100.0 * 3.8;
		List<Fair.Lane> lanes = m.fiera().lanes();
		if (!free || hour < from || hour >= from + 1 + Programme.roll(r, day, 73) / 100.0 || lanes.isEmpty()) {
			return null;
		}
		Fair.Lane lane = lanes.get(Programme.roll(r, day, 74) % lanes.size());
		return new Programme.Duty(Activity.MARKET, lane.x(), lane.z());
	}
}
