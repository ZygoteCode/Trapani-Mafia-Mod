package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import it.trapanimafia.armi.ChiPuoPortare.Perche;
import it.trapanimafia.justice.CrimeKind;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the law has to say of what one does in the country (phase 29 [AR-28, AR-29]): the table is {@code armi/vigilanza.json}. Some of it is a crime and goes to a judge, some of it is a ticket; the licences sleep for a while, now and then the thing
 * stays in the store. Pure.
 */
final class Reati {
	/** One thing that is wrong: the charge, or null when a ticket is enough; how much, for how many days the licences sleep, whether the thing is taken. */
	record Violazione(String id, CrimeKind reato, long multa, int dorme, boolean sequestro) {
		boolean penale() {
			return reato != null;
		}

		String key() {
			return "trapani_mafia.armi.violazione." + id;
		}
	}

	/** What there is to know of a shot. {@code preda} what it has met, or null. */
	record Colpo(Perche carte, Zone.Che dove, boolean versoCase, boolean veicolo, Calendario.Perche giornata, boolean ora, boolean segnata, Fauna.Stato preda, Carniere.Esito esito) {
	}

	/** What a warden sees of somebody: {@code fuori} a gun out of its case, {@code arma} one at all. */
	record Quadro(boolean licenza, boolean tesserino, boolean assicurazione, boolean segnata, Zone.Che dove, Calendario.Perche giornata, boolean ora, boolean arma, boolean fuori, int fagotti, int richiami) {
	}

	/** A line of a check: what was looked at, and the end of the key of what is wrong with it, or nothing. */
	record Voce(String cosa, String male) {
		boolean bene() {
			return male.isEmpty();
		}
	}

	private static final Map<String, Violazione> TUTTE = new LinkedHashMap<>();

	static {
		Dati.leggi("vigilanza").getAsJsonObject("violazioni").entrySet().forEach(e -> {
			JsonObject o = e.getValue().getAsJsonObject();
			CrimeKind kind = o.has("reato") ? CrimeKind.byId(o.get("reato").getAsString()) : null;
			if (o.has("reato") && kind == null) {
				throw new IllegalStateException(e.getKey() + ": " + o.get("reato"));
			}
			TUTTE.put(e.getKey(), new Violazione(e.getKey(), kind, o.get("multa").getAsLong(), o.has("dorme") ? o.get("dorme").getAsInt() : 0, o.has("sequestro") && o.get("sequestro").getAsBoolean()));
		});
	}

	private Reati() {
	}

	static Violazione di(String id) {
		Violazione v = TUTTE.get(id);
		if (v == null) {
			throw new IllegalArgumentException(id);
		}
		return v;
	}

	static Collection<Violazione> tutte() {
		return List.copyOf(TUTTE.values());
	}

	/** Which of them the papers say, or null. */
	private static String carte(Perche why) {
		return switch (why) {
			case SENZA_LICENZA, LICENZA_SCADUTA, LICENZA_SOSPESA, NON_TUA, NON_QUI, DI_SERVIZIO -> "senza_licenza";
			case SENZA_TESSERINO -> "senza_tesserino";
			case SENZA_ASSICURAZIONE -> "senza_assicurazione";
			default -> null;
		};
	}

	private static String dove(Zone.Che where) {
		return switch (where) {
			case RISERVA -> "riserva";
			case ABITATO -> "abitato";
			case CASE -> "case";
			case STRADE -> "strade";
			case AMBITO -> "ambito";
			default -> null;
		};
	}

	private static String giornata(Calendario.Perche day) {
		return switch (day) {
			case STAGIONE -> "stagione";
			case SOSPESA -> "sospesa";
			case GIORNO -> "giorno";
			default -> null;
		};
	}

	/** Everything that is wrong with a shot; nothing when it was in order. */
	static Set<String> sparo(Colpo c) {
		Set<String> out = new LinkedHashSet<>();
		out.add(carte(c.carte));
		out.add(dove(c.dove));
		if (c.versoCase && c.dove != Zone.Che.ABITATO && c.dove != Zone.Che.CASE) {
			out.add("verso_case");
		}
		out.add(c.veicolo ? "veicolo" : null);
		String day = giornata(c.giornata);
		out.add(day != null ? day : !c.ora ? "orario" : !c.segnata ? "segno" : null);
		if (c.preda == Fauna.Stato.TUTELATA) {
			out.add("tutelata");
		} else if (c.preda != null) {
			out.add(c.esito == Carniere.Esito.SQUADRA ? "squadra" : c.esito == Carniere.Esito.TROPPI ? "carniere" : c.esito == Carniere.Esito.SPECIE && day == null && c.ora ? "specie" : null);
		}
		out.remove(null);
		return out;
	}

	/** What a warden looks at, in the order they do; with the gun in its case there is not much to look at. */
	static List<Voce> esamina(Quadro q) {
		List<Voce> out = new ArrayList<>();
		if (q.arma) {
			out.add(new Voce("licenza", q.licenza ? "" : "senza_licenza"));
		}
		if (q.fuori) {
			out.add(new Voce("tesserino", q.tesserino ? "" : "senza_tesserino"));
			out.add(new Voce("assicurazione", q.assicurazione ? "" : "senza_assicurazione"));
			String day = giornata(q.giornata), where = dove(q.dove);
			out.add(new Voce("giornata", day != null ? day : !q.ora ? "orario" : ""));
			if (day == null && q.ora && q.tesserino) {
				out.add(new Voce("crocetta", q.segnata ? "" : "segno"));
			}
			out.add(new Voce("posto", where == null ? "" : where));
		} else if (q.arma) {
			out.add(new Voce("custodia", ""));
		}
		out.add(new Voce("carniere", q.fagotti > 0 ? "fagotto" : ""));
		if (q.richiami > 0) {
			out.add(new Voce("tasche", "richiamo"));
		}
		return out;
	}

	/** What is written in the end, when much is wrong: the two gravest charges and one ticket. Nobody is buried in paper. */
	static List<Violazione> principali(Collection<String> all) {
		List<Violazione> of = new ArrayList<>(new LinkedHashSet<>(all).stream().map(Reati::di).toList());
		of.sort(Comparator.comparingInt((Violazione v) -> v.reato == null ? 0 : -v.reato.severity()).thenComparingLong(v -> -v.multa).thenComparing(Violazione::id));
		List<Violazione> out = new ArrayList<>();
		int crimes = 0, tickets = 0;
		for (Violazione v : of) {
			if (v.penale() ? crimes++ < 2 : tickets++ < 1) {
				out.add(v);
			}
		}
		return out;
	}
}
