package it.trapanimafia.sanita;

import it.trapanimafia.sanita.Reparti.Posto;

/** Where one lies on a piece of furniture, and which way the head is (phase 27). Pure. */
final class Coricato {
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

	private Coricato() {
	}

	/** Whether a piece is as long as somebody across the way it looks, like the couch of a surgery, and not towards who comes, like a bed. */
	private static boolean traverso(Posto p) {
		return p.pezzo().equals("lettino_medico") || p.pezzo().equals("tavolo_radiologico");
	}

	/** The middle of what one lies on: {x, z}. */
	static double[] mezzo(Posto p) {
		int way = traverso(p) ? p.way() + 1 & 3 : p.way();
		return new double[] {p.x() + 0.5 + DX[way] * 0.5, p.z() + 0.5 + DZ[way] * 0.5};
	}

	/** The way the head is, as the game turns things: 0 south, 90 west. */
	static float yaw(Posto p) {
		// the pillow of a bed is by the wall, that of a couch at its first end, that of the X-ray table at the other
		int head = !traverso(p) ? p.way() + 2 & 3 : p.pezzo().equals("lettino_medico") ? p.way() + 3 & 3 : p.way() + 1 & 3;
		return switch (head) {
			case 0 -> 180f;
			case 1 -> 270f;
			case 2 -> 0f;
			default -> 90f;
		};
	}

	/** One goes that way when one is taken into the ring, head first. */
	static double[] verso(Posto p) {
		int head = p.way() + 2 & 3;
		return new double[] {DX[head], DZ[head]};
	}

	/** Looking towards something that stands behind the way a piece looks: as the game turns people. */
	static float guarda(int way) {
		return switch (way & 3) {
			case 0 -> 180f;
			case 1 -> 270f;
			case 2 -> 0f;
			default -> 90f;
		};
	}
}
