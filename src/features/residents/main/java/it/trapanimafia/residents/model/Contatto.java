package it.trapanimafia.residents.model;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.EnumMap;
import java.util.Map;

/**
 * When the hand touches the thing (phase 15 [NC3-345]): for the gestures that strike, dig, stamp, the ticks of their round at which it happens, read off the clips (GestiClips), and what one hears then. The
 * noise is made by each one's screen while it draws the gesture, so that it falls where the hand falls; who has something else happen at that moment asks here and not to a number of their own.
 */
public enum Contatto {
	FILTRO(Gesto.BATTE_FILTRO, SoundEvents.WOODEN_BUTTON_CLICK_ON, 0.7f, 1.25f, 9, 17, 24),
	TAZZINA(Gesto.SERVE, SoundEvents.DECORATED_POT_INSERT, 0.35f, 1.8f, 16),
	TIMBRO(Gesto.TIMBRA, SoundEvents.WOODEN_BUTTON_CLICK_OFF, 0.4f, 0.7f, 4, 12),
	PALA(Gesto.SPALA, SoundEvents.SHOVEL_FLATTEN.value(), 0.35f, 0.9f, 10),
	CARTA(Gesto.GIOCA_CARTA, SoundEvents.WOODEN_BUTTON_CLICK_ON, 0.6f, 0.9f, 15),
	TASTI(Gesto.BATTE_A_MACCHINA, SoundEvents.STONE_BUTTON_CLICK_OFF, 0.16f, 1.9f, 0, 5, 10, 15),
	PENNELLO(Gesto.DIPINGE, SoundEvents.BRUSH_GENERIC, 0.2f, 1.2f, 4, 20),
	DITA(Gesto.TAMBURELLA, SoundEvents.WOODEN_BUTTON_CLICK_OFF, 0.12f, 1.6f, 3, 6, 9),
	COPERCHIO(Gesto.BAULE, SoundEvents.CHEST_OPEN, 0.4f, 1.2f, 8),
	MARTELLETTO(Gesto.AGGIUDICATO, SoundEvents.WOODEN_BUTTON_CLICK_ON, 1f, 0.6f, 10, 19);

	private static final Map<Gesto, Contatto> DI = new EnumMap<>(Gesto.class);

	static {
		for (Contatto c : values()) {
			DI.put(c.gesto, c);
		}
	}

	public final Gesto gesto;
	public final SoundEvent suono;
	public final float volume, altezza;
	private final int[] quando;

	Contatto(Gesto gesto, SoundEvent suono, float volume, float altezza, int... quando) {
		this.gesto = gesto;
		this.suono = suono;
		this.volume = volume;
		this.altezza = altezza;
		this.quando = quando;
	}

	/** That of a gesture; null when the hand touches nothing. */
	public static Contatto di(Gesto what) {
		return what == null ? null : DI.get(what);
	}

	/** The tick of the first touch, from the beginning of the gesture. */
	public int primo() {
		return quando[0];
	}

	/** Whether the hand touches between a time and the next, in ticks from the beginning; what is kept up goes round. */
	public boolean tocca(double before, double now) {
		if (now <= before) {
			return false;
		}
		int round = gesto.ticks();
		for (int at : quando) {
			if (gesto.once() ? before < at && now >= at : Math.floor((now - at) / round) > Math.floor((before - at) / round)) {
				return true;
			}
		}
		return false;
	}
}
