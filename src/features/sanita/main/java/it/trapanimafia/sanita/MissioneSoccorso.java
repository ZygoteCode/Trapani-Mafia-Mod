package it.trapanimafia.sanita;

/**
 * How somebody who is far from the hospital they need gets there (phase 27 [OS-25, OS-26, OS-27]): the helicopter, the sea ambulance of the health service, the plane of the air force on a bad night, or
 * the ambulance and nothing else. Rules of the game; the times come from the distances. Pure.
 *
 * @param da, a  the places it leaves from and comes down at, for who flies; {@code molo, approdo} the quays, for who goes by sea
 * @param attesa how many minutes one waits for it, {@code minuti} how long the way is
 */
public record MissioneSoccorso(Mezzo mezzo, FinestraDiVolo.Stato stato, Piazzola da, Piazzola a, Piazzola.Molo molo, Piazzola.Molo approdo, int attesa, int minuti) {
	public enum Mezzo {
		NESSUNO, ELICOTTERO, IDROAMBULANZA, AEREO, NAVE;

		public String key() {
			return "trapani_mafia.volo.mezzo." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private static final MissioneSoccorso NIENTE = new MissioneSoccorso(Mezzo.NESSUNO, FinestraDiVolo.Stato.VOLA, null, null, null, null, 0, 0);
	/** In kilometres an hour, as the crow flies; from how far, on the mainland, the helicopter is sent for. */
	private static final double ELICOTTERO = 230, MARE = 55;
	private static final double LONTANO = 30;
	/** About where the helicopters wait: Palermo, and Pantelleria by day. */
	private static final double[] PALERMO = {70_000, -9_000};

	private static int minuti(double km, double speed, int more) {
		return (int) Math.max(4, Math.round(km / speed * 60 + more));
	}

	/** For somebody at a place, bound for a hospital. */
	static MissioneSoccorso per(Condizione c, double x, double z, Presidio to, long day, double hour) {
		if (c == null || to == null) {
			return NIENTE;
		}
		String island = Piazzola.isola(x, z);
		Piazzola pad = Piazzola.del(to), here = Piazzola.vicina(x, z, island.isEmpty() ? 26 : 14);
		if (!island.isEmpty() && to.isola() || pad == null || here == null || here == pad) {
			return NIENTE; // looked after on the island itself, or already at the door
		}
		boolean grave = c.livello() <= 2;
		if (island.isEmpty()) {
			return ReteTempo.conta(c) && to.km(x, z) > LONTANO && FinestraDiVolo.di(here, pad, day, hour) == FinestraDiVolo.Stato.VOLA ? volo(FinestraDiVolo.Stato.VOLA, here, pad) : NIENTE;
		}
		FinestraDiVolo.Stato window = FinestraDiVolo.di(here, pad, day, hour);
		int wind = FinestraDiVolo.vento(day);
		if (island.equals("pantelleria")) { // too far for a boat: one flies, whatever it takes
			return window != FinestraDiVolo.Stato.FERMO ? volo(window, here, pad) : new MissioneSoccorso(Mezzo.AEREO, window, here, pad, null, null, 60, minuti(here.km(pad.x(), pad.z()), 380, 12));
		}
		Piazzola.Molo from = Piazzola.molo(island), at = Piazzola.molo("trapani");
		if (grave && (window == FinestraDiVolo.Stato.VOLA || window == FinestraDiVolo.Stato.DA_LONTANO)) {
			return volo(window, here, pad);
		}
		if (from != null && at != null) {
			double km = Math.hypot(from.mare()[0] - at.mare()[0], from.mare()[1] - at.mare()[1]) / 1000;
			return wind < 3 ? new MissioneSoccorso(Mezzo.IDROAMBULANZA, window, here, pad, from, at, 8, minuti(km, MARE, 6)) : new MissioneSoccorso(Mezzo.NAVE, window, here, pad, from, at, 90, minuti(km, 28, 15));
		}
		return NIENTE;
	}

	private static MissioneSoccorso volo(FinestraDiVolo.Stato window, Piazzola from, Piazzola to) {
		boolean island = from.isola().equals("pantelleria") && window == FinestraDiVolo.Stato.VOLA;
		int wait = island ? 10 : window == FinestraDiVolo.Stato.DA_LONTANO ? 45 : minuti(Math.hypot(from.x() - PALERMO[0], from.z() - PALERMO[1]) / 1000, ELICOTTERO, 6);
		return new MissioneSoccorso(Mezzo.ELICOTTERO, window, from, to, null, null, wait, minuti(from.km(to.x(), to.z()), ELICOTTERO, 3));
	}
}
