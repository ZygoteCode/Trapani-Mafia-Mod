package it.trapanimafia.realestate.bottega;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * How a player runs their shop (phase 22 [CO-48, CO-51, CO-53]): the hours, the prices, what is on the shelves, whether everything is in order. The quarter answers slowly: customers come back, or do
 * not. What the shop took before with nobody deciding anything is what it takes with everything in the middle. Pure.
 *
 * @param fedelta how faithful the customers are, from 0 to 100
 * @param registro what was left of the last days, the newest first, in cents
 */
public record Gestione(Orario orario, int prezzi, Assortimento assortimento, boolean domenica, boolean inRegola, double fedelta, List<Long> registro, long ultimo) {
	/** When one is there. */
	public enum Orario {
		/** Morning and afternoon, with the pause. */
		CLASSICO(1.0, 1.0), CONTINUATO(1.06, 1.35), SERALE(1.05, 1.3), CORTO(0.72, 0.65);

		/** The customers it brings, and what it costs to be there. */
		final double clienti, fatica;

		Orario(double customers, double effort) {
			clienti = customers;
			fatica = effort;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		/** The hours of a day, as pairs from-to. */
		public double[] ore() {
			return switch (this) {
				case CLASSICO -> new double[] {8.5, 13, 16.5, 20};
				case CONTINUATO -> new double[] {8.5, 20};
				case SERALE -> new double[] {10, 13, 17, 23};
				case CORTO -> new double[] {8.5, 13};
			};
		}
	}

	public enum Assortimento {
		ESSENZIALE(0.82, 0.8), NORMALE(1, 1), RICCO(1.11, 1.36), DEL_TERRITORIO(1.08, 1.14);

		final double clienti, costo;

		Assortimento(double customers, double cost) {
			clienti = customers;
			costo = cost;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** The prices one may ask, in hundredths of those of the others; what staying in order costs in a day, in cents; the fines. */
	public static final int[] PREZZI = {90, 100, 110, 125};
	public static final long REGOLA = 350, MULTA_PREZZI = 5_160, MULTA_IGIENE = 10_000;
	static final int GIORNI = 7;

	public static final Codec<Gestione> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Orario::valueOf, Orario::name).optionalFieldOf("orario", Orario.CLASSICO).forGetter(Gestione::orario), Codec.INT.optionalFieldOf("prezzi", 100).forGetter(Gestione::prezzi),
			Codec.STRING.xmap(Assortimento::valueOf, Assortimento::name).optionalFieldOf("assortimento", Assortimento.NORMALE).forGetter(Gestione::assortimento), Codec.BOOL.optionalFieldOf("domenica", false).forGetter(Gestione::domenica),
			Codec.BOOL.optionalFieldOf("in_regola", true).forGetter(Gestione::inRegola), Codec.DOUBLE.optionalFieldOf("fedelta", 50.0).forGetter(Gestione::fedelta), Codec.LONG.listOf().optionalFieldOf("registro", List.of()).forGetter(Gestione::registro),
			Codec.LONG.optionalFieldOf("ultimo", -1L).forGetter(Gestione::ultimo)).apply(i, Gestione::new));

	public static final Gestione NUOVA = new Gestione(Orario.CLASSICO, 100, Assortimento.NORMALE, false, true, 50, List.of(), -1);

	/** What a day has made: the takings, what went out, what is left; the fine, by its name, or null. */
	public record Giornata(Gestione dopo, long incasso, long spese, long resta, String multa) {
	}

	public Gestione con(Orario o) {
		return new Gestione(o, prezzi, assortimento, domenica, inRegola, fedelta, registro, ultimo);
	}

	public Gestione con(int pct) {
		return new Gestione(orario, pct, assortimento, domenica, inRegola, fedelta, registro, ultimo);
	}

	public Gestione con(Assortimento a) {
		return new Gestione(orario, prezzi, a, domenica, inRegola, fedelta, registro, ultimo);
	}

	public Gestione laDomenica(boolean open) {
		return new Gestione(orario, prezzi, assortimento, open, inRegola, fedelta, registro, ultimo);
	}

	public Gestione regola(boolean inOrder) {
		return new Gestione(orario, prezzi, assortimento, domenica, inOrder, fedelta, registro, ultimo);
	}

	/** How a trade goes in a month, one being the middle of the year: the toys and the clothes at Christmas and in the sales, the flowers for the Dead, the ice creams in August. */
	public static double mese(PoiKind kind, long day) {
		int m = Tempo.mese(day);
		return switch (kind) {
			case CLOTHES, SHOES, JEWELRY, GIFT, BOOKS, ELECTRONICS -> m == 12 ? 1.45 : m == 1 || m == 7 ? 1.2 : m == 2 || m == 11 || m == 8 ? 0.85 : 0.96;
			case FLORIST -> CityCalendar.cycleDay(day) == CityCalendar.MORTI_DAY || CityCalendar.cycleDay(day) == CityCalendar.MORTI_DAY - 1 ? 2.4 : m == 5 ? 1.2 : 0.92;
			case ICE_CREAM, BAR, CAFE, RESTAURANT, PUB, FAST_FOOD -> m == 8 ? 1.4 : m == 7 ? 1.3 : m == 6 || m == 9 ? 1.1 : m <= 2 || m == 11 ? 0.78 : 0.94;
			case PASTRY -> m == 12 || m == 4 ? 1.3 : m == 8 ? 0.9 : 0.97;
			default -> m == 12 ? 1.12 : m == 8 ? 0.94 : 1;
		};
	}

	/**
	 * How faithful the customers would be if things went on so: dear prices send them away, a well filled shop, open when one needs it and in order, brings them back.
	 */
	double meta() {
		double t = 50 + (100 - prezzi) * 1.1 + (assortimento.clienti - 1) * 90 + (orario.clienti - 1) * 60 + (domenica ? 5 : 0) + (inRegola ? 3 : -4);
		return Math.clamp(t, 2, 98);
	}

	/** Whether the shop is open on a day. */
	public boolean aperta(long day) {
		return domenica || CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day);
	}

	/**
	 * A day of work.
	 *
	 * @param base what the shop made in a day before one decided anything: takings less expenses with everything in the middle
	 * @param employed whether somebody is employed: the long hours weigh less
	 */
	public Giornata lavora(String key, PoiKind kind, long base, long day, boolean employed) {
		double faith = fedelta + (meta() - fedelta) * 0.12;
		// the takings are about three times what is left at the end; six days carry the seventh
		double customers = orario.clienti * assortimento.clienti * (0.55 + 0.9 * faith / 100) * Math.pow(100.0 / prezzi, 1.25) * mese(kind, day) * (CityCalendar.weekday(day) == 5 ? 1.18 : 1) * (0.92 + Math.floorMod(CityHash.mix(key.hashCode() * 31L ^ day * 7_919L), 17L) / 100.0);
		boolean open = aperta(day);
		if (open && CityCalendar.weekday(day) == 6) {
			customers *= 0.55;
		}
		long takings = open ? Math.round(base * 3 * 7 / 6.0 * customers * prezzi / 100.0) : 0;
		double goods = 1.46 * 7 / 6.0 * (open ? customers : 0) * (0.72 + 0.28 * assortimento.costo), there = 0.5 * assortimento.costo + (open ? 0.17 * (orario.fatica - 1) * (employed ? 0.5 : 1) + (CityCalendar.weekday(day) == 6 ? 0.4 : 0) : 0);
		long spent = Math.round(base * (goods + there)) + (inRegola ? REGOLA : 0);
		String fine = null;
		if (!inRegola && open && Math.floorMod(CityHash.mix(key.hashCode() * 0x9E3779B1L ^ day * 6_151L), 100L) < 6) {
			fine = Math.floorMod(day, 2L) == 0 ? "prezzi" : "igiene";
			spent += fine.equals("prezzi") ? MULTA_PREZZI : MULTA_IGIENE;
			faith -= 6;
		}
		long left = takings - spent;
		List<Long> book = new ArrayList<>(registro);
		book.addFirst(left);
		return new Giornata(new Gestione(orario, prezzi, assortimento, domenica, inRegola, Math.clamp(faith, 0, 100), List.copyOf(book.subList(0, Math.min(GIORNI, book.size()))), day), takings, spent, left, fine);
	}
}
