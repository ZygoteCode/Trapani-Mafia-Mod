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
	/** In the country: wings that go off, something through a bush; and the voice of each animal that has one. */
	static SoundEvent FRULLO, FRUSCIO;
	/** The dog, its whistle, the flask; the horn of a drive: it begins, it is over, everybody still. */
	static SoundEvent ANNUSA, ANSIMA, FISCHIO, VERSA, CORNO_INIZIO, CORNO_FINE, CORNO_FERMA;
	/** A box in the stubble that says what a quail says. */
	static SoundEvent RICHIAMO;
	/** In the room of the young: the string of a toy bow, a rubber cup on straw. */
	static SoundEvent CORDA, VENTOSA;
	static final java.util.Map<String, SoundEvent> VERSI = new java.util.HashMap<>();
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
		CORDA = TrapaniSounds.register("corda_arco");
		VENTOSA = TrapaniSounds.register("ventosa_paglia");
		FOGLIO = TrapaniSounds.register("foglio_esame");
		TONO = TrapaniSounds.register("tono_visita");
		MACCHINA = TrapaniSounds.register("macchina_piattelli");
		PIATTELLO = TrapaniSounds.register("piattello_rotto");
		FRULLO = TrapaniSounds.register("frullo_ali");
		FRUSCIO = TrapaniSounds.register("fruscio_macchia");
		ANNUSA = TrapaniSounds.register("cane_annusa");
		ANSIMA = TrapaniSounds.register("cane_ansima");
		FISCHIO = TrapaniSounds.register("fischio_cane");
		VERSA = TrapaniSounds.register("termos_versa");
		CORNO_INIZIO = TrapaniSounds.register("corno_inizio");
		CORNO_FINE = TrapaniSounds.register("corno_fine");
		CORNO_FERMA = TrapaniSounds.register("corno_ferma");
		RICHIAMO = TrapaniSounds.register("richiamo_elettronico");
		for (Fauna.Specie s : Fauna.tutte()) {
			if (!s.verso().isEmpty()) {
				VERSI.put(s.id(), TrapaniSounds.register("verso_" + s.verso()));
			}
		}
	}
}
