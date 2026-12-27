package it.trapanimafia.quotidiano.motori;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.core.UUIDUtil;

import java.util.UUID;

/**
 * The papers of a vehicle (phase 32 [AD-15, AD-16]): until which day its check-up, its policy and its tax are good. The years are those of the calendar of the game, four weeks long; what one buys here has had an owner before, so that the first
 * check-up is never far. Pure.
 */
public record Libretto(UUID id, long nato, long revisione, long polizza, long bollo, boolean fermo, int detto) {
	public static final Codec<Libretto> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("id").forGetter(Libretto::id), Codec.LONG.fieldOf("nato").forGetter(Libretto::nato), Codec.LONG.fieldOf("revisione").forGetter(Libretto::revisione),
			Codec.LONG.fieldOf("polizza").forGetter(Libretto::polizza), Codec.LONG.fieldOf("bollo").forGetter(Libretto::bollo), Codec.BOOL.optionalFieldOf("fermo", false).forGetter(Libretto::fermo),
			Codec.INT.optionalFieldOf("detto", 0).forGetter(Libretto::detto)).apply(i, Libretto::new));

	/** One of the three. */
	public enum Carta {
		REVISIONE, POLIZZA, BOLLO;

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final int ANNO = CityCalendar.CYCLE;
	/** How long before one is told, in days. */
	public static final int PRIMA = 3;

	/** Of a vehicle that has just come to somebody: three years old and some weeks, with half a year of policy and a year of tax paid. */
	public static Libretto nuovo(UUID id, long day) {
		long old = 3L * ANNO + Math.floorMod(CityHash.mix(id.getLeastSignificantBits() ^ id.getMostSignificantBits()), 20L), born = day - old;
		return new Libretto(id, born, born + (long) Dati.intero("motori", "revisione", "prima_dopo_anni") * ANNO, day + ANNO / 2, day + ANNO, false, 0);
	}

	/** The last day on which one of them is good. */
	public long fino(Carta c) {
		return switch (c) {
			case REVISIONE -> revisione;
			case POLIZZA -> polizza;
			case BOLLO -> bollo;
		};
	}

	/** How many days are left; under nought when it is over. */
	public long restano(Carta c, long day) {
		return fino(c) - day;
	}

	public boolean scaduta(Carta c, long day) {
		return day > fino(c);
	}

	/** Paid, or passed: from the day it would have ended if it has not yet, else from today; the tax always from where it ended, for a tax forgets nothing. */
	public Libretto rinnovata(Carta c, long day) {
		return switch (c) {
			case REVISIONE -> new Libretto(id, nato, Math.max(day, revisione) + (long) Dati.intero("motori", "revisione", "poi_ogni_anni") * ANNO, polizza, bollo, fermo, 0);
			case POLIZZA -> new Libretto(id, nato, revisione, Math.max(day, polizza) + ANNO / 2, bollo, false, 0);
			case BOLLO -> new Libretto(id, nato, revisione, polizza, bollo + ANNO, fermo, 0);
		};
	}

	public Libretto fermata(boolean stopped) {
		return new Libretto(id, nato, revisione, polizza, bollo, stopped, detto);
	}

	/** Which notices have been given: three days before, on the day, on the first day without; for each of the three. */
	Libretto avvisata(Carta c, int which) {
		return new Libretto(id, nato, revisione, polizza, bollo, fermo, detto | 1 << c.ordinal() * 3 + which);
	}

	/** The notice there is to give on a day for one of them, or -1: 0 some days before, 1 the last day, 2 when it is over. */
	int avviso(Carta c, long day) {
		long left = restano(c, day);
		int which = left < 0 ? 2 : left == 0 ? 1 : left <= PRIMA ? 0 : -1;
		return which >= 0 && (detto & 1 << c.ordinal() * 3 + which) == 0 ? which : -1;
	}

	// ------------------------------------------------------------------ what it costs

	/** Half a year of policy, in cents, by the class of merit: at the fourteenth, where one begins, it is the whole of the base; at the first it is half, at the last nearly the double. */
	public static long premio(VehicleType kind, int classe) {
		double year = Dati.numero("motori", "polizza", "base_anno", tipo(kind)), merit = classe <= 14 ? 0.5 + 0.5 * (classe - 1) / 13 : 1 + 0.9 * (classe - 14) / 4;
		return Math.round(year * merit / 2 / 100) * 100;
	}

	/** A year of tax, in cents; with what is asked of who is late. */
	public static long tassa(VehicleType kind, boolean late) {
		double kw = Dati.numero("motori", "bollo", "kw", tipo(kind)), due = Math.min(kw, 100) * Dati.numero("motori", "bollo", "al_kw") + Math.max(0, kw - 100) * Dati.numero("motori", "bollo", "oltre_100");
		return Math.round(due * (late ? 1 + Dati.numero("motori", "bollo", "mora") : 1));
	}

	/** Under which name a vehicle is in the figures. */
	static String tipo(VehicleType kind) {
		return switch (kind) {
			case MOTORINO, MOTOCARRO, FUORISTRADA, CAMION, TRATTORE -> kind.id();
			default -> "utilitaria";
		};
	}

	/** Whether there is anything to pay for one of them: a scooter and a tractor have no tax of ours. */
	public static boolean serve(VehicleType kind, Carta c) {
		return c != Carta.BOLLO || tassa(kind, false) > 0;
	}
}
