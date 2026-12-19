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
			{0.7f, 0.55f, -1.2f}, {-0.7f, 0.55f, -1.2f}, {0.7f, 0.55f, -3.0f}, {-0.7f, 0.55f, -3.0f}}),
	/** The small electric bus of the old town, the "pollicino": four seats on the side of the driver, two behind the door. */
	MINIBUS("minibus", 2.1f, 2.7f, 0.16f, 0.006f, 4.5f, 0.04f, new float[][]{
			{0.62f, 0.5f, 0.6f}, {0.62f, 0.5f, -0.3f}, {0.62f, 0.5f, -1.2f}, {-0.62f, 0.5f, -1.2f}, {0.62f, 0.5f, -2.1f}, {-0.62f, 0.5f, -2.1f}});

	public static final int COLORS = 4;

	private final String id;
	private final float width;
	private final float height;
	private final float maxSpeed;
	private final float acceleration;
	private final float turnDegrees;
	private final float maxReverse;
	private final float[][] seats;

	VehicleType(String id, float width, float height, float maxSpeed, float acceleration, float turnDegrees, float maxReverse, float[][] seats) {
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

	/** Players can own it (keys sold by dealers); the bus belongs to the city. */
	public boolean ownable() {
		return !bus();
	}

	/** The buses, large and small: people get on and off at the stops. */
	public boolean bus() {
		return this == AUTOBUS || this == MINIBUS;
	}

	public String nameKey() {
		return "trapani_mafia.vehicle." + id;
	}
}
