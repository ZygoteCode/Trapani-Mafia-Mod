package it.trapanimafia.factions;

import java.util.Locale;

/**
 * The four criminal organisations of the game. They are satirical inventions: names, leaders, emblems and
 * territories do not correspond to any real clan. Meeting places are public streets and squares only.
 */
public enum Faction {
	COPPOLA_STORTA("fratellanza_coppola_storta", 0xFFB03A2E, "Zu Gerlando Coppolone", "Via Torrearsa", "Corso Vittorio Emanuele"),
	COMPARI("consorzio_compari", 0xFF2E86C1, "Compare Saro Ventilatore", "Piazza Vittorio Emanuele", "Viale Regina Margherita"),
	BUSTA("signori_busta", 0xFF7D3C98, "Don Ninnì Bustarella", "Via Ammiraglio Staiti", "Via Giovanbattista Fardella"),
	CANNOLO_SOVRANO("famiglia_cannolo_sovrano", 0xFFD4AC0D, "Donna Concetta Cannolo", "Lungomare Dante Alighieri", "Via Giuseppe Garibaldi");

	public static final String[] RANKS = {"nuovo_associato", "collaboratore", "referente", "responsabile", "consigliere", "capo_famiglia"};

	private final String id;
	private final int color;
	private final String leader;
	private final String meetingStreet;
	private final String secondStreet;

	Faction(String id, int color, String leader, String meetingStreet, String secondStreet) {
		this.id = id;
		this.color = color;
		this.leader = leader;
		this.meetingStreet = meetingStreet;
		this.secondStreet = secondStreet;
	}

	public String id() {
		return id;
	}

	public int color() {
		return color;
	}

	public String leader() {
		return leader;
	}

	/** The boss as one meets them in the streets. */
	public it.trapanimafia.personaggi.capi.Capo capo() {
		return switch (this) {
			case COPPOLA_STORTA -> it.trapanimafia.personaggi.capi.Capo.GERLANDO;
			case COMPARI -> it.trapanimafia.personaggi.capi.Capo.SARO;
			case BUSTA -> it.trapanimafia.personaggi.capi.Capo.NINNI;
			case CANNOLO_SOVRANO -> it.trapanimafia.personaggi.capi.Capo.CONCETTA;
		};
	}

	/** Public street where newcomers meet the organisation's contact. */
	public String meetingStreet() {
		return meetingStreet;
	}

	/** Public street of the second step of the introduction. */
	public String secondStreet() {
		return secondStreet;
	}

	/** The name with its article in lower case, for the middle of a sentence ("il Consorzio dei Compari"). */
	public String shortKey() {
		return "trapani_mafia.faction." + id + ".short";
	}

	public String nameKey() {
		return "trapani_mafia.faction." + id;
	}

	public String mottoKey() {
		return "trapani_mafia.faction." + id + ".motto";
	}

	public String territoryKey() {
		return "trapani_mafia.faction." + id + ".territory";
	}

	public static String rankKey(int rank) {
		return "trapani_mafia.rank." + RANKS[Math.clamp(rank, 0, RANKS.length - 1)];
	}

	public static Faction byId(String id) {
		if (id == null) {
			return null;
		}
		for (Faction f : values()) {
			if (f.id.equals(id) || f.name().equalsIgnoreCase(id)) {
				return f;
			}
		}
		return null;
	}

	public String lower() {
		return name().toLowerCase(Locale.ROOT);
	}
}
