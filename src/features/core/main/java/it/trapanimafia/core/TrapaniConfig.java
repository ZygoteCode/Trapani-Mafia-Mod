package it.trapanimafia.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import it.trapanimafia.TrapaniMafiaMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * {@code config/trapani-mafia.json}. Missing keys keep their defaults, out-of-range values are clamped,
 * and an unreadable file never replaces a valid configuration (the previous values stay active).
 */
public final class TrapaniConfig {
	public static final String FILE_NAME = "trapani-mafia.json";
	private static volatile TrapaniConfig current = new TrapaniConfig();

	public int configVersion = 1;
	public Population population = new Population();
	public Economy economy = new Economy();
	public Dialogue dialogue = new Dialogue();
	public Performance performance = new Performance();
	public Justice justice = new Justice();
	public Gameplay gameplay = new Gameplay();
	public Vehicles vehicles = new Vehicles();
	public Events events = new Events();
	public Sicilian sicilian = new Sicilian();
	public TownLife townLife = new TownLife();
	public Fauna fauna = new Fauna();
	public Server server = new Server();
	public Accessibility accessibility = new Accessibility();
	public Audio audio = new Audio();
	public Health health = new Health();
	public Forces forces = new Forces();
	public Weapons weapons = new Weapons();
	public Shadows shadows = new Shadows();
	public NewYear newYear = new NewYear();
	public Everyday everyday = new Everyday();
	public Graphics graphics = new Graphics();

	/** How the town is drawn (phase 32-bis). On a server that is not one's own the server says where, and one may only switch it off for oneself. */
	public static final class Graphics {
		/** The walls that run askew drawn on their true line and not in steps [NC2-12]: "no", "prova" (one stretch of the Corso, to look at it), "tutto". */
		public String trueWalls = "prova";
		/** The streets that climb drawn, walked and driven as slopes and not as small steps [NC2-13]: "no", "prova" (one street under Erice), "tutto". */
		public String trueSlopes = "prova";
		/** Plasters, asphalt, pavings with one drawing for four blocks by four, and not the same at every block [NC2-15]. For one's own screen. */
		public boolean wideMaterials = true;
	}

	/**
	 * The armed forces, the civil service and the help of both to the town (phase 28 [FA-1]): a switch for each part. Whoever switches one off keeps the buildings and the signs, without life. The school mode, this one or that of the game,
	 * leaves the ceremonies, the civil service and the civil protection, and has no vehicles, no range and no military flights. What one drives and the range are only for who serves, whatever is written here.
	 */
	public static final class Forces {
		public boolean zones = true, soundsFromOutside = true, ceremonies = true, career = true, civilService = true, emergencies = true, vehicles = true, range = true, militaryFlights = true;
		public boolean schoolMode = false;
	}

	/**
	 * What a civilian may have a licence for: hunting and target shooting, as rules, offices and consequences (phase 29 [AR-1]). All of it is on where the mod is being made and off in what is published, until somebody switches it on: on the
	 * screen that makes a world, here, or with {@code /trapani armi}. The school mode, this one or that of the game, has none of it.
	 */
	public static final class Weapons {
		public boolean enabled = inSviluppo();
		public boolean hunting = true, range = true, gunShops = true, holsters = true, protections = true;
		/**
		 * False: nothing is ever fired with a person before it. An operator of a server of adults may write true: whoever then aims at somebody commits the gravest crime there is, loses licence and weapons, and is never rewarded. Nobody is
		 * hurt all the same: in this mod a shot has no harm in it but for the game that may be hunted.
		 */
		public boolean harmToPeople = false;
		public boolean schoolMode = false;
		/** How loud a shot is, out of a hundred of what it would be; with the reduced effects of the accessibility it is never more than half. */
		public int soundPercent = 100;

		private static boolean inSviluppo() {
			try {
				return FabricLoader.getInstance().isDevelopmentEnvironment();
			} catch (RuntimeException | LinkageError e) {
				return true; // the tests, that start without the game
			}
		}
	}

	/** Whether the places of the module of weapons are there at all (phase 29 [AR-1]): asked when ground that nobody has seen yet is made; what has been made stays, shut. */
	public static boolean armi() {
		TrapaniConfig c = get();
		return c.weapons.enabled && !c.weapons.schoolMode && !c.gameplay.schoolMode;
	}

	/**
	 * Addictions (phase 30 [DD-1]): how much of them one sees. {@code spento}: only prevention and the services; {@code racconto}, as it comes: the people, their families, what the State does, the evenings on which somebody offers something
	 * and one says no; {@code film}: whoever plays may say yes as well, and a cut says the rest; {@code pieno}: the same with a longer shot. The last two want the second file of the mod, the one with the names of things that do not exist, and
	 * somebody of age who has read the notice: without them they are a racconto. In school mode there is nothing of it.
	 */
	public static final class Shadows {
		public String level = "racconto";
		/** Which edition of the notice somebody of age has confirmed; 0: nobody has. */
		public int noticeConfirmed = 0;
	}

	/** The hospitals and the 118 (phase 27 [OS-49]); what each player prefers not to see is chosen in the Salute app instead. */
	public static final class Health {
		/** In the city one faints instead of dying, and is taken to hospital with everything one had; false: one dies, as Minecraft has it. */
		public boolean faintInsteadOfDying = true;
		/** How many people of the province get hurt or feel ill in a day, in hundredths of the usual; 0 for nobody. */
		public int casesPercent = 100;
	}

	/** The music of the town (phase 16): pieces made by tools/gen_musica.py. */
	public static final class Audio {
		/** The music that follows what happens: the feasts, the evening by the sea, the night, a chase. */
		public boolean situationalMusic = true;
		/** How loud the radios of the vehicles that go by are, in hundredths: 0 for none (phase 16 [NC3-127]). */
		public int otherRadios = 100;
	}

	/** Accessibility (phase 16 [NC-95]): read by each client from its own configuration. */
	public static final class Accessibility {
		/** Fewer moving effects on the screen: no confetti at Carnival, the scirocco haze much lighter, one flame in three, blue lamps that glow instead of flashing. The «hide lightning flashes» of the game does the same for flames and lamps. */
		public boolean reduceEffects = false;
	}

	/** For the owner of a dedicated server (NC-14); single player does not look at it. */
	public static final class Server {
		/** Trapani is the only world: one is born before the door of home, and only the administrators leave the city. */
		public boolean trapaniIsTheWorld = false;
	}

	/** The houses that live by themselves: lamps in the evening, shutters of the shops at their hours, the washing taken in (NC-15, NC-16). */
	public static final class TownLife {
		public boolean enabled = true;
		/** How far from a player the windows light up, in blocks; the shutters and the washing move within half of it. */
		public int radius = 112;
		/** At most this many lamps, shutters and racks change in a tick: more when a player has just arrived. */
		public int changesPerTick = 10;
	}

	/** The flamingos of the salt pans and the gulls of the port (E-70): those near the players, at most so many at a time. */
	public static final class Fauna {
		public boolean enabled = true;
		public int maxFlamingos = 90;
		public int maxGulls = 26;
	}

	/**
	 * The "Sicilianu" language of the game (scn_it), read by the client: where the Italian shows up
	 * (docs/studi/SICILIANIZZAZIONE.md). Nothing changes for the other languages.
	 */
	public static final class Sicilian {
		/** The Italian also under the Sicilian in the phone apps and on the board; the I key switches it during the session. */
		public boolean italianBeside = false;
		/** The Italian of the mod's chat messages and buttons when the mouse is over them. */
		public boolean italianOnHover = true;
		/** Minecraft's own menus in Italian instead of English (Minecraft has no Sicilian of its own). */
		public boolean italianFallback = true;
		/** The language shown beside and under the Sicilian (phase 17): "it_it" (Italian) or "en_us" (English, for who does not read Italian). */
		public String besideLanguage = "it_it";
	}

	public static final class Events {
		/**
		 * Church the Misteri leave from and return to: "purgatorio" (the Chiesa delle Anime Sante del Purgatorio, home of
		 * the twenty groups) or "collegio" (the Chiesa del Collegio dei Gesuiti, as in 2026 while the Purgatorio was
		 * being restored; docs/studi/TRAPANI.md).
		 */
		public String misteriChurch = "purgatorio";
		/**
		 * The real calendar for Holy Week, meant for servers: the Misteri leave on the real Good Friday, by the date of the
		 * server, and not on the seventh day of every cycle (HolyWeek).
		 */
		public boolean realHolyWeek = false;
		/** The same for New Year's Eve (phase 31 [CB-5]): it is the thirty-first of December when it is so by the date of the server, and not on the last day of every cycle (SanSilvestro). */
		public boolean realNewYear = false;
	}

	/** New Year's Eve (phase 31 [CB-4, CB-12]): what the town allows and how far it goes; how loud it is for whoever plays is chosen on the phone, by each for himself. In school mode nothing bangs, whatever is written here. */
	public static final class NewYear {
		/** The ordinance of the mayors against what bangs: {@code vera}, as those of the last years; {@code spenta}: there is none, and one is only told to keep away from people and animals. */
		public String ordinance = "vera";
		/** The town keeps it to the letter: nobody lets off anything that bangs, and the shops have only what sparkles. */
		public boolean quietNight = false;
		/** The show of the professionals, from the sea. */
		public boolean show = true;
	}

	/** The life of every day (phase 32): what of it asks something of who plays can be switched off, and the town goes on without. */
	public static final class Everyday {
		/** An identity card that expires: the notary and the driving school ask for one that is good. */
		public boolean documents = true;
		/** At the windows one waits for one's number; false: there is nobody before. */
		public boolean queues = true;
		/** Of how much the matches one plays make it easier: {@code largo}, {@code normale}, {@code stretto} the time one has to be right. */
		public String timing = "normale";
		/** From where one sees oneself play: {@code dietro}, over one's shoulder, or {@code occhi}, with one's own eyes. Each screen has its own. */
		public String view = "dietro";
	}

	public static final class Population {
		/** Virtual residents in the census (persistent identities). */
		public int virtualResidents = 3600;
		/** Maximum NPC entities alive at the same time in the city. */
		public int maxActive = 120;
		public int maxActivePerPlayer = 60;
		/** Residents spawned at most per second (spawn budget). */
		public int spawnPerSecond = 8;
		public int spawnRadius = 56;
		public int despawnRadius = 88;
		/** Minimum distance from players for a spawn (they appear out of sight). */
		public int minSpawnDistance = 14;
		/** Residents whose activity is re-evaluated each second (rolling update). */
		public int simulationSlice = 150;
	}

	public static final class Economy {
		/** Starting cash for a citizen in euro cents. */
		public long startingCashCents = 5000;
		public long startingBankCents = 20000;
		public int priceMultiplierPercent = 100;
	}

	public static final class Dialogue {
		/** "scn" (Sicilian), "it" or "en": language of NPC lines. */
		public String language = "scn";
		/** Show an Italian/English subtitle under Sicilian lines. */
		public boolean subtitles = true;
		/** Seconds between ambient conversations of the same NPC pair. */
		public int ambientCooldownSeconds = 45;
		/** The speech bubbles over the heads (phase 16 [NC-30]): false to hide them; the subtitles at the bottom stay. */
		public boolean bubbles = true;
		/** How far off one sees the bubbles, in blocks (half of it with accessibility.reduceEffects). */
		public int bubbleRange = 24;
	}

	public static final class Performance {
		/** Log a warning when the mod's per-tick work exceeds this many milliseconds. */
		public int tickBudgetWarnMillis = 8;
		public boolean telemetry = false;
		/** The houses of the towns seen from afar, beyond the pieces of world that are loaded (phase 33); off on a slow graphics card. */
		public boolean farHouses = true;
	}

	public static final class Justice {
		/** Crimes, witnesses, wanted level, arrests and trials. */
		public boolean enabled = true;
		/** Seconds without being seen by an officer before the wanted level drops by one. */
		public int heatDecaySeconds = 90;
		/** Citizens farther than this do not witness a crime. */
		public int witnessRadius = 20;
		/** Detention served per point of severity, in seconds of play. */
		public int detentionSecondsPerPoint = 40;
		/** Fine per point of severity, euro cents. */
		public long fineCentsPerPoint = 10000;
		/** Fee of a lawyer chosen at the police station, euro cents. */
		public long lawyerFeeCents = 15000;
		/** Pairs of officers patrolling the main streets near the players. */
		public boolean patrols = true;
		/** Who is sentenced walks the last fifty metres to the prison with two officers (phase 16); otherwise one is at its gate at once. */
		public boolean escortOnFoot = true;
	}

	public static final class Vehicles {
		/** Cars parked along the kerb of the streets near the players. */
		public boolean parkedCars = true;
		/** At most this many parked cars around each player (the nearest spots first). */
		public int parkedCarsPerPlayer = 48;
		/** The vehicles of the players use fuel and are filled at the pumps (phase 19 [UL-21]). */
		public boolean fuel = true;
		/** How many times faster than in reality fuel goes: the calendar of the game is compressed. */
		public double fuelFactor = 10;
		/** The vehicles of the players have a check-up, a policy and a tax that end (phase 32 [AD-15, AD-16]). */
		public boolean papers = true;
		/** Driving the vehicles of the players asks for the licence of the driving school (phase 19 [UL-22]); without it the checks fine. */
		public boolean licence = true;
	}

	public static final class Gameplay {
		/** Offer the faction/role choice screen on the first visit to Trapani. */
		public boolean roleChoiceOnFirstVisit = true;
		public boolean npcsInvulnerable = true;
		/**
		 * School mode (docs/studi/MAFIA_E_ANTIMAFIA.md, 5.6): the organisations cannot be chosen and give no jobs;
		 * confiscated buildings, Memoria, investigations and city life stay on.
		 */
		public boolean schoolMode = false;
		/** Everybody may use {@code /trapani vai} (street, square, neighbourhood, monument); false: administrators only. */
		public boolean teleport = true;
		/**
		 * Proximity chat (phase 16 [NC-87]): in the city, what a player says in the chat reaches only who is within this many blocks, as a voice in the
		 * street; 0 = the whole server, as in vanilla. Commands and the phone's messages are not touched.
		 */
		public int proximityChat = 0;
		/** In the city, in survival, one breaks only the blocks placed by players, those of one's own lots and what grows (phase 16 [NC-82]). */
		public boolean protectCity = true;
		/**
		 * After how many cycles of twenty-eight days, more or less, the railway from Trapani to Palermo by Milo opens again (phase 20 [PV-8]; in the world it is
		 * announced for 2028); 0 = never: the coaches go on standing in for the trains.
		 */
		public int miloCycles = 12;
		/**
		 * Brings the chunks of an old world to the city of today by itself as they are loaded, where nobody has touched them (phase 14 [NC-7]); false: only with
		 * {@code /trapani rifinisci}.
		 */
		public boolean refreshOldCity = false;
	}

	public static TrapaniConfig get() {
		return current;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	private static Gson gson() {
		return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	}

	/** Loads (or creates) the configuration file. */
	public static synchronized TrapaniConfig load() {
		Path file = path();
		TrapaniConfig cfg = current;
		try {
			if (Files.exists(file)) {
				TrapaniConfig read = gson().fromJson(Files.readString(file, StandardCharsets.UTF_8), TrapaniConfig.class);
				if (read != null) {
					read.fillMissing();
					read.clamp();
					cfg = read;
				}
			} else {
				cfg = new TrapaniConfig();
			}
			Scrittura.testo(file, gson().toJson(cfg));
		} catch (IOException | JsonParseException e) {
			TrapaniMafiaMod.LOGGER.error("Configurazione {} non valida: mantengo i valori precedenti", file, e);
		}
		current = cfg;
		return cfg;
	}

	/** Writes the configuration in use to its file: after a command has changed something of it. */
	public static synchronized void salva() {
		try {
			Scrittura.testo(path(), gson().toJson(current));
		} catch (IOException e) {
			TrapaniMafiaMod.LOGGER.error("Configurazione {} non scritta", path(), e);
		}
	}

	private void fillMissing() {
		if (population == null) {
			population = new Population();
		}
		if (economy == null) {
			economy = new Economy();
		}
		if (dialogue == null) {
			dialogue = new Dialogue();
		}
		if (performance == null) {
			performance = new Performance();
		}
		if (gameplay == null) {
			gameplay = new Gameplay();
		}
		if (vehicles == null) {
			vehicles = new Vehicles();
		}
		if (justice == null) {
			justice = new Justice();
		}
		if (sicilian == null) {
			sicilian = new Sicilian();
		}
		if (events == null) {
			events = new Events();
		}
		if (townLife == null) {
			townLife = new TownLife();
		}
		if (server == null) {
			server = new Server();
		}
		if (health == null) {
			health = new Health();
		}
		if (forces == null) {
			forces = new Forces();
		}
		if (weapons == null) {
			weapons = new Weapons();
		}
		if (shadows == null) {
			shadows = new Shadows();
		}
		if (newYear == null) {
			newYear = new NewYear();
		}
		if (everyday == null) {
			everyday = new Everyday();
		}
		if (graphics == null) {
			graphics = new Graphics();
		}
	}

	private void clamp() {
		population.virtualResidents = Math.clamp(population.virtualResidents, 50, 20000);
		justice.heatDecaySeconds = Math.clamp(justice.heatDecaySeconds, 10, 3600);
		justice.witnessRadius = Math.clamp(justice.witnessRadius, 4, 64);
		justice.detentionSecondsPerPoint = Math.clamp(justice.detentionSecondsPerPoint, 5, 600);
		justice.fineCentsPerPoint = Math.clamp(justice.fineCentsPerPoint, 0L, 10_000_000L);
		justice.lawyerFeeCents = Math.clamp(justice.lawyerFeeCents, 0L, 10_000_000L);
		population.maxActive = Math.clamp(population.maxActive, 0, 400);
		vehicles.parkedCarsPerPlayer = Math.clamp(vehicles.parkedCarsPerPlayer, 0, 200);
		population.maxActivePerPlayer = Math.clamp(population.maxActivePerPlayer, 0, population.maxActive);
		population.spawnPerSecond = Math.clamp(population.spawnPerSecond, 1, 40);
		population.spawnRadius = Math.clamp(population.spawnRadius, 16, 160);
		population.despawnRadius = Math.clamp(population.despawnRadius, population.spawnRadius + 8, 256);
		population.minSpawnDistance = Math.clamp(population.minSpawnDistance, 0, population.spawnRadius - 4);
		population.simulationSlice = Math.clamp(population.simulationSlice, 10, 2000);
		economy.startingCashCents = Math.clamp(economy.startingCashCents, 0, 10_000_000);
		economy.startingBankCents = Math.clamp(economy.startingBankCents, 0, 100_000_000);
		economy.priceMultiplierPercent = Math.clamp(economy.priceMultiplierPercent, 10, 1000);
		if (!"scn".equals(dialogue.language) && !"it".equals(dialogue.language) && !"en".equals(dialogue.language)) {
			dialogue.language = "scn";
		}
		if (!"no".equals(graphics.trueWalls) && !"tutto".equals(graphics.trueWalls)) {
			graphics.trueWalls = "prova";
		}
		if (!"no".equals(graphics.trueSlopes) && !"tutto".equals(graphics.trueSlopes)) {
			graphics.trueSlopes = "prova";
		}
		dialogue.ambientCooldownSeconds = Math.clamp(dialogue.ambientCooldownSeconds, 5, 3600);
		townLife.radius = Math.clamp(townLife.radius, 16, 256);
		townLife.changesPerTick = Math.clamp(townLife.changesPerTick, 1, 200);
		health.casesPercent = Math.clamp(health.casesPercent, 0, 400);
		weapons.soundPercent = Math.clamp(weapons.soundPercent, 0, 100);
		if (!"vera".equals(newYear.ordinance) && !"spenta".equals(newYear.ordinance)) {
			newYear.ordinance = "vera";
		}
		if (!"largo".equals(everyday.timing) && !"stretto".equals(everyday.timing)) {
			everyday.timing = "normale";
		}
		if (!"occhi".equals(everyday.view)) {
			everyday.view = "dietro";
		}
		performance.tickBudgetWarnMillis = Math.clamp(performance.tickBudgetWarnMillis, 1, 50);
	}
}
