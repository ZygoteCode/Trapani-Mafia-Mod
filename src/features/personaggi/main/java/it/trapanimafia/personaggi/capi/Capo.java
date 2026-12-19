package it.trapanimafia.personaggi.capi;

import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Gesto;

import java.util.List;

/**
 * The invented bosses (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, sections 5.1 and 5.2): the four of the organisations of Trapani, each with a model and gestures of
 * their own, and the seven of the groups of the province, who have the body of the citizens and one thing that gives them away. Satire of those who command: no
 * likeness of real people, no weapons, no holy images; in school mode nobody sees them.
 */
public enum Capo {
	/** Short, broad, a giant crooked cap: he straightens it and it goes crooked again. */
	GERLANDO("zu_gerlando", 1.6f, 0.7f, 5, List.of("Via Torrearsa", "Corso Vittorio Emanuele"), 40),
	/** Tall, thin, always in a sweat: the handshake with both hands, the building site that is not there. */
	SARO("compare_saro_ventilatore", 1.94f, 0.6f, 6, List.of("Piazza Vittorio Emanuele", "Viale Regina Margherita"), 60, 90),
	/** Small, round, a camel coat also in August: the envelope that vanishes, two fingers to the brow, the pat on the shoulder. */
	NINNI("don_ninni_bustarella", 1.58f, 0.75f, 6, List.of("Via Ammiraglio Staiti", "Via Giovanbattista Fardella"), 68, 36, 44),
	/** A matron with her hair rolled like a cannolo: the pastry nobody refuses, the look over the glasses, the hand on the hair. */
	CONCETTA("donna_concetta_cannolo", 1.95f, 0.6f, 6, List.of("Lungomare Dante Alighieri", "Via Giuseppe Garibaldi"), 68, 56, 60),

	NENE("mastro_nene_cazzuola", 4, Gesto.INCHINO, null, Accessorio.ELMETTO_CANTIERE, Accessorio.CAZZUOLA_ORO, Accessorio.FORBICI_GIGANTI, 1.12f),
	TOTO("don_toto_pala", 4, Gesto.SOFFIA, null, null, Accessorio.MODELLINO_PALA, null, 0.94f),
	FOFO("capitan_fofo_stiva", 4, Gesto.BAULE, Gesto.PORTA, Accessorio.CAPPELLO_CAPITANO, null, Accessorio.BAULE, 1.08f),
	NINU("zu_ninu_modulo", 4, Gesto.LEVA_OCCHIALI, Gesto.TIMBRA, null, Accessorio.TIMBRO, Accessorio.TIMBRO, 0.95f),
	PEPPI("don_peppi_martelletto", 4, Gesto.AGGIUDICATO, null, null, Accessorio.MARTELLETTO, null, 1.02f),
	MELO("compare_melo_sordina", 4, Gesto.SILENZIO, Gesto.MANI_DIETRO, Accessorio.CUFFIE_ANTIRUMORE, null, null, 1f),
	VICE("zio_vice_valigia", 4, Gesto.GUARDA_OROLOGIO, null, Accessorio.CAPPELLO_VIAGGIO, Accessorio.TROLLEY, null, 0.98f);

	private final String id;
	private final float high, wide;
	private final int lines;
	private final List<String> streets;
	/** How long each gesture of the own models lasts, in ticks; empty for those who have the body of the citizens. */
	private final int[] gestures;
	private final Gesto gesture, habit;
	private final Accessorio head, hand, other;
	private final float breadth;

	/** One of the four of the town. */
	Capo(String id, float high, float wide, int lines, List<String> streets, int... gestures) {
		this.id = id;
		this.high = high;
		this.wide = wide;
		this.lines = lines;
		this.streets = streets;
		this.gestures = gestures;
		gesture = habit = null;
		head = hand = other = null;
		breadth = 1;
	}

	/** One of the seven of the province. */
	Capo(String id, int lines, Gesto gesture, Gesto habit, Accessorio head, Accessorio hand, Accessorio other, float breadth) {
		this.id = id;
		this.high = 1.85f;
		this.wide = 0.6f;
		this.lines = lines;
		this.streets = List.of();
		this.gestures = new int[0];
		this.gesture = gesture;
		this.habit = habit;
		this.head = head;
		this.hand = hand;
		this.other = other;
		this.breadth = breadth;
	}

	/** The name of the entity, of the project and of the picture. */
	public String id() {
		return id;
	}

	public float high() {
		return high;
	}

	public float wide() {
		return wide;
	}

	/** Whether they have the body of the citizens and a thing that gives them away. */
	public boolean province() {
		return gestures.length == 0;
	}

	/** How many things they say (trapani_mafia.capo.id.line.0 ...). */
	public int lines() {
		return lines;
	}

	/** The streets of their part of the town, where one may come across them. */
	public List<String> streets() {
		return streets;
	}

	/** How many gestures of their own they have. */
	public int gestures() {
		return province() ? 1 : gestures.length;
	}

	/** How long a gesture lasts, in ticks. */
	public int ticks(int which) {
		return province() ? gesture.ticks() : gestures[Math.floorMod(which, gestures.length)];
	}

	/** The gesture of one of the province, and what the hands keep doing the rest of the time; may be null. */
	public Gesto gesture() {
		return gesture;
	}

	public Gesto habit() {
		return habit;
	}

	public Accessorio head() {
		return head;
	}

	public Accessorio hand() {
		return hand;
	}

	public Accessorio other() {
		return other;
	}

	public float breadth() {
		return breadth;
	}

	/** The key of something they say, without the prefix ({@link CapoEntity#say}). */
	public String line(int which) {
		return id + ".line." + Math.floorMod(which, lines);
	}

	public static Capo byId(String id) {
		for (Capo c : values()) {
			if (c.id.equals(id)) {
				return c;
			}
		}
		return null;
	}
}
