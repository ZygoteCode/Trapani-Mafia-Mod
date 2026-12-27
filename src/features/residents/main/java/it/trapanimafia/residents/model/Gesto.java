package it.trapanimafia.residents.model;

/**
 * What a citizen does with the hands and the head: done once, or kept up until told otherwise. The clips are in the client
 * (GestiClips), from the Blockbench project of the citizen; written by tools/gen_cittadino.py: change them there.
 */
public enum Gesto {
	/** Waves, the arm up. */
	SALUTA(36, Come.ONCE),
	/** Two fingers to the cap and a nod, as the old men greet. */
	SALUTA_COPPOLA(32, Come.ONCE),
	/** Shakes hands. */
	STRETTA_DI_MANO(36, Come.ONCE),
	/** The silent no of Sicily: the chin up, the brows up, a click of the tongue. */
	NZU(28, Come.ONCE),
	/** The fingers closed upwards, up and down: but what do you want? */
	MANO_A_CARCIOFO(40, Come.ONCE),
	/** Talks with both hands. */
	CHIACCHIERA(80, Come.WALKING),
	/** The hands behind the back, as one walks when one has the whole afternoon. */
	MANI_DIETRO(80, Come.FREE_WALKING),
	/** The arms folded, listening. */
	BRACCIA_CONSERTE(80, Come.FREE),
	/** Laughs, shaking all over. */
	RIDE(36, Come.ONCE),
	/** Claps. */
	APPLAUDE(16, Come.WALKING),
	/** Points at a place, the arm straight out. */
	INDICA(40, Come.ONCE),
	/** Sitting, the hands on the knees. */
	GINOCCHIA(80, Come.FREE),
	/** The hands round the mouth, the head back: the cry of the sellers. */
	ABBANNIA(52, Come.ONCE),
	/** Holds up what he has in his hand. */
	MOSTRA(40, Come.ONCE),
	/** How big the fish was: bigger at every telling. */
	QUANTO_ERA_GRANDE(72, Come.ONCE),
	/** Sitting, mends a net: the needle in, the thread pulled. */
	RAMMENDA(32, Come.STILL),
	/** Shovels the salt. */
	SPALA(40, Come.STILL),
	/** Carries a weight on the shoulder. */
	IN_SPALLA(40, Come.WALKING),
	/** Bangs the filter of the coffee machine, three times. */
	BATTE_FILTRO(32, Come.ONCE),
	/** Puts the cup on the counter. */
	SERVE(36, Come.ONCE),
	/** Dries a glass that is dry already. */
	ASCIUGA(24, Come.STILL),
	/** Offers something with both hands. */
	PORGE(48, Come.ONCE),
	/** Stamps without a pause, with both hands. */
	TIMBRA(16, Come.STILL),
	/** Takes notes. */
	SCRIVE(32, Come.STILL),
	/** Types with two fingers, sitting or at the counter. */
	BATTE_A_MACCHINA(20, Come.STILL),
	/** Reads the newspaper, held open with both hands. */
	LEGGE(100, Come.STILL),
	/** Fans herself. */
	SVENTOLA(16, Come.WALKING),
	/** Walks looking at the telephone. */
	TELEFONO(60, Come.WALKING),
	/** Looks at the watch. */
	GUARDA_OROLOGIO(40, Come.ONCE),
	/** Lifts the camera to the eye. */
	FOTOGRAFA(44, Come.ONCE),
	/** Sitting, slams the card on the table: scopa!. */
	GIOCA_CARTA(32, Come.ONCE),
	/** Sitting, looks at the cards and tells nobody. */
	TIENE_CARTE(80, Come.STILL),
	/** Stops the traffic, a hand up and an arm out. */
	ALT(60, Come.ONCE),
	/** Waves the traffic on. */
	AVANTI(60, Come.ONCE),
	/** Blows the whistle. */
	FISCHIA(24, Come.ONCE),
	/** Drums his fingers on the file. */
	TAMBURELLA(48, Come.STILL),
	/** Takes off the glasses to say something serious. */
	LEVA_OCCHIALI(60, Come.ONCE),
	/** Plays the trumpet. */
	TROMBA(40, Come.WALKING),
	/** Plays the clarinet. */
	CLARINETTO(40, Come.WALKING),
	/** Beats the big drum. */
	GRANCASSA(20, Come.WALKING),
	/** Lowers the basket, or pulls it up, hand over hand. */
	TIRA_CORDA(24, Come.STILL),
	/** Pinches a cheek, as grandmothers do. */
	PIZZICA_GUANCIA(36, Come.ONCE),
	/** Paints a wall, up and down. */
	DIPINGE(32, Come.STILL),
	/** Carries something before them with both hands. */
	PORTA(40, Come.WALKING),
	/** Stands in the bus holding on to the rail overhead, swaying a little at every bend. */
	REGGE(60, Come.STILL),
	/** Lays the first stone with a bow, and goes. */
	INCHINO(64, Come.ONCE),
	/** Blows on the little turbine to make it turn. */
	SOFFIA(52, Come.ONCE),
	/** Opens the trunk and shuts it again in a hurry, looking about. */
	BAULE(56, Come.ONCE),
	/** The hammer: going, gone, before anybody has bid. */
	AGGIUDICATO(44, Come.ONCE),
	/** A finger on the lips, and turns the other way. */
	SILENZIO(56, Come.ONCE),
	/** Plays a shot at billiards: bent over the cloth, the arm that swings. */
	STECCA(52, Come.ONCE),
	/** Works the semolina in the bowl, round and round. */
	INCOCCIA(28, Come.STILL),
	/** Walks under the pole of a vara, on the right shoulder, a hand on the back of who is before. */
	ASTA_DESTRA(40, Come.WALKING),
	/** Walks under the pole of a vara, on the left shoulder, a hand on the back of who is before. */
	ASTA_SINISTRA(40, Come.WALKING),
	/** Strikes the clapper once: the men know what it means. */
	CIACCULA(24, Come.ONCE),
	/** Carries a candle before the chest, slowly. */
	CERO(60, Come.WALKING),
	/** Carries the pole of a banner upright, with both hands. */
	STENDARDO(60, Come.WALKING),
	/** Beats the drum at the waist, a stroke with each hand. */
	TAMBURO(20, Come.WALKING),
	/** Eats what is in the hand: a bite, and one looks about while chewing. */
	MANGIA(88, Come.WALKING),
	/** A sip, the head back, and the glass comes down again. */
	BEVE(96, Come.STILL),
	/** Raises the glass to somebody, and drinks. */
	BRINDA(60, Come.ONCE),
	/** Bends over who is lying down, both hands busy, and looks them in the face. */
	SOCCORRE(64, Come.STILL),
	/** Pushes a stretcher, or a chair with somebody in it, both hands on the bar. */
	SPINGE(40, Come.WALKING),
	/** The hand to the brow, and it stays there. */
	SALUTO_MILITARE(80, Come.STILL),
	/** Stands still, the arms along the body, the chin up. */
	SULL_ATTENTI(80, Come.STILL),
	/** Jumps opening arms and legs, and the hands meet over the head. */
	GINNASTICA(20, Come.STILL),
	/** Plays the trombone, the slide out and in. */
	TROMBONE(32, Come.WALKING),
	/** Plays the bass flugelhorn, held upright before the chest. */
	FLICORNO(32, Come.WALKING),
	/** Stands behind a bench and aims with both arms, breathing slowly. */
	MIRA(80, Come.STILL),
	/** Waves a little flag over the head. */
	AGITA(24, Come.WALKING),
	/** Works at a bench with both hands, a tool in one. */
	LAVORA_AL_BANCO(32, Come.STILL),
	/** Draws circles in the air with a light, the arm stretched out. */
	CERCHIO_LUCE(24, Come.WALKING),
	/** Sweeps: the broom goes out to one side and comes back. */
	SPAZZA(32, Come.WALKING),
	/** Opens the arms to somebody and holds them for a moment. */
	ABBRACCIA(52, Come.ONCE),
	/** Bounces a ball beside them as they go. */
	PALLEGGIA(9, Come.WALKING),
	/** Shoots at the basket: up with both hands, and the wrist goes on after the ball. */
	TIRA_A_CANESTRO(24, Come.ONCE),
	/** Keeps between somebody and where they want to go, low, the arms wide. */
	DIFENDE(16, Come.WALKING),
	/** Jumps with both arms up. */
	SALTA_A_MURO(16, Come.ONCE),
	/** Takes a low ball on the forearms, the hands one in the other. */
	BAGHER(14, Come.ONCE),
	/** Sends a ball up with the fingers of both hands, over the brow. */
	PALLEGGIO_ALTO(12, Come.ONCE),
	/** Hits a high ball down over the net. */
	SCHIACCIATA(24, Come.ONCE),
	/** Throws a ball up and hits it from above. */
	BATTUTA(18, Come.ONCE),
	/** Hits a ball with the arm coming from outside. */
	DRITTO(12, Come.ONCE),
	/** Hits a ball with the arm coming from across the chest. */
	ROVESCIO(12, Come.ONCE),
	/** Puts the hand before a ball that comes straight. */
	VOLEE(9, Come.ONCE),
	/** Hits a high ball down, the feet on the ground. */
	SMASH(16, Come.ONCE),
	/** Kicks. */
	CALCIA(10, Come.ONCE),
	/** Throws both hands to where the ball is going. */
	PARA(18, Come.ONCE),
	/** Holds the other by the jacket, and gives a tug to feel how they stand. */
	PRESA(32, Come.WALKING),
	/** Turns under the other and pulls down. */
	PROIETTA(26, Come.ONCE),
	/** Falls on the back as one who has learnt to, an arm that beats the mat; and gets up. */
	CADE(40, Come.ONCE),
	/** Pulls an oar, sitting: the arms go far, the back brings them home. */
	VOGA(42, Come.ONCE),
	/** Bows with the hands along the thighs, before and after. */
	SALUTO_TATAMI(36, Come.ONCE),
	/** Sends a bowl along the ground, the arm swinging from behind. */
	LANCIA_BOCCIA(22, Come.ONCE),
	/** Bent over two bowls, holds a string between them. */
	MISURA(60, Come.STILL),
	/** Holds a fishing rod and looks at the float. */
	PESCA(100, Come.STILL),
	/** Hauls at a net with the whole back, hand after hand. */
	TIRA_RETE(36, Come.STILL),
	/** Holds the nozzle in the tank and watches the figures. */
	EROGA(60, Come.STILL),
	/** Cleans a windscreen, to one side and back. */
	PULISCE_VETRO(24, Come.STILL),
	/** Counts with the face in the arms, and does not look. */
	CONTA(40, Come.STILL),
	/** Dances on the spot, the shoulders first. */
	BALLA(32, Come.STILL),
	/** Sings with a microphone in the hand. */
	CANTA(60, Come.WALKING),
	/** Plays the guitar. */
	CHITARRA(24, Come.WALKING),
	/** Bends down to stroke an animal. */
	ACCAREZZA(36, Come.STILL),
	/** Puts a hand up to say something. */
	ALZA_LA_MANO(44, Come.ONCE);

	/** How a gesture is done. */
	private enum Come {
		/** Once, and it is over. */
		ONCE,
		/** Kept up, standing still or sitting. */
		STILL,
		/** Kept up, walking too. */
		WALKING,
		/** Kept up standing still, and the hands leave it to talk. */
		FREE,
		/** Kept up walking too, and the hands leave it to talk. */
		FREE_WALKING
	}

	private static final Gesto[] ALL = values();

	private final int ticks;
	private final Come how;

	Gesto(int ticks, Come how) {
		this.ticks = ticks;
		this.how = how;
	}

	/** How long it lasts, or how long one round of it does, in ticks. */
	public int ticks() {
		return ticks;
	}

	/** Whether it is done once and is over, and not kept up. */
	public boolean once() {
		return how == Come.ONCE;
	}

	/** Whether one keeps it up walking too. */
	public boolean walking() {
		return how == Come.WALKING || how == Come.FREE_WALKING;
	}

	/** Whether the hands leave it when one has something to say. */
	public boolean free() {
		return how == Come.FREE || how == Come.FREE_WALKING;
	}

	/** The gesture with that number, or null. */
	public static Gesto byNumber(int number) {
		return number < 0 || number >= ALL.length ? null : ALL[number];
	}
}
