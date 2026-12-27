package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Of which of the two associations who plays is, if of any, and what they have done with both (phase 29 [AR-42]): one may leave one and join the other, and what one has done stays done. Pure.
 *
 * @param di     "alba", "zampa" or nothing; {@code fino} the day the fee runs out
 * @param tavolo the last Saturday one has said something at the table, {@code giro} the last day one has gone counting, {@code serata} the last evening of questions
 */
record Socio(String di, long fino, int rilasci, int serate, int censimenti, int specie, int accordi, long tavolo, long giro, long serata) {
	static final Socio NESSUNO = new Socio("", -1, 0, 0, 0, 0, 0, -1, -1, -1);
	static final Codec<Socio> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("di", "").forGetter(Socio::di), Codec.LONG.optionalFieldOf("fino", -1L).forGetter(Socio::fino),
			Codec.INT.optionalFieldOf("rilasci", 0).forGetter(Socio::rilasci), Codec.INT.optionalFieldOf("serate", 0).forGetter(Socio::serate), Codec.INT.optionalFieldOf("censimenti", 0).forGetter(Socio::censimenti),
			Codec.INT.optionalFieldOf("specie", 0).forGetter(Socio::specie), Codec.INT.optionalFieldOf("accordi", 0).forGetter(Socio::accordi), Codec.LONG.optionalFieldOf("tavolo", -1L).forGetter(Socio::tavolo),
			Codec.LONG.optionalFieldOf("giro", -1L).forGetter(Socio::giro), Codec.LONG.optionalFieldOf("serata", -1L).forGetter(Socio::serata)).apply(i, Socio::new));

	boolean di(Associazioni.Quale which, long day) {
		return di.equals(which.id()) && day < fino;
	}

	Socio iscrive(Associazioni.Quale which, long until) {
		return new Socio(which.id(), until, rilasci, serate, censimenti, specie, accordi, tavolo, giro, serata);
	}

	Socio lascia() {
		return new Socio("", -1, rilasci, serate, censimenti, specie, accordi, tavolo, giro, serata);
	}

	Socio rilascia() {
		return new Socio(di, fino, rilasci + 1, serate, censimenti, specie, accordi, tavolo, giro, serata);
	}

	Socio risponde(long day, boolean well) {
		return new Socio(di, fino, rilasci, serate + (well ? 1 : 0), censimenti, specie, accordi, tavolo, giro, day);
	}

	Socio esce(long day) {
		return new Socio(di, fino, rilasci, serate, censimenti, specie, accordi, tavolo, day, serata);
	}

	/** A count handed in, with so many species: the best one is remembered. */
	Socio conta(int kinds) {
		return new Socio(di, fino, rilasci, serate, censimenti + 1, Math.max(specie, kinds), accordi, tavolo, giro, serata);
	}

	Socio siede(long day, boolean signed) {
		return new Socio(di, fino, rilasci, serate, censimenti, specie, accordi + (signed ? 1 : 0), day, giro, serata);
	}
}
