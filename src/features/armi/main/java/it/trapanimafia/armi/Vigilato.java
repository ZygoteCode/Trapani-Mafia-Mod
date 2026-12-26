package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * What whoever watches knows of somebody (phase 29 [AR-28, AR-31, AR-32]): shells and feathers found in the morning where nobody had seen anybody, the search a magistrate has signed, how many checks have gone well, until when one has to hand over what
 * one has when the licence is gone. Pure.
 *
 * @param perquisizione the morning they come, -1 when nobody has signed anything
 * @param visto         the last offence of the record that has been looked at
 * @param consegna      by which day what one has must be handed over, -1 when nothing must
 */
record Vigilato(List<Elemento> elementi, long perquisizione, int controlli, int bene, int visto, long consegna) {
	/** Something that points at somebody: which of the violations, on which day. */
	record Elemento(String che, long giorno) {
		static final Codec<Elemento> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("che").forGetter(Elemento::che), Codec.LONG.fieldOf("giorno").forGetter(Elemento::giorno)).apply(i, Elemento::new));
	}

	static final Vigilato NESSUNO = new Vigilato(List.of(), -1, 0, 0, 0, -1);
	static final Codec<Vigilato> CODEC = RecordCodecBuilder.create(i -> i.group(Elemento.CODEC.listOf().optionalFieldOf("elementi", List.of()).forGetter(Vigilato::elementi), Codec.LONG.optionalFieldOf("perquisizione", -1L).forGetter(Vigilato::perquisizione),
			Codec.INT.optionalFieldOf("controlli", 0).forGetter(Vigilato::controlli), Codec.INT.optionalFieldOf("bene", 0).forGetter(Vigilato::bene), Codec.INT.optionalFieldOf("visto", 0).forGetter(Vigilato::visto),
			Codec.LONG.optionalFieldOf("consegna", -1L).forGetter(Vigilato::consegna)).apply(i, Vigilato::new));
	/** How many it takes for a magistrate to sign, how long each counts, after how many days they come and between which hours. */
	static final int BASTANO, DURANO, DOPO;
	static final double DALLE, ALLE;

	static {
		JsonObject p = Dati.leggi("vigilanza").getAsJsonObject("perquisizione");
		BASTANO = p.get("elementi").getAsInt();
		DURANO = p.get("durano").getAsInt();
		DOPO = p.get("dopo").getAsInt();
		DALLE = p.get("dalle").getAsDouble();
		ALLE = p.get("alle").getAsDouble();
	}

	Vigilato {
		elementi = List.copyOf(elementi);
	}

	/** One more thing found, at most one of a kind a day; old ones are forgotten. */
	Vigilato elemento(String what, long day) {
		List<Elemento> all = new ArrayList<>(elementi.stream().filter(e -> day - e.giorno < DURANO).toList());
		if (all.stream().noneMatch(e -> e.che.equals(what) && e.giorno == day)) {
			all.add(new Elemento(what, day));
		}
		return new Vigilato(all, perquisizione, controlli, bene, visto, consegna);
	}

	/** How many still count. */
	int validi(long day) {
		return (int) elementi.stream().filter(e -> day - e.giorno < DURANO).count();
	}

	/** Whether there is enough for a magistrate: three things at least, and nobody has signed yet. */
	boolean basta(long day) {
		return perquisizione < 0 && validi(day) >= BASTANO;
	}

	Vigilato firmata(long day) {
		return new Vigilato(elementi, day + DOPO, controlli, bene, visto, consegna);
	}

	/** They have been: what there was has become a charge, or nothing. */
	Vigilato eseguita() {
		return new Vigilato(List.of(), -1, controlli, bene, visto, consegna);
	}

	Vigilato controllo(boolean well) {
		return new Vigilato(elementi, perquisizione, controlli + 1, bene + (well ? 1 : 0), visto, consegna);
	}

	Vigilato visto(int offence) {
		return new Vigilato(elementi, perquisizione, controlli, bene, Math.max(visto, offence), consegna);
	}

	Vigilato consegna(long day) {
		return new Vigilato(elementi, perquisizione, controlli, bene, visto, day);
	}
}
