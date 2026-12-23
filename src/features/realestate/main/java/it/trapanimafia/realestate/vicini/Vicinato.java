package it.trapanimafia.realestate.vicini;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The people on the same stairs (phase 21 [CI-24 to CI-27]): good morning, a favour now and then, the noise at the hours when one sleeps, the quarrels over a flower pot and the ways out of them. Pure.
 *
 * @param saluto   the day one last said good morning to somebody of the building
 * @param favore   what somebody has asked for, or -1; {@code chiesto} on which day; {@code fatti} how many favours one has done
 * @param chiavi   whether a neighbour keeps the spare keys
 * @param rumori   how many times one has been noisy lately; {@code ultimo} the day of the last
 * @param lite     what one is quarrelling about, or -1; {@code dal} since which day; {@code tentati} the ways that have been tried, by a bit for each
 */
public record Vicinato(long saluto, int favore, long chiesto, int fatti, boolean chiavi, int rumori, long ultimo, int lite, long dal, int tentati, long giorno) {
	/** A favour: to be done before the front door, within so many days. */
	public enum Favore {
		GERANI, PACCO, SPESA, SALE, GATTO, LAMPADINA;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What people who live one over the other quarrel about. */
	public enum Lite {
		PARCHEGGIO, PIANTE, STENDINO, MACCHIA, TACCHI;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** The ways out, from the one that costs nothing; what each costs in cents, and how often it is enough, in hundredths. */
	public enum Via {
		PARLARE(0, 30), PARROCO(0, 62), MEDIAZIONE(4_800, 84), GIUDICE(9_800, 100);

		public final long costo;
		final int riesce;

		Via(long cost, int works) {
			costo = cost;
			riesce = works;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final int ENTRO = 2;
	public static final long MULTA = 3_090;
	public static final Vicinato NUOVO = new Vicinato(-1, -1, 0, 0, false, 0, -1, -1, 0, 0, -1);
	public static final Codec<Vicinato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("saluto", -1L).forGetter(Vicinato::saluto), Codec.INT.optionalFieldOf("favore", -1).forGetter(Vicinato::favore), Codec.LONG.optionalFieldOf("chiesto", 0L).forGetter(Vicinato::chiesto),
			Codec.INT.optionalFieldOf("fatti", 0).forGetter(Vicinato::fatti), Codec.BOOL.optionalFieldOf("chiavi", false).forGetter(Vicinato::chiavi), Codec.INT.optionalFieldOf("rumori", 0).forGetter(Vicinato::rumori), Codec.LONG.optionalFieldOf("ultimo", -1L).forGetter(Vicinato::ultimo),
			Codec.INT.optionalFieldOf("lite", -1).forGetter(Vicinato::lite), Codec.LONG.optionalFieldOf("dal", 0L).forGetter(Vicinato::dal), Codec.INT.optionalFieldOf("tentati", 0).forGetter(Vicinato::tentati), Codec.LONG.optionalFieldOf("giorno", -1L).forGetter(Vicinato::giorno)).apply(i, Vicinato::new));

	/** What happens and by how much the neighbours change their mind. */
	public record Passo(Vicinato vicinato, List<String> fatti, int stima) {
	}

	/** The hours one keeps quiet: the night, and the siesta, which is holy. */
	public static boolean silenzio(double hour) {
		return hour >= 23 || hour < 7 || hour >= 15 && hour < 17;
	}

	private static long tiro(String key, long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(key.hashCode() * 0x2127599BL ^ day * 6_151L ^ salt * 104_729L), of);
	}

	public Passo saluta(long day) {
		return saluto >= day ? new Passo(this, List.of(), 0) : new Passo(new Vicinato(day, favore, chiesto, fatti, chiavi, rumori, ultimo, lite, dal, tentati, giorno), List.of(), 1);
	}

	/** One more noise: a knock on the wall, a word with the manager, the municipal police. In the same hour it counts once. */
	public Passo rumore(long day) {
		int n = ultimo < 0 || day - ultimo > 5 ? 1 : rumori + 1;
		Vicinato v = new Vicinato(saluto, favore, chiesto, fatti, chiavi, n % 3, day, lite, dal, tentati, giorno);
		return switch (n) {
			case 1 -> new Passo(v, List.of("rumore.bussano"), -2);
			case 2 -> new Passo(v, List.of("rumore.amministratore"), -5);
			default -> new Passo(v, List.of("rumore.vigili"), -8);
		};
	}

	public Passo favoreFatto() {
		if (favore < 0) {
			return new Passo(this, List.of(), 0);
		}
		int n = fatti + 1;
		boolean keys = !chiavi && n >= 3;
		return new Passo(new Vicinato(saluto, -1, chiesto, n, chiavi || keys, rumori, ultimo, lite, dal, tentati, giorno), keys ? List.of("favore.grazie", "favore.chiavi") : List.of("favore.grazie"), 6);
	}

	public boolean provata(Via w) {
		return (tentati >> w.ordinal() & 1) != 0;
	}

	/** Tries a way out of a quarrel. Who is esteemed is listened to; one does not go to the judge before the mediation, as the law wants. */
	public boolean puo(Via w) {
		return lite >= 0 && !provata(w) && (w != Via.GIUDICE || provata(Via.MEDIAZIONE));
	}

	public Passo prova(String key, Via w, int esteem) {
		if (!puo(w)) {
			return new Passo(this, List.of(), 0);
		}
		int chance = w.riesce + (w == Via.PARLARE ? (esteem - 50) * 8 / 10 : w == Via.PARROCO ? (esteem - 50) / 3 : 0);
		boolean done = w == Via.GIUDICE || tiro(key, dal, 20 + w.ordinal(), 100) < chance;
		Vicinato v = new Vicinato(saluto, favore, chiesto, fatti, chiavi, rumori, ultimo, done ? -1 : lite, dal, done ? 0 : tentati | 1 << w.ordinal(), giorno);
		return new Passo(v, List.of(done ? "lite.pace." + w.key() : "lite.niente." + w.key()), done ? w == Via.GIUDICE ? -4 : 5 : -1);
	}

	/** The days go by: somebody asks for something, somebody finds something to say. */
	public Passo fino(String key, long day, boolean building) {
		Vicinato v = this;
		List<String> out = new ArrayList<>();
		int esteem = 0;
		for (long d = Math.max(giorno + 1, day - 7); d <= day; d++) {
			int ask = v.favore, quarrel = v.lite, tried = v.tentati;
			long asked = v.chiesto, since = v.dal;
			if (ask >= 0 && d > asked + ENTRO) {
				ask = -1;
				esteem -= 2;
				out.add("favore.scaduto");
			}
			if (building && ask < 0 && d > asked + 4 && tiro(key, d, 1, 100) < 16 && CityCalendar.weekday(d) < 6) {
				ask = (int) tiro(key, d, 2, Favore.values().length);
				asked = d;
				out.add("favore." + Favore.values()[ask].key());
			}
			if (building && quarrel < 0 && d > since + 14 && tiro(key, d, 3, 1000) < 32) {
				quarrel = (int) tiro(key, d, 4, Lite.values().length);
				since = d;
				tried = 0;
				out.add("lite." + Lite.values()[quarrel].key());
			} else if (quarrel >= 0 && d % 4 == 0) {
				esteem--; // a quarrel that goes on is not good for anybody
			}
			v = new Vicinato(v.saluto, ask, asked, v.fatti, v.chiavi, d - v.ultimo > 5 ? 0 : v.rumori, v.ultimo, quarrel, since, tried, d);
		}
		return new Passo(v, List.copyOf(out), esteem);
	}
}
