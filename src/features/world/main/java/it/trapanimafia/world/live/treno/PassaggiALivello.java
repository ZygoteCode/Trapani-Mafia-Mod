package it.trapanimafia.world.live.treno;

import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Fixture;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the roads cross the railways on the level (phase 20 [PV-8]): the bars come down while a train is still far, and go up again behind it. When they do follows from the clock, as the trains
 * do: the cars of the town and every screen know it by themselves. Pure.
 */
public final class PassaggiALivello {
	/** How far a train is when the bars begin to come down, over what it goes in a while; how long they take, in ticks; how far behind its middle the road is free again. */
	private static final double PRIMA = 60, ANTICIPO = 150, SCENDE = 70, DIETRO = 34;

	private PassaggiALivello() {
	}

	private static final Derivato<List<double[]>> KEPT = new Derivato<>((data, index) -> {
		List<double[]> out = new ArrayList<>();
		for (Fixture f : data.fixtures()) {
			if ("passaggio_livello".equals(data.string(f.what())) && out.stream().noneMatch(p -> Math.hypot(p[0] - f.xDm() / 10.0, p[1] - f.zDm() / 10.0) < 18)) {
				out.add(new double[] {f.xDm() / 10.0, f.zDm() / 10.0});
			}
		}
		return List.copyOf(out);
	});

	/** The crossings of a dataset, {x, z}. */
	public static List<double[]> di(CityData data) {
		return KEPT.of(data);
	}

	/** How far down the bars of the crossing nearest to a place are, 0 up to 1 down, at a moment. */
	public static double chiusura(double x, double z, double clock) {
		double down = 0;
		LineaMilo.Posto p = LineaMilo.proietta(x, z);
		if (p != null) {
			for (TreniMilo.Treno t : TreniMilo.at(clock)) {
				down = Math.max(down, giu((p.s() - t.middle()) * (t.out() ? 1 : -1), t.speed(), t.fade()));
			}
		}
		double s = Ferrovia.lungo(x, z, 24);
		if (!Double.isNaN(s)) {
			for (Treni.Treno t : Treni.at(clock)) {
				down = Math.max(down, giu((s - t.middle()) * (t.out() ? 1 : -1), t.speed(), t.fade()));
			}
		}
		return down;
	}

	/** For a train whose middle is so far before the road, or past it when less than 0. */
	private static double giu(double ahead, double speed, float seen) {
		if (seen < 0.02) {
			return 0;
		}
		double begins = PRIMA + speed * ANTICIPO, takes = Math.max(20, speed * SCENDE);
		return ahead >= 0 ? Math.clamp((begins - ahead) / takes, 0, 1) : Math.clamp(1 - (-ahead - DIETRO) / Math.max(8, speed * SCENDE * 0.8), 0, 1);
	}

	/** Whether who drives at a place, going a way, has the bars coming down just ahead. */
	public static boolean ferma(CityData data, double x, double z, double fx, double fz, double clock) {
		for (double[] c : di(data)) {
			double dx = c[0] - x, dz = c[1] - z, ahead = dx * fx + dz * fz, aside = Math.abs(dx * fz - dz * fx);
			if (ahead > 5.5 && ahead < 15 && aside < 6 && chiusura(c[0], c[1], clock) > 0.03) {
				return true;
			}
		}
		return false;
	}
}
