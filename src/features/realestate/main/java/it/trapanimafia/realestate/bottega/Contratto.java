package it.trapanimafia.realestate.bottega;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * The lease of a shop (phase 22 [CO-50]): six years and six more, a deposit of three months, six months of notice for who leaves; after three months without a cent one is out. When the landlord does
 * not renew they say so a year before and pay eighteen months of rent for the customers one leaves there. A month of the calendar is a twelfth of a cycle. Pure.
 *
 * @param numero the number the shop goes by where the others have that of the map: less than nothing
 * @param canone for a day, in cents; {@code insoluti} the days not paid in a row; {@code disdetta} the day one leaves, or -1
 */
public record Contratto(long numero, String chi, String fronte, PoiKind mestiere, String nome, long canone, long dal, long al, long deposito, int insoluti, int metri, int x, int z, String via, long disdetta) {
	/** The trades one may start with, and what the furniture and the first goods cost, in cents. */
	public record Inizio(PoiKind mestiere, long cent, String insegna, String vetrina) {
	}

	public static final List<Inizio> MESTIERI = List.of(new Inizio(PoiKind.BAR, 260_000, "bar", "bar"), new Inizio(PoiKind.BAKERY, 280_000, "panificio", "pane"), new Inizio(PoiKind.PASTRY, 250_000, "pasticceria", "dolci"),
			new Inizio(PoiKind.ICE_CREAM, 240_000, "gelateria", "gelati"), new Inizio(PoiKind.CLOTHES, 170_000, "sarta", "abiti"), new Inizio(PoiKind.BOOKS, 130_000, "libreria", "libri"), new Inizio(PoiKind.HARDWARE, 150_000, "ferramenta", "ferramenta"),
			new Inizio(PoiKind.FLORIST, 110_000, "fiori", "fiori"));

	public static final int ANNI = 6, DURATA = ANNI * CityCalendar.CYCLE;
	/** Three months, six months, a year, eighteen months: in days of the calendar. */
	public static final int TRE_MESI = CityCalendar.CYCLE / 4, SEI_MESI = CityCalendar.CYCLE / 2, UN_ANNO = CityCalendar.CYCLE, DICIOTTO_MESI = CityCalendar.CYCLE * 3 / 2;
	/** How faithful the customers of a shop that opens today are: they have yet to come. */
	public static final double CLIENTI_NUOVI = 16;
	/** What a euro of a real rent is in the game, as for the homes: a fifteenth. */
	private static final double SCALA = 15;

	private static final Codec<PoiKind> KIND = Codec.STRING.xmap(PoiKind::valueOf, PoiKind::name);
	public static final Codec<Contratto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("numero").forGetter(Contratto::numero), Codec.STRING.fieldOf("chi").forGetter(Contratto::chi),
			Codec.STRING.fieldOf("fronte").forGetter(Contratto::fronte), KIND.fieldOf("mestiere").forGetter(Contratto::mestiere), Codec.STRING.fieldOf("nome").forGetter(Contratto::nome),
			Codec.LONG.fieldOf("canone").forGetter(Contratto::canone), Codec.LONG.fieldOf("dal").forGetter(Contratto::dal), Codec.LONG.fieldOf("al").forGetter(Contratto::al),
			Codec.LONG.fieldOf("deposito").forGetter(Contratto::deposito), Codec.INT.optionalFieldOf("insoluti", 0).forGetter(Contratto::insoluti), Codec.INT.fieldOf("metri").forGetter(Contratto::metri),
			Codec.INT.fieldOf("x").forGetter(Contratto::x), Codec.INT.fieldOf("z").forGetter(Contratto::z), Codec.STRING.fieldOf("via").forGetter(Contratto::via),
			Codec.LONG.optionalFieldOf("disdetta", -1L).forGetter(Contratto::disdetta)).apply(i, Contratto::new));

	public static Inizio inizio(PoiKind trade) {
		return MESTIERI.stream().filter(m -> m.mestiere == trade).findFirst().orElse(null);
	}

	/** The square metres of the shop of a house of so many, all its floors: the ground floor, less the stairs and what the other shops of it have. */
	public static int metri(int all, int high) {
		int floors = Math.max(1, Math.round(high / 4f));
		return Math.clamp(Math.round(all / (float) floors * 0.6f), 24, 140);
	}

	/** Euros a month for a square metre: from eight to fourteen in the city by the street, from four to six in the towns; by the sea a fifth more in summer. */
	public static double tariffa(String via, boolean town, long seed, boolean sea, long day) {
		double own = Math.floorMod(seed, 100L) / 100.0;
		double base = town ? 4 + 2 * own : switch (via) {
			case "Via Giovanbattista Fardella" -> 13 + own;
			case "Corso Vittorio Emanuele", "Via Torrearsa" -> 12.5 + own;
			case "Via Giuseppe Garibaldi", "Viale Regina Margherita" -> 11 + own;
			default -> 8 + 2 * own;
		};
		int m = Tempo.mese(day);
		return base * (sea && m >= 6 && m <= 9 ? 1.2 : 1);
	}

	/** The rent of a day, in cents. */
	public static long canone(int metres, double rate) {
		return Math.max(300, Math.round(metres * rate * 100 * 12 / CityCalendar.CYCLE / SCALA));
	}

	/** How much more or less than elsewhere one sells there: who pays for the street has the street. */
	public static double passaggio(double rate) {
		return Math.clamp(0.78 + (rate - 6) * 0.045, 0.7, 1.15);
	}

	public String chiave() {
		return "shop/" + numero;
	}

	public Contratto pagato() {
		return insoluti == 0 ? this : new Contratto(numero, chi, fronte, mestiere, nome, canone, dal, al, deposito, 0, metri, x, z, via, disdetta);
	}

	public Contratto nonPagato() {
		return new Contratto(numero, chi, fronte, mestiere, nome, canone, dal, al, deposito, insoluti + 1, metri, x, z, via, disdetta);
	}

	public Contratto lascia(long day) {
		return new Contratto(numero, chi, fronte, mestiere, nome, canone, dal, al, deposito, insoluti, metri, x, z, via, day + SEI_MESI);
	}

	public Contratto rinnovato() {
		return new Contratto(numero, chi, fronte, mestiere, nome, canone, dal, al + DURATA, deposito, insoluti, metri, x, z, via, disdetta);
	}

	/** Whether at the end of the six years the landlord wants the shop back: one in six, always the same for the same end. */
	public boolean nonRinnova() {
		return Math.floorMod(CityHash.mix(numero * 31 + al), 6L) == 0;
	}

	/** What happens on a day. */
	public enum Fatto {
		NIENTE, AVVISO_DISDETTA, RINNOVO, FINE_LOCATORE, FINE_MIA, SFRATTO
	}

	public Fatto fatto(long day) {
		if (insoluti >= TRE_MESI) {
			return Fatto.SFRATTO;
		}
		if (disdetta >= 0 && day >= disdetta) {
			return Fatto.FINE_MIA;
		}
		if (day >= al) {
			return nonRinnova() ? Fatto.FINE_LOCATORE : Fatto.RINNOVO;
		}
		return day == al - UN_ANNO && nonRinnova() ? Fatto.AVVISO_DISDETTA : Fatto.NIENTE;
	}
}
