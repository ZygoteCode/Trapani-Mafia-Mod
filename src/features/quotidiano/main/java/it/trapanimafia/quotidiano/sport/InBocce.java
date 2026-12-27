package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.sport.Bocce.Boccia;
import it.trapanimafia.quotidiano.sport.Bocce.Lancio;
import it.trapanimafia.quotidiano.sport.Filo.Fare;
import it.trapanimafia.quotidiano.sport.Filo.Modo;
import it.trapanimafia.quotidiano.sport.Filo.Quadro;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.server.level.ServerLevel;

/**
 * The bowls of the old men (phase 32 [NC3-115]): two against two, a bowl at a time, with all the afternoon before them. One aims by looking, and holds the key for as long as one wants it to run. When nobody can tell whose is nearer, one of
 * them takes the string out of his pocket and bends down to measure.
 */
final class InBocce extends Incontro {
	/** What is happening on the court. */
	private enum Fase {
		PENSA, TIRA, ROTOLA, MISURA, CONTA
	}

	/** The longest one can hold; how long the old think. */
	private static final int TIENI = 40, PENSA = 60;
	private Bocce gioco;
	private Fase fase = Fase.PENSA;
	private long da;
	private Lancio lancio;
	private int chi, sentiti;
	private double[] voglia;
	private long preme = -1;

	InBocce(Campi.Voce voce, Campo campo) {
		super(voce, campo, 4);
		gioco = new Bocce(1, campo.mezzo(), campo.largo());
	}

	/** Whose turn it is of a side: the two take turns at throwing. */
	private int mano(int side) {
		return side * 2 + (Bocce.BOCCE - gioco.rimaste[side]) % 2;
	}

	@Override
	void avvia(ServerLevel city, long now) {
		gioco = new Bocce(city.getRandom().nextLong(), campo.mezzo(), campo.largo());
		fase(Fase.PENSA, now);
		chi = mano(gioco.tocca);
		mostra(city, now);
	}

	private void fase(Fase next, long now) {
		fase = next;
		da = now;
		preme = -1;
		voglia = null;
	}

	/** Every ball where it lies. */
	private void mostra(ServerLevel city, long now) {
		for (int k = 0; k < 5; k++) {
			if (k < gioco.campo.size()) {
				Boccia b = gioco.campo.get(k);
				ferma(city, k, b.di, b.u, b.v);
			} else {
				palla(city, k, "pallino", Modo.VIA, -1, new Volo(0, 0, 0, 0, 0, 0, 0, 0));
			}
		}
	}

	private void ferma(ServerLevel city, int k, int whose, double u, double v) {
		palla(city, k, whose < 0 ? "pallino" : whose == 0 ? "boccia_rossa" : "boccia_verde", Modo.FERMA, -1, campo.mondo(new Volo(u, whose < 0 ? Bocce.P : Bocce.R, v, 0, 0, 0, 0, 0)));
	}

	@Override
	void passo(ServerLevel city, long now) {
		long t = now - da;
		switch (fase) {
			case PENSA -> {
				Posto p = posti[chi];
				if (p.p != null) {
					if (t > 20 * 45) { // nobody waits for ever
						voglia = gioco.pensa(0.3);
						fase = Fase.TIRA;
						da = now;
					}
				} else if (t >= PENSA) {
					voglia = gioco.pensa(grado(chi));
					fase = Fase.TIRA;
					da = now;
					fa(chi, Gesto.LANCIA_BOCCIA);
				}
			}
			case TIRA -> {
				if (t >= 9) {
					double[] w = voglia;
					lancio = gioco.lancia(w[0], w[1], w[2]);
					sentiti = 0;
					suona(city, QuotidianoSuoni.BOCCIA, gioco.partenza() + 1.5, w[0], 0.9f, 1);
					fase(Fase.ROTOLA, now);
				}
			}
			case ROTOLA -> {
				int k = (int) Math.min(t, lancio.strada().length - 1);
				double[] at = lancio.strada()[k];
				for (int b = 0; b * 2 < at.length; b++) {
					double[] before = lancio.strada()[Math.max(0, k - 1)];
					double u = at[b * 2], v = at[b * 2 + 1], su = u - before[b * 2], sv = v - before[b * 2 + 1];
					int whose = gioco.campo.get(b).di;
					if (Math.hypot(su, sv) > 0.0005 && k < lancio.strada().length - 1) {
						palla(city, b, whose < 0 ? "pallino" : whose == 0 ? "boccia_rossa" : "boccia_verde", Modo.VOLO, -1, campo.mondo(new Volo(u, whose < 0 ? Bocce.P : Bocce.R, v, su, 0, sv, 0, now)));
						if (b < at.length / 2 - 1 && sentiti < lancio.urti()) { // one that lay still has been hit
							sentiti = lancio.urti();
							suona(city, QuotidianoSuoni.BOCCE, u, v, 1, 1);
							parola(now, lancio.pallino() ? "bocce.pallino" : "bocce.bocciata");
						}
					} else {
						ferma(city, b, whose, u, v);
					}
				}
				if (k >= lancio.strada().length - 1 && t > lancio.strada().length + 12) {
					mostra(city, now);
					if (gioco.daMisurare()) {
						fase(Fase.MISURA, now);
						parola(now, "bocce.spago");
						it.trapanimafia.quotidiano.Vita.dice(posti[misura()].e, "sport.bocce.misuro");
					} else {
						prossimo(city, now);
					}
				}
			}
			case MISURA -> {
				tiene(misura(), Gesto.MISURA);
				if (t >= 90) {
					tiene(misura(), null);
					Boccia a = gioco.migliore(0), b = gioco.migliore(1);
					int near = gioco.lontana(a) <= gioco.lontana(b) ? 0 : 1;
					parola(now, "bocce.misurata." + near, Math.max(1, (int) Math.round(Math.abs(gioco.lontana(a) - gioco.lontana(b)) * 1000)));
					prossimo(city, now);
				}
			}
			case CONTA -> {
				if (t >= 60) {
					int[] who = gioco.conta();
					parola(now, "bocce.punti", posti[who[0] * 2].nome(), who[1]);
					if (who[1] == Bocce.BOCCE) {
						suona(city, QuotidianoSuoni.APPLAUSI, 0, 0, 0.3f, 1.2f);
					}
					if (gioco.vince < 0) {
						chi = mano(gioco.tocca);
						fase(Fase.PENSA, now);
						mostra(city, now);
					}
				}
			}
		}
	}

	private void prossimo(ServerLevel city, long now) {
		if (gioco.tocca < 0) {
			fase(Fase.CONTA, now);
		} else {
			chi = mano(gioco.tocca);
			fase(Fase.PENSA, now);
		}
	}

	/** Who has the string: the oldest looking of those who are not one of us. */
	private int misura() {
		for (int k = 3; k >= 0; k--) {
			if (posti[k].p == null && posti[k].e != null) {
				return k;
			}
		}
		return 0;
	}

	@Override
	double[] dove(int n, long now) {
		if (fase == Fase.MISURA && n == misura()) {
			return mondo(gioco.pallino().u - 0.7, Math.clamp(gioco.pallino().v, -1, 1), 0, 1, 0);
		}
		if (n == chi && (fase == Fase.PENSA || fase == Fase.TIRA)) {
			return mondo(gioco.partenza() - 0.4, voglia == null ? 0 : voglia[0], 0, 1, 0);
		}
		double[] at = casa(n);
		return mondo(at[0], at[1], 0, gioco.pallino().u - at[0], gioco.pallino().v - at[1]);
	}

	@Override
	double[] casa(int n) {
		return new double[] {-campo.mezzo() + 1.6 + (n % 2) * 1.3, (n < 2 ? -1 : 1) * (campo.largo() + 0.9)};
	}

	@Override
	int vince() {
		return gioco.vince;
	}

	@Override
	int parte(int n) {
		return n / 2;
	}

	@Override
	String punti(int side) {
		return String.valueOf(gioco.punti[side]);
	}

	@Override
	Quadro quadro(int n, long now) {
		boolean mine = n == chi && fase == Fase.PENSA;
		if (mine && preme < 0) { // how long to hold to stop at the little one: the bar says where, the hand has to do it
			double far = Math.hypot(gioco.pallino().u - gioco.partenza(), gioco.pallino().v);
			return quadro(n, Fare.TIENI, now, gioco.pallino().u, gioco.pallino().v, Math.round(gioco.forza(far) / Bocce.FORTE * TIENI), 5);
		}
		return quadro(n, mine ? Fare.TIENI : Fare.NIENTE, now, 0, 0, Math.round(gioco.forza(Math.hypot(gioco.pallino().u - gioco.partenza(), gioco.pallino().v)) / Bocce.FORTE * TIENI), 5);
	}

	@Override
	void tasto(int n, Filo.Tasto key, long now) {
		if (n != chi || fase != Fase.PENSA) {
			return;
		}
		double[] me = campo.campo(posti[n].p.getX(), posti[n].p.getZ()), look = campo.campo(key.x(), key.z());
		if (Math.abs(me[0] - gioco.partenza()) > 2.2 || Math.abs(me[1]) > campo.largo() + 0.4) {
			if (key.mossa() == Filo.Mossa.PREME) {
				parola(now, "bocce.dal_fondo");
			}
			return;
		}
		if (key.mossa() == Filo.Mossa.PREME) {
			preme = now;
		} else if (key.mossa() == Filo.Mossa.LASCIA && preme >= 0) {
			long held = Math.clamp(key.tenuto(), Math.max(1, now - preme - 4), now - preme + 2);
			double v0 = Math.clamp(me[1], -campo.largo() + 0.1, campo.largo() - 0.1), shake = (campoCaso() - 0.5) * 0.012;
			voglia = new double[] {v0, Math.clamp(Math.atan2(look[1] - v0, Math.max(0.2, look[0] - gioco.partenza())) + shake, -0.7, 0.7), Math.min(1, held / (double) TIENI)};
			fa(n, Gesto.LANCIA_BOCCIA);
			fase = Fase.TIRA;
			da = now;
			preme = -1;
		}
	}

	private double campoCaso() {
		return posti[chi].p == null ? 0.5 : posti[chi].p.getRandom().nextDouble();
	}

	@Override
	Abito abito(int n) {
		return Abito.CIVILE;
	}

	@Override
	boolean adatto(Resident r) {
		return r.identity().age() >= Sport.BOCCE.giovane; // on wheels too: one throws sitting
	}
}
