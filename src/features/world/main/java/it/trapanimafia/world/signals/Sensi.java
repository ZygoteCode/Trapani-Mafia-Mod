package it.trapanimafia.world.signals;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.util.List;

/**
 * Which way one may drive along a street: what the map says, and what the council has changed (phase 19 [UL-46], PianoTraffico): a street that was for both ways may have become for one. Pure, but for the list.
 */
public final class Sensi {
	/** A street that is for one way only since the council said so, by its name, and which way. */
	public record Nuovo(String via, double hx, double hz) {
	}

	/** Those in force now. */
	public static volatile List<Nuovo> nuovi = List.of();

	private Sensi() {
	}

	/** 0 for both ways, 1 for along the line of the road only, -1 for against it only. */
	public static int di(CityData data, Road r) {
		if (r.hasFlag(CityEnums.FLAG_ONEWAY)) {
			return 1;
		}
		List<Nuovo> now = nuovi;
		if (now.isEmpty() || !data.city() || r.name() < 0) {
			return 0;
		}
		return di(now, data.string(r.name()), r);
	}

	/** The same, for a street that the map has for both ways. */
	public static int di(List<Nuovo> now, String name, Road r) {
		for (Nuovo n : now) {
			if (n.via.equals(name)) {
				int last = r.line().size() - 1;
				return (r.line().x(last) - r.line().x(0)) * n.hx + (r.line().z(last) - r.line().z(0)) * n.hz >= 0 ? 1 : -1;
			}
		}
		return 0;
	}
}
