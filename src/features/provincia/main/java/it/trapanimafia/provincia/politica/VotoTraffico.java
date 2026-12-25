package it.trapanimafia.provincia.politica;

import it.trapanimafia.civic.PianoComune;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.world.gen.CityHash;

/**
 * The council of Trapani that votes on the traffic plan (phase 19 [UL-46]), since there are elections: the councillors of the lists of the last vote. Who is with the mayor is readier to say yes, all the more when the mayor brings the plan; the
 * others look at what the town says of it, and at who asks.
 */
final class VotoTraffico {
	private VotoTraffico() {
	}

	static void register() {
		PianoComune.consiglio = (server, plan, wanted, by) -> {
			Comuni.Profilo c = Comuni.of("trapani");
			StatoProvincia.Paese p = ProvinciaServer.today(server).paesi.get(c.id());
			if (p == null || p.commissariato) {
				return null;
			}
			Amministrazione a = Amministrazione.di(c, p);
			boolean mayor = p.giocatore != null && p.giocatore.nome.equals(by);
			return vota(a, plan, wanted, mayor);
		};
	}

	/** How ready to say yes a councillor is, when so many of all would want the plan. Pure. */
	static double pronto(double wanted, boolean with, boolean mayor) {
		return Math.clamp(with ? wanted + (mayor ? 0.34 : 0.14) : wanted - (mayor ? 0.26 : 0.14), 0.04, 0.97);
	}

	/** The vote, one councillor after the other; the same plan before the same council always has the same. Pure. */
	static PianoComune.Voto vota(Amministrazione a, int plan, int wanted, boolean mayor) {
		int with = 0, yesWith = 0, others = 0, yesOthers = 0, seats = a.consiglio().size();
		double f = wanted / (double) Math.max(1, seats);
		// how many say yes on each side is what one would expect of them; who they are does not matter here, a throw moves it by one at most
		for (Amministrazione.Consigliere k : a.consiglio()) {
			if (k.lista() == a.listaSindaco()) {
				with++;
			} else {
				others++;
			}
		}
		long h = CityHash.mix(plan * 31L + wanted * 7L + seats + a.sindaco().intero().hashCode());
		yesWith = Math.clamp(Math.round(with * pronto(f, true, mayor)) + (int) Math.floorMod(h, 3L) - 1, 0, with);
		yesOthers = Math.clamp(Math.round(others * pronto(f, false, mayor)) + (int) Math.floorMod(h >> 7, 3L) - 1, 0, others);
		return new PianoComune.Voto(yesWith + yesOthers, with, yesWith, others, yesOthers, a.sindaco().intero());
	}
}
