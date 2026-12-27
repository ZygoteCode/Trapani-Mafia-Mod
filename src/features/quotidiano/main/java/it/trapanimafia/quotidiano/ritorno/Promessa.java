package it.trapanimafia.quotidiano.ritorno;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Something one has said to who came to visit (phase 32 [NC2-21]): that one will stay out of trouble, that one will go and say sorry, that one will look for a job. It is kept or it is not; nobody is punished for it but the one who believed it.
 * Pure.
 */
public record Promessa(String cosa, String aChi, String verso, long dal, int reati, String esito) {
	public static final Codec<Promessa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("cosa").forGetter(Promessa::cosa), Codec.STRING.fieldOf("a_chi").forGetter(Promessa::aChi), Codec.STRING.optionalFieldOf("verso", "").forGetter(Promessa::verso),
			Codec.LONG.fieldOf("dal").forGetter(Promessa::dal), Codec.INT.fieldOf("reati").forGetter(Promessa::reati), Codec.STRING.optionalFieldOf("esito", "").forGetter(Promessa::esito)).apply(i, Promessa::new));

	public static final String ONESTO = "onesto", SCUSE = "scuse", LAVORO = "lavoro", MANTENUTA = "mantenuta", MANCATA = "mancata";
	/** Within how many days: to keep out of trouble, to say sorry, to find some work. */
	public static final int GIORNI_ONESTO = 14, GIORNI_SCUSE = 4, GIORNI_LAVORO = 4;

	public boolean aperta() {
		return esito.isEmpty();
	}

	/** One is out: from today it counts. */
	Promessa fuori(long day, int offences) {
		return new Promessa(cosa, aChi, verso, day, offences, esito);
	}

	Promessa finita(String how) {
		return new Promessa(cosa, aChi, verso, dal, reati, how);
	}

	/** How many days there are left. */
	public long restano(long day) {
		return dal + (cosa.equals(ONESTO) ? GIORNI_ONESTO : cosa.equals(SCUSE) ? GIORNI_SCUSE : GIORNI_LAVORO) - day;
	}

	/** How it stands on a day, with so many things on one's record: kept, not kept, or nothing yet. A new thing on the record undoes them all. */
	public String guarda(long day, int offences) {
		if (!aperta() || dal < 0) {
			return esito;
		}
		if (offences > reati) {
			return MANCATA;
		}
		return restano(day) < 0 ? cosa.equals(ONESTO) ? MANTENUTA : MANCATA : "";
	}
}
