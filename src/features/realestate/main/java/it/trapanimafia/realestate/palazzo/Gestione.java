package it.trapanimafia.realestate.palazzo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * A building managed by one of its owners (phase 21 [CI-20, CI-22]): the common fund, what is to be paid for the stairs and the lift, who does not pay the fees and how one asks. The law wants
 * no course from who manages the building they live in (article 71-bis of the provisions for carrying out the civil code). It never changes: a day gives a new one and says what has happened. Pure.
 *
 * @param dal    since which day; {@code fondo} what is in the common fund, in cents, never less than nothing
 * @param fiducia how much the owners trust who manages, from 0 to 100
 */
public record Gestione(String chi, String nome, int unita, long dal, long fondo, List<Spesa> spese, List<Moroso> morosi, int fiducia, long ultimo) {
	/** What a building pays for; for each home, in cents. */
	public enum Voce {
		LUCE_SCALE(190), PULIZIE(240), ASCENSORE(330), ASSICURAZIONE(270), ANTENNA(130), GRONDAIA(420);

		final long aCasa;

		Voce(long each) {
			aCasa = each;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** The ways of asking for what is owed: what each costs the fund, in cents, and how often it is enough, in hundredths. */
	public enum Avviso {
		VOCE(0, 34), RACCOMANDATA(900, 60), DECRETO(5_000, 100);

		public final long costo;
		final int riesce;

		Avviso(long cost, int works) {
			costo = cost;
			riesce = works;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** An invoice, and the day by which it is to be paid. */
	public record Spesa(Voce che, long cents, long scade) {
		static final Codec<Spesa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Voce::valueOf, Voce::name).fieldOf("che").forGetter(Spesa::che), Codec.LONG.fieldOf("cents").forGetter(Spesa::cents),
				Codec.LONG.fieldOf("scade").forGetter(Spesa::scade)).apply(i, Spesa::new));
	}

	/** A flat behind with its fees: what it owes, how it has been asked so far (by a bit for each way), on which day last. */
	public record Moroso(int interno, long deve, int avvisi, long ultimo) {
		static final Codec<Moroso> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("interno").forGetter(Moroso::interno), Codec.LONG.fieldOf("deve").forGetter(Moroso::deve),
				Codec.INT.optionalFieldOf("avvisi", 0).forGetter(Moroso::avvisi), Codec.LONG.optionalFieldOf("ultimo", -1L).forGetter(Moroso::ultimo)).apply(i, Moroso::new));

		public boolean gia(Avviso a) {
			return (avvisi >> a.ordinal() & 1) != 0;
		}
	}

	public static final Codec<Gestione> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("chi").forGetter(Gestione::chi), Codec.STRING.fieldOf("nome").forGetter(Gestione::nome),
			Codec.INT.fieldOf("unita").forGetter(Gestione::unita), Codec.LONG.fieldOf("dal").forGetter(Gestione::dal), Codec.LONG.fieldOf("fondo").forGetter(Gestione::fondo),
			Spesa.CODEC.listOf().optionalFieldOf("spese", List.of()).forGetter(Gestione::spese), Moroso.CODEC.listOf().optionalFieldOf("morosi", List.of()).forGetter(Gestione::morosi),
			Codec.INT.optionalFieldOf("fiducia", 60).forGetter(Gestione::fiducia), Codec.LONG.fieldOf("ultimo").forGetter(Gestione::ultimo)).apply(i, Gestione::new));

	/** Something that has happened: the end of a text key, and its pieces. */
	public record Fatto(String che, List<Object> pezzi) {
		static Fatto di(String what, Object... pieces) {
			return new Fatto(what, List.of(pieces));
		}
	}

	public record Passo(Gestione gestione, List<Fatto> fatti) {
	}

	/** From how many homes a building can have a manager of its own; what each home pays every fortnight, in cents; what the manager gets for each home at the yearly account. */
	public static final int DA = 4, OGNI = 14;
	public static final long QUOTA = 1_600, COMPENSO = 900;

	public static Gestione nuova(String who, String name, int units, long day) {
		return new Gestione(who, name, units, day, 260L * units, List.of(), List.of(), 60, day);
	}

	private static long tiro(String building, long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(building.hashCode() * 0x6C62272EL ^ day * 7_919L ^ salt * 104_729L), of);
	}

	private Gestione con(long fund, List<Spesa> bills, List<Moroso> late, int trust, long day) {
		return new Gestione(chi, nome, unita, dal, Math.max(0, fund), List.copyOf(bills), List.copyOf(late), Math.clamp(trust, 0, 100), day);
	}

	/** Pays an invoice from the fund, when there is enough in it; the same one when there is not. */
	public Gestione paga(int n) {
		if (n < 0 || n >= spese.size() || spese.get(n).cents > fondo) {
			return this;
		}
		List<Spesa> left = new ArrayList<>(spese);
		Spesa s = left.remove(n);
		return con(fondo - s.cents, left, morosi, fiducia + 1, ultimo);
	}

	/** Money of the manager's own put into the fund: it comes back at the yearly account only if there is enough. */
	public Gestione anticipa(long cents) {
		return con(fondo + cents, spese, morosi, fiducia, ultimo);
	}

	/** Whether one may ask again: once a day, never twice in the same way, and to the judge only after the registered letter. */
	public boolean puo(int n, Avviso how, long day) {
		return n >= 0 && n < morosi.size() && morosi.get(n).ultimo < day && !morosi.get(n).gia(how) && how.costo <= fondo && (how != Avviso.DECRETO || morosi.get(n).gia(Avviso.RACCOMANDATA));
	}

	/** Asks for what a flat owes. */
	public Passo sollecita(String building, int n, Avviso how, long day) {
		if (!puo(n, how, day)) {
			return new Passo(this, List.of());
		}
		Moroso m = morosi.get(n);
		boolean pays = tiro(building, day, 40 + 7 * m.interno + how.ordinal(), 100) < how.riesce;
		List<Moroso> late = new ArrayList<>(morosi);
		if (pays) {
			late.remove(n);
		} else {
			late.set(n, new Moroso(m.interno, m.deve, m.avvisi | 1 << how.ordinal(), day));
		}
		return new Passo(con(fondo - how.costo + (pays ? m.deve : 0), spese, late, fiducia + (how == Avviso.DECRETO ? -2 : pays ? 3 : 0), ultimo),
				List.of(Fatto.di((pays ? "paga." : "non_paga.") + how.key(), m.interno, m.deve)));
	}

	/** The days go by. {@code riunione} whether the owners meet on a day: then the yearly account is read, and they say whether they still want the same manager. Null in the step: they do not. */
	public Passo fino(String building, long day, java.util.function.LongPredicate riunione) {
		Gestione g = this;
		List<Fatto> out = new ArrayList<>();
		for (long d = Math.max(ultimo + 1, day - 28); d <= day; d++) {
			long fund = g.fondo;
			int trust = g.fiducia;
			List<Spesa> bills = new ArrayList<>(g.spese);
			List<Moroso> late = new ArrayList<>(g.morosi);
			if (Math.floorMod(d, (long) OGNI) == tiro(building, 0, 1, OGNI)) {
				if (late.size() < 1 + g.unita / 8 && tiro(building, d, 2, 100) < 38) {
					int flat = 1 + (int) tiro(building, d, 3, g.unita - 1);
					if (late.stream().noneMatch(m -> m.interno == flat)) {
						late.add(new Moroso(flat, 0, 0, d - 1));
						out.add(Fatto.di("moroso", flat));
					}
				}
				for (int k = 0; k < late.size(); k++) {
					Moroso m = late.get(k);
					late.set(k, new Moroso(m.interno, m.deve + QUOTA, m.avvisi, m.ultimo));
				}
				long in = QUOTA * (g.unita - late.size());
				fund += in;
				out.add(Fatto.di("quote", in));
			}
			if (tiro(building, d, 4, 100) < 26 && bills.size() < 4) {
				Voce v = Voce.values()[(int) tiro(building, d, 5, Voce.values().length)];
				long cents = Math.round(v.aCasa * g.unita * (0.85 + tiro(building, d, 6, 31) / 100.0) / 10) * 10;
				if (bills.stream().noneMatch(s -> s.che == v)) {
					bills.add(new Spesa(v, cents, d + 7));
					out.add(Fatto.di("fattura", v.key(), cents));
				}
			}
			for (Spesa s : bills) {
				if (d == s.scade + 1) {
					trust -= 8;
					out.add(Fatto.di("scaduta." + s.che.key()));
				} else if (d > s.scade && (d - s.scade) % 3 == 0) {
					trust -= 3;
				}
			}
			g = g.con(fund, bills, late, trust, d);
			if (riunione.test(d) && d - g.dal >= 14) {
				long week = d - 6;
				boolean stays = g.fiducia >= 42 && g.spese.stream().noneMatch(s -> s.scade < week);
				if (!stays) {
					out.add(Fatto.di("revocato"));
					return new Passo(null, List.copyOf(out));
				}
				long fee = Math.min(g.fondo, COMPENSO * g.unita);
				g = g.con(g.fondo - fee, g.spese, g.morosi, g.fiducia + 4, d);
				out.add(Fatto.di("confermato", fee));
			}
		}
		return new Passo(g, List.copyOf(out));
	}
}
