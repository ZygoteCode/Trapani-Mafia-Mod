package it.trapanimafia.forze;

import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.forze.Orario.Squillo;
import it.trapanimafia.forze.Rumori.Rumore;
import net.minecraft.sounds.SoundEvent;

import java.util.EnumMap;
import java.util.Map;

/** The sounds of the barracks (phase 28), made from nothing by tools/gen_suoni.py: the calls are tunes of ours. */
public final class ForzeSuoni {
	private static final Map<Squillo, SoundEvent> SQUILLI = new EnumMap<>(Squillo.class);
	private static final Map<Rumore, SoundEvent> RUMORI = new EnumMap<>(Rumore.class);

	/** The slow piece for the wreath, the bugle for the fallen; the three of the band: at a run, standing in the square, before it goes. All of them tunes of ours. */
	public static SoundEvent CORONA, CADUTI, CORSA, PIAZZA, SALUTO;
	/** Many voices together, and many hands. */
	public static SoundEvent GIURO, APPLAUSI;
	/** The siren of the town, the pump at work, a thud from very far. */
	public static SoundEvent SIRENA, POMPA, LONTANO;

	private ForzeSuoni() {
	}

	static void register() {
		for (Squillo s : Squillo.values()) {
			SQUILLI.put(s, TrapaniSounds.register("squillo_" + s.id()));
		}
		for (Rumore r : Rumore.values()) {
			RUMORI.put(r, TrapaniSounds.register(r.id()));
		}
		CORONA = TrapaniSounds.register("cerimonia_corona");
		CADUTI = TrapaniSounds.register("cerimonia_silenzio");
		CORSA = TrapaniSounds.register("fanfara_corsa");
		PIAZZA = TrapaniSounds.register("fanfara_piazza");
		SALUTO = TrapaniSounds.register("fanfara_saluto");
		GIURO = TrapaniSounds.register("giuramento_grido");
		APPLAUSI = TrapaniSounds.register("applausi_piazza");
		SIRENA = TrapaniSounds.register("sirena_allerta");
		POMPA = TrapaniSounds.register("pompa_idrovora");
		LONTANO = TrapaniSounds.register("colpo_lontano");
	}

	public static SoundEvent di(Squillo s) {
		return SQUILLI.get(s);
	}

	public static SoundEvent di(Rumore r) {
		return RUMORI.get(r);
	}
}
