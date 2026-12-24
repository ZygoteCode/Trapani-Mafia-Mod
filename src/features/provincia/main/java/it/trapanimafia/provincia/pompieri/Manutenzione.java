package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * How the trucks are looked after (phase 26 [VF-41]): now and then one is in the workshop for a day, and another goes in its place; in the morning somebody goes round the pumper with a sheet and reads the gauges, and what is out of its
 * range is mended, or else is found out on the road. The ranges are numbers of the game. Pure.
 */
public final class Manutenzione {
	/** What is read, from how much to how much it is right, in tenths; the unit. */
	public enum Voce {
		GOMME_DAVANTI(85, 95, "bar"), GOMME_DIETRO(75, 85, "bar"), FRENI(80, 100, "bar"), BOMBOLE(2_800, 3_000, "bar"), POMPA(100, 120, "bar"), BATTERIA(240, 280, "V"), ACQUA(950, 1_000, "%"), GASOLIO(750, 1_000, "%"), OLIO(600, 1_000, "%");

		public final int da, a;
		public final String unita;

		Voce(int da, int a, String unita) {
			this.da = da;
			this.a = a;
			this.unita = unita;
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** A gauge as it was this morning, in tenths. */
	public record Lettura(Voce voce, int decimi) {
		public boolean bene() {
			return decimi >= voce.da && decimi <= voce.a;
		}
	}

	/** How many gauges there are on the sheet of a morning; out of a hundred, on how many days a truck of a station is in the workshop, and how many more on Pantelleria, where they are old. */
	public static final int LETTURE = 7;
	private static final int FERMO = 14, VECCHI = 10;
	/** The stations whose pumper is mended today because somebody has found what was wrong: by the station, the day. Kept by the server. */
	private static volatile Map<String, Long> segnalati = Map.of();

	private Manutenzione() {
	}

	static void segnalati(Map<String, Long> all) {
		segnalati = Map.copyOf(all);
	}

	/** The sheet of the pumper of a station on a morning: two in five are all right, now and then two things are wrong. */
	public static List<Lettura> foglio(String station, long day) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(station.hashCode() * 0x9E3779B97F4A7C15L ^ day * 0x5DEECE66DL ^ 0x41));
		List<Voce> all = new ArrayList<>(List.of(Voce.values()));
		while (all.size() > LETTURE) {
			all.remove(rng.nextInt(all.size()));
		}
		int pick = rng.nextInt(100), wrong = pick < 42 ? 0 : pick < 80 ? 1 : 2;
		Set<Voce> bad = EnumSet.noneOf(Voce.class);
		while (bad.size() < wrong) {
			bad.add(all.get(rng.nextInt(all.size())));
		}
		List<Lettura> out = new ArrayList<>();
		for (Voce v : all) {
			int wide = v.a - v.da, off = 2 + (int) (wide * (0.15 + rng.nextDouble() * 0.6));
			boolean over = v.a < 1_000 && !v.unita.equals("%") && rng.nextBoolean(); // a tank is never too full
			out.add(new Lettura(v, bad.contains(v) ? over ? v.a + off : v.da - off : v.da + rng.nextInt(wide + 1)));
		}
		return out;
	}

	/** What is wrong on a sheet. */
	public static Set<Voce> guasti(List<Lettura> sheet) {
		Set<Voce> out = EnumSet.noneOf(Voce.class);
		sheet.stream().filter(l -> !l.bene()).forEach(l -> out.add(l.voce()));
		return out;
	}

	/** Which truck of a station, by its place in its fleet, is in the workshop on a day; -1 for none. The pumper only when somebody has found something wrong with it: a station with one truck keeps it. */
	public static int officina(Sedi.Sede s, long day) {
		if (segnalati.getOrDefault(s.id(), Long.MIN_VALUE) == day) {
			return 0;
		}
		int n = Flotta.di(s).size();
		if (n < 2) {
			return -1;
		}
		long h = Math.floorMod(CityHash.mix(s.id().hashCode() * 0x9E3779B97F4A7C15L ^ day * 0x2545F4914F6CDD1DL ^ 0x1D), 10_000L);
		return h % 100 < FERMO + (s.id().equals("pantelleria") ? VECCHI : 0) ? 1 + (int) (h / 100 % (n - 1)) : -1;
	}

	/** That truck, or null. */
	public static Flotta.Mezzo fermo(Sedi.Sede s, long day) {
		int k = officina(s, day);
		return k < 0 ? null : Flotta.di(s).get(k);
	}

	/** The place where the truck that is in the workshop waits on the other days, among those of the station; -1 when it has none one can see. */
	static int posto(Sedi.Sede s, List<Flotta.Sosta> places, long day) {
		int k = officina(s, day);
		if (k < 0) {
			return -1;
		}
		List<Flotta.Mezzo> fleet = Flotta.di(s);
		VehicleType kind = fleet.get(k).tipo();
		int nth = (int) fleet.subList(0, k).stream().filter(m -> m.tipo() == kind).count();
		for (int p = 0; p < places.size(); p++) {
			if (places.get(p).tipo() == kind && nth-- == 0) {
				return p;
			}
		}
		return -1;
	}

	/** Where a truck is worked on at Milo: {x, z, yaw}, its nose to the doors of the workshop. */
	static final double[] PONTE = {5708.5, 794.5, 180};
}
