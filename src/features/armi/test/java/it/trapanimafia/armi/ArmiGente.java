package it.trapanimafia.armi;

import it.trapanimafia.forze.CerimoniaGente.Uno;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.city.Telaio;

import java.util.ArrayList;
import java.util.List;

/** Who is about the places of the licences, for the pictures without the game: TRAPANI_CERIMONIA="sezione", "corso_tiro" or "licenze" in GenteAnteprimaTest. */
public final class ArmiGente {
	/** Those of them who sit. */
	public static final java.util.Set<Uno> SEDUTI = new java.util.HashSet<>();

	private ArmiGente() {
	}

	/** {@code what} may be more than one of them, with a semicolon between. */
	public static List<Uno> di(String asked, long day, double hour) {
		List<Uno> out = new ArrayList<>();
		for (String what : asked.split(";")) {
			uno(what, day, hour, out);
		}
		return out;
	}

	private static void uno(String what, long day, double hour, List<Uno> out) {
		if (what.equals("sezione") || what.equals("corso_tiro")) {
			Telaio t = Sezione.telaio();
			for (Sezione.Posto p : Sezione.gente(day, hour, what.equals("corso_tiro"))) {
				boolean chair = !p.parte().equals("segreteria") && !p.parte().equals("direttore") && !p.parte().startsWith("linea/") && !p.parte().equals("pubblico/3") && !p.parte().equals("pubblico/4");
				Uno one = new Uno(t.x(p.u(), p.v()) + 0.5, Sezione.livello() + (chair ? 0.2 : 0), t.z(p.u(), p.v()) + 0.5, t.yaw(p.turno()), p.abito(), p.testa(), p.mano(), null, chair ? null : p.gesto(), p.da(), p.a(), false);
				out.add(one);
				if (chair) {
					SEDUTI.add(one);
				}
			}
		}
		if (what.equals("circolo")) {
			Telaio t = Ventobasso.telaio();
			for (Ventobasso.Posto p : Ventobasso.gente(day, hour)) {
				boolean chair = p.parte().startsWith("tavola/");
				Uno one = new Uno(t.px(p.u(), p.v()), Ventobasso.livello() + (chair ? 0.2 : 0), t.pz(p.u(), p.v()), t.yaw(p.turno()), p.abito(), p.testa(), p.mano(), null, chair ? null : p.gesto(), p.da(), p.a(), false);
				out.add(one);
				if (chair) {
					SEDUTI.add(one);
				}
			}
		}
		if (what.equals("armeria")) {
			var l = it.trapanimafia.world.CityRepository.get();
			for (var o : it.trapanimafia.world.gen.OurPlaces.all(l.data(), l.index())) {
				if (o.trade() == it.trapanimafia.world.gen.interior.Trade.ARMERIA) {
					var s = it.trapanimafia.world.signals.Premises.at(o.doorX(), o.doorZ(), Runnable::run).posts().getFirst();
					out.add(new Uno(s.x() + 0.5, s.y(), s.z() + 0.5, s.yaw(), Abito.ARMIERE, null, null, null, Gesto.TAMBURELLA, 48, 64, false));
					out.add(new Uno(s.x() + 0.5 + 3 * s.dx() + s.dz(), s.y(), s.z() + 0.5 + 3 * s.dz() + s.dx(), s.yaw() + 180, null, null, Accessorio.FASCICOLO, null, null, 26, 44, false));
				}
			}
		}
		if (what.equals("licenze")) {
			var at = Licenze.posto();
			out.add(new Uno(at.x() + 0.5, at.y(), at.z() + 0.5, at.yaw(), null, null, Accessorio.TIMBRO, null, null, 40, 60, false));
			out.add(new Uno(at.x() + 0.5, at.y(), at.z() + 3.5, 180, null, null, Accessorio.FASCICOLO, null, null, 26, 44, false));
			out.add(new Uno(at.x() - 1.5, at.y(), at.z() + 5.4, 210, null, null, Accessorio.GIORNALE, null, Gesto.LEGGE, 60, 74, false));
			out.add(new Uno(at.x() + 3.5, at.y(), at.z() + 2.5, 0, Abito.POLIZIA, Accessorio.BERRETTO_POLIZIA, null, null, Gesto.BRACCIA_CONSERTE, 30, 50, false));
		}
	}
}
