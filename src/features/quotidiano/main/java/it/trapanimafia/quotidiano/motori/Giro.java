package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.vehicles.VehicleType;

import java.util.ArrayList;
import java.util.List;

/**
 * The way round a vehicle that stands, for who has something to do at each of its sides (phase 32 [NC3-123]): a step away from it, along its flanks and across its nose. In its own measures, x to its left and z ahead. Pure.
 */
public final class Giro {
	/** How far from the sheet metal one walks. */
	private static final double PASSO = 0.42;
	private final double a, b, x, z, sin, cos;

	/** @param wide how wide it is; @param length how long; @param yaw which way it looks */
	public Giro(double x, double z, float yaw, double wide, double length) {
		a = wide / 2 + PASSO;
		b = length / 2 + PASSO;
		this.x = x;
		this.z = z;
		sin = Math.sin(Math.toRadians(yaw));
		cos = Math.cos(Math.toRadians(yaw));
	}

	/** How long the vehicles of the players are, in blocks. */
	public static double lungo(VehicleType kind) {
		return switch (kind) {
			case MOTORINO -> 1.8;
			case MOTOCARRO -> 3.0;
			case CAMION -> 8;
			case FUORISTRADA -> 4.6;
			case TRATTORE -> 3.6;
			default -> 3.7;
		};
	}

	/** Where the cap of the tank is: x to the left, how high, z ahead, on the sheet metal. */
	public static double[] tappo(VehicleType kind) {
		return switch (kind) {
			case MOTORINO -> new double[] {0, 0.72, -0.42};
			case MOTOCARRO -> new double[] {-0.62, 0.62, -0.1};
			case CAMION -> new double[] {-1.2, 0.9, 0.9};
			case FUORISTRADA -> new double[] {-0.94, 1.02, -1.3};
			case TRATTORE -> new double[] {-0.4, 1.3, 0.7};
			default -> new double[] {-0.88, 0.86, -1.1};
		};
	}

	/** From its measures to the map. */
	public double[] mondo(double left, double ahead) {
		return new double[] {x + left * cos - ahead * sin, z + left * sin + ahead * cos};
	}

	/** From the map to its measures: {left, ahead}. */
	public double[] suo(double mx, double mz) {
		double dx = mx - x, dz = mz - z;
		return new double[] {dx * cos + dz * sin, -dx * sin + dz * cos};
	}

	/** How long the whole way round is. */
	public double intero() {
		return 4 * (a + b);
	}

	/** Where one is after so many blocks from the middle of its left flank, going forward and round the nose: {left, ahead}. */
	public double[] punto(double s) {
		double t = ((s % intero()) + intero()) % intero();
		if (t < b) {
			return new double[] {a, t};
		}
		t -= b;
		if (t < 2 * a) {
			return new double[] {a - t, b};
		}
		t -= 2 * a;
		if (t < 2 * b) {
			return new double[] {-a, b - t};
		}
		t -= 2 * b;
		if (t < 2 * a) {
			return new double[] {-a + t, -b};
		}
		t -= 2 * a;
		return new double[] {a, -b + t};
	}

	/** The point of the way that is nearest to a place beside or near the vehicle, as blocks along it. */
	public double vicino(double left, double ahead) {
		double cl = Math.clamp(left, -a, a), ca = Math.clamp(ahead, -b, b);
		// to the side it is nearest to
		double dl = a - Math.abs(cl), da = b - Math.abs(ca);
		if (dl <= da) {
			return cl >= 0 ? (ca >= 0 ? ca : intero() + ca) : b + 2 * a + (b - ca);
		}
		return ca >= 0 ? b + (a - cl) : b + 2 * a + 2 * b + (cl + a);
	}

	/** From one point of the way to another by the shorter side, with its corners: places on the map. */
	public List<double[]> strada(double from, double to) {
		double all = intero(), d = ((to - from) % all + all) % all;
		boolean forward = d <= all / 2;
		double long_ = forward ? d : all - d;
		double[] corners = {b, b + 2 * a, b + 2 * a + 2 * b, b + 4 * a + 2 * b};
		List<double[]> out = new ArrayList<>();
		out.add(sullaMappa(from));
		List<Double> on = new ArrayList<>();
		for (double c : corners) {
			double at = forward ? ((c - from) % all + all) % all : ((from - c) % all + all) % all;
			if (at > 1e-6 && at < long_ - 1e-6) {
				on.add(at);
			}
		}
		on.stream().sorted().forEach(at -> out.add(sullaMappa(forward ? from + at : from - at)));
		out.add(sullaMappa(to));
		return out;
	}

	private double[] sullaMappa(double s) {
		double[] p = punto(s);
		return mondo(p[0], p[1]);
	}
}
