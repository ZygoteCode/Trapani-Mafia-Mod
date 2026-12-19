package it.trapanimafia.residents.model;

import java.util.SplittableRandom;

/**
 * The number of the painted skin somebody had before {@link Aspetto} drew everybody by themselves. No picture has that number any more; but the saved censuses have the field, and a
 * new one must draw the same random numbers as before here, or the same world would get other citizens.
 */
public final class Appearance {
	public static final int MALE_YOUNG = 0, MALE_ADULT = 16, MALE_ELDER = 32;
	public static final int FEMALE_YOUNG = 44, FEMALE_ADULT = 60, FEMALE_ELDER = 76;
	public static final int CHILD_BOY = 88, CHILD_GIRL = 94;
	public static final int POLIZIA_M = 100, POLIZIA_F = 101, CARABINIERE_M = 102, CARABINIERE_F = 103;
	public static final int VIGILE_M = 104, VIGILE_F = 105, MEDICO_M = 106, MEDICO_F = 107;
	public static final int INFERMIERE_M = 108, INFERMIERE_F = 109, PRETE = 110, PESCATORE_A = 111, PESCATORE_B = 112;
	public static final int BARISTA_M = 113, BARISTA_F = 114, CUOCO = 115, TOGA_M = 116, TOGA_F = 117;
	public static final int FINANZIERE = 118, PORTUALE = 119, TOURIST = 120;

	private Appearance() {
	}

	/** The number for a resident: one for each uniform, for everybody else one of those of their age. */
	public static int pick(Profession job, boolean female, int age, SplittableRandom rng) {
		int uniform = switch (job) {
			case POLIZIOTTO -> female ? POLIZIA_F : POLIZIA_M;
			case CARABINIERE -> female ? CARABINIERE_F : CARABINIERE_M;
			case VIGILE -> female ? VIGILE_F : VIGILE_M;
			case MEDICO -> female ? MEDICO_F : MEDICO_M;
			case INFERMIERE -> female ? INFERMIERE_F : INFERMIERE_M;
			case PRETE -> PRETE;
			case PESCATORE, SALINARO -> rng.nextBoolean() ? PESCATORE_A : PESCATORE_B;
			case BARISTA -> female ? BARISTA_F : BARISTA_M;
			case RISTORATORE -> rng.nextInt(3) == 0 ? CUOCO : -1;
			case MAGISTRATO -> female ? TOGA_F : TOGA_M;
			case FINANZIERE -> FINANZIERE;
			case PORTUALE -> PORTUALE;
			default -> -1;
		};
		if (uniform >= 0) {
			return uniform;
		}
		if (age < 12) {
			return female ? CHILD_GIRL + rng.nextInt(6) : CHILD_BOY + rng.nextInt(6);
		}
		if (age < 30) {
			return (female ? FEMALE_YOUNG : MALE_YOUNG) + rng.nextInt(16);
		}
		if (age < 65) {
			return (female ? FEMALE_ADULT : MALE_ADULT) + rng.nextInt(16);
		}
		return (female ? FEMALE_ELDER : MALE_ELDER) + rng.nextInt(12);
	}
}
