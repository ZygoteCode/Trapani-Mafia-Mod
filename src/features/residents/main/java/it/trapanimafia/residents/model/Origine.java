package it.trapanimafia.residents.model;

import java.util.List;
import java.util.Locale;

/**
 * Where somebody of the town comes from (phase 16 [NC-28]: «i nomi e le origini della Trapani di oggi»). Most are of Trapani; some come from the rest of
 * Sicily, some came back after years in Germany, Switzerland or the North, some moved here from the rest of Italy, and about one in twenty was born
 * abroad, as in the town today: Romania, Tunisia, Morocco, Sri Lanka, Bangladesh, Senegal, Nigeria, Ukraine, China, and a few who came from northern
 * Europe and bought a house in the old town. Written in the identity as a trait ({@link #trait()}), so the censuses already saved simply have nobody from
 * elsewhere. The origin says the names, the places one talks about and the shades of the skin; never the work, the faith or the character: those are
 * everybody's own.
 */
public enum Origine {
	TRAPANI(0, 0, List.of(), List.of(), List.of(), List.of()),
	SICILIA(0, 26, List.of("Marsala", "Mazara del Vallo", "Alcamo", "Castelvetrano", "Palermo", "Agrigento", "Catania", "Messina"), List.of(), List.of(), List.of()),
	RIENTRO(0, 20, List.of("Stoccarda", "Monaco di Baviera", "Colonia", "Zurigo", "Basilea", "Charleroi", "Milano", "Torino"), List.of(), List.of(), List.of()),
	ITALIA(0, 14, List.of("Roma", "Napoli", "Milano", "Torino", "Bologna", "Bari", "Firenze", "Genova", "Padova"),
			List.of("Marco", "Luca", "Andrea", "Alessandro", "Matteo", "Paolo", "Giorgio", "Simone", "Davide", "Stefano"),
			List.of("Francesca", "Giulia", "Chiara", "Sara", "Elena", "Laura", "Valentina", "Federica", "Silvia", "Martina"),
			List.of("Colombo", "Bianchi", "Galli", "Conti", "Marini", "Barbieri", "Fontana", "Moretti", "Rinaldi", "Mancini", "De Luca", "Esposito", "Ricci", "Lombardi",
					"Pellegrini", "Sartori", "Zanetti", "Fabbri", "Bertolini", "Brambilla")),
	ROMANIA(3, 8, List.of("Bucarest", "Iași", "Timișoara", "Cluj", "Craiova", "Bacău"),
			List.of("Andrei", "Mihai", "Ionuț", "Alexandru", "Florin", "Gabriel", "Cristian", "Adrian"),
			List.of("Elena", "Ioana", "Maria", "Andreea", "Alexandra", "Mihaela", "Gabriela", "Daniela"),
			List.of("Popescu", "Ionescu", "Popa", "Dumitru", "Stan", "Stoica", "Gheorghe", "Rusu", "Munteanu", "Matei", "Constantin", "Marin", "Tudor", "Dobre")),
	TUNISIA(1, 8, List.of("Tunisi", "Sfax", "Sousse", "Mahdia", "Biserta", "Nabeul"),
			List.of("Mohamed", "Ahmed", "Youssef", "Karim", "Sami", "Hichem", "Walid", "Mehdi"),
			List.of("Amira", "Fatma", "Ines", "Salma", "Mariem", "Rania", "Sarra", "Nour"),
			List.of("Trabelsi", "Gharbi", "Jlassi", "Hammami", "Bouzid", "Mansouri", "Khelifi", "Ayari", "Chaabane", "Ben Salah", "Ben Amor", "Dridi", "Saidi", "Mejri")),
	MAROCCO(1, 5, List.of("Casablanca", "Rabat", "Fès", "Marrakech", "Agadir", "Tangeri"),
			List.of("Youssef", "Hamza", "Rachid", "Mustapha", "Omar", "Adil", "Nabil", "Hicham"),
			List.of("Fatima", "Khadija", "Salma", "Nadia", "Samira", "Imane", "Houda", "Zineb"),
			List.of("El Amrani", "El Idrissi", "Benali", "Alaoui", "Bennani", "Tazi", "Ouali", "Ait Ahmed", "Chraibi", "Lahlou", "Ziani", "Haddad")),
	SRI_LANKA(1, 3, List.of("Colombo", "Kandy", "Negombo", "Galle"),
			List.of("Nuwan", "Chaminda", "Sanjeewa", "Kasun", "Ruwan", "Asanka"),
			List.of("Dilani", "Nadeesha", "Chamari", "Sanduni", "Ishara", "Kumari"),
			List.of("Perera", "Fernando", "Silva", "Jayasinghe", "Wickramasinghe", "Bandara", "Dissanayake", "Herath")),
	BANGLADESH(1, 3, List.of("Dacca", "Chittagong", "Sylhet", "Khulna"),
			List.of("Rahim", "Karim", "Hasan", "Rafiq", "Jamal", "Sohel"),
			List.of("Nusrat", "Fatema", "Sumaiya", "Taslima", "Rokeya", "Shirin"),
			List.of("Hossain", "Rahman", "Islam", "Ahmed", "Uddin", "Miah", "Chowdhury", "Sarker")),
	SENEGAL(2, 3, List.of("Dakar", "Thiès", "Saint-Louis", "Kaolack", "Ziguinchor"),
			List.of("Moussa", "Mamadou", "Cheikh", "Ibrahima", "Abdoulaye", "Modou"),
			List.of("Aminata", "Fatou", "Awa", "Mariama", "Khady", "Ndeye"),
			List.of("Diop", "Ndiaye", "Fall", "Sow", "Diallo", "Gueye", "Sarr", "Ba", "Faye", "Mbaye")),
	NIGERIA(2, 2, List.of("Lagos", "Enugu", "Ibadan", "Abuja", "Port Harcourt"),
			List.of("Chinedu", "Emeka", "Tunde", "Ifeanyi", "Samuel", "Daniel"),
			List.of("Chioma", "Ngozi", "Funmi", "Grace", "Esther", "Adaeze"),
			List.of("Okafor", "Adeyemi", "Okonkwo", "Eze", "Nwosu", "Balogun", "Obi", "Adebayo")),
	UCRAINA(3, 3, List.of("Kiev", "Leopoli", "Odessa", "Charkiv", "Dnipro"),
			List.of("Andrii", "Taras", "Oleksandr", "Dmytro", "Serhii", "Bohdan"),
			List.of("Oksana", "Olena", "Iryna", "Nataliia", "Svitlana", "Kateryna"),
			List.of("Kovalenko", "Bondarenko", "Tkachenko", "Melnyk", "Kravchenko", "Shevchuk", "Boyko", "Lysenko")),
	CINA(0, 2, List.of("Wenzhou", "Qingtian", "Fuzhou", "Shanghai"),
			List.of("Wei", "Jun", "Hao", "Lei", "Ming", "Jian"),
			List.of("Mei", "Li", "Xiao", "Hui", "Yan", "Lin"),
			List.of("Hu", "Chen", "Zhou", "Wang", "Zhang", "Ye", "Xu", "Lin")),
	EUROPA(3, 3, List.of("Amburgo", "Monaco di Baviera", "Lione", "Parigi", "Londra", "Manchester", "Utrecht"),
			List.of("Klaus", "Jürgen", "Pierre", "Jean", "David", "Pieter", "Thomas"),
			List.of("Ingrid", "Sabine", "Claire", "Marie", "Emma", "Anneke", "Helen"),
			List.of("Müller", "Schneider", "Fischer", "Martin", "Bernard", "Dubois", "Taylor", "Walker", "Jansen", "de Vries"));

	private static final String PREFIX = "origine:";

	private final int skin, arrivals;
	private final List<String> places, men, women, surnames;

	Origine(int skin, int arrivals, List<String> places, List<String> men, List<String> women, List<String> surnames) {
		this.skin = skin;
		this.arrivals = arrivals;
		this.places = places;
		this.men = men;
		this.women = women;
		this.surnames = surnames;
	}

	/** The code written in the identity and in the keys of the texts. */
	public String code() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The trait that says it, in the identity; nothing for who is of Trapani. */
	public String trait() {
		return PREFIX + code();
	}

	/** The name of the origin in the texts: «di Trapani», «tornato dalla Germania»... */
	public String key() {
		return "trapani_mafia.origine." + code();
	}

	/** Which shades of the skin: 0 those of the Mediterranean, 1 olive and brown, 2 dark, 3 fair (see Aspetto). */
	public int skin() {
		return skin;
	}

	/** How often, out of a hundred, those who arrive in town come from here. */
	public int arrivals() {
		return arrivals;
	}

	/** Born abroad. */
	public boolean foreign() {
		return ordinal() > ITALIA.ordinal();
	}

	/** The names are those of Sicily (NameBank) and not of their own. */
	public boolean sicilianNames() {
		return men.isEmpty();
	}

	public List<String> places() {
		return places;
	}

	public List<String> men() {
		return men;
	}

	public List<String> women() {
		return women;
	}

	public List<String> surnames() {
		return surnames;
	}

	/** One of the places one comes from, always the same for a number. */
	public String place(long h) {
		return places.isEmpty() ? "Trapani" : places.get((int) Math.floorMod(h, (long) places.size()));
	}

	/** The origin of somebody from the traits of their identity: of Trapani when none says otherwise. */
	public static Origine of(List<String> traits) {
		for (String t : traits) {
			if (t.startsWith(PREFIX)) {
				String code = t.substring(PREFIX.length());
				for (Origine o : values()) {
					if (o.code().equals(code)) {
						return o;
					}
				}
			}
		}
		return TRAPANI;
	}

	public static Origine of(Resident.Identity identity) {
		return of(identity.traits());
	}
}
