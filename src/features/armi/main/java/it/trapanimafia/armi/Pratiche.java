package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What a player has going on at the offices (phase 29 [AR-8, AR-10]): the seat booked for the exam and how the last one went, the papers asked for at the Questura, which stay there while the Carabinieri ask around, and what became of them.
 * It is kept with the player. Pure.
 *
 * @param prenotato the day of the exam that has been paid for, or -1
 * @param bocciato  the last day one did not pass, or -1
 * @param prove     how many times one has sat
 */
public record Pratiche(long prenotato, long bocciato, int prove, List<Pratica> aperte) {
	/** Where a paper asked for is. */
	public enum Stato {
		/** The Carabinieri ask who one is. */
		ACCERTAMENTI,
		/** Signed: it waits at the window. */
		PRONTA,
		/** The Questore has said no. */
		RESPINTA,
		/** The Prefetto looks at it again. */
		RICORSO,
		/** The Prefetto has said no too. */
		CHIUSA;

		public String key() {
			return "trapani_mafia.armi.pratica.stato." + name().toLowerCase(Locale.ROOT);
		}
	}

	/** Why it was refused. */
	public enum Motivo {
		NESSUNO, DIVIETO, CONDANNA, VIOLENZA, PENDENZE;

		public String key() {
			return "trapani_mafia.armi.pratica.motivo." + name().toLowerCase(Locale.ROOT);
		}
	}

	/** What the office finds about who asks: the offences one has been convicted of and those still to be judged, each with its day and how grave it is. */
	public record Fedina(List<Reato> condanne, List<Reato> pendenti) {
		public static final Fedina PULITA = new Fedina(List.of(), List.of());

		public record Reato(String tipo, int gravita, long giorno) {
			boolean violento() {
				return tipo.equals("aggressione") || tipo.equals("resistenza") || tipo.equals("omicidio") || tipo.equals("estorsione");
			}
		}
	}

	/** A paper asked for: which, on which day, when there will be an answer. */
	public record Pratica(Documento cosa, long aperta, long pronta, Stato stato, Motivo motivo) {
		static final Codec<Pratica> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Documento::di, Documento::id).fieldOf("cosa").forGetter(Pratica::cosa), Codec.LONG.fieldOf("aperta").forGetter(Pratica::aperta),
				Codec.LONG.fieldOf("pronta").forGetter(Pratica::pronta), Codec.STRING.xmap(s -> Stato.valueOf(s.toUpperCase(Locale.ROOT)), s -> s.name().toLowerCase(Locale.ROOT)).fieldOf("stato").forGetter(Pratica::stato),
				Codec.STRING.xmap(s -> Motivo.valueOf(s.toUpperCase(Locale.ROOT)), s -> s.name().toLowerCase(Locale.ROOT)).optionalFieldOf("motivo", Motivo.NESSUNO).forGetter(Pratica::motivo)).apply(i, Pratica::new));

		Pratica ora(Stato now, Motivo why, long until) {
			return new Pratica(cosa, aperta, until, now, why);
		}

		/** Whether somebody still has to do something about it. */
		public boolean viva() {
			return stato != Stato.CHIUSA;
		}
	}

	public static final Pratiche NIENTE = new Pratiche(-1, -1, 0, List.of());
	public static final Codec<Pratiche> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("prenotato", -1L).forGetter(Pratiche::prenotato), Codec.LONG.optionalFieldOf("bocciato", -1L).forGetter(Pratiche::bocciato),
			Codec.INT.optionalFieldOf("prove", 0).forGetter(Pratiche::prove), Pratica.CODEC.listOf().optionalFieldOf("aperte", List.of()).forGetter(Pratiche::aperte)).apply(i, Pratiche::new));
	/** How long a grave conviction counts, and a violent one: five cycles and two. */
	static final int GRAVE = 140, VIOLENTA = 56;

	public Pratiche {
		aperte = List.copyOf(aperte);
	}

	// ------------------------------------------------------------------ the exam

	/** The first morning of an exam from a day on, that included. */
	static long seduta(long from) {
		int a = (int) Dati.numero("esame.giorno_a"), b = (int) Dati.numero("esame.giorno_b");
		for (long day = from; ; day++) {
			int week = it.trapanimafia.core.CityCalendar.weekday(day);
			if ((week == a || week == b) && !it.trapanimafia.core.CityCalendar.holiday(day)) {
				return day;
			}
		}
	}

	/** From which day one may sit again. */
	long riprova() {
		return bocciato < 0 ? 0 : bocciato + (long) Dati.numero("esame.riprova");
	}

	Pratiche prenota(long day) {
		return new Pratiche(day, bocciato, prove, aperte);
	}

	/** How it went: a seat is used up either way. */
	Pratiche esaminato(boolean passed, long day) {
		return new Pratiche(-1, passed ? -1 : day, prove + 1, aperte);
	}

	// ------------------------------------------------------------------ the window

	/** What one has to have before a paper can be asked for. */
	static List<Documento> prima(Documento what) {
		return switch (what) {
			case PORTO_CACCIA -> List.of(Documento.ABILITAZIONE, Documento.CERTIFICATO_MEDICO);
			case PORTO_SPORTIVO, NULLA_OSTA -> List.of(Documento.MANEGGIO, Documento.CERTIFICATO_MEDICO);
			case TRASPORTO -> List.of(Documento.PORTO_SPORTIVO);
			default -> List.of();
		};
	}

	/** What is missing of that. */
	static List<Documento> manca(Documento what, Documenti has, long day) {
		return prima(what).stream().filter(d -> !has.ha(d, day)).toList();
	}

	/** The one that is open for a paper, or null. */
	public Pratica di(Documento what) {
		return aperte.stream().filter(p -> p.cosa == what).findFirst().orElse(null);
	}

	private Pratiche con(Pratica one) {
		List<Pratica> all = new ArrayList<>(aperte);
		all.removeIf(p -> p.cosa == one.cosa);
		all.add(one);
		return new Pratiche(prenotato, bocciato, prove, all);
	}

	/** It is not there any more: handed over, or closed. */
	public Pratiche senza(Documento what) {
		return new Pratiche(prenotato, bocciato, prove, aperte.stream().filter(p -> p.cosa != what).toList());
	}

	/** Asked for on a day: a licence takes the time the Carabinieri need, from two to four days, always the same for the same person and day; the other papers are ready the next one. */
	public Pratiche chiede(Documento what, long day, long who) {
		int least = (int) Dati.numero("licenza.giorni_min"), most = (int) Dati.numero("licenza.giorni_max");
		long wait = what.licenza() ? least + Math.floorMod(CityHash.mix(who * 31 + day), (long) (most - least + 1)) : 1;
		return con(new Pratica(what, day, day + wait, Stato.ACCERTAMENTI, Motivo.NESSUNO));
	}

	/** Why one would be told no today. */
	static Motivo contro(Fedina f, long ban, long day) {
		if (day < ban) {
			return Motivo.DIVIETO;
		}
		if (f.condanne.stream().anyMatch(r -> r.gravita >= 3 && day - r.giorno < GRAVE)) {
			return Motivo.CONDANNA;
		}
		if (f.condanne.stream().anyMatch(r -> r.violento() && day - r.giorno < VIOLENTA)) {
			return Motivo.VIOLENZA;
		}
		return f.pendenti.stream().mapToInt(Fedina.Reato::gravita).max().orElse(0) >= 2 ? Motivo.PENDENZE : Motivo.NESSUNO;
	}

	/** What has been decided by a day. A refusal is looked at again only if one asks; the Prefetto says yes when there is nothing against it any more, or when what there was is old. */
	public Pratiche passa(Fedina f, long ban, long day) {
		Pratiche out = this;
		for (Pratica p : aperte) {
			if (day < p.pronta) {
				continue;
			}
			Motivo why = p.cosa.licenza() || p.cosa == Documento.NULLA_OSTA ? contro(f, ban, day) : Motivo.NESSUNO;
			if (p.stato == Stato.ACCERTAMENTI) {
				out = out.con(p.ora(why == Motivo.NESSUNO ? Stato.PRONTA : Stato.RESPINTA, why, p.pronta));
			} else if (p.stato == Stato.RICORSO) {
				long old = (long) Dati.numero("ricorso.lontana");
				boolean far = why == Motivo.CONDANNA && f.condanne.stream().filter(r -> r.gravita >= 3).allMatch(r -> r.gravita == 3 && day - r.giorno >= old) && contro(new Fedina(List.of(), f.pendenti), ban, day) == Motivo.NESSUNO;
				out = out.con(p.ora(why == Motivo.NESSUNO || far ? Stato.PRONTA : Stato.CHIUSA, why == Motivo.NESSUNO || far ? Motivo.NESSUNO : why, p.pronta));
			}
		}
		return out;
	}

	/** One writes to the Prefetto. */
	public Pratiche ricorre(Documento what, long day) {
		Pratica p = di(what);
		return p == null || p.stato != Stato.RESPINTA ? this : con(p.ora(Stato.RICORSO, p.motivo, day + (long) Dati.numero("ricorso.giorni")));
	}
}
