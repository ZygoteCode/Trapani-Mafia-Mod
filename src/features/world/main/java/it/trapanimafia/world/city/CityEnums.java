package it.trapanimafia.world.city;

/**
 * Classification enums of the city dataset. They are serialized by name (see {@link CityDataIO}),
 * so constants can be added or reordered without breaking existing data files.
 */
public final class CityEnums {
	private CityEnums() {
	}

	public enum BuildingKind {
		GENERIC, RESIDENTIAL, HOUSE, APARTMENTS, TERRACE, COMMERCIAL, RETAIL, OFFICE, INDUSTRIAL, WAREHOUSE,
		CHURCH, CHAPEL, CATHEDRAL, MONASTERY, SCHOOL, UNIVERSITY, HOSPITAL, PUBLIC, GOVERNMENT, CIVIC,
		HOTEL, GARAGE, SHED, ROOF, RUINS, CONSTRUCTION, TOWER, FORTIFICATION, TRAIN_STATION, TRANSPORTATION,
		SPORTS, KIOSK, FARM, GREENHOUSE, SERVICE, CASTLE, STADIUM,
		/** A round tank of steel or of concrete: the wine of a winery, the grain of a farm. */
		SILO,
		/** What the map has in a cemetery: a chapel, a row of niches ({@code Camposanto}). Not in the data: it is said when they are read. */
		SEPOLTURA;

		public boolean isReligious() {
			return this == CHURCH || this == CHAPEL || this == CATHEDRAL || this == MONASTERY;
		}

		public boolean isLowStructure() {
			return this == GARAGE || this == SHED || this == ROOF || this == KIOSK || this == GREENHOUSE || this == RUINS || this == SILO;
		}
	}

	public enum RoofShape {
		FLAT, HIPPED, GABLED, DOME, NONE
	}

	public enum HeightSource {
		/** {@code height=*} tag. */
		TAG_HEIGHT,
		/** {@code building:levels=*} tag. */
		TAG_LEVELS,
		/** Estimated from building type, footprint and district. */
		ESTIMATED,
		/** Hand-tuned value for a recognised landmark. */
		LANDMARK,
		/** Measured by the LiDAR survey of the Ministry of the Environment (tools/build_altezze.py, TF-15). */
		LASER,
		/** Measured on the 1:2000 technical map of the Region: from the ground to the eaves. */
		MAP
	}

	/**
	 * When and for whom a building was built: what its storeys and its fronts look like (TF-4,
	 * docs/studi/TRAPANI_FEDELTA_VISIVA.md section 3). Given by the importer from the zone and the height.
	 */
	public enum Epoch {
		/** The Giudecca, San Pietro: houses leaning on each other round little courts, portals of stone. */
		MEDIEVAL,
		/** The palazzi of the Corso, of Via Garibaldi, of the Palazzo quarter: piano nobile, balconies on corbels. */
		BAROQUE,
		/** The grid of the plan of 1869 to the east of Via Trenta Gennaio: regular neoclassical fronts. */
		NINETEENTH,
		/** The first half of the twentieth century. */
		TWENTIETH,
		/** The blocks of flats from the fifties on: long balconies, roller shutters, shops on the ground floor. */
		POSTWAR,
		/** Council housing: Cappuccinelli, Fontanelle, Sant'Alberto. */
		COUNCIL,
		/** The low houses of the villages and of the outskirts, one or two storeys. */
		VILLAGE,
		/** The stone houses of Erice. */
		ERICE,
		/** Houses among the fields, the bagli. */
		COUNTRY,
		/** Sheds and stores of the port and of the industrial estates. */
		WORKS
	}

	public enum RoadKind {
		MOTORWAY, TRUNK, PRIMARY, SECONDARY, TERTIARY, UNCLASSIFIED, RESIDENTIAL, LIVING_STREET, SERVICE,
		PEDESTRIAN, FOOTWAY, PATH, CYCLEWAY, STEPS, TRACK, RAIL, PIER, BREAKWATER, OTHER;

		public boolean carriesCars() {
			return switch (this) {
				case MOTORWAY, TRUNK, PRIMARY, SECONDARY, TERTIARY, UNCLASSIFIED, RESIDENTIAL, LIVING_STREET, SERVICE, TRACK -> true;
				default -> false;
			};
		}

		public boolean pedestrianOnly() {
			return this == PEDESTRIAN || this == FOOTWAY || this == PATH || this == STEPS || this == CYCLEWAY;
		}
	}

	public enum Surface {
		DEFAULT, ASPHALT, PAVING_STONES, SETT, CONCRETE, UNPAVED, GRAVEL, SAND, GRASS, WOOD
	}

	public enum AreaKind {
		// Background land use first (lowest priority), water and paved public spaces last (highest).
		RESIDENTIAL, COMMERCIAL, RETAIL, INDUSTRIAL, RAILWAY, MILITARY, CONSTRUCTION, BROWNFIELD,
		/** A quarry, a field of solar panels. */
		QUARRY,
		FARMLAND, VINEYARD, ORCHARD, OLIVE_GROVE, CITRUS_GROVE, SOLAR, MEADOW, GRASS, SCRUB, FOREST, WETLAND, BARE_ROCK, SAND, BEACH,
		CEMETERY, PARK, GARDEN, PLAYGROUND, PITCH, PARKING, HARBOUR, PEDESTRIAN, PIER, BREAKWATER,
		/** A swimming pool; a tank of water for the fields, the gebbia. */
		POOL, TANK,
		SALT_POND, WATER;

		/** Higher wins when areas overlap. */
		public int priority() {
			return ordinal();
		}

		/** What is grown in rows. */
		public boolean grove() {
			return this == VINEYARD || this == ORCHARD || this == OLIVE_GROVE || this == CITRUS_GROVE;
		}
	}

	public enum PoiKind {
		BAR, CAFE, RESTAURANT, FAST_FOOD, ICE_CREAM, PUB, BAKERY, PASTRY, FISHMONGER, BUTCHER, GREENGROCER,
		SUPERMARKET, CONVENIENCE, TOBACCO, PHARMACY, BANK, ATM, POST_OFFICE, SCHOOL, KINDERGARTEN, UNIVERSITY,
		HOSPITAL, CLINIC, DOCTORS, DENTIST, PLACE_OF_WORSHIP, POLICE, FIRE_STATION, TOWNHALL, COURTHOUSE,
		PRISON, LIBRARY, MUSEUM, THEATRE, CINEMA, HOTEL, GUEST_HOUSE, FUEL, BUS_STATION, BUS_STOP,
		FERRY_TERMINAL, TRAIN_STATION, MARKETPLACE, CLOTHES, SHOES, HAIRDRESSER, BEAUTY, HARDWARE,
		ELECTRONICS, BOOKS, NEWSAGENT, JEWELRY, FURNITURE, CAR_REPAIR, CAR_DEALER, BICYCLE, FLORIST,
		GIFT, OPTICIAN, LAUNDRY, ESTATE_AGENT, TRAVEL_AGENCY, OFFICE, LAWYER, NOTARY, MONUMENT,
		ATTRACTION, VIEWPOINT, FOUNTAIN, MEMORIAL, HISTORIC, SPORTS_CENTRE, GYM, STADIUM, MARINA,
		BEACH_RESORT, WINE, DELI, SHOP_OTHER, AMENITY_OTHER, CRAFT, TOURISM_OTHER,
		/** A traffic light (OSM highway=traffic_signals), a node on the road. */
		TRAFFIC_SIGNALS,
		/** A pedestrian crossing (OSM highway=crossing), a node on the road. */
		CROSSING,
		/** A windmill (OSM man_made=windmill), such as the historic mills of the salt pans. */
		WINDMILL,
		/** A public bench (OSM amenity=bench), a node: built by the generator, citizens sit on it. */
		BENCH,
		/** A neighbourhood, quarter, hamlet, village or town (OSM place=*), a node: for orientation and the location HUD. */
		QUARTIERE
	}

	public enum BarrierKind {
		CITY_WALL, WALL, RETAINING_WALL, FENCE, HEDGE,
		/** The low wall of stones without mortar between two fields; the bed of a stream, dry for most of the year. */
		DRY_WALL, STREAM,
		/** The fence of a military zone (phase 28), wire on a low wall. Not in the data: it is said when they are read. */
		RECINTO
	}

	/**
	 * Monuments that receive hand-tuned procedural architecture instead of the generic facade generator.
	 * Matching rules live in the importer (by OSM name / wikidata); see reports/city-coverage-report.md.
	 */
	public enum Landmark {
		NONE,
		TORRE_DI_LIGNY,
		CATTEDRALE_SAN_LORENZO,
		CHIESA_PURGATORIO,
		PALAZZO_SENATORIO,
		TORRE_OROLOGIO,
		PALAZZO_GIUDECCA,
		COLOMBAIA,
		CHIESA_COLLEGIO_GESUITI,
		SANTUARIO_ANNUNZIATA,
		CHIESA_SAN_FRANCESCO,
		CHIESA_SANT_AGOSTINO,
		CHIESA_SAN_DOMENICO,
		MERCATO_PESCE,
		LAZZARETTO
	}

	/** Bit flags shared by all features. */
	public static final int FLAG_IN_COMUNE = 1;
	public static final int FLAG_HISTORIC_CENTRE = 1 << 1;
	public static final int FLAG_ONEWAY = 1 << 2;
	public static final int FLAG_BRIDGE = 1 << 3;
	public static final int FLAG_TUNNEL = 1 << 4;
	public static final int FLAG_AREA_HIGHWAY = 1 << 5;
	/**
	 * A way through a building at street level (OSM tunnel=building_passage, covered=yes or arcade): the archways of
	 * the old towns, which the generator opens under the building, unlike a tunnel.
	 */
	public static final int FLAG_PASSAGE = 1 << 6;
}
