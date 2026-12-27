package it.trapanimafia.quotidiano.animali;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * How somebody's cat or dog is getting on (phase 32 [AD-55]): on which day it last ate from their hand, was stroked, was taken out, was at the vet's. It can be cross, it can sulk; it cannot fall ill, run off or die. Pure.
 */
public record Cura(int id, long cibo, long carezza, long uscita, long visita, int affetto) {
	static final Codec<Cura> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("id").forGetter(Cura::id), Codec.LONG.fieldOf("cibo").forGetter(Cura::cibo), Codec.LONG.fieldOf("carezza").forGetter(Cura::carezza), Codec.LONG.fieldOf("uscita").forGetter(Cura::uscita),
			Codec.LONG.fieldOf("visita").forGetter(Cura::visita), Codec.INT.optionalFieldOf("affetto", 0).forGetter(Cura::affetto)).apply(i, Cura::new));

	/** From the best to the worst. */
	public enum Umore {
		FELICE, BENE, COSI, IMBRONCIATO;

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Every how many days it goes to the vet: once a year of the game. */
	public static final int ANNO = 28;

	/** Of one that has just come home: fed, stroked, seen by the vet, and a little shy. */
	static Cura nuova(int id, long day) {
		return new Cura(id, day, day, day, day, 0);
	}

	/** From nought to a hundred. */
	public int animo(long day) {
		long hungry = Math.max(0, day - cibo - 1), alone = Math.max(0, day - carezza - 1), shut = Math.max(0, day - uscita - 2);
		return (int) Math.clamp(78 + affetto / 2 - 9 * hungry - 5 * alone - 4 * shut, 8, 100);
	}

	public Umore umore(long day) {
		int a = animo(day);
		return a >= 84 ? Umore.FELICE : a >= 62 ? Umore.BENE : a >= 36 ? Umore.COSI : Umore.IMBRONCIATO;
	}

	public boolean visitaScaduta(long day) {
		return day - visita > ANNO;
	}

	Cura mangia(long day) {
		return new Cura(id, day, carezza, uscita, visita, cibo == day ? affetto : Math.min(44, affetto + 1));
	}

	Cura accarezzata(long day) {
		return new Cura(id, cibo, day, uscita, visita, carezza == day ? affetto : Math.min(44, affetto + 1));
	}

	Cura uscita_(long day) {
		return new Cura(id, cibo, carezza, day, visita, uscita == day ? affetto : Math.min(44, affetto + 2));
	}

	Cura visitata(long day) {
		return new Cura(id, cibo, carezza, uscita, day, affetto);
	}
}
