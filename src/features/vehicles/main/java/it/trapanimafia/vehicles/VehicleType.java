package it.trapanimafia.vehicles;

/**
 * Drivable vehicles, generic and unbranded. Speeds are Minecraft "speed" values: the top speed on flat ground is
 * about 2.2 times {@code maxSpeed} blocks per tick (motorino ~33 km/h, utilitaria ~45 km/h, motocarro ~25 km/h).
 *
 * @param seats seat offsets in the vehicle's frame: x to the right, y up, z forward (blocks)
 */
public enum VehicleType {
	MOTORINO("motorino", 0.9f, 1.3f, 0.21f, 0.010f, 5.5f, 0.05f, new float[][]{{0f, 0.55f, -0.05f}, {0f, 0.62f, -0.55f}}),
	UTILITARIA("utilitaria", 1.8f, 1.5f, 0.28f, 0.008f, 3.8f, 0.07f, new float[][]{{0.38f, 0.12f, 0.05f}, {-0.38f, 0.12f, 0.05f}}),
	MOTOCARRO("motocarro", 1.3f, 1.6f, 0.16f, 0.007f, 4.2f, 0.05f, new float[][]{{0f, 0.3f, 0.55f}}),
	/** City bus: only driven by the city's drivers on its route; players ride as passengers. */
	AUTOBUS("autobus", 2.6f, 3.2f, 0.18f, 0.006f, 2.5f, 0.04f, new float[][]{
			{0.7f, 0.55f, 2.4f}, {-0.7f, 0.55f, 2.4f}, {0.7f, 0.55f, 0.6f}, {-0.7f, 0.55f, 0.6f},
			{0.7f, 0.55f, -1.2f}, {-0.7f, 0.55f, -1.2f}, {0.7f, 0.55f, -3.0f}, {-0.7f, 0.55f, -3.0f}},
			// on foot in the aisle, under the rails (phase 16): the feet on the floor, which is seven pixels up
			new float[][]{{0.06f, 0.44f, 2.0f}, {-0.06f, 0.44f, 1.2f}, {0.06f, 0.44f, 0.3f}, {-0.06f, 0.44f, -0.5f}, {0.06f, 0.44f, -1.7f}, {-0.06f, 0.44f, -2.5f}}),
	/** The small electric bus of the old town, the "pollicino": four seats on the side of the driver, two behind the door. */
	MINIBUS("minibus", 2.1f, 2.7f, 0.16f, 0.006f, 4.5f, 0.04f, new float[][]{
			{0.62f, 0.5f, 0.6f}, {0.62f, 0.5f, -0.3f}, {0.62f, 0.5f, -1.2f}, {-0.62f, 0.5f, -1.2f}, {0.62f, 0.5f, -2.1f}, {-0.62f, 0.5f, -2.1f}}),
	/** The bicycle (phase 19 [UL-25]): the bikes of the sharing on the seafront and those of the town; pedals, no engine, no fuel, no licence (~16 km/h). */
	BICI("bici", 0.7f, 1.3f, 0.10f, 0.006f, 6.5f, 0.02f, new float[][]{{0f, 0.62f, 0.12f}}),
	/** The electric scooter for hire (phase 19 [UL-25]): one stands on it, twenty an hour at the most, no fuel, no licence, a helmet. */
	MONOPATTINO("monopattino", 0.6f, 1.3f, 0.125f, 0.007f, 6.0f, 0.02f, new float[][]{{0f, 0.8f, -0.05f}}),
	/** The lorry of a player who carries goods to the ferry (phase 19 [UL-42]): eight metres, a high cab, the box with the curtains; the C licence is the B here. */
	CAMION("autocarro", 2.5f, 3.6f, 0.19f, 0.005f, 2.4f, 0.04f, new float[][]{{0.56f, 1.6f, 3.35f}, {-0.56f, 1.6f, 3.35f}}),
	/** The coach of the towns of the province (phase 20 [PV-6]): ten metres, a high floor with the luggage under it, five rows of high seats, one door by the driver. */
	CORRIERA("corriera", 2.6f, 3.4f, 0.2f, 0.006f, 2.3f, 0.04f, new float[][]{
			{0.7f, 0.93f, 2.9f}, {-0.7f, 0.93f, 2.9f}, {0.7f, 0.93f, 1.3f}, {-0.7f, 0.93f, 1.3f}, {0.7f, 0.93f, -0.3f}, {-0.7f, 0.93f, -0.3f}, {0.7f, 0.93f, -1.9f}, {-0.7f, 0.93f, -1.9f},
			{0.7f, 0.93f, -3.5f}, {-0.7f, 0.93f, -3.5f}}),
	/** The tractor of the vineyards with its trailer (phase 20 [PV-38]): slow, in the country, with a farmer at the wheel and on the trailer what the month brings. */
	TRATTORE("trattore", 1.9f, 2.6f, 0.12f, 0.005f, 4.6f, 0.05f, new float[][]{{0f, 1.02f, -0.35f}}),
	/** The tank lorry (phase 20 [PV-14, PV-20]): the water of the Protezione civile for the towns without any, and at harvest the must and the oil; the liveries say what. */
	CISTERNA("cisterna", 2.5f, 3.4f, 0.18f, 0.005f, 2.4f, 0.04f, new float[][]{{0.56f, 1.42f, 3.35f}, {-0.56f, 1.42f, 3.35f}}),
	/** The lorry of the marble with its flat bed (phase 20 [PV-23], tools/mezzi_cava.py): its liveries 0 and 1 are two lorries with their blocks chained on, 2 and 3 the same two going back empty. */
	PIANALE("pianale", 2.5f, 3.6f, 0.18f, 0.005f, 2.4f, 0.04f, new float[][]{{0.56f, 1.6f, 3.35f}, {-0.56f, 1.6f, 3.35f}}),
	/** The pick-up of the country (phase 20 [PV-15]): the volunteers of the fires and the foresters with their small tank on it, the farmers with a crate. */
	FUORISTRADA("fuoristrada", 1.9f, 1.9f, 0.25f, 0.008f, 3.4f, 0.06f, new float[][]{{0.4f, 0.42f, 0.55f}, {-0.4f, 0.42f, 0.55f}}),
	/** The pumper of the fire brigade (phase 26 [VF-5]): the cab with two rows, the lockers, the ladder; drawn with free faces only. It belongs to the brigade. */
	AUTOPOMPA("autopompa", 2.5f, 3.1f, 0.24f, 0.006f, 2.6f, 0.05f, new float[][]{{0.62f, 0.82f, 2.5f}, {-0.62f, 0.82f, 2.5f}, {0.62f, 0.82f, 1.28f}, {-0.62f, 0.82f, 1.28f}}),
	/** The ladder truck: on its four legs the ladder goes up in three lengths, up to seventeen blocks, with the basket at its end (see {@link Opera}). */
	AUTOSCALA("autoscala", 2.5f, 3.6f, 0.22f, 0.005f, 2.4f, 0.05f, new float[][]{{0.62f, 0.82f, 2.5f}, {-0.62f, 0.82f, 2.5f}}),
	/** The one that brings the water, on three axles. */
	AUTOBOTTEPOMPA("autobottepompa", 2.5f, 3.3f, 0.21f, 0.005f, 2.3f, 0.05f, new float[][]{{0.62f, 0.82f, 2.5f}, {-0.62f, 0.82f, 2.5f}}),
	/** The crane truck. */
	AUTOGRU("autogru", 2.5f, 3.4f, 0.19f, 0.005f, 2.3f, 0.05f, new float[][]{{0.62f, 0.82f, 2.5f}, {-0.62f, 0.82f, 2.5f}}),
	/** The truck of the rescues, with its tools behind the shutters and the lamps on a mast. */
	CARRO_SOCCORSO("carro_soccorso", 2.5f, 3.5f, 0.23f, 0.006f, 2.5f, 0.05f, new float[][]{{0.62f, 0.82f, 2.5f}, {-0.62f, 0.82f, 2.5f}}),
	/** The big one of the airport. */
	MEZZO_AEROPORTUALE("mezzo_aeroportuale", 2.7f, 3.8f, 0.26f, 0.007f, 2.2f, 0.05f, new float[][]{{0.69f, 1.13f, 2.96f}, {-0.69f, 1.13f, 2.96f}}),
	/** The van of the brigade: a crew of two, the dogs, the divers, the headquarters, by its livery. */
	FURGONE_VVF("furgone_vvf", 2.0f, 2.7f, 0.27f, 0.008f, 3.2f, 0.06f, new float[][]{{0.47f, 0.52f, 2.12f}, {-0.47f, 0.52f, 2.12f}}),
	/** The pick-up of the brigade for the woods. */
	FUORISTRADA_VVF("fuoristrada_vvf", 1.9f, 2.1f, 0.26f, 0.008f, 3.4f, 0.06f, new float[][]{{0.4f, 0.42f, 0.55f}, {-0.4f, 0.42f, 0.55f}}),
	/** The ambulance (phase 27 [OS-4, OS-5]): who drives, who sits beside; the third place is that of the stretcher, in the room behind. Its liveries: the 118, the 118 with a doctor, the volunteers, the transfers. */
	AMBULANZA("ambulanza", 2.0f, 2.8f, 0.27f, 0.008f, 3.2f, 0.06f, new float[][]{{0.47f, 0.52f, 2.12f}, {-0.47f, 0.52f, 2.12f}, {0.22f, 0.78f, -0.1f}}),
	/** The car of the doctor. */
	AUTOMEDICA("automedica", 1.9f, 2.0f, 0.3f, 0.009f, 3.6f, 0.07f, new float[][]{{0.4f, 0.32f, 0.45f}, {-0.4f, 0.32f, 0.45f}}),
	/** The mobile unit where one gives blood (phase 27 [OS-36]): it stands in a square with its awning out, and nobody drives it off; its two places are the armchairs inside. */
	AUTOEMOTECA("autoemoteca", 2.1f, 2.7f, 0.16f, 0.006f, 4.5f, 0.04f, new float[][]{{0.56f, 0.5f, 0.12f}, {0.56f, 0.5f, -1.34f}}),
	/** The lorry with a canvas top (phase 28 [FA-31, FA-33, FA-41], tools/mezzi_militari.py): who drives, who sits beside, six on the benches behind. Its liveries: two of the regiment, the Protezione civile, the volunteers. */
	CAMION_TELONATO("camion_telonato", 2.5f, 3.6f, 0.2f, 0.005f, 2.5f, 0.05f, new float[][]{{0.56f, 1.5f, 3.1f}, {-0.56f, 1.5f, 3.1f}, {0.72f, 1.42f, 0.4f}, {-0.72f, 1.42f, 0.4f}, {0.72f, 1.42f, -0.9f}, {-0.72f, 1.42f, -0.9f}, {0.72f, 1.42f, -2.2f}, {-0.72f, 1.42f, -2.2f}}),
	/** The pick-up with its bed under a canvas, in the same liveries. */
	FUORISTRADA_TELONATO("fuoristrada_telonato", 1.9f, 2.1f, 0.26f, 0.008f, 3.4f, 0.06f, new float[][]{{0.4f, 0.42f, 0.55f}, {-0.4f, 0.42f, 0.55f}}),
	/** The wheeled one that carries six behind small thick panes (phase 28 [FA-42], tools/mezzi_corazzati.py): heavy, slow to get going and slow in a bend, fifty-five an hour at the most. An invention of the game, and the next one too. */
	BLINDATO("blindato", 2.6f, 2.8f, 0.345f, 0.0045f, 1.8f, 0.045f, new float[][]{{0.47f, 1.3f, 1.05f}, {-0.47f, 1.3f, 1.05f}, {0.92f, 1.2f, -0.25f}, {-0.92f, 1.2f, -0.25f}, {0.92f, 1.2f, -1.4f}, {-0.92f, 1.2f, -1.4f}}),
	/** The tracked one with its round turret (phase 28 [FA-44]): thirty-five an hour, it turns where it stands; who drives has the head out ahead, who sits in the turret turns it by looking round. It never leaves the training ground. */
	CINGOLATO("cingolato", 3.0f, 2.5f, 0.221f, 0.006f, 2.9f, 0.08f, new float[][]{{0.52f, 1.33f, 1.85f}, {0f, 2.13f, -0.28f}});

	public static final int COLORS = 4;

	private final String id;
	private final float width;
	private final float height;
	private final float maxSpeed;
	private final float acceleration;
	private final float turnDegrees;
	private final float maxReverse;
	private final float[][] seats;
	/** Where one stands, after the seats: only the big bus has an aisle with rails. */
	private final float[][] stands;

	VehicleType(String id, float width, float height, float maxSpeed, float acceleration, float turnDegrees, float maxReverse, float[][] seats) {
		this(id, width, height, maxSpeed, acceleration, turnDegrees, maxReverse, seats, new float[0][]);
	}

	VehicleType(String id, float width, float height, float maxSpeed, float acceleration, float turnDegrees, float maxReverse, float[][] seats, float[][] stands) {
		this.stands = stands;
		this.id = id;
		this.width = width;
		this.height = height;
		this.maxSpeed = maxSpeed;
		this.acceleration = acceleration;
		this.turnDegrees = turnDegrees;
		this.maxReverse = maxReverse;
		this.seats = seats;
	}

	public String id() {
		return id;
	}

	public float width() {
		return width;
	}

	public float height() {
		return height;
	}

	public float maxSpeed() {
		return maxSpeed;
	}

	public float acceleration() {
		return acceleration;
	}

	public float turnDegrees() {
		return turnDegrees;
	}

	public float maxReverse() {
		return maxReverse;
	}

	public int seatCount() {
		return seats.length;
	}

	public float[] seat(int index) {
		return seats[Math.clamp(index, 0, seats.length - 1)];
	}

	/** The places aboard: the seats, then where one stands. */
	public int places() {
		return seats.length + stands.length;
	}

	/** A place: a seat for the first ones, then a place on foot (the feet on the floor). */
	public float[] place(int index) {
		return index < seats.length ? seat(index) : stands[Math.clamp(index - seats.length, 0, stands.length - 1)];
	}

	/** Players can own it (keys sold by dealers); the bus belongs to the city, the bikes of the sharing are rented. */
	public boolean ownable() {
		return !bus() && !pedals() && this != TRATTORE && this != CISTERNA && this != PIANALE && this != FUORISTRADA && !emergenza() && !servizio();
	}

	/** The bike and the electric scooter: no fuel, no licence, no crash report; a bell for a horn. */
	public boolean pedals() {
		return this == BICI || this == MONOPATTINO;
	}

	/** The trucks of the fire brigade: they belong to it, the horn key works their siren. */
	public boolean pompieri() {
		return switch (this) {
			case AUTOPOMPA, AUTOSCALA, AUTOBOTTEPOMPA, AUTOGRU, CARRO_SOCCORSO, MEZZO_AEROPORTUALE, FURGONE_VVF, FUORISTRADA_VVF -> true;
			default -> false;
		};
	}

	/** Those of the health service (phase 27): the ambulance and the car of the doctor. */
	public boolean sanitario() {
		return this == AMBULANZA || this == AUTOMEDICA;
	}

	/** Those with the blue lamps and the siren, that belong to a service and to nobody. */
	public boolean emergenza() {
		return pompieri() || sanitario();
	}

	/** Those of the regiment and of the Protezione civile (phase 28): nobody owns one, who drives it has been given it. */
	public boolean servizio() {
		return this == CAMION_TELONATO || this == FUORISTRADA_TELONATO || corazzato();
	}

	/** The two heavy ones of the training ground. */
	public boolean corazzato() {
		return this == BLINDATO || this == CINGOLATO;
	}

	/** Whether it goes on tracks: it steers by them, also where it stands. */
	public boolean cingoli() {
		return this == CINGOLATO;
	}

	/** Whether it has something on it that turns and that somebody aims. */
	public boolean torretta() {
		return this == CINGOLATO;
	}

	/** Whether it is made of free faces alone (tools/gen_mezzi.py): there is no older one of boxes. */
	public boolean soloFacce() {
		return emergenza() || servizio() || this == PIANALE || this == AUTOEMOTECA;
	}

	/** How far before the middle of it the road must be clear for it not to touch, in blocks. */
	double muso() {
		return switch (this) {
			case AUTOBUS -> 5.8;
			case CORRIERA -> 6.3;
			case MINIBUS, AUTOEMOTECA -> 3.9;
			case CAMION, CISTERNA, PIANALE, AUTOPOMPA, AUTOSCALA, AUTOBOTTEPOMPA, AUTOGRU, CARRO_SOCCORSO, FURGONE_VVF, AMBULANZA, CAMION_TELONATO, BLINDATO, CINGOLATO -> 5.4;
			case MEZZO_AEROPORTUALE -> 6.0;
			case FUORISTRADA, FUORISTRADA_VVF, AUTOMEDICA, FUORISTRADA_TELONATO -> 4.4;
			default -> 1.2 + width;
		};
	}

	/** Half the length of it over its hitbox, to know whether some of it is in sight. */
	public double lungo() {
		return switch (this) {
			case AUTOBUS -> 5.0;
			case CORRIERA -> 5.4;
			case TRATTORE -> 4.8;
			case MINIBUS, AUTOEMOTECA -> 3.0;
			case CAMION, CISTERNA, PIANALE, MEZZO_AEROPORTUALE -> 3.8;
			case AUTOPOMPA, AUTOSCALA, AUTOBOTTEPOMPA, AUTOGRU, CARRO_SOCCORSO, CAMION_TELONATO, BLINDATO, CINGOLATO -> 3.4;
			case FURGONE_VVF, AMBULANZA -> 2.8;
			default -> 2.0;
		};
	}

	/** The buses, large and small, and the coach: people get on and off at the stops. */
	public boolean bus() {
		return this == AUTOBUS || this == MINIBUS || this == CORRIERA;
	}

	/** Where the door one gets on by is, ahead of the middle: by the driver on the coach. And how high the floor is over the road. */
	double door() {
		return this == CORRIERA ? 4.2 : -0.2;
	}

	double floor() {
		return this == CORRIERA ? 0.81 : Passeggeri.FLOOR;
	}

	public String nameKey() {
		return "trapani_mafia.vehicle." + id;
	}
}
