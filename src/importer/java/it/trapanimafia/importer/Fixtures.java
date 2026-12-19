package it.trapanimafia.importer;

import it.trapanimafia.importer.OsmCollector.OsmElement;

/**
 * Which nodes of OpenStreetMap are things that stand in the streets, and what they are called in the data of the city: the words that
 * the generator knows (StreetThings, StreetSigns).
 */
final class Fixtures {
	/** @param note what else the map says of it, or null */
	record Known(String what, String note) {
	}

	private Fixtures() {
	}

	static Known of(OsmElement e) {
		String sign = e.tag("traffic_sign"), highway = e.tag("highway"), amenity = e.tag("amenity"), barrier = e.tag("barrier");
		if (sign != null) {
			String speed = e.tag("maxspeed");
			return sign.equals("city_limit") ? new Known("citta", e.tag("name")) : sign.equals("maxspeed") && speed != null && speed.matches("\\d+") ? new Known("limite", speed) : null;
		}
		if (highway != null) {
			switch (highway) {
				case "stop":
					return new Known("stop", e.tag("direction"));
				case "give_way":
					return new Known("precedenza", e.tag("direction"));
				case "milestone":
					return e.has("distance") ? new Known("miliare", e.tag("distance")) : null;
				default:
					break;
			}
		}
		if (barrier != null) {
			switch (barrier) {
				case "bollard":
					return new Known("paletto", null);
				case "block":
					return new Known("dissuasore", null);
				default:
					break;
			}
		}
		if ("level_crossing".equals(e.tag("railway"))) {
			return new Known("passaggio_livello", null);
		}
		if ("phone".equals(e.tag("emergency"))) {
			return new Known("sos", null);
		}
		if ("defibrillator".equals(e.tag("emergency"))) {
			return new Known("defibrillatore", null);
		}
		if ("wayside_shrine".equals(e.tag("historic"))) {
			return new Known("votiva", null);
		}
		if ("playground".equals(e.tag("leisure"))) {
			return new Known("giochi", null);
		}
		String information = e.tag("information");
		if ("board".equals(information) || "map".equals(information) || "guidepost".equals(information)) {
			return new Known("bacheca", null);
		}
		if (amenity == null) {
			return "water_tap".equals(e.tag("man_made")) ? new Known("fontanella", turns(e)) : null;
		}
		return switch (amenity) {
			case "drinking_water" -> new Known("fontanella", turns(e));
			case "waste_basket" -> new Known("cestino", null);
			case "bicycle_parking" -> new Known("rastrelliera", null);
			case "post_box" -> new Known("cassetta_lettere", null);
			case "recycling" -> new Known("cassonetto", null);
			case "charging_station" -> new Known("ricarica", null);
			case "vending_machine" -> "parking_tickets".equals(e.tag("vending")) ? new Known("parchimetro", null) : null;
			case "clock" -> "sundial".equals(e.tag("display")) ? new Known("meridiana", null) : null;
			default -> null;
		};
	}

	/** Some taps of Trapani have water every other day, and the map says so. */
	private static String turns(OsmElement e) {
		String note = e.tag("note");
		return note != null && note.contains("giorni alterni") ? "turni" : null;
	}
}
