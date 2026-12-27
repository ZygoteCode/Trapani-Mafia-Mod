package it.trapanimafia.residents.model;

import java.util.List;

/** What the body of one citizen has and that of another has not: the bones of the model that show it. */
public enum Parte {
	NASO("naso"), NASO_GRANDE("naso_grande"), NASO_LUNGO("naso_lungo"), ORECCHIE("orecchie"),
	/** The hair below the nape, the perm, the bun, the pony tail, the plaits. */
	CHIOMA("chioma"), COTONATURA("cotonatura"), CROCCHIA("crocchia"), CODA("coda"), TRECCE("trecce"),
	/** A belly, under the shirt and under the jacket. */
	PANCIA("pancia", "pancia_giacca"),
	SCIARPA("sciarpa"), CAPPUCCIO("cappuccio"), ZAINO("zaino"), BORSA("borsa"),
	/** The holster of who keeps order, always shut (phase 29 [AR-37]): the module of weapons says whether one sees it. */
	FONDINA("fondina"),
	/** What hangs from the waist, before and behind: a skirt, the tails of a coat, a cassock. */
	GONNA("gonna_davanti", "gonna_dietro");

	private final List<String> bones;

	Parte(String... bones) {
		this.bones = List.of(bones);
	}

	public List<String> bones() {
		return bones;
	}
}
