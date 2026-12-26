package it.trapanimafia.sanita;

import it.trapanimafia.core.TrapaniSounds;
import net.minecraft.sounds.SoundEvent;

/** The sounds of the health service (phase 27), made from nothing by tools/gen_suoni.py. */
public final class SanitaSuoni {
	public static final SoundEvent RESPIRO = TrapaniSounds.register("respiro_affannato"), BATTITO = TrapaniSounds.register("battito"), BIP = TrapaniSounds.register("bip_monitor"), PORTELLONI = TrapaniSounds.register("portelloni"),
			RUOTE = TrapaniSounds.register("ruote_barella"), RADIO = TrapaniSounds.register("radio_soccorso"), CHIAMATA = TrapaniSounds.register("chiamata_numero"), RONZIO = TrapaniSounds.register("ronzio_esame"),
			TAC = TrapaniSounds.register("anello_tac"), VAGITO = TrapaniSounds.register("vagito"), PALE = TrapaniSounds.register("pale_elicottero");

	private SanitaSuoni() {
	}

	static void register() {
		// the names above are registered as the class is read
	}
}
