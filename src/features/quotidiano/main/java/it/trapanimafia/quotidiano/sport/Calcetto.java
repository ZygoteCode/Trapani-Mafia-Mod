package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.events.Torneo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.sport.Cinque.Atleta;
import it.trapanimafia.quotidiano.sport.Cinque.Fatto;
import it.trapanimafia.quotidiano.sport.Filo.Fare;
import it.trapanimafia.quotidiano.sport.Filo.Modo;
import it.trapanimafia.quotidiano.sport.Filo.Quadro;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/**
 * Five against five on a real pitch (phase 32 [NC3-108]), with people in it: {@link Cinque}. On the afternoon of the tournament of the quarters, on its pitch, the two teams are those of two quarters: who plays for one of them may change how it
 * ends, and that is the result the telephone and the Gazzetta tell.
 */
final class Calcetto extends Incontro {
	private Cinque gioco;
	/** The match of the tournament that is being played here, or null. */
	private Torneo.Gara gara;
	private long nato;

	Calcetto(Campi.Voce voce, Campo campo) {
		super(voce, campo, Cinque.POSTI);
		gioco = new Cinque(1, campo.mezzo(), campo.largo());
	}

	@Override
	void avvia(ServerLevel city, long now) {
		gioco = new Cinque(city.getRandom().nextLong(), campo.mezzo(), campo.largo());
		nato = now;
		gara = Torneo.adesso(city, campo.x(), campo.z());
		for (Posto p : posti) {
			gioco.atleti.get(p.n).grado = grado(p.n);
			gioco.atleti.get(p.n).persona = p.p != null;
		}
		suona(city, QuotidianoSuoni.FISCHIO, 0, 0, 0.8f, 1);
	}

	@Override
	void passo(ServerLevel city, long now) {
		for (Posto p : posti) {
			gioco.atleti.get(p.n).persona = p.p != null;
			if (p.p != null) {
				double[] at = campo.campo(p.p.getX(), p.p.getZ());
				gioco.sta(p.n, at[0], at[1]);
			}
		}
		gioco.tick(now);
		for (Fatto f : gioco.fatti()) {
			succede(city, f, now);
		}
		for (Posto p : posti) {
			Atleta a = gioco.atleti.get(p.n);
			if (a.calcia == now && p.p == null) {
				fa(p.n, Gesto.CALCIA);
			} else if (a.para == now) {
				fa(p.n, Gesto.PARA);
			}
		}
		if (gioco.palla >= 0) {
			palla(city, 0, "palla_calcio", Modo.PIEDE, corpo(gioco.palla), new Volo(campo.x(), campo.y(), campo.z(), 0, 0, 0, 0, 0));
		} else if (now % 2 == 0 || gioco.atleti.stream().anyMatch(a -> a.calcia == now)) {
			// it rolls and slows down: told again every other tick, as straight as it goes
			palla(city, 0, "palla_calcio", Modo.VOLO, -1, campo.mondo(new Volo(gioco.bu, gioco.bh + 0.12, gioco.bv, gioco.vu, gioco.vh, gioco.vv, gioco.bh > 0.02 ? 0.03 : 0, now)));
		}
	}

	private void succede(ServerLevel city, Fatto f, long now) {
		switch (f.cosa()) {
			case PASSAGGIO -> suona(city, QuotidianoSuoni.CALCIO, gioco.bu, gioco.bv, 0.5f, 1.15f);
			case TIRO -> suona(city, QuotidianoSuoni.CALCIO, gioco.bu, gioco.bv, 0.9f, 0.9f);
			case PALO -> {
				suona(city, QuotidianoSuoni.FERRO, gioco.bu, gioco.bv, 0.9f, 0.7f);
				parola(now, "palo");
			}
			case PARATA -> {
				suona(city, QuotidianoSuoni.VOLLEY, gioco.bu, gioco.bv, 0.9f, 0.7f);
				parola(now, "parata", posti[f.chi()].nome());
			}
			case GOL -> {
				suona(city, QuotidianoSuoni.FISCHIO, 0, 0, 0.8f, 1);
				suona(city, QuotidianoSuoni.APPLAUSI, 0, 0, 0.5f, 1.1f);
				boolean own = parte(f.chi()) != f.quanto();
				parola(now, own ? "autogol" : "gol", posti[f.chi()].nome());
				for (Posto p : posti) {
					if (parte(p.n) == f.quanto()) {
						fa(p.n, Gesto.APPLAUDE);
					}
				}
			}
			case CONTRASTO -> parola(now, "rubata", posti[f.chi()].nome());
			case INTERVALLO -> {
				suona(city, QuotidianoSuoni.FISCHIO, 0, 0, 0.8f, 1);
				parola(now, "intervallo");
			}
			case FISCHIO -> {
				suona(city, QuotidianoSuoni.FISCHIO, 0, 0, 0.9f, 1);
				if (gara != null && conGiocatori()) { // it counts: the quarter that has won goes on
					Torneo.giocata(city, gara, f.chi() == 0);
				}
			}
			default -> {
			}
		}
	}

	@Override
	double[] dove(int n, long now) {
		Atleta a = gioco.atleti.get(n);
		double du = a.u - a.pu, dv = a.v - a.pv;
		if (Math.hypot(du, dv) < 0.05) {
			du = gioco.bu - a.u;
			dv = gioco.bv - a.v;
		}
		return mondo(a.u, a.v, 0, du, dv);
	}

	@Override
	double[] casa(int n) {
		return gioco.casa(n);
	}

	@Override
	int vince() {
		return gioco.vince;
	}

	@Override
	int parte(int n) {
		return n / 5;
	}

	@Override
	String punti(int side) {
		return String.valueOf(gioco.gol[side]);
	}

	@Override
	List<String> nomi() {
		return gara == null ? super.nomi() : List.of(gara.a().key(), gara.b().key());
	}

	@Override
	Quadro quadro(int n, long now) {
		if (now - nato < 20) {
			return quadro(n, Fare.NIENTE, now, 0, 0, 0, 0);
		}
		Component said = parola(now);
		if (said.getString().isEmpty() && gioco.secondi(now) <= 10 && gioco.tempo < 2) {
			parola(now, "secondi", gioco.secondi(now));
		}
		return quadro(n, gioco.palla == n ? Fare.CALCIA : gioco.palla >= 0 && parte(gioco.palla) == parte(n) ? Fare.CHIAMA : Fare.DIFENDI, now, 0, 0, 0, 0);
	}

	@Override
	void tasto(int n, Filo.Tasto key, long now) {
		double[] at = campo.campo(key.x(), key.z());
		if (key.mossa() == Filo.Mossa.PREME) {
			boolean mine = gioco.palla == n;
			gioco.passa(n, at[0], at[1], now);
			if (mine) {
				fa(n, Gesto.CALCIA);
			}
		} else if (key.mossa() == Filo.Mossa.SECONDO) {
			gioco.tira(n, at[0], at[1], now);
			fa(n, Gesto.CALCIA);
		}
	}

	@Override
	Abito abito(int n) {
		return parte(n) == 0 ? Abito.CALCIATORE_CASA : Abito.CALCIATORE_OSPITI;
	}
}
