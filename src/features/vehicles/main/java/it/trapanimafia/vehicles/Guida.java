package it.trapanimafia.vehicles;

/**
 * How a vehicle answers to who drives it, tick by tick: how its pace changes with the pedals, how much it turns with the wheel. The heavy ones take their time (phase 28 [FA-42]); those on tracks turn by letting one go faster than the
 * other, also where they stand, and the less the faster they go (phase 28 [FA-44]). Pure.
 */
public final class Guida {
	/** The part of the top pace from which a wheel has all its grip; how much of its turning a tracked one keeps at full pace. */
	private static final float PRESA = 0.5f, IN_CORSA = 0.45f;
	/** The top pace on the flat is so many blocks a tick for each unit of the "speed" of the game. */
	public static final double PASSO = 2.2;

	/** Hands that are not steady (phase 30 [DD-16]): what becomes of the wheel and of the pedals. Asked on the screen of who drives. */
	public interface Mano {
		float volante(float strafe, int tick);

		float pedale(float forward, int tick);
	}

	/** Null for everybody whose hands do what they are told. */
	public static volatile Mano mano;

	private Guida() {
	}

	/**
	 * The pace after a tick.
	 *
	 * @param forward what the pedals say: more than nothing on, less than nothing back
	 * @param most    the most it does now, by its state and where it is
	 */
	public static float spinta(VehicleType kind, float speed, float forward, float most) {
		if (forward > 0.01f) {
			return speed > most ? Math.max(most, speed - kind.acceleration() * 2) : Math.min(most, speed + kind.acceleration());
		}
		if (forward < -0.01f) {
			return speed > 0 ? Math.max(0f, speed - kind.acceleration() * 3f) : Math.max(-kind.maxReverse(), speed - kind.acceleration());
		}
		float rolls = speed * 0.94f;
		return Math.abs(rolls) < 0.002f ? 0f : rolls;
	}

	/** How many degrees it turns in a tick with the wheel so far over: more than nothing to the left, as the keys say. */
	public static float sterza(VehicleType kind, float speed, float strafe) {
		if (Math.abs(strafe) <= 0.01f) {
			return 0;
		}
		if (kind.cingoli()) {
			float gone = Math.min(1f, Math.abs(speed) / kind.maxSpeed());
			return strafe * kind.turnDegrees() * (1 - (1 - IN_CORSA) * gone) * (speed < -0.01f ? -1 : 1);
		}
		if (Math.abs(speed) <= 0.01f) {
			return 0;
		}
		return strafe * kind.turnDegrees() * Math.min(1f, Math.abs(speed) / (kind.maxSpeed() * PRESA)) * Math.signum(speed);
	}

	/** The top pace of a kind on the flat, in kilometres an hour. */
	public static double chilometriOra(VehicleType kind) {
		return kind.maxSpeed() * PASSO * 20 * 3.6;
	}
}
