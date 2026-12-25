package it.trapanimafia.world.live.mare;

/**
 * A ship that comes in, lies at its berth and leaves, on the clock of the town. It ends its way some blocks off the quay and slides to it on its side, as ships do, and
 * leaves the same way. Pure.
 */
public final class Viaggio {
	/** A place along a quay: the middle of the ship that lies there, which way its bow looks, the way from the quay to the open water, {nx, nz}. */
	public record Ormeggio(String name, double x, double z, float yaw, double nx, double nz) {
	}

	public enum Fase {
		ARRIVA, ACCOSTA, FERMA, SI_STACCA, PARTE
	}

	/** A ship at a moment; fade is how much of it one sees, less than 1 where its way begins and ends out at sea. */
	public record Stato(Nave ship, double x, double z, float yaw, double speed, Fase phase, float fade) {
		public Stato(Nave ship, double x, double z, float yaw, double speed, Fase phase) {
			this(ship, x, z, yaw, speed, phase, 1);
		}

		/** A point of the ship, so far ahead of its middle and so far to its right, {x, z}. */
		public double[] point(double ahead, double right) {
			double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a);
			return new double[] {x + fx * ahead - fz * right, z + fz * ahead + fx * right};
		}
	}

	/** How far off the quay its way ends, in blocks, and how long it takes to come alongside, in ticks. */
	static final double OFF = 34, SLIDE = 420;
	/** How long a ship takes to come out of the haze where its way begins, and to go back into it where it ends, in ticks. */
	private static final double FADE = 500;

	public final Nave ship;
	public final Ormeggio berth;
	/** When it lies at the quay, and when it leaves it, on the clock of the town. */
	public final double arrives, leaves;
	private final Rotta in, out;

	public Viaggio(Nave ship, Ormeggio berth, Rotta in, Rotta out, double arrives, double leaves) {
		this.ship = ship;
		this.berth = berth;
		this.in = in;
		this.out = out;
		this.arrives = arrives;
		this.leaves = leaves;
	}

	/** When it is first seen, far off, and when it is last. */
	public double from() {
		return arrives - ship.slide() - (in == null ? 0 : in.duration());
	}

	public double to() {
		return leaves + ship.slide() + (out == null ? 0 : out.duration());
	}

	/** When one hears its siren: once when it is about to come alongside, three times when it leaves. */
	public double[] sirens() {
		return new double[] {arrives - ship.slide() - 200, leaves - 400, leaves - 60, leaves, leaves + 60};
	}

	/** Where it is at a moment, or null. */
	public Stato at(double clock) {
		if (clock < from() || clock > to()) {
			return null;
		}
		float fade = (float) Math.clamp(Math.min(clock - from(), to() - clock) / FADE, 0, 1);
		double slide = ship.slide();
		if (clock < arrives - slide) {
			Rotta.Punto p = in.at(clock - from());
			return new Stato(ship, p.x(), p.z(), p.yaw(), p.speed(), Fase.ARRIVA, fade);
		}
		if (clock > leaves + slide) {
			Rotta.Punto p = out.at(clock - leaves - slide);
			return new Stato(ship, p.x(), p.z(), p.yaw(), p.speed(), Fase.PARTE, fade);
		}
		boolean coming = clock < arrives, going = clock > leaves;
		double f = coming ? (arrives - clock) / slide : going ? (clock - leaves) / slide : 0, off = ship.off() * f * f * (3 - 2 * f);
		return new Stato(ship, berth.x + berth.nx * off, berth.z + berth.nz * off, berth.yaw, 0, coming ? Fase.ACCOSTA : going ? Fase.SI_STACCA : Fase.FERMA);
	}

	/** The place off the quay where the way in ends and the way out begins. */
	static double[] off(Ormeggio b) {
		return off(b, OFF);
	}

	static double[] off(Ormeggio b, double off) {
		return new double[] {b.x + b.nx * off, b.z + b.nz * off};
	}
}
