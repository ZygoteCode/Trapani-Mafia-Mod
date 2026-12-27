package it.trapanimafia.silvestro;

import it.trapanimafia.core.TrapaniSounds;
import net.minecraft.sounds.SoundEvent;

/** The sounds of the last night of the year (phase 31 [CB-9]), made from nothing by tools/gen_suoni.py: five bangs, what is left of them some streets away, whistles, sparks, a cork, a square that counts. */
public final class SilvestroSuoni {
	/** From the smallest to the loudest: {@code BOTTO[1]} to {@code BOTTO[5]}. */
	public static final SoundEvent[] BOTTO = new SoundEvent[6];
	/** One of them from afar, or from behind a shut window; the whole town at midnight, and before and after it. */
	public static SoundEvent LONTANO, ROMBO, ROMBO_RADO;
	public static SoundEvent TONFO, SIBILO, SFRIGOLIO, GETTO, MICCIA, CREPITIO;
	public static SoundEvent CARTA, TAPPO, CALICI, CONTO, AUGURI, SOFFIATORE, FILO, GUAITO;

	private SilvestroSuoni() {
	}

	static void register() {
		for (int k = 1; k < BOTTO.length; k++) {
			BOTTO[k] = TrapaniSounds.register("botto_" + k);
		}
		LONTANO = TrapaniSounds.register("botto_lontano");
		ROMBO = TrapaniSounds.register("rombo_festa");
		ROMBO_RADO = TrapaniSounds.register("rombo_rado");
		TONFO = TrapaniSounds.register("tonfo_tubo");
		SIBILO = TrapaniSounds.register("sibilo_razzo");
		SFRIGOLIO = TrapaniSounds.register("sfrigolio");
		GETTO = TrapaniSounds.register("getto_fontana");
		MICCIA = TrapaniSounds.register("miccia_botto");
		CREPITIO = TrapaniSounds.register("crepitio_cielo");
		CARTA = TrapaniSounds.register("schiocco_carta");
		TAPPO = TrapaniSounds.register("tappo_spumante");
		CALICI = TrapaniSounds.register("calici");
		CONTO = TrapaniSounds.register("conto_folla");
		AUGURI = TrapaniSounds.register("auguri_folla");
		SOFFIATORE = TrapaniSounds.register("soffiatore");
		FILO = TrapaniSounds.register("filo_acqua");
		GUAITO = TrapaniSounds.register("guaito");
	}
}
