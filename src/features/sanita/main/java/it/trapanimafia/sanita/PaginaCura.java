package it.trapanimafia.sanita;

import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.sanita.Cup.Impegnativa;
import it.trapanimafia.sanita.Cup.Prenotazione;
import it.trapanimafia.sanita.Donazione.Sosta;
import it.trapanimafia.sanita.Territorio.Punto;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/** The care near home, in the app of the health (phase 27 [OS-33…OS-38]): the doctor and who comes at night, the bookings, the tests and the blood one has given, the volunteers, somebody to talk to. The pages are pure; what the buttons do is not. */
final class PaginaCura {
	static final String[] PARTI = {"medico", "cup", "sangue", "vento", "lavoro", "aiuto", "serd", "decide"};
	private static final String APP = PaginaSalute.APP;

	private PaginaCura() {
	}

	private static Component t(String key, Object... args) {
		return Cure.t("app." + key, args);
	}

	// ------------------------------------------------------------------ the pages

	/** @param school whether the game is played at school: then nothing is said of addictions */
	static Pagina indice(boolean school) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).testo(t("testo"));
		for (String part : PARTI) {
			if (school && part.equals("serd")) {
				continue;
			}
			w.tasto(t("parte." + part), APP + ":cura/" + part);
		}
		return w.piccolo(t("nota")).pagina(APP + "/cura");
	}

	/** @param near the point of the out-of-hours doctors that is open, or null; {@code why} why nobody can come home now, empty when somebody can */
	static Pagina medico(Libretto l, boolean receives, Punto near, double km, String why, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("parte.medico"));
		if (l.medico().isEmpty()) {
			w.testo(t("medico.nessuno")).tasto(t("medico.vicino"), APP + ":cura/cerca");
		} else {
			w.dato(t("medico.tuo"), Component.literal(l.nomeMedico())).dato(t("medico.ore"), Component.literal(Territorio.orari(Territorio.di("medico").getAsJsonArray("ore"))));
			if (receives) {
				w.buono(t("medico.riceve"));
			} else {
				w.piccolo(t("medico.chiuso"));
			}
			w.tasto(t("medico.portami"), APP + ":cura/portami");
		}
		if (l.fino() >= day) {
			w.dato(t("medico.certificato"), t("medico.certificato.fino", l.fino() - day));
		}
		if (l.protetto(day)) {
			w.piccolo(t("medico.vaccinato"));
		}
		w.riga().dato(t("guardia"), near == null ? t("guardia.chiusa") : Component.literal(near.nome()));
		w.piccolo(t("guardia.orari"));
		if (near != null) {
			w.piccolo(t("guardia.km", String.format(java.util.Locale.ITALY, "%.1f", km))).tasto(t("guardia.portami"), APP + ":cura/guardia");
			if (why.isEmpty()) {
				w.tasto(t("guardia.chiama"), APP + ":cura/chiama");
			}
		}
		return w.pagina(APP + "/cura/medico");
	}

	static Pagina cup(Libretto l, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("parte.cup"));
		if (l.impegnative().isEmpty() && l.prenotazioni().isEmpty()) {
			w.testo(t("cup.niente"));
		}
		int k = 0;
		for (Prenotazione b : l.prenotazioni()) {
			Component where = b.privata() ? Component.translatable("trapani_mafia.cup.privato") : Component.literal(Presidio.di(b.presidio()).breve());
			w.dato(Component.translatable(Cup.servizio(b.servizio()).key()), t("cup.quando", Cure.fra(b.giorno(), day), Degenza.orologio(b.ora()))).piccolo(where).tasto(t("cup.disdici"), APP + ":cura/disdici" + k++);
		}
		if (!l.impegnative().isEmpty()) {
			w.riga();
		}
		for (Impegnativa letter : l.impegnative()) {
			if (letter.servizio().equals("analisi")) {
				w.dato(t("cup.analisi"), t("cup.analisi.come")).piccolo(t("cup.analisi.ore", Degenza.orologio(Territorio.di("analisi").getAsJsonArray("ore").get(0).getAsDouble()), Degenza.orologio(Territorio.di("analisi").getAsJsonArray("ore").get(1).getAsDouble())));
			} else {
				w.dato(Component.translatable(Cup.servizio(letter.servizio()).key()), Component.translatable(Cup.Classe.di(letter.classe()).key())).tasto(t("cup.prenota"), APP + ":cura/prenota/" + letter.servizio());
			}
		}
		if (!l.referti().isEmpty()) {
			w.riga();
			for (Libretto.Referto r : l.referti().subList(0, Math.min(5, l.referti().size()))) {
				boolean tests = r.servizio().equals("analisi");
				w.dato(tests ? t("cup.analisi") : Component.translatable(Cup.servizio(r.servizio()).key()), Cure.t("giorni_fa", Math.max(0, day - r.giorno()))).piccolo(Cure.t((tests ? "analisi.esito." : "visita.esito.") + r.esito()));
			}
		}
		return w.piccolo(t("cup.nota")).pagina(APP + "/cura/cup");
	}

	static Pagina sangue(Libretto l, long day, Sosta unit, long next) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("parte.sangue"));
		int n = l.donazioni().size();
		w.dato(t("sangue.volte"), Component.literal(Integer.toString(n)), 0xB8343A);
		long when = Donazione.quando(l.donazioni(), day);
		if (when <= day) {
			w.buono(t("sangue.puoi"));
		} else {
			w.dato(t("sangue.prossima"), Cure.fra(when, day));
		}
		w.testo(t("sangue.dove"));
		w.dato(t("sangue.unita"), Cure.fra(next, day));
		if (unit != null) {
			w.piccolo(Component.literal(unit.nome())).tasto(t("sangue.portami"), APP + ":cura/unita");
		}
		w.riga().dato(t("organi"), t("organi." + l.organi())).piccolo(t("organi.testo"));
		if (l.organi() != 1) {
			w.tasto(t("organi.si"), APP + ":cura/organi1");
		}
		if (l.organi() != 2) {
			w.tasto(t("organi.no"), APP + ":cura/organi2");
		}
		return w.pagina(APP + "/cura/sangue");
	}

	static Pagina vento(Libretto.Vento v, long box, long goal) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("parte.vento")).testo(t("vento.testo"));
		if (v.pronto()) {
			w.dato(t("vento.turni"), Component.literal(Integer.toString(v.turni()))).dato(t("vento.persone"), Component.literal(Integer.toString(v.persone())));
		} else {
			w.piccolo(t(v.iscritto() ? "vento.corso" : "vento.come"));
		}
		w.riga().dato(t("vento.cassa"), Component.literal(Money.format(box))).piccolo(t("vento.cassa.su", Money.format(goal)));
		return w.tasto(t("vento.portami"), APP + ":cura/sede").pagina(APP + "/cura/vento");
	}

	static Pagina serd(boolean open) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("parte.serd")).testo(t("serd.testo")).dato(t("serd.orari"), Component.literal(Serd.mattina())).dato(t("serd.orari.pomeriggio"), Component.literal(Serd.pomeriggi())).piccolo(t("serd.gruppo"));
		if (open) {
			w.buono(t("serd.aperto"));
		}
		return w.tasto(t("serd.portami"), APP + ":cura/serd_li").piccolo(t("serd.nota", Serd.sedi().getFirst().indirizzo(), Serd.visto())).pagina(APP + "/cura/serd");
	}

	/** Who is being hurt by somebody: the numbers that answer, true ones. */
	static Pagina aiuto() {
		return new Pagina.Penna().titolo(t("parte.aiuto")).testo(t("aiuto.testo")).dato(t("aiuto.1522"), Component.literal("1522")).piccolo(t("aiuto.1522.che")).dato(t("aiuto.114"), Component.literal("114")).piccolo(t("aiuto.114.che")).dato(t("aiuto.112"), Component.literal("112")).piccolo(t("aiuto.112.che"))
				.riga().testo(t("aiuto.segreto")).piccolo(t("aiuto.nota")).pagina(APP + "/cura/aiuto");
	}

	/** Who decides what (phase 27 [OS-44]): so that one knows whom to ask before one votes. */
	static Pagina decide() {
		return decide(false);
	}

	/** @param writes whether one can still write to the newspaper about it, this year */
	static Pagina decide(boolean writes) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("parte.decide")).testo(t("decide.testo"));
		for (String who : new String[] {"stato", "regione", "asp", "comune"}) {
			w.riga().dato(t("decide." + who), Component.empty()).piccolo(t("decide." + who + ".che"));
		}
		w.riga().testo(t("decide.quindi"));
		if (writes) {
			w.tasto(t("decide.scrivi"), APP + ":cura/scrivi");
		}
		return w.pagina(APP + "/cura/decide");
	}

	/** Who wants to work there (phase 27 [OS-39…OS-42]). @param missing for each trade what is still missing, nothing for those one can have; {@code why} why no shift can begin now, or null */
	static Pagina lavoro(Curriculum c, List<List<String>> missing, String why, boolean on, long rest) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("parte.lavoro"));
		Mestiere mine = Mestiere.di(c.mestiere());
		if (mine == null) {
			w.testo(t("lavoro.testo"));
		} else {
			w.dato(t("lavoro.sei"), Component.translatable(mine.key())).dato(t("lavoro.turni"), Component.literal(Integer.toString(c.turni(mine.id())))).dato(t("lavoro.voto"), Component.literal(c.voto() + "/100"));
			w.dato(t("lavoro.paga"), Component.literal(Money.format(mine.paga(c.voto()))));
			if (on) {
				w.tasto(t("lavoro.fine"), APP + ":cura/smette");
			} else if (why == null) {
				w.tasto(t("lavoro.inizia"), APP + ":cura/inizia");
			} else {
				w.piccolo(Carriere.t("no." + why, Math.max(1, rest)));
			}
		}
		// what is asked of everybody is said once
		for (String one : new String[] {"certificato", "patente"}) {
			if (missing.stream().anyMatch(o -> o.contains(one))) {
				w.avviso(Carriere.t("manca." + one));
			}
		}
		w.riga();
		for (int k = 0; k < Mestiere.tutti().size(); k++) {
			Mestiere m = Mestiere.tutti().get(k);
			List<String> need = missing.get(k);
			if (m == mine || need.contains("dopo")) {
				continue;
			}
			w.dato(Component.translatable(m.key()), c.turni(m.id()) > 0 ? t("lavoro.fatti", c.turni(m.id())) : Component.empty()).piccolo(Component.translatable(m.key() + ".che"));
			if (need.stream().allMatch(o -> o.equals("esame") || o.equals("lezioni"))) {
				w.tasto(t(need.contains("lezioni") ? m.volo() ? "lavoro.prova" : "lavoro.studia" : need.contains("esame") ? "lavoro.esame" : "lavoro.candidati"), APP + ":cura/mestiere/" + m.id());
			}
		}
		boolean later = false;
		for (int k = 0; k < Mestiere.tutti().size(); k++) {
			Mestiere m = Mestiere.tutti().get(k);
			if (missing.get(k).contains("dopo") && m != mine) {
				if (!later) {
					w.riga().testo(t("lavoro.dopo"));
					later = true;
				}
				w.piccolo(t("lavoro.poi", Component.translatable(m.key()), dopo(m)));
			}
		}
		return w.piccolo(t("lavoro.nota")).pagina(APP + "/cura/lavoro");
	}

	/** "Prima: 3 turni da infermiere o da soccorritore." */
	private static Component dopo(Mestiere m) {
		net.minecraft.network.chat.MutableComponent out = Component.empty();
		int n = 0;
		for (Mestiere from : Mestiere.tutti()) {
			Integer many = m.dopo().get(from.id());
			if (many != null) {
				out.append(n++ == 0 ? Component.empty() : t("lavoro.o")).append(t("lavoro.turni_da", many, Component.translatable(from.key() + ".da")));
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ for a player

	static Pagina pagina(ServerPlayer p, String where) {
		long day = Cure.giorno(p);
		double hour = Cure.ora(p);
		Libretto l = Cure.di(p);
		return switch (where) {
			case "cura/medico" -> {
				Punto near = Territorio.vicino(p.getX(), p.getZ(), day, hour);
				String why = GuardiaMedica.perche(p);
				yield medico(l, Territorio.medicoRiceve(day, hour), near, near == null ? 0 : near.km(p.getX(), p.getZ()), why == null ? "" : why, day);
			}
			case "cura/cup" -> cup(l, day);
			case "cura/sangue" -> sangue(l, day, Donazione.oggi(day), Donazione.prossima(day));
			case "cura/vento" -> vento(l.vento(), VentoAmico.cassa(p.level().getServer()), VentoAmico.meta());
			case "cura/serd" -> serd(Serd.aperto(day, hour));
			case "cura/lavoro" -> lavoro(Carriere.di(p), Mestiere.tutti().stream().map(m -> Carriere.manca(p, m)).toList(), Carriere.perche(p), Carriere.inTurno(p), Math.round(Carriere.di(p).riposo() - SaluteServer.ora(p)));
			case "cura/aiuto" -> aiuto();
			case "cura/decide" -> decide(InPiazza.puoScrivere(p));
			default -> indice(Telefonata.scuola());
		};
	}

	/** @return where one is after it, or null to stay */
	static String tasto(ServerPlayer p, String action) {
		String what = action.substring(5);
		if (List.of(PARTI).contains(what)) {
			return action;
		}
		if (what.startsWith("disdici")) {
			SportelloCup.disdici(p, what.charAt(7) - '0');
		} else if (what.startsWith("prenota/")) {
			Impegnativa letter = Cure.di(p).impegnativa(what.substring(8));
			if (letter != null) {
				SportelloCup.offre(p, letter);
			}
		} else if (what.startsWith("mestiere/")) {
			Mestiere m = Mestiere.di(what.substring(9));
			if (m != null) {
				Carriere.candida(p, m);
			}
		} else if (what.startsWith("organi")) {
			Cure.metti(p, Cure.di(p).conOrgani(what.charAt(6) - '0'));
		} else {
			altro(p, what);
		}
		return null;
	}

	private static void altro(ServerPlayer p, String what) {
		long day = Cure.giorno(p);
		switch (what) {
			case "chiama" -> GuardiaMedica.chiama(p);
			case "scrivi" -> InPiazza.scrive(p);
			case "inizia" -> Carriere.inizia(p);
			case "smette" -> {
				if (p.level() instanceof net.minecraft.server.level.ServerLevel city) {
					Carriere.smette(p, city);
				}
			}
			case "guardia" -> {
				Punto near = Territorio.vicino(p.getX(), p.getZ(), day, Cure.ora(p));
				if (near != null) {
					Pagine.portami(p, t("guardia"), near.porta()[0], near.porta()[1]);
				}
			}
			case "cerca" -> {
				Resident r = Paesani.nearest(Profession.MEDICO, p.getX(), p.getZ(), 14_000, o -> o.work().hasPlace() && Turni.ruolo(o.id()) == null);
				if (r != null) {
					Pagine.portami(p, t("medico.studio"), r.work().x(), r.work().z());
				}
			}
			case "portami" -> {
				Resident r = Cure.di(p).medico().isEmpty() ? null : Paesani.get(UUID.fromString(Cure.di(p).medico()));
				if (r != null && r.work().hasPlace()) {
					Pagine.portami(p, t("medico.studio"), r.work().x(), r.work().z());
				}
			}
			case "unita" -> {
				Sosta s = Donazione.oggi(day);
				if (s != null) {
					Pagine.portami(p, t("sangue.unita"), (int) s.x(), (int) s.z());
				}
			}
			case "sede" -> Pagine.portami(p, Component.literal(VentoAmico.nome()), VentoAmico.porta()[0], VentoAmico.porta()[1]);
			case "serd_li" -> Pagine.portami(p, t("parte.serd"), Serd.porta()[0], Serd.porta()[1]);
			default -> {
			}
		}
	}
}
