package it.trapanimafia.ombre.client;

import it.trapanimafia.vehicles.Guida;

/** At the wheel when one is not oneself (phase 30 [DD-16]): the car wanders, the foot comes down late. Nothing one would choose: it is only harder. Pure, but for the state of the screen. */
final class Mani implements Guida.Mano {
	@Override
	public float volante(float strafe, int tick) {
		Velo.Quadro q = Velo.ora();
		return volante(strafe, q.su(), q.giu(), tick);
	}

	@Override
	public float pedale(float forward, int tick) {
		Velo.Quadro q = Velo.ora();
		return pedale(forward, q.su(), q.giu(), tick);
	}

	/** The wheel by itself goes a little to one side and then to the other, slowly; what one does with it counts for less. */
	static float volante(float strafe, double up, double down, int tick) {
		double k = Math.max(up, down);
		if (k < 0.05) {
			return strafe;
		}
		return (float) Math.clamp(strafe * (1 - 0.3 * k) + 0.44 * k * Math.sin(tick / 17.0 + 0.9 * Math.sin(tick / 43.0)), -1, 1);
	}

	/** The brake takes two ticks out of five when it is at its worst; the other pedal does what it is told. */
	static float pedale(float forward, double up, double down, int tick) {
		double k = Math.max(up, down);
		return forward < -0.01f && k > 0.2 && Math.floorMod(tick, 5) < Math.round(3 * k) ? 0 : forward;
	}
}
