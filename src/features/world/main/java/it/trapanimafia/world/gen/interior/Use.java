package it.trapanimafia.world.gen.interior;

/** What a room is for: it decides its floor, its walls, its lamps and what stands in it. */
public enum Use {
	/** The way in of a house of many families, from the street to the stairs; the landings. */
	HALL,
	CORRIDOR,
	/** At home: the room one comes into, the kitchen, both in one, and the rest. */
	LIVING, KITCHEN, LIVING_KITCHEN, DINING, STUDIO, BEDROOM, CHILDREN, STUDY, BATH, CLOSET,
	/** On the ground floor. */
	SHOP, BACKROOM, CELLAR, GARAGE, WORKS,
	/** Where one works and is served. */
	OFFICE, WAITING, MEETING, ARCHIVE, CLASSROOM, GUEST,
	/** Where the council of a town sits: the bench of who presides, the seats of the councillors, the benches of the public. */
	COUNCIL,
	/** Shut in on every side: nobody gets there. */
	SEALED;

	/** Whether somebody lives there. */
	public boolean home() {
		return switch (this) {
			case LIVING, KITCHEN, LIVING_KITCHEN, DINING, STUDIO, BEDROOM, CHILDREN, STUDY, BATH, CLOSET, CORRIDOR -> true;
			default -> false;
		};
	}

	/** Whether its walls are tiled to the height of a man. */
	boolean tiled() {
		return this == BATH || this == KITCHEN;
	}
}
