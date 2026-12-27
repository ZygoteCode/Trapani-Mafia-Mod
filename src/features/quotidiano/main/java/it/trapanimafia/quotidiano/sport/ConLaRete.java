package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.sport.Filo.Fare;
import it.trapanimafia.quotidiano.sport.Filo.Modo;
import it.trapanimafia.quotidiano.sport.Filo.Quadro;
import it.trapanimafia.quotidiano.sport.Rete.Atleta;
import it.trapanimafia.quotidiano.sport.Rete.Fatto;
import it.trapanimafia.quotidiano.sport.Rete.Regole;
import it.trapanimafia.quotidiano.sport.Rete.Tipo;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** What is played over a net on a real pitch (phase 32 [NC3-107, NC3-109]): {@link Rete}, with people in it. The longest rally of a court is remembered there. */
final class ConLaRete extends Incontro {
	private final Regole regole;
	private Rete gioco;
	private int scambio;
	private double ventoU, ventoV;

	ConLaRete(Campi.Voce voce, Campo campo) {
		super(voce, campo, voce.sport().posti);
		Tipo what = switch (voce.sport()) {
			case TENNIS -> Tipo.TENNIS;
			case PADEL -> Tipo.PADEL;
			default -> Tipo.VOLLEY;
		};
		regole = Regole.di(what, campo.mezzo(), campo.largo());
		gioco = new Rete(regole, 1, 0, 0);
	}

	@Override
	void avvia(ServerLevel city, long now) {
		// the wind of the day pushes the ball: from the north-west the maestrale, from the south-east the scirocco; nothing between walls of glass
		CityWeather.Wind w = CityWeather.of(giorno(city));
		double how = regole.tipo() == Tipo.PADEL ? 0 : w == CityWeather.Wind.MAESTRALE ? 0.55 : w == CityWeather.Wind.SCIROCCO ? 0.3 : 0.05, x = w == CityWeather.Wind.SCIROCCO ? -0.6 : 0.6,
				z = w == CityWeather.Wind.SCIROCCO ? -0.8 : 0.8;
		ventoU = how * (x * campo.ax() + z * campo.az());
		ventoV = how * (z * campo.ax() - x * campo.az());
		gioco = new Rete(regole, city.getRandom().nextLong(), ventoU, ventoV);
		for (Posto p : posti) {
			gioco.atleti.get(p.n).grado = grado(p.n);
			gioco.atleti.get(p.n).persona = p.p != null;
		}
		gioco.comincia(now);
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
		for (Posto p : posti) {
			Atleta a = gioco.atleti.get(p.n);
			if (a.gesto != null && a.da == now && p.p == null) {
				fa(p.n, gesto(a, now));
			}
		}
		for (Fatto f : gioco.fatti()) {
			succede(city, f, now);
		}
		String thing = regole.tipo() == Tipo.VOLLEY ? "palla_volley" : "palla_tennis";
		if (gioco.volo != null) {
			palla(city, 0, thing, Modo.VOLO, -1, campo.mondo(gioco.volo));
		} else {
			palla(city, 0, thing, Modo.IN_ALTO, corpo(gioco.batte), new Volo(campo.x(), campo.y(), campo.z(), 0, 0, 0, Volo.G, 0));
		}
	}

	/** The clip of a stroke: with the racket it is one or the other as the ball comes to the right or to the left. */
	private Gesto gesto(Atleta a, long now) {
		return switch (a.gesto) {
			case BAGHER -> Gesto.BAGHER;
			case PALLEGGIO -> Gesto.PALLEGGIO_ALTO;
			case SCHIACCIATA -> Gesto.SCHIACCIATA;
			case BATTUTA -> Gesto.BATTUTA;
			case VOLEE -> Gesto.VOLEE;
			case SMASH -> Gesto.SMASH;
			case DRITTO -> {
				double v = gioco.volo == null ? a.v + a.lato : gioco.volo.a(now + a.gesto.contatto)[2];
				yield (v - a.v) * a.lato >= -0.1 ? Gesto.DRITTO : Gesto.ROVESCIO;
			}
		};
	}

	private void succede(ServerLevel city, Fatto f, long now) {
		double[] at = gioco.volo == null ? new double[] {0, 1, 0} : gioco.volo.a(now);
		boolean ours = f.chi() >= 0 && f.chi() < posti.length && posti[f.chi()].p != null;
		switch (f.cosa()) {
			case TOCCO -> {
				suona(city, regole.tipo() == Tipo.VOLLEY ? QuotidianoSuoni.VOLLEY : regole.tipo() == Tipo.TENNIS ? QuotidianoSuoni.RACCHETTA : QuotidianoSuoni.PADEL, at[0], at[2], 0.9f, 0.9f + f.quanto() * 0.002f);
				scambio = gioco.scambio;
				if (ours) {
					parola(now, f.quanto() >= 85 ? "colpo.perfetto" : f.quanto() >= 60 ? "colpo.buono" : f.quanto() >= 32 ? "colpo.cosi" : "colpo.stecca");
				}
			}
			case RIMBALZO -> suona(city, QuotidianoSuoni.PALLA_TERRA, at[0], at[2], 0.35f, 1.7f);
			case SPONDA -> suona(city, QuotidianoSuoni.VETRO, at[0], at[2], 0.8f, 1);
			case RETE -> {
				suona(city, QuotidianoSuoni.RETE, 0, at[2], 0.8f, 1);
				parola(now, "in_rete");
			}
			case FUORI -> parola(now, "palla_fuori");
			case A_VUOTO -> {
				if (ours) {
					parola(now, "vuoto." + Math.clamp(f.quanto(), 1, 5));
				}
			}
			case FALLO -> parola(now, f.quanto() == 1 ? "seconda" : "fallo");
			case PUNTO -> {
				primato(f.quanto());
				if (f.quanto() >= 9) {
					suona(city, QuotidianoSuoni.APPLAUSI, 0, 0, 0.35f, 1.3f);
				}
			}
			case GIOCO -> parola(now, "gioco", f.quanto());
			default -> {
			}
		}
	}

	/** A long rally of who has one of us in it may be the longest of that court. */
	private void primato(int touches) {
		for (Posto p : posti) {
			if (p.p != null && touches >= 4) {
				Partite.primato(p.p, voce, "scambio", touches);
				return;
			}
		}
	}

	@Override
	double[] dove(int n, long now) {
		Atleta a = gioco.atleti.get(n);
		double jump = a.gesto == Rete.Gesto.SCHIACCIATA && now - a.da < 18 ? 0.75 * Math.sin(Math.PI * Math.clamp((now - a.da) / 17.0, 0, 1)) : 0, du = -a.lato, dv = 0;
		if (gioco.volo != null) {
			double[] p = gioco.volo.a(now);
			du = (p[0] - a.u) * 0.5 - a.lato * 2;
			dv = (p[2] - a.v) * 0.6;
		}
		return mondo(a.u, a.v, jump, du, dv);
	}

	@Override
	double[] casa(int n) {
		int side = n < regole.uomini() ? -1 : 1, k = n % regole.uomini();
		return new double[] {side * regole.mezzo() * (k == 0 ? 0.5 : 0.7), regole.uomini() == 1 ? 0 : (k == 0 ? -1 : 1) * side * regole.largo() * 0.5};
	}

	@Override
	int vince() {
		return gioco.vince;
	}

	@Override
	int parte(int n) {
		return n < regole.uomini() ? 0 : 1;
	}

	@Override
	String punti(int side) {
		return regole.giochi() == 0 ? gioco.chiama(side) : gioco.giochi[side] + " · " + gioco.chiama(side);
	}

	@Override
	Quadro quadro(int n, long now) {
		Atleta a = gioco.atleti.get(n);
		float wide = (float) (4 * Tempismo.largo());
		if (gioco.devoBattere(n, now)) {
			return quadro(n, Fare.LANCIA, now, a.u, a.v, 0, wide);
		}
		if (gioco.lanciata() >= 0 && gioco.batte == n && !a.occupato(now)) {
			return quadro(n, Fare.COLPISCI, now, a.u, a.v, gioco.lanciata() + Rete.BATTI - Rete.Gesto.BATTUTA.contatto, wide);
		}
		Object[] meet = gioco.tocca(n) ? gioco.appuntamento(a, now) : null;
		if (meet == null) {
			return quadro(n, Fare.DIFENDI, now, a.lato * regole.mezzo() * 0.6, 0, 0, 0);
		}
		return quadro(n, Fare.COLPISCI, now, (Double) meet[2], (Double) meet[3], Math.round((Double) meet[1]) - ((Rete.Gesto) meet[0]).contatto, wide);
	}

	@Override
	void tasto(int n, Filo.Tasto key, long now) {
		if (key.mossa() == Filo.Mossa.LASCIA) {
			return;
		}
		double[] at = campo.campo(key.x(), key.z());
		gioco.colpisce(n, at[0], at[1], key.mossa() == Filo.Mossa.SECONDO, now);
		Atleta a = gioco.atleti.get(n);
		if (a.gesto != null && a.da == now) {
			fa(n, gesto(a, now));
		}
	}

	@Override
	Abito abito(int n) {
		return switch (voce.sport()) {
			case BEACH -> posti[n].e != null && posti[n].e.resident() != null && posti[n].e.resident().identity().female() ? Abito.MARE_DONNA : Abito.MARE_UOMO;
			case VOLLEY -> parte(n) == 0 ? Abito.CANOTTA_ROSSA : Abito.CANOTTA_BIANCA;
			default -> Abito.TENNISTA;
		};
	}

	@Override
	Accessorio inMano(int n) {
		return switch (voce.sport()) {
			case TENNIS -> Accessorio.RACCHETTA_TENNIS;
			case PADEL -> Accessorio.RACCHETTA_PADEL;
			default -> null;
		};
	}

	@Override
	void dopo(ServerPlayer p, boolean won) {
		if (voce.sport() == Sport.BEACH && p.level().dimension() == TrapaniWorld.LEVEL && won) {
			parola(p.level().getGameTime(), "tuffo");
		}
	}
}
