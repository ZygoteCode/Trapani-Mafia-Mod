package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What a player has of papers, and which things are written down as theirs (phase 29 [AR-4, AR-17, AR-32]). It is kept with the player and not in a thing one could copy: the cards in the pockets only show it. Pure.
 *
 * @param divieto until which day no licence is given to them, after one has been taken back; 0 when nobody has forbidden anything
 */
public record Documenti(Map<Documento, Carta> carte, List<Detenuta> armi, long divieto) {
	/** Within how many days a thing one has come into has to be declared at the Carabinieri or at the Questura. */
	public static final int DENUNCIA = 3;
	private static final long SEMPRE = Long.MAX_VALUE;

	/** One paper: its number, from which day, until which day it is good (that one no longer), until which day it is suspended. */
	public record Carta(int numero, long dal, long al, long sospesa) {
		static final Codec<Carta> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("n").forGetter(Carta::numero), Codec.LONG.fieldOf("dal").forGetter(Carta::dal), Codec.LONG.fieldOf("al").forGetter(Carta::al),
				Codec.LONG.optionalFieldOf("sospesa", 0L).forGetter(Carta::sospesa)).apply(i, Carta::new));

		public boolean perSempre() {
			return al == SEMPRE;
		}
	}

	/** One thing that is theirs: its number, which it is, since when, on which day it was declared (-1 not yet), from whom. */
	public record Detenuta(int matricola, String arma, long presa, long denunciata, String da) {
		static final Codec<Detenuta> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("matricola").forGetter(Detenuta::matricola), Codec.STRING.fieldOf("arma").forGetter(Detenuta::arma), Codec.LONG.fieldOf("presa").forGetter(Detenuta::presa),
				Codec.LONG.optionalFieldOf("denunciata", -1L).forGetter(Detenuta::denunciata), Codec.STRING.optionalFieldOf("da", "").forGetter(Detenuta::da)).apply(i, Detenuta::new));

		public boolean inRegola() {
			return denunciata >= 0;
		}

		/** How many days are left to declare it: 3 on the first, 0 on the last, less than nothing when it is late. */
		public long resta(long day) {
			return presa + DENUNCIA - day;
		}
	}

	/** How a paper stands. */
	public enum Stato {
		MANCA, VALIDO, SCADUTO, SOSPESO;

		public String key() {
			return "trapani_mafia.armi.stato." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final Documenti NIENTE = new Documenti(Map.of(), List.of(), 0);
	public static final Codec<Documenti> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING.xmap(Documento::di, Documento::id), Carta.CODEC).optionalFieldOf("carte", Map.of()).forGetter(Documenti::carte),
			Detenuta.CODEC.listOf().optionalFieldOf("armi", List.of()).forGetter(Documenti::armi), Codec.LONG.optionalFieldOf("divieto", 0L).forGetter(Documenti::divieto)).apply(i, Documenti::new));

	public Documenti {
		carte = Map.copyOf(carte);
		armi = List.copyOf(armi);
	}

	public Carta carta(Documento d) {
		return carte.get(d);
	}

	public Stato stato(Documento d, long day) {
		Carta c = carte.get(d);
		return c == null ? Stato.MANCA : day < c.sospesa ? Stato.SOSPESO : day >= c.al ? Stato.SCADUTO : Stato.VALIDO;
	}

	public boolean ha(Documento d, long day) {
		return stato(d, day) == Stato.VALIDO;
	}

	/** How many days a paper is still good for; 0 when it is not, {@link Long#MAX_VALUE} when it never runs out. */
	public long resta(Documento d, long day) {
		return !ha(d, day) ? 0 : carte.get(d).perSempre() ? SEMPRE : carte.get(d).al - day;
	}

	private Documenti con(Documento d, Carta c) {
		Map<Documento, Carta> all = new EnumMap<>(Documento.class);
		all.putAll(carte);
		if (c == null) {
			all.remove(d);
		} else {
			all.put(d, c);
		}
		return new Documenti(all, armi, divieto);
	}

	/** A paper given on a day, for as long as it lasts; one that is renewed before it has run out goes on from where the old one ends. */
	public Documenti rilascia(Documento d, long day) {
		Carta old = carte.get(d);
		long until = d == Documento.TESSERINO ? fineStagione(day) : d.giorni == 0 ? SEMPRE : (old != null && old.al > day && !old.perSempre() && old.al - day <= d.giorni / 5 ? old.al : day) + d.giorni;
		return con(d, new Carta(numero(d, day), day, until, 0));
	}

	/** The number on a card: made up, always the same for the same paper on the same day. */
	static int numero(Documento d, long day) {
		return (int) Math.floorMod((day * 7919 + d.ordinal() * 104_729L) * 2_654_435_761L >>> 7, 900_000L) + 100_000;
	}

	/** The first day after the season: the hunting is over with January, that is the first day of the cycle. */
	public static long fineStagione(long day) {
		int cycle = it.trapanimafia.core.CityCalendar.cycleDay(day);
		return day + Math.floorMod(1 - cycle - 1, it.trapanimafia.core.CityCalendar.CYCLE) + 1;
	}

	/** It has been used, or taken back. */
	public Documenti senza(Documento d) {
		return con(d, null);
	}

	/** The two licences are suspended until a day. */
	public Documenti sospendi(long until) {
		Documenti out = this;
		for (Documento d : Documento.values()) {
			Carta c = carte.get(d);
			if (d.licenza() && c != null) {
				out = out.con(d, new Carta(c.numero, c.dal, c.al, Math.max(c.sospesa, until)));
			}
		}
		return out;
	}

	/** The two licences are taken back, with the card of the season; none is given before a day. */
	public Documenti revoca(long until) {
		return new Documenti(senza(Documento.PORTO_CACCIA).senza(Documento.PORTO_SPORTIVO).senza(Documento.TESSERINO).senza(Documento.NULLA_OSTA).senza(Documento.TRASPORTO).carte, armi, Math.max(divieto, until));
	}

	// ------------------------------------------------------------------ what is written down as theirs

	public Detenuta arma(int number) {
		return armi.stream().filter(a -> a.matricola == number).findFirst().orElse(null);
	}

	public Documenti prende(int number, String what, long day, String from) {
		List<Detenuta> all = new ArrayList<>(armi);
		all.removeIf(a -> a.matricola == number);
		all.add(new Detenuta(number, what, day, -1, from));
		return new Documenti(carte, all, divieto);
	}

	public Documenti lascia(int number) {
		return new Documenti(carte, armi.stream().filter(a -> a.matricola != number).toList(), divieto);
	}

	/** Everything that has not been declared yet is declared on a day. */
	public Documenti denuncia(long day) {
		return new Documenti(carte, armi.stream().map(a -> a.inRegola() ? a : new Detenuta(a.matricola, a.arma, a.presa, day, a.da)).toList(), divieto);
	}

	public List<Detenuta> daDenunciare() {
		return armi.stream().filter(a -> !a.inRegola()).toList();
	}

	/** Whether something should have been declared and has not. */
	public boolean inRitardo(long day) {
		return daDenunciare().stream().anyMatch(a -> a.resta(day) < 0);
	}
}
