package it.trapanimafia.armi;

import it.trapanimafia.core.TrapaniSounds;
import net.minecraft.sounds.SoundEvent;

/** The sounds of the module (phase 29 [AR-6]): made out of noise by tools/gen_suoni.py, thuds and never bangs. */
public final class ArmiSuoni {
	/** A shot at the range, one in the country, either from afar or through a pair of earmuffs. */
	public static SoundEvent TIRO, CACCIA, OVATTATO;
	/** In the offices: the stamp, a sheet of paper, the note of the visit. */
	static SoundEvent TIMBRO, FOGLIO, TONO;
	/** In the field of the clays: the arm of the machine, a clay in pieces. */
	static SoundEvent MACCHINA, PIATTELLO;
	static SoundEvent SICURA, VUOTO, APRE, CHIUDE, INFILA, VIA, DENTRO, BOSSOLO, SCATTI;

	private ArmiSuoni() {
	}

	static void register() {
		TIRO = TrapaniSounds.register("colpo_tiro");
		CACCIA = TrapaniSounds.register("colpo_caccia");
		OVATTATO = TrapaniSounds.register("colpo_ovattato");
		SICURA = TrapaniSounds.register("sicura_clic");
		VUOTO = TrapaniSounds.register("colpo_a_vuoto");
		APRE = TrapaniSounds.register("bascula_apre");
		CHIUDE = TrapaniSounds.register("bascula_chiude");
		INFILA = TrapaniSounds.register("colpo_infila");
		VIA = TrapaniSounds.register("caricatore_via");
		DENTRO = TrapaniSounds.register("caricatore_dentro");
		BOSSOLO = TrapaniSounds.register("bossolo_cade");
		SCATTI = TrapaniSounds.register("custodia_scatti");
		TIMBRO = TrapaniSounds.register("timbro_ufficio");
		FOGLIO = TrapaniSounds.register("foglio_esame");
		TONO = TrapaniSounds.register("tono_visita");
		MACCHINA = TrapaniSounds.register("macchina_piattelli");
		PIATTELLO = TrapaniSounds.register("piattello_rotto");
	}
}
