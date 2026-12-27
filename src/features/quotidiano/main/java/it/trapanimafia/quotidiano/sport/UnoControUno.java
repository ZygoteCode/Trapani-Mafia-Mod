package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.sport.Filo.Fare;
import it.trapanimafia.quotidiano.sport.Filo.Modo;
import it.trapanimafia.quotidiano.sport.Filo.Quadro;
import it.trapanimafia.quotidiano.sport.Uno.Atleta;
import it.trapanimafia.quotidiano.sport.Uno.Cosa;
import it.trapanimafia.quotidiano.sport.Uno.Fatto;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.server.level.ServerLevel;

/** One against one at the hoop of a real pitch (phase 32 [NC3-106]): {@link Uno}, with two people in it. They play at one of the two hoops, the other stays for who wants to shoot alone ({@link TiroLibero}). */
final class UnoControUno extends Incontro {
	/** The half they play on, as {@link Uno} reckons it: the ring is its middle. */
	private final Campo meta;
	private final double lungo;
	private Uno gioco;
	private long nato;

	UnoControUno(Campi.Voce voce, Campo campo) {
		super(voce, campo, 2);
		int side = lato(voce.id());
		lungo = campo.mezzo() - Disegno.FONDO;
		meta = meta(campo, side);
		gioco = new Uno(1, lungo, campo.largo());
	}

	/** Which of the two hoops they play at: always the same. */
	static int lato(String id) {
		return Math.floorMod(id.hashCode() >> 3, 2) == 0 ? -1 : 1;
	}

	/** Half of a pitch seen from under one of its rings. */
	static Campo meta(Campo c, int side) {
		double[] ring = c.mondo(side * (c.mezzo() - Disegno.FONDO), 0);
		return new Campo(c.id(), ring[0], ring[1], -side * c.ax(), -side * c.az(), c.mezzo() - Disegno.FONDO, c.largo(), c.y());
	}

	@Override
	void avvia(ServerLevel city, long now) {
		gioco = new Uno(city.getRandom().nextLong(), lungo, campo.largo());
		nato = now;
		for (Posto p : posti) {
			gioco.due[p.n].grado = grado(p.n);
			gioco.due[p.n].persona = p.p != null;
		}
	}

	@Override
	void passo(ServerLevel city, long now) {
		for (Posto p : posti) {
			gioco.due[p.n].persona = p.p != null;
			if (p.p != null) {
				double[] at = meta.campo(p.p.getX(), p.p.getZ());
				gioco.sta(p.n, at[0], at[1]);
			}
		}
		gioco.tick(now);
		for (Fatto f : gioco.fatti()) {
			succede(city, f, now);
		}
		for (Posto p : posti) {
			Atleta a = gioco.due[p.n];
			boolean mine = gioco.palla == p.n, theirs = gioco.palla == 1 - p.n;
			if (a.mira == now && p.p == null) {
				fa(p.n, Gesto.TIRA_A_CANESTRO);
			} else if (a.salto == now && !mine && a.mira < 0) {
				fa(p.n, Gesto.SALTA_A_MURO);
			}
			tiene(p.n, mine && a.mira < 0 ? Gesto.PALLEGGIA : theirs ? Gesto.DIFENDE : null);
		}
		if (gioco.palla >= 0) {
			Atleta a = gioco.due[gioco.palla];
			palla(city, 0, "economy:pallone", a.mira >= 0 ? Modo.IN_ALTO : Modo.PALLEGGIO, corpo(gioco.palla), new Volo(campo.x(), campo.y(), campo.z(), 0, 0, 0, Volo.G, 0));
		} else if (gioco.volo != null) {
			palla(city, 0, "economy:pallone", Modo.VOLO, -1, meta.mondo(gioco.volo));
		}
	}

	private void succede(ServerLevel city, Fatto f, long now) {
		double[] ring = {0, 0};
		boolean ours = f.chi() >= 0 && posti[f.chi()].p != null;
		switch (f.cosa()) {
			case PALLEGGIO -> {
				double u = f.chi() >= 0 ? gioco.due[f.chi()].u : ring[0], v = f.chi() >= 0 ? gioco.due[f.chi()].v : ring[1];
				rumore(city, QuotidianoSuoni.PALLA_TERRA, u, v, 0.5f, 1);
			}
			case FERRO -> rumore(city, QuotidianoSuoni.FERRO, 0, 0, 0.7f, 1);
			case TABELLONE -> rumore(city, QuotidianoSuoni.TABELLONE, 0, 0, 0.8f, 1);
			case CANESTRO -> {
				rumore(city, QuotidianoSuoni.RETINA, 0, 0, 1f, 1);
				parola(now, f.quanto() == 0 ? "non_vale" : f.quanto() == 2 ? "da_fuori" : "canestro");
				if (f.quanto() > 0) {
					fa(1 - f.chi(), Gesto.NZU);
				}
			}
			case TIRO -> {
				if (ours) {
					parola(now, f.quanto() >= 70 ? "tiro.perfetto" : f.quanto() >= 45 ? "tiro.buono" : f.quanto() >= 20 ? "tiro.difficile" : "tiro.fuori_tempo");
				}
			}
			case FINTA_ -> {
				if (ours) {
					parola(now, "finta");
				}
			}
			case RUBATA -> parola(now, "rubata", posti[f.chi()].nome());
			case STOPPATA -> {
				rumore(city, QuotidianoSuoni.VOLLEY, gioco.due[f.chi()].u, gioco.due[f.chi()].v, 0.8f, 0.8f);
				parola(now, "stoppata", posti[f.chi()].nome());
			}
			case FUORI -> parola(now, "fuori");
			case PULITA -> {
				if (ours) {
					parola(now, "pulita");
				}
			}
			default -> {
			}
		}
	}

	private void rumore(ServerLevel city, net.minecraft.sounds.SoundEvent what, double u, double v, float loud, float pitch) {
		double[] at = meta.mondo(u, v), on = campo.campo(at[0], at[1]);
		suona(city, what, on[0], on[1], loud, pitch);
	}

	@Override
	double[] dove(int n, long now) {
		Atleta a = gioco.due[n], b = gioco.due[1 - n];
		double du = -a.u, dv = -a.v; // towards the ring
		if (gioco.palla == 1 - n) {
			du = b.u - a.u;
			dv = b.v - a.v;
		} else if (gioco.palla < 0 && gioco.volo != null) {
			double[] p = gioco.volo.a(now);
			du = p[0] - a.u;
			dv = p[2] - a.v;
		} else if (!gioco.pulita) {
			du = a.u;
			dv = a.v;
		}
		double[] at = meta.mondo(a.u, a.v);
		return new double[] {at[0], it.trapanimafia.world.CityTerrain.standY((int) Math.floor(at[0]), (int) Math.floor(at[1])) + a.alto(now), at[1], meta.verso(du, dv)};
	}

	@Override
	double[] casa(int n) {
		double[] at = meta.mondo(gioco.arco() + (n == 0 ? 0.7 : -1.1), n == 0 ? 0.4 : -0.4);
		return campo.campo(at[0], at[1]);
	}

	@Override
	int vince() {
		return gioco.vince;
	}

	@Override
	int parte(int n) {
		return n;
	}

	@Override
	String punti(int side) {
		return String.valueOf(gioco.due[side].punti);
	}

	@Override
	Quadro quadro(int n, long now) {
		if (now - nato < 24 || gioco.fermi(now)) {
			return quadro(n, Fare.NIENTE, 0, now);
		}
		boolean mine = gioco.palla == n;
		return mine ? quadro(n, gioco.pulita ? Fare.TIENI : Fare.NIENTE, Uno.MEGLIO, now) : quadro(n, Fare.DIFENDI, 0, now);
	}

	private Quadro quadro(int n, Fare what, long when, long now) {
		double[] at = meta.mondo(0, 0), on = campo.campo(at[0], at[1]);
		if (what == Fare.NIENTE && gioco.palla == n && !gioco.pulita && !gioco.fermi(now)) {
			parola(now, "esci_dallarco");
		}
		return quadro(n, what, now, on[0], on[1], when, (float) (Uno.TEMPO * Tempismo.largo()));
	}

	@Override
	void tasto(int n, Filo.Tasto key, long now) {
		switch (key.mossa()) {
			case PREME -> {
				gioco.preme(n, now);
				if (gioco.palla != n && gioco.due[n].salto == now) {
					fa(n, Gesto.SALTA_A_MURO);
				} else if (gioco.due[n].mira == now) {
					fa(n, Gesto.TIRA_A_CANESTRO);
				}
			}
			case LASCIA -> {
				// how long it has been held is known best by who held it, within what the wire can have taken
				long mine = gioco.due[n].mira < 0 ? 0 : now - gioco.due[n].mira;
				long held = Math.clamp(key.tenuto(), Math.max(0, mine - 4), mine + 2);
				gioco.lascia(n, gioco.due[n].mira < 0 ? now : gioco.due[n].mira + held);
			}
			default -> {
				gioco.ruba(n, now);
				fa(n, Gesto.VOLEE);
			}
		}
	}

	@Override
	Abito abito(int n) {
		return n == 0 ? Abito.CANOTTA_ROSSA : Abito.CANOTTA_BIANCA;
	}

	@Override
	String gioco() {
		return "basket";
	}
}
