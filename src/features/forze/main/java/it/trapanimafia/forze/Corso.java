package it.trapanimafia.forze;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.forze.Quesiti.Serie;

import java.util.List;

/**
 * The two courses (phase 28 [FA-49]): eight steps to sit in the jet, eight to have the tiller of a boat; a step a day at the most, each to be passed before the next, and only after the last one what it is for. Those of the regiment are lent for
 * it. Pure.
 */
public record Corso(int volo, int mare, long ultimo) {
	public static final Corso NIENTE = new Corso(0, 0, Long.MIN_VALUE / 4);
	public static final Codec<Corso> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("volo").forGetter(Corso::volo), Codec.INT.fieldOf("mare").forGetter(Corso::mare), Codec.LONG.fieldOf("ultimo").forGetter(Corso::ultimo)).apply(i, Corso::new));

	public enum Ramo {
		VOLO, MARE;

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		static Ramo di(String id) {
			return id.equals("mare") ? MARE : VOLO;
		}
	}

	/** What one does in a step: sheets with questions, the bar, the screen of the simulator, a course through the gates, a swim. */
	enum Genere {
		FOGLI, RITMO, SIMULATORE, PORTE, NUOTO
	}

	/** A step: its name, what one does, which sheets or which course. */
	record Tappa(String id, Genere genere, Serie serie, String percorso) {
	}

	/** From which rank one is lent. */
	static final int GRADO = 1;
	private static final List<Tappa> VOLO = List.of(new Tappa("domanda", Genere.FOGLI, Serie.COLLOQUIO, ""), new Tappa("cielo", Genere.FOGLI, Serie.CIELO, ""), new Tappa("sedia", Genere.RITMO, null, ""), new Tappa("strumenti", Genere.FOGLI, Serie.STRUMENTI, ""),
			new Tappa("simulatore", Genere.SIMULATORE, null, ""), new Tappa("primo", Genere.PORTE, null, "primo"), new Tappa("naviga", Genere.PORTE, null, "naviga"), new Tappa("esame", Genere.PORTE, null, "esame")),
			MARE = List.of(new Tappa("domanda", Genere.FOGLI, Serie.COLLOQUIO, ""), new Tappa("venti", Genere.FOGLI, Serie.VENTI, ""), new Tappa("nuoto", Genere.NUOTO, null, ""), new Tappa("nodi", Genere.FOGLI, Serie.NODI, ""), new Tappa("carta", Genere.FOGLI, Serie.CARTA, ""),
					new Tappa("guardia", Genere.FOGLI, Serie.GUARDIA, ""), new Tappa("uscita", Genere.PORTE, null, "uscita"), new Tappa("esame", Genere.PORTE, null, "ritorno"));

	static List<Tappa> tappe(Ramo r) {
		return r == Ramo.VOLO ? VOLO : MARE;
	}

	/** How many steps of a course have been passed. */
	public int fatte(Ramo r) {
		return r == Ramo.VOLO ? volo : mare;
	}

	public boolean finito(Ramo r) {
		return fatte(r) >= tappe(r).size();
	}

	/** The step that comes now, or null when all have been passed. */
	Tappa ora(Ramo r) {
		return finito(r) ? null : tappe(r).get(fatte(r));
	}

	/** Whether one may try today: a step a day. */
	boolean puo(long day) {
		return day > ultimo;
	}

	/** One has tried the step of a course, and it went so: 0 badly, 1 so and so, 2 well. */
	Corso provata(Ramo r, long day, int vote) {
		int more = vote > 0 && !finito(r) ? 1 : 0;
		return new Corso(volo + (r == Ramo.VOLO ? more : 0), mare + (r == Ramo.MARE ? more : 0), day);
	}
}
