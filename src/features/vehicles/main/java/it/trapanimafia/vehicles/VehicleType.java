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
	/** The pick-up of the country (phase 20 [PV-15]): the volunteers of the fires and the foresters with their small tank on it, the farmers with a crate. */
	FUORISTRADA("fuoristrada", 1.9f, 1.9f, 0.25f, 0.008f, 3.4f, 0.06f, new float[][]{{0.4f, 0.42f, 0.55f}, {-0.4f, 0.42f, 0.55f}}),
	/** The pumper of the fire brigade (phase 26 [VF-5]): the cab with two rows, the lockers, the ladder; drawn with free faces only. It belongs to the brigade. */
	AUTOPOMPA("autopompa", 2.5f, 3.1f, 0.24f, 0.006f, 2.6f, 0.05f, new float[][]{{0.62f, 0.82f, 2.5f}, {-0.62f, 0.82f, 2.5f}, {0.62f, 0.82f, 1.28f}, {-0.62f, 0.82f, 1.28f}});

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
		return !bus() && !pedals() && this != TRATTORE && this != CISTERNA && this != FUORISTRADA && this != AUTOPOMPA;
	}

	/** The bike and the electric scooter: no fuel, no licence, no crash report; a bell for a horn. */
	public boolean pedals() {
		return this == BICI || this == MONOPATTINO;
	}

	/** Whether it is made of free faces alone (tools/gen_mezzi.py): there is no older one of boxes. */
	public boolean soloFacce() {
		return this == AUTOPOMPA;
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
