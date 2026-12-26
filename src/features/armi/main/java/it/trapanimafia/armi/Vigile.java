package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Who plays as a volunteer warden (phase 29 [AR-29]): the day they asked, the day the Prefect signed, the mornings done, how often they were right. Pure.
 *
 * @param domanda -1 when nobody has asked; {@code decreto} -1 as long as nobody has signed
 * @param turno   the day of the last morning begun, {@code fatti} how many of its checks are done
 */
record Vigile(long domanda, long decreto, int servizi, int giusti, int sbagliati, int segnalazioni, long turno, int fatti) {
	static final Vigile NESSUNO = new Vigile(-1, -1, 0, 0, 0, 0, -1, 0);
	static final Codec<Vigile> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("domanda", -1L).forGetter(Vigile::domanda), Codec.LONG.optionalFieldOf("decreto", -1L).forGetter(Vigile::decreto),
			Codec.INT.optionalFieldOf("servizi", 0).forGetter(Vigile::servizi), Codec.INT.optionalFieldOf("giusti", 0).forGetter(Vigile::giusti), Codec.INT.optionalFieldOf("sbagliati", 0).forGetter(Vigile::sbagliati),
			Codec.INT.optionalFieldOf("segnalazioni", 0).forGetter(Vigile::segnalazioni), Codec.LONG.optionalFieldOf("turno", -1L).forGetter(Vigile::turno), Codec.INT.optionalFieldOf("fatti", 0).forGetter(Vigile::fatti)).apply(i, Vigile::new));
	/** How many days the Prefect takes, how many checks a morning has, what is given back for the petrol; between which hours one begins. */
	static final int ATTESA, CONTROLLI;
	static final long RIMBORSO;
	static final double DALLE, ALLE;

	static {
		JsonObject v = Dati.leggi("vigilanza").getAsJsonObject("volontari");
		ATTESA = v.get("attesa").getAsInt();
		CONTROLLI = v.get("controlli").getAsInt();
		RIMBORSO = v.get("rimborso").getAsLong();
		DALLE = v.get("dalle").getAsDouble();
		ALLE = v.get("alle").getAsDouble();
	}

	Vigile chiede(long day) {
		return new Vigile(day, -1, servizi, giusti, sbagliati, segnalazioni, turno, fatti);
	}

	Vigile firmato(long day) {
		return new Vigile(domanda, day, servizi, giusti, sbagliati, segnalazioni, turno, fatti);
	}

	/** The paper is taken back: somebody who watches does not poach. */
	Vigile revocato() {
		return new Vigile(-1, -1, servizi, giusti, sbagliati, segnalazioni, -1, 0);
	}

	Vigile segnala() {
		return new Vigile(domanda, decreto, servizi, giusti, sbagliati, segnalazioni + 1, turno, fatti);
	}

	Vigile comincia(long day) {
		return new Vigile(domanda, decreto, servizi, giusti, sbagliati, segnalazioni, day, 0);
	}

	/** One check more: right or wrong; with the last one the morning is done. */
	Vigile controllo(boolean right) {
		boolean last = fatti + 1 >= CONTROLLI;
		return new Vigile(domanda, decreto, servizi + (last ? 1 : 0), giusti + (right ? 1 : 0), sbagliati + (right ? 0 : 1), segnalazioni, turno, fatti + 1);
	}

	boolean inTurno(long day) {
		return decreto >= 0 && turno == day && fatti < CONTROLLI;
	}

	/** Whether somebody may ask: nobody who has a charge or a conviction on their record. */
	static boolean puo(boolean clean, boolean studied) {
		return clean && studied;
	}
}
