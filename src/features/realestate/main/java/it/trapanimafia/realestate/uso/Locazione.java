package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * A home let to somebody (phase 21 [CI-29, CI-30, CI-31]): the rent day by day, the days that are missing, and what one can do about it. Nobody is put out in three days: there is the notice, then the
 * court, then the bailiff, and at every step one can come to terms, or ask the town's fund for who has lost their work. The days are of the game. Pure.
 */
public record Locazione(Contratto contratto, Inquilino chi, long canone, long deposito, long inizio, long fine, boolean registrato, int arretrati, int difficolta, Stadio stadio, long dal, int piano, long ultimo) {
	public enum Stadio {
		REGOLARE, DIFFIDA, CONVALIDA, SFRATTO;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** After how many missing days one may send the notice; how long each step takes; what it costs, in cents. */
	public static final int DOPO = 5, GIORNI_DIFFIDA = 5, GIORNI_CONVALIDA = 8, GIORNI_SFRATTO = 6;
	public static final long COSTO_DIFFIDA = 2_500, COSTO_CONVALIDA = 9_000, MULTA_NERO = 40_000;

	static final Codec<Locazione> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Contratto::valueOf, Contratto::name).fieldOf("contratto").forGetter(Locazione::contratto), Inquilino.CODEC.fieldOf("chi").forGetter(Locazione::chi),
			Codec.LONG.fieldOf("canone").forGetter(Locazione::canone), Codec.LONG.fieldOf("deposito").forGetter(Locazione::deposito), Codec.LONG.fieldOf("inizio").forGetter(Locazione::inizio), Codec.LONG.fieldOf("fine").forGetter(Locazione::fine),
			Codec.BOOL.fieldOf("registrato").forGetter(Locazione::registrato), Codec.INT.optionalFieldOf("arretrati", 0).forGetter(Locazione::arretrati), Codec.INT.optionalFieldOf("difficolta", 0).forGetter(Locazione::difficolta),
			Codec.STRING.xmap(Stadio::valueOf, Stadio::name).optionalFieldOf("stadio", Stadio.REGOLARE).forGetter(Locazione::stadio), Codec.LONG.optionalFieldOf("dal", 0L).forGetter(Locazione::dal), Codec.INT.optionalFieldOf("piano", 0).forGetter(Locazione::piano),
			Codec.LONG.fieldOf("ultimo").forGetter(Locazione::ultimo)).apply(i, Locazione::new));

	/** What has happened in a day: a text by its name, its pieces, the money that comes in (or goes out, when it is less than nothing). */
	public record Fatto(String che, List<Object> pezzi, long soldi) {
	}

	/** @param locazione null when the tenant has gone */
	public record Passo(Locazione locazione, List<Fatto> fatti) {
	}

	public static Locazione nuova(Contratto how, Inquilino who, long rent, long day) {
		return new Locazione(how, who, rent, rent * Contratto.DEPOSITO, day, day + how.giorni, false, 0, 0, Stadio.REGOLARE, day, 0, day);
	}

	private Locazione con(int missing, int trouble, Stadio s, long since, int plan) {
		return new Locazione(contratto, chi, canone, deposito, inizio, fine, registrato, missing, trouble, s, since, plan, ultimo);
	}

	public Locazione registra() {
		return new Locazione(contratto, chi, canone, deposito, inizio, fine, true, arretrati, difficolta, stadio, dal, piano, ultimo);
	}

	public long credito() {
		return arretrati * canone;
	}

	public boolean puoDiffidare() {
		return stadio == Stadio.REGOLARE && arretrati >= DOPO && registrato;
	}

	public Locazione diffida(long day) {
		return puoDiffidare() ? con(arretrati, difficolta, Stadio.DIFFIDA, day, 0) : this;
	}

	/** Whether the notice has run out and one may go to court. */
	public boolean puoConvalidare(long day) {
		return stadio == Stadio.DIFFIDA && day >= dal + GIORNI_DIFFIDA;
	}

	public Locazione convalida(long day) {
		return puoConvalidare(day) ? con(arretrati, difficolta, Stadio.CONVALIDA, day, 0) : this;
	}

	/** Comes to terms: half of what is missing is forgiven, the rest a little at a time, and the matter is closed. */
	public Locazione accordo() {
		return arretrati < 2 ? this : con((arretrati + 1) / 2, Math.min(difficolta, 3), Stadio.REGOLARE, dal, (arretrati + 1) / 2);
	}

	/** The town's fund for who cannot pay and has not chosen it: six tenths of what is missing, at once. Only for who has lost the work, with a contract that is registered. */
	public boolean fondo() {
		return registrato && difficolta > 0 && arretrati >= DOPO;
	}

	public long fondoPaga() {
		return credito() * 6 / 10;
	}

	public Locazione dalFondo() {
		return con(0, 2, Stadio.REGOLARE, dal, 0);
	}

	private static long tiro(String key, long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(key.hashCode() * 0x5BD1E995L ^ day * 6_151L ^ salt * 104_729L), of);
	}

	/** Brings it to a day. */
	public Passo fino(String key, long day) {
		Locazione l = this;
		List<Fatto> out = new ArrayList<>();
		long sum = 0;
		int paid = 0;
		for (long d = Math.max(l.ultimo + 1, day - 56); l != null && d <= day; d++) {
			List<Fatto> today = new ArrayList<>();
			l = l.uno(key, d, today);
			for (Fatto f : today) {
				if (f.che.equals("canone")) { // the rents of a time away come all together
					sum += f.soldi;
					paid++;
				} else {
					out.add(f);
				}
			}
		}
		if (sum > 0) {
			out.addFirst(new Fatto("canone", List.of(chi.nome(), paid), sum));
		}
		return new Passo(l, List.copyOf(out));
	}

	private Locazione uno(String key, long day, List<Fatto> out) {
		Locazione l = new Locazione(contratto, chi, canone, deposito, inizio, fine, registrato, arretrati, difficolta, stadio, dal, piano, day);
		if (!registrato && day == inizio + Contratto.REGISTRARE + 1) {
			out.add(new Fatto("da_registrare", List.of(), 0));
		} else if (!registrato && day > inizio + Contratto.REGISTRARE + 4 && tiro(key, day, 1, 100) < 9) {
			out.add(new Fatto("multa_nero", List.of(), -MULTA_NERO));
			l = l.registra();
		}
		if (day >= fine) {
			// the deposit goes back, less what is missing; four and three years renew by themselves when all is well
			if (contratto.giorni > 28 && stadio == Stadio.REGOLARE && arretrati < 3) {
				out.add(new Fatto("rinnovo", List.of(chi.nome()), 0));
				return new Locazione(contratto, chi, canone, deposito, inizio, day + contratto.giorni, l.registrato, arretrati, difficolta, stadio, dal, piano, day);
			}
			out.add(new Fatto("fine", List.of(chi.nome()), -Math.max(0, deposito - credito())));
			return null;
		}
		int trouble = Math.max(0, difficolta - 1);
		if (difficolta == 0 && tiro(key, day, 2, 1000) < (100 - chi.puntuale()) / 9) { // the work is lost, or the season has ended
			trouble = 12 + (int) tiro(key, day, 3, 14);
			out.add(new Fatto("difficolta", List.of(chi.nome()), 0));
		}
		boolean bears = chi.guadagna() >= canone * 5 / 2;
		boolean pays = trouble == 0 && tiro(key, day, 4, 1000) < 760 + 23 * chi.puntuale() / 10 - (bears ? 0 : 90); // nearly everybody pays nearly always
		int missing = arretrati, plan = piano;
		if (pays) {
			out.add(new Fatto("canone", List.of(chi.nome()), contratto.netto(canone)));
			if (missing > 0 && (plan > 0 || tiro(key, day, 5, 100) < 60)) {
				out.add(new Fatto("canone", List.of(chi.nome()), contratto.netto(canone)));
				missing--;
				plan = Math.max(0, plan - 1);
			}
		} else {
			missing++;
			if (missing == 3 || missing == DOPO) {
				out.add(new Fatto("non_paga", List.of(chi.nome(), missing), 0));
			}
		}
		Stadio now = stadio;
		long since = dal;
		if (now != Stadio.REGOLARE && missing == 0) {
			now = Stadio.REGOLARE;
			out.add(new Fatto("sanata", List.of(chi.nome()), 0));
		} else if (now == Stadio.DIFFIDA && day == dal + GIORNI_DIFFIDA && trouble == 0 && tiro(key, day, 6, 100) < 55) { // the letter is enough for many
			out.add(new Fatto("sanata", List.of(chi.nome()), contratto.netto(missing * canone)));
			missing = 0;
			now = Stadio.REGOLARE;
		} else if (now == Stadio.DIFFIDA && day == dal + GIORNI_DIFFIDA) {
			out.add(new Fatto("diffida_scaduta", List.of(chi.nome()), 0));
		} else if (now == Stadio.CONVALIDA && day >= dal + GIORNI_CONVALIDA) {
			now = Stadio.SFRATTO;
			since = day;
			out.add(new Fatto("convalidato", List.of(chi.nome()), 0));
		} else if (now == Stadio.SFRATTO && day >= dal + GIORNI_SFRATTO) {
			// the social services of the town have found somewhere for them; the deposit covers part of what is missing
			out.add(new Fatto("sfrattato", List.of(chi.nome()), 0));
			return null;
		}
		return l.con(missing, trouble, now, since, plan);
	}
}
