package it.trapanimafia.forze;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniConfig.Forces;

import java.util.Locale;

/** The parts of what the armed forces and the two services do in the game, each with its switch (phase 28 [FA-1]). */
public enum Sistema {
	ZONE, SUONI, CERIMONIE, CARRIERA, SERVIZIO_CIVILE, EMERGENZE, MEZZI, POLIGONO, VOLI;

	public boolean acceso() {
		TrapaniConfig c = TrapaniConfig.get();
		return acceso(c.forces, c.forces.schoolMode || c.gameplay.schoolMode);
	}

	/** Whether it is on with these switches; at school there is nothing that shoots, that is driven or that flies low. */
	boolean acceso(Forces f, boolean school) {
		return scritto(f) && !(school && soloGrandi());
	}

	/** What a class does not see. */
	public boolean soloGrandi() {
		return this == MEZZI || this == POLIGONO || this == VOLI;
	}

	boolean scritto(Forces f) {
		return switch (this) {
			case ZONE -> f.zones;
			case SUONI -> f.soundsFromOutside;
			case CERIMONIE -> f.ceremonies;
			case CARRIERA -> f.career;
			case SERVIZIO_CIVILE -> f.civilService;
			case EMERGENZE -> f.emergencies;
			case MEZZI -> f.vehicles;
			case POLIGONO -> f.range;
			case VOLI -> f.militaryFlights;
		};
	}

	void scrivi(Forces f, boolean on) {
		switch (this) {
			case ZONE -> f.zones = on;
			case SUONI -> f.soundsFromOutside = on;
			case CERIMONIE -> f.ceremonies = on;
			case CARRIERA -> f.career = on;
			case SERVIZIO_CIVILE -> f.civilService = on;
			case EMERGENZE -> f.emergencies = on;
			case MEZZI -> f.vehicles = on;
			case POLIGONO -> f.range = on;
			case VOLI -> f.militaryFlights = on;
		}
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String key() {
		return "trapani_mafia.forze.sistema." + id();
	}

	static Sistema di(String id) {
		for (Sistema s : values()) {
			if (s.id().equals(id)) {
				return s;
			}
		}
		return null;
	}
}
