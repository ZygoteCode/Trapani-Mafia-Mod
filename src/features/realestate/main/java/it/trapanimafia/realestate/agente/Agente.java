package it.trapanimafia.realestate.agente;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * Somebody on the way to be an estate agent, or who is one (phase 21 [CI-34 to CI-36]). Pure.
 *
 * @param lezioni how many lessons one has been to, {@code ultima} the day of the last
 * @param esame   the day one is sitting the examination of, 0 for none; {@code risposte} how many questions one has answered, {@code giuste} how many of them well
 * @param stima   what the city thinks of the agent, from 0 to 100
 */
public record Agente(Stadio stadio, int lezioni, long ultima, long esame, int risposte, int giuste, int stima, int vendute, long guadagnato, Incarico incarico) {
	public enum Stadio {
		CORSO, ESAME, ABILITATO
	}

	public static final Codec<Agente> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Stadio::valueOf, Stadio::name).fieldOf("stadio").forGetter(Agente::stadio), Codec.INT.optionalFieldOf("lezioni", 0).forGetter(Agente::lezioni),
			Codec.LONG.optionalFieldOf("ultima", -1L).forGetter(Agente::ultima), Codec.LONG.optionalFieldOf("esame", 0L).forGetter(Agente::esame), Codec.INT.optionalFieldOf("risposte", 0).forGetter(Agente::risposte), Codec.INT.optionalFieldOf("giuste", 0).forGetter(Agente::giuste),
			Codec.INT.optionalFieldOf("stima", 50).forGetter(Agente::stima), Codec.INT.optionalFieldOf("vendute", 0).forGetter(Agente::vendute), Codec.LONG.optionalFieldOf("guadagnato", 0L).forGetter(Agente::guadagnato),
			Incarico.CODEC.optionalFieldOf("incarico").forGetter(a -> Optional.ofNullable(a.incarico))).apply(i, (s, l, u, e, r, g, t, v, q, k) -> new Agente(s, l, u, e, r, g, t, v, q, k.orElse(null))));

	public static final Agente ISCRITTO = new Agente(Stadio.CORSO, 0, -1, 0, 0, 0, 50, 0, 0, null);

	/** Whether there is a lesson today. */
	public boolean lezione(long day) {
		return stadio == Stadio.CORSO && ultima < day;
	}

	/** The answer to the question of the lesson, right or wrong: one has been there. */
	public Agente impara(long day) {
		int n = lezioni + 1;
		return new Agente(n >= Esame.LEZIONI ? Stadio.ESAME : Stadio.CORSO, n, day, 0, 0, 0, stima, vendute, guadagnato, incarico);
	}

	/** Whether one may sit the examination: once the course is done, and not before some days after having failed it. */
	public boolean puoEsame(long day) {
		return stadio == Stadio.ESAME && esame == 0 && day > ultima;
	}

	public Agente comincia(long day) {
		return new Agente(stadio, lezioni, ultima, day, 0, 0, stima, vendute, guadagnato, incarico);
	}

	/** One more answer; at the tenth one passes or does not. */
	public Agente risponde(boolean right, long day) {
		int n = risposte + 1, good = giuste + (right ? 1 : 0);
		if (n < Esame.DOMANDE) {
			return new Agente(stadio, lezioni, ultima, esame, n, good, stima, vendute, guadagnato, incarico);
		}
		return good >= Esame.SUFFICIENTE ? new Agente(Stadio.ABILITATO, lezioni, day, 0, n, good, stima, vendute, guadagnato, incarico) : new Agente(stadio, lezioni, day + Esame.RIPROVA - 1, 0, n, good, stima, vendute, guadagnato, incarico);
	}

	public Agente con(Incarico k) {
		return new Agente(stadio, lezioni, ultima, esame, risposte, giuste, stima, vendute, guadagnato, k);
	}

	public Agente stimaPiu(int d) {
		return new Agente(stadio, lezioni, ultima, esame, risposte, giuste, Math.clamp(stima + d, 0, 100), vendute, guadagnato, incarico);
	}

	public Agente vende(long earned, int esteem) {
		return new Agente(stadio, lezioni, ultima, esame, risposte, giuste, Math.clamp(stima + esteem, 0, 100), vendute + 1, guadagnato + earned, null);
	}
}
