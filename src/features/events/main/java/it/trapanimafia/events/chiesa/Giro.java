package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * What a player is doing for a parish (phase 23 [CC-14 to CC-16, CC-31]): the round of the bakeries and of the trattorias before they close, or a parcel to somebody who cannot come down. Pure.
 *
 * @param tipo  "invenduto", "pacco", "tavola" (the plates of the lunch), "te" (the hot tea of a cold night); {@code tappe} where one still has to go, the last being the end; {@code raccolte} how many crates one has
 */
public record Giro(String tipo, long parrocchia, List<Tappa> tappe, int raccolte, double entro, long chi) {
	public record Tappa(String nome, int x, int z) {
		static final Codec<Tappa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("nome").forGetter(Tappa::nome), Codec.INT.fieldOf("x").forGetter(Tappa::x), Codec.INT.fieldOf("z").forGetter(Tappa::z)).apply(i, Tappa::new));
	}

	public static final Codec<Giro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("tipo").forGetter(Giro::tipo), Codec.LONG.fieldOf("parrocchia").forGetter(Giro::parrocchia), Tappa.CODEC.listOf().fieldOf("tappe").forGetter(Giro::tappe),
			Codec.INT.optionalFieldOf("raccolte", 0).forGetter(Giro::raccolte), Codec.DOUBLE.fieldOf("entro").forGetter(Giro::entro), Codec.LONG.optionalFieldOf("chi", 0L).forGetter(Giro::chi)).apply(i, Giro::new));

	/** When the shops give what is left, and by when it has to be in the parish. */
	public static final double DALLE = 18.5, ALLE = 20.5, DURA = 2.5;
	public static final int TAPPE = 3;
	private static final double ARRIVATO = 7, AL_TAVOLO = 3.4;

	/** Only the round of the shops ends where it began; the other stops are all alike. */
	private boolean torna() {
		return tipo.equals("invenduto");
	}

	/** The stop one has reached, by its place in the list; the last only when the others are done. Less than nothing: none. */
	public int arrivato(double x, double z) {
		for (int k = 0; k < tappe.size(); k++) {
			boolean end = k == tappe.size() - 1;
			if ((!end || tappe.size() == 1 || !torna()) && Math.hypot(tappe.get(k).x + 0.5 - x, tappe.get(k).z + 0.5 - z) < (tipo.equals("tavola") ? AL_TAVOLO : ARRIVATO)) {
				return k;
			}
		}
		return -1;
	}

	/** After a stop: null when it was the last. */
	public Giro senza(int k) {
		if (tappe.size() == 1) {
			return null;
		}
		List<Tappa> left = new ArrayList<>(tappe);
		left.remove(k);
		return new Giro(tipo, parrocchia, List.copyOf(left), raccolte + 1, entro, chi);
	}
}
