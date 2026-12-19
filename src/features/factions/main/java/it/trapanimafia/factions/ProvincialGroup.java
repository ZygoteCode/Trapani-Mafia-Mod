package it.trapanimafia.factions;

import java.util.List;
import java.util.Locale;

/**
 * The criminal groups of the province (decision of 14 December 2026, docs/FACTIONS.md). Satirical inventions like
 * the four organisations of Trapani: names, leaders and emblems match no real clan. Their themes are the businesses
 * the DIA documents (public works never finished, wind farms, sea routes, farm subsidies, rigged auctions, money that
 * travels, silence), never the honest trades of the towns. Each lives in a zone of the province described in generic
 * words: the interface never pairs a group with the name of a real town.
 */
public enum ProvincialGroup {
	PRIMA_PIETRA("costruttori_prima_pietra", Zone.AGRO, 0xFF9AA5B1, "Mastro Nenè Cazzuola", Faction.COMPARI, null),
	PADRONI_VENTO("padroni_vento", Zone.COSTA, 0xFFE59866, "Don Totò Pala", null, Network.LIBECCIO),
	DOPPIO_FONDO("marinai_doppio_fondo", Zone.PORTO, 0xFF1ABC9C, "Capitan Fofò Stiva", null, Network.LIBECCIO),
	CONTRIBUTO("mastri_contributo", Zone.PIANA, 0xFF7D8C3C, "Zu Ninu Modulo", null, Network.ENTROTERRA),
	ASTE("amici_aste", Zone.COLLINE, 0xFF8E2C48, "Don Peppi Martelletto", null, Network.ENTROTERRA),
	SILENZIO("eredi_silenzio", Zone.VALLE, 0xFF5D6D7E, "Compare Melo Sordina", null, null),
	BONIFICO("soci_bonifico", Zone.GOLFO, 0xFF2E4053, "Zio Vicè Valigia", Faction.CANNOLO_SOVRANO, null);

	/**
	 * A zone of the province. The comuni are internal (for when the towns are generated), never shown next to a group.
	 * The Egadi and Pantelleria have no group.
	 */
	public enum Zone {
		AGRO(List.of("Erice", "Valderice", "Paceco", "Custonaci", "Buseto Palizzolo", "San Vito Lo Capo", "Misiliscemi")),
		COSTA(List.of("Marsala", "Petrosino")),
		PORTO(List.of("Mazara del Vallo")),
		PIANA(List.of("Castelvetrano", "Campobello di Mazara")),
		COLLINE(List.of("Salemi", "Vita", "Calatafimi-Segesta")),
		VALLE(List.of("Partanna", "Santa Ninfa", "Gibellina", "Salaparuta", "Poggioreale")),
		GOLFO(List.of("Alcamo", "Castellammare del Golfo"));

		private final List<String> comuni;

		Zone(List<String> comuni) {
			this.comuni = comuni;
		}

		public List<String> comuni() {
			return comuni;
		}

		public String key() {
			return "trapani_mafia.zone." + name().toLowerCase(Locale.ROOT);
		}
	}

	/** Networks of groups that work together; {@code partner}: the organisation of Trapani in it, or null. */
	public enum Network {
		LIBECCIO("rete_libeccio", Faction.BUSTA),
		ENTROTERRA("lega_entroterra", null);

		private final String id;
		private final Faction partner;

		Network(String id, Faction partner) {
			this.id = id;
			this.partner = partner;
		}

		public String id() {
			return id;
		}

		public Faction partner() {
			return partner;
		}

		public String nameKey() {
			return "trapani_mafia.network." + id;
		}

		public static Network byId(String id) {
			for (Network n : values()) {
				if (n.id.equals(id)) {
					return n;
				}
			}
			return null;
		}
	}

	private final String id;
	private final Zone zone;
	private final int color;
	private final String leader;
	private final Faction initialAlly;
	private final Network initialNetwork;

	ProvincialGroup(String id, Zone zone, int color, String leader, Faction initialAlly, Network initialNetwork) {
		this.id = id;
		this.zone = zone;
		this.color = color;
		this.leader = leader;
		this.initialAlly = initialAlly;
		this.initialNetwork = initialNetwork;
	}

	public String id() {
		return id;
	}

	public Zone zone() {
		return zone;
	}

	/** The boss as one sees them beside the car, at the edge of the comune. */
	public it.trapanimafia.personaggi.capi.Capo capo() {
		return switch (this) {
			case PRIMA_PIETRA -> it.trapanimafia.personaggi.capi.Capo.NENE;
			case PADRONI_VENTO -> it.trapanimafia.personaggi.capi.Capo.TOTO;
			case DOPPIO_FONDO -> it.trapanimafia.personaggi.capi.Capo.FOFO;
			case CONTRIBUTO -> it.trapanimafia.personaggi.capi.Capo.NINU;
			case ASTE -> it.trapanimafia.personaggi.capi.Capo.PEPPI;
			case SILENZIO -> it.trapanimafia.personaggi.capi.Capo.MELO;
			case BONIFICO -> it.trapanimafia.personaggi.capi.Capo.VICE;
		};
	}

	public int color() {
		return color;
	}

	public String leader() {
		return leader;
	}

	public Faction initialAlly() {
		return initialAlly;
	}

	public Network initialNetwork() {
		return initialNetwork;
	}

	/** The name with its article, lower case, for the middle of a sentence ("i Padroni del Vento"). */
	public String nameKey() {
		return "trapani_mafia.group." + id;
	}

	public String mottoKey() {
		return "trapani_mafia.group." + id + ".motto";
	}

	public static ProvincialGroup byId(String id) {
		for (ProvincialGroup g : values()) {
			if (g.id.equals(id)) {
				return g;
			}
		}
		return null;
	}
}
