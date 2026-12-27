package it.trapanimafia.armi;

import it.trapanimafia.armi.Associazioni.Esito;
import it.trapanimafia.armi.Associazioni.Quale;
import it.trapanimafia.armi.Domande.Domanda;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/** The sheets of the two associations (phase 29 [AR-42]): the leaflet with what one may do, the evening of the questions, the count, the table before the town hall. Pure. */
final class PaginaSedi {
	private PaginaSedi() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(Associazioni.K + key, args);
	}

	private static Component n(int n) {
		return Component.literal(String.valueOf(n));
	}

	/**
	 * The leaflet of one of them.
	 *
	 * @param counting whether somebody is out counting now; {@code outside} whether they are in the open country, where one may begin
	 */
	static Pagina sede(Quale which, Socio s, int reports, long day, double hour, boolean counting, boolean outside) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(which.nome())).testo(t(which.id() + ".chi")).dato(t("iscritti"), n(Associazioni.soci(which, day)));
		boolean mine = s.di(which, day);
		if (mine) {
			w.buono(t("socio", Agenda.data(s.fino() - 1)));
		} else if (s.di(which.altra(), day)) {
			w.piccolo(t("altra", which.altra().nome()));
		}
		if (which == Quale.ALBA) {
			if (mine) {
				if (Associazioni.rilascio(day) && hour < 11) {
					w.tasto(t("rilascio.vai"), "sede:rilascio");
				} else {
					w.dato(t("rilascio"), Agenda.data(Associazioni.prossimoRilascio(day + (hour >= 11 ? 1 : 0))));
				}
				if (s.serata() < day - 6) {
					w.tasto(t("serata.inizia"), "sede:serata");
				} else {
					w.piccolo(t("serata.fatta"));
				}
			}
			w.dato(t("rilasci"), n(s.rilasci())).dato(t("serate"), n(s.serate()));
		} else {
			if (counting) {
				w.avviso(t("conta.in_corso")).tasto(t("conta.basta"), "sede:basta");
			} else if (mine) {
				if (s.giro() == day) {
					w.piccolo(t("conta.fatta"));
				} else if (outside && Associazioni.conta(hour)) {
					w.tasto(t("conta.inizia"), "sede:conta");
				} else {
					w.piccolo(t("conta.dove"));
				}
			}
			w.dato(t("censimenti"), n(s.censimenti())).dato(t("specie"), n(s.specie())).dato(t("segnalazioni"), n(reports));
			if (mine) {
				w.piccolo(t("segnala"));
			}
		}
		w.dato(t("tavolo"), Associazioni.tavolo(day) && hour < 19 ? t("tavolo.oggi") : Agenda.data(Associazioni.prossimo(day + 1))).tasto(t("tavolo.dove"), "sede:tavolo");
		if (mine) {
			w.tasto(t("lascia"), "sede:lascia");
		} else {
			w.tasto(t("iscrivi", Money.format(Associazioni.quota())), "sede:iscrivi/" + which.id());
		}
		return w.piccolo(t("nota")).pagina("sede");
	}

	/** One of the questions of the evening. */
	static Pagina domanda(Domanda q, int k, int many, int right) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("serata")).piccolo(t("serata.conto", k + 1, many, right)).testo(q.testo());
		for (int i = 0; i < q.risposte().size(); i++) {
			w.tasto(q.risposte().get(i), "sede:risposta/" + i);
		}
		return w.pagina("sede");
	}

	/** What one has counted: species by species, or that there was nothing, which is a number too. */
	static Pagina censimento(Map<String, Integer> found, List<int[]> stops) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("conta.foglio")).piccolo(t("conta.soste", stops.size()));
		if (found.isEmpty()) {
			w.testo(t("conta.zero"));
		}
		found.forEach((id, many) -> w.dato(Component.translatable("trapani_mafia.armi.fauna." + id), n(many)));
		return w.dato(t("conta.specie"), n(found.size())).dato(t("conta.capi"), n(found.values().stream().mapToInt(m -> m).sum())).piccolo(t("conta.nota")).tasto(t("conta.consegna"), "sede:consegna").pagina("sede");
	}

	// ------------------------------------------------------------------ the table

	private static Component v(String topic, String key) {
		return Component.translatable(Associazioni.T + topic + "." + key);
	}

	/** What is on the table: the two voices, what the folder says, three things one may propose. */
	static Pagina tavolo(String topic, int[] order, boolean said) {
		Pagina.Penna w = new Pagina.Penna().titolo(v(topic, "titolo")).dato(Component.literal(Quale.ALBA.nome()), Component.empty()).testo(v(topic, "alba.0")).dato(Component.literal(Quale.ZAMPA.nome()), Component.empty()).testo(v(topic, "zampa.0"));
		w.riga().piccolo(v(topic, "fascicolo"));
		if (said) {
			return w.piccolo(Component.translatable(Associazioni.T + "detto")).pagina("tavolo_armi");
		}
		w.avviso(Component.translatable(Associazioni.T + "chiede"));
		for (int k : order) {
			w.tasto(v(topic, "proposta." + k), "tavolo_armi:propone/" + k);
		}
		return w.pagina("tavolo_armi");
	}

	static Pagina verbale(String topic, int proposal) {
		Esito how = Associazioni.esito(proposal);
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(Associazioni.T + "verbale")).testo(v(topic, "proposta." + proposal));
		if (how == Esito.FIRMA) {
			w.buono(v(topic, "firma")).dato(Component.literal(Quale.ALBA.nome()), Component.translatable(Associazioni.T + "firma")).dato(Component.literal(Quale.ZAMPA.nome()), Component.translatable(Associazioni.T + "firma"));
		} else {
			Quale no = how == Esito.ALBA_NO ? Quale.ALBA : Quale.ZAMPA;
			w.avviso(Component.translatable(Associazioni.T + "non_firma." + no.id())).dato(Component.literal(no.nome()), Component.translatable(Associazioni.T + "non_firma")).dato(Component.literal(no.altra().nome()), Component.translatable(Associazioni.T + "firma"));
		}
		return w.piccolo(Component.translatable(Associazioni.T + (how == Esito.FIRMA ? "nota.firma" : "nota.rinvio"))).pagina("tavolo_armi");
	}
}
