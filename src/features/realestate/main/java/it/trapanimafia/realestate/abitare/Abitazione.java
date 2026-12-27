package it.trapanimafia.realestate.abitare;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * A home somebody lives in, day after day (phase 21): its bills, what is broken, the works going on, what comes back with the taxes, how the building is getting on with who lives there. It never
 * changes: a day gives a new one and says what has happened. Pure.
 *
 * @param pagatoFinoA the last day the bills have been counted for
 * @param staccate    the supplies that have been cut off, by a bit for each
 * @param fatti       the works that have been done, by a bit for each; {@code irregolari} those without their papers
 * @param speso       what has gone into works, in cents: part of it stays in the price of the home
 * @param condominio  how things stand with the building
 */
public record Abitazione(int metri, char classe, int persone, boolean affitto, int unita, int millesimi, long pagatoFinoA, List<Bolletta> bollette, int staccate, List<Rotto> rotti, Cantiere cantiere, int fatti, int irregolari,
						 long speso, List<Quota> quote, Condominio.Conto condominio) {
	/** Something to be paid: {@code voce} is a supply, "tari", "condominio" or "straordinaria". */
	public record Bolletta(String voce, long cents, long scade, boolean mora) {
		static final Codec<Bolletta> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("voce").forGetter(Bolletta::voce), Codec.LONG.fieldOf("cents").forGetter(Bolletta::cents), Codec.LONG.fieldOf("scade").forGetter(Bolletta::scade),
				Codec.BOOL.optionalFieldOf("mora", false).forGetter(Bolletta::mora)).apply(i, Bolletta::new));
	}

	/** Something broken: since which day, and when who has been called comes (0: nobody has been called). */
	public record Rotto(Guasto che, long dal, double viene, long prezzo) {
		static final Codec<Rotto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Guasto::valueOf, Guasto::name).fieldOf("che").forGetter(Rotto::che), Codec.LONG.fieldOf("dal").forGetter(Rotto::dal),
				Codec.DOUBLE.optionalFieldOf("viene", 0.0).forGetter(Rotto::viene), Codec.LONG.optionalFieldOf("prezzo", 0L).forGetter(Rotto::prezzo)).apply(i, Rotto::new));
	}

	/** Works going on; {@code comincia} is after the papers. */
	public record Cantiere(Lavoro che, long comincia, long finisce, boolean carte, long costo) {
		static final Codec<Cantiere> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Lavoro::valueOf, Lavoro::name).fieldOf("che").forGetter(Cantiere::che), Codec.LONG.fieldOf("comincia").forGetter(Cantiere::comincia),
				Codec.LONG.fieldOf("finisce").forGetter(Cantiere::finisce), Codec.BOOL.fieldOf("carte").forGetter(Cantiere::carte), Codec.LONG.fieldOf("costo").forGetter(Cantiere::costo)).apply(i, Cantiere::new));
	}

	/** What comes back with the taxes: so much each time, how many times still, the next day. */
	public record Quota(long cents, int restano, long giorno) {
		static final Codec<Quota> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("cents").forGetter(Quota::cents), Codec.INT.fieldOf("restano").forGetter(Quota::restano), Codec.LONG.fieldOf("giorno").forGetter(Quota::giorno)).apply(i, Quota::new));
	}

	public static final Codec<Abitazione> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("metri").forGetter(Abitazione::metri), Codec.STRING.xmap(s -> s.charAt(0), String::valueOf).fieldOf("classe").forGetter(Abitazione::classe),
			Codec.INT.optionalFieldOf("persone", 1).forGetter(Abitazione::persone), Codec.BOOL.optionalFieldOf("affitto", false).forGetter(Abitazione::affitto), Codec.INT.optionalFieldOf("unita", 1).forGetter(Abitazione::unita),
			Codec.INT.optionalFieldOf("millesimi", 1000).forGetter(Abitazione::millesimi), Codec.LONG.fieldOf("fino_a").forGetter(Abitazione::pagatoFinoA), Bolletta.CODEC.listOf().optionalFieldOf("bollette", List.of()).forGetter(Abitazione::bollette),
			Codec.INT.optionalFieldOf("staccate", 0).forGetter(Abitazione::staccate), Rotto.CODEC.listOf().optionalFieldOf("rotti", List.of()).forGetter(Abitazione::rotti),
			Cantiere.CODEC.optionalFieldOf("cantiere").forGetter(a -> java.util.Optional.ofNullable(a.cantiere)), Codec.INT.optionalFieldOf("fatti", 0).forGetter(Abitazione::fatti), Codec.INT.optionalFieldOf("irregolari", 0).forGetter(Abitazione::irregolari),
			Codec.LONG.optionalFieldOf("speso", 0L).forGetter(Abitazione::speso), Quota.CODEC.listOf().optionalFieldOf("quote", List.of()).forGetter(Abitazione::quote),
			Condominio.Conto.CODEC.optionalFieldOf("condominio", Condominio.Conto.NUOVO).forGetter(Abitazione::condominio)
	).apply(i, (m, c, p, a, u, k, f, b, s, r, w, d, x, z, q, h) -> new Abitazione(m, c, p, a, u, k, f, b, s, r, w.orElse(null), d, x, z, q, h)));

	/** Something that has happened: a text by its name with its pieces, and the money that comes in with it. */
	public record Fatto(String che, List<Object> pezzi, long entrano) {
		static Fatto di(String what, Object... pieces) {
			return new Fatto(what, List.of(pieces), 0);
		}
	}

	public record Passo(Abitazione casa, List<Fatto> fatti) {
	}

	public static Abitazione nuova(int metres, char energyClass, int people, boolean rented, int units, int thousandths, long day) {
		return new Abitazione(metres, energyClass, people, rented, units, thousandths, day, List.of(), 0, List.of(), null, 0, 0, 0, List.of(), Condominio.Conto.NUOVO);
	}

	public boolean ha(Lavoro w) {
		return (fatti >> w.ordinal() & 1) != 0;
	}

	public boolean attiva(Utenze u) {
		return (staccate >> u.ordinal() & 1) == 0;
	}

	public boolean rotto(Guasto g) {
		return rotti.stream().anyMatch(r -> r.che == g);
	}

	/** The energy class with the works that have been done. */
	public char classeOra() {
		int gained = 0;
		for (Lavoro w : Lavoro.values()) {
			gained += ha(w) ? w.classi : 0;
		}
		return (char) Math.max('A', classe - gained);
	}

	/** What the works add to the price of the home. */
	public long valore() {
		return irregolari != 0 ? 0 : speso * 7 / 10;
	}

	// ------------------------------------------------------------------ what one does

	public Abitazione conBollette(List<Bolletta> all) {
		return new Abitazione(metri, classe, persone, affitto, unita, millesimi, pagatoFinoA, List.copyOf(all), staccate, rotti, cantiere, fatti, irregolari, speso, quote, condominio);
	}

	/** Cuts off a supply, or gives it back. */
	Abitazione stacca(Utenze u, boolean off) {
		int cut = off ? staccate | 1 << u.ordinal() : staccate & ~(1 << u.ordinal());
		return new Abitazione(metri, classe, persone, affitto, unita, millesimi, pagatoFinoA, bollette, cut, rotti, cantiere, fatti, irregolari, speso, quote, condominio);
	}

	/** One thing more that comes back with the taxes, a part at a time. */
	Abitazione conQuota(long cents, int times, long from) {
		List<Quota> all = new ArrayList<>(quote);
		all.add(new Quota(cents, times, from));
		return new Abitazione(metri, classe, persone, affitto, unita, millesimi, pagatoFinoA, bollette, staccate, rotti, cantiere, fatti, irregolari, speso, List.copyOf(all), condominio);
	}

	Abitazione conRotti(List<Rotto> all) {
		return new Abitazione(metri, classe, persone, affitto, unita, millesimi, pagatoFinoA, bollette, staccate, List.copyOf(all), cantiere, fatti, irregolari, speso, quote, condominio);
	}

	public Abitazione conCondominio(Condominio.Conto c) {
		return new Abitazione(metri, classe, persone, affitto, unita, millesimi, pagatoFinoA, bollette, staccate, rotti, cantiere, fatti, irregolari, speso, quote, c);
	}

	/** The bill of a place in the list has been paid; the last of a supply that was cut off has it put back. */
	public Abitazione pagata(int n) {
		List<Bolletta> left = new ArrayList<>(bollette);
		Bolletta b = left.remove(n);
		int cut = staccate;
		for (Utenze u : Utenze.values()) {
			if (u.key().equals(b.voce) && left.stream().noneMatch(q -> q.voce.equals(b.voce))) {
				cut &= ~(1 << u.ordinal());
			}
		}
		return new Abitazione(metri, classe, persone, affitto, unita, millesimi, pagatoFinoA, List.copyOf(left), cut, rotti, cantiere, fatti, irregolari, speso, quote, condominio);
	}

	/** What a bill costs now: more when it is late, and more again when the supply has to be put back. */
	public long dovuto(int n) {
		Bolletta b = bollette.get(n);
		long all = b.cents + (b.mora ? b.cents * Utenze.MORA / 100 : 0);
		for (Utenze u : Utenze.values()) {
			if (u.key().equals(b.voce) && !attiva(u) && bollette.stream().filter(q -> q.voce.equals(b.voce)).count() == 1) {
				all += Utenze.RIALLACCIO;
			}
		}
		return all;
	}

	/** Calls who mends a fault. */
	public Abitazione chiama(Guasto g, double now) {
		return conRotti(rotti.stream().map(r -> r.che == g && r.viene == 0 ? new Rotto(g, r.dal, Guasto.viene(now), g.prezzo(Guasto.viene(now), r.dal)) : r).toList());
	}

	/** What the tenant or the owner pays for a fault: nothing for what is of the landlord, or of the building. */
	public long mio(Rotto r) {
		return affitto && r.che.proprietario || r.che == Guasto.INFILTRAZIONE && unita > 1 ? 0 : r.prezzo;
	}

	public Abitazione aggiustato(Guasto g) {
		return conRotti(rotti.stream().filter(r -> r.che != g).toList());
	}

	/** Whether a work can be begun. */
	public boolean puo(Lavoro w) {
		return !affitto && cantiere == null && !ha(w);
	}

	/** Begins a work; with its papers it waits for them. */
	public Abitazione comincia(Lavoro w, boolean papers, long day) {
		long first = day + 1 + (papers ? w.titolo.giorni : 0);
		return new Abitazione(metri, classe, persone, affitto, unita, millesimi, pagatoFinoA, bollette, staccate, rotti, new Cantiere(w, first, first + w.giorni, papers || w.titolo == Lavoro.Titolo.LIBERA, w.costo(metri)), fatti, irregolari, speso, quote, condominio);
	}

	// ------------------------------------------------------------------ the days

	/** Brings a home to a day, one at a time. {@code first} whether it is the first home of who lives there, {@code poor} whether the town takes something off the refuse tax. */
	public Passo fino(String key, long day, boolean first, boolean poor) {
		return fino(key, day, first, poor, 0);
	}

	/** The same, with the light and the water at so many hundredths less, for who has the reduced bills (phase 32 [AD-13]). */
	public Passo fino(String key, long day, boolean first, boolean poor, int less) {
		Abitazione a = this;
		List<Fatto> out = new ArrayList<>();
		// who has been away for long does not find a year of bills: two cycles at the most
		if (day - a.pagatoFinoA > 2 * CityCalendar.CYCLE) {
			long from = day - 2 * CityCalendar.CYCLE;
			a = a.giorno(from);
		}
		while (a.pagatoFinoA < day) {
			a = a.uno(key, a.pagatoFinoA + 1, first, poor, less, out);
		}
		return new Passo(a, List.copyOf(out));
	}

	private Abitazione giorno(long d) {
		return new Abitazione(metri, classe, persone, affitto, unita, millesimi, d, bollette, staccate, rotti, cantiere, fatti, irregolari, speso, quote, condominio);
	}

	private static long tiro(String key, long day, int salt, int of) {
		return Math.floorMod(CityHash.mix(key.hashCode() * 0x9E3779B1L ^ day * 6_151L ^ salt * 0x5BD1E995L), (long) of);
	}

	private Abitazione uno(String key, long day, boolean first, boolean poor, int less, List<Fatto> out) {
		List<Bolletta> bills = new ArrayList<>(bollette);
		List<Rotto> broken = new ArrayList<>(rotti);
		List<Quota> back = new ArrayList<>();
		int cut = staccate, done = fatti, wrong = irregolari;
		long spent = speso;
		Cantiere works = cantiere;
		long home = tiro(key, 0, 1, Utenze.OGNI);

		// what is late: first a little more, then the supply is cut off
		for (int k = 0; k < bills.size(); k++) {
			Bolletta b = bills.get(k);
			if (day > b.scade && !b.mora) {
				bills.set(k, new Bolletta(b.voce, b.cents, b.scade, true));
				out.add(Fatto.di("sollecito", b.voce));
			}
			for (Utenze u : Utenze.values()) {
				if (u.key().equals(b.voce) && day > b.scade + Utenze.STACCO && (cut >> u.ordinal() & 1) == 0) {
					cut |= 1 << u.ordinal();
					out.add(Fatto.di("staccata." + b.voce));
				}
			}
		}
		// the bills of the last eight days, all together
		if (Math.floorMod(day, (long) Utenze.OGNI) == home) {
			long all = 0;
			for (Utenze u : Utenze.values()) {
				if ((cut >> u.ordinal() & 1) != 0) {
					continue;
				}
				double sum = 0;
				for (int d = 0; d < Utenze.OGNI; d++) {
					sum += u.giorno(metri, classeOra(), persone, day - d);
				}
				if (u == Utenze.ACQUA && rotto(Guasto.PERDITA)) {
					sum *= 2.4;
				}
				if (u == Utenze.LUCE || u == Utenze.ACQUA) {
					sum *= (100 - less) / 100.0;
				}
				long cents = Math.round(sum / 10) * 10;
				bills.add(new Bolletta(u.key(), cents, day + Utenze.SCADE, false));
				all += cents;
			}
			if (all > 0) {
				out.add(Fatto.di("bollette", all));
			}
		}
		if (CityCalendar.cycleDay(day) == 7 + home) {
			long tax = Utenze.tari(metri, persone, poor);
			bills.add(new Bolletta("tari", tax, day + 2L * Utenze.SCADE, false));
			out.add(Fatto.di(poor ? "tari_bonus" : "tari", tax));
		}
		// something breaks: seldom, more often in an old home; never what has just been made new
		if (broken.size() < 2 && tiro(key, day, 2, 1000) < 34 + 7L * (classeOra() - 'A')) {
			Guasto g = Guasto.values()[(int) tiro(key, day, 3, Guasto.values().length)];
			boolean cured = java.util.Arrays.stream(Lavoro.values()).anyMatch(w -> ha(w) && w.guarisce == g);
			boolean season = g != Guasto.CALDAIA || Utenze.inverno(day);
			if (!cured && season && !rotto(g)) {
				broken.add(new Rotto(g, day, 0, 0));
				out.add(Fatto.di("guasto." + g.key()));
			}
		}
		if (works != null) {
			if (day == works.comincia) {
				out.add(Fatto.di("cantiere_aperto", works.che.key()));
			}
			if (!works.carte && day > works.comincia && day < works.finisce && tiro(key, day, 4, 100) < 22) { // somebody has looked at the site
				out.add(Fatto.di("multa_lavori", works.che.key(), Lavoro.multa(works.che.titolo)));
				bills.add(new Bolletta("multa", Lavoro.multa(works.che.titolo), day + 10, false));
				works = null;
			} else if (day >= works.finisce) {
				done |= 1 << works.che.ordinal();
				spent += works.costo;
				Guasto cured = works.che.guarisce;
				broken.removeIf(r -> r.che == cured);
				out.add(Fatto.di("cantiere_chiuso", works.che.key()));
				if (!works.carte) {
					wrong |= 1 << works.che.ordinal();
				} else if (works.che.detraibile) {
					long part = Lavoro.quota(works.costo, first);
					back.add(new Quota(part, Lavoro.QUOTE, day + Lavoro.OGNI));
					out.add(Fatto.di("detrazione", part, Lavoro.QUOTE));
				}
				works = null;
			}
		}
		for (Quota q : quote) {
			if (day < q.giorno) {
				back.add(q);
				continue;
			}
			out.add(new Fatto("quota", List.of(q.restano - 1), q.cents));
			if (q.restano > 1) {
				back.add(new Quota(q.cents, q.restano - 1, q.giorno + Lavoro.OGNI));
			}
		}
		Abitazione next = new Abitazione(metri, classe, persone, affitto, unita, millesimi, day, List.copyOf(bills), cut, List.copyOf(broken), works, done, wrong, spent, List.copyOf(back), condominio);
		return unita > 1 && !affitto ? next.palazzo(key, day, out) : next;
	}

	private Abitazione palazzo(String key, long day, List<Fatto> out) {
		Condominio.Passo p = Condominio.giorno(this, key, day);
		List<Bolletta> bills = new ArrayList<>(bollette);
		bills.addAll(p.bollette());
		out.addAll(p.fatti());
		return conBollette(bills).conCondominio(p.conto());
	}

	/** One more change, for who has several to make. */
	public Abitazione poi(UnaryOperator<Abitazione> f) {
		return f.apply(this);
	}
}
