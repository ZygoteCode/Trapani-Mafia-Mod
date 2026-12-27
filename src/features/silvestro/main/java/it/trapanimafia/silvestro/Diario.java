package it.trapanimafia.silvestro;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What somebody has done in the last days of a year (phase 31): how often they have been told, how often fined, what they have picked up. A new year begins with a clean page. Pure.
 *
 * @param anno    of which end of the year this is
 * @param avvisi  how often they have only been told; {@code multe} how often it was a ticket
 * @param spesi   what they have spent on what sparkles, in cents
 * @param negato  the day on which the shop has no more for them, because it was not for them
 */
record Diario(long anno, int avvisi, int multe, int scottature, int cani, int resti, long negato, long spesi) {
	static final Diario BIANCO = new Diario(-1, 0, 0, 0, 0, 0, -1, 0);
	static final Codec<Diario> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("anno", -1L).forGetter(Diario::anno), Codec.INT.optionalFieldOf("avvisi", 0).forGetter(Diario::avvisi),
			Codec.INT.optionalFieldOf("multe", 0).forGetter(Diario::multe), Codec.INT.optionalFieldOf("scottature", 0).forGetter(Diario::scottature), Codec.INT.optionalFieldOf("cani", 0).forGetter(Diario::cani),
			Codec.INT.optionalFieldOf("resti", 0).forGetter(Diario::resti), Codec.LONG.optionalFieldOf("negato", -1L).forGetter(Diario::negato), Codec.LONG.optionalFieldOf("spesi", 0L).forGetter(Diario::spesi)).apply(i, Diario::new));

	/** Which end of the year a day belongs to: the days before midnight and those after it are of the same one. */
	static long anno(long day) {
		return Math.floorDiv(day + 6, 28L);
	}

	/** The page of the end of the year a day is in: a clean one when it is another. */
	Diario del(long day) {
		return anno == anno(day) ? this : new Diario(anno(day), 0, 0, 0, 0, 0, -1, 0);
	}

	Diario avvisato() {
		return new Diario(anno, avvisi + 1, multe, scottature, cani, resti, negato, spesi);
	}

	Diario multato() {
		return new Diario(anno, avvisi, multe + 1, scottature, cani, resti, negato, spesi);
	}

	Diario scottato() {
		return new Diario(anno, avvisi, multe, scottature + 1, cani, resti, negato, spesi);
	}

	Diario cane() {
		return new Diario(anno, avvisi, multe, scottature, cani + 1, resti, negato, spesi);
	}

	Diario raccolto(int many) {
		return new Diario(anno, avvisi, multe, scottature, cani, resti + many, negato, spesi);
	}

	Diario speso(long cents) {
		return new Diario(anno, avvisi, multe, scottature, cani, resti, negato, spesi + cents);
	}

	Diario negato(long day) {
		return new Diario(anno, avvisi, multe, scottature, cani, resti, day, spesi);
	}
}
