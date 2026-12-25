package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.vehicles.VehicleType;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * What the fire brigade is called for on an ordinary day (phase 26 [VF-3, VF-18, VF-20, VF-23...VF-27]): which trucks go, whether they run with the siren, what is done one step after the other, with which piece of their
 * gear one may help in each, what their hands do. Nobody dies in any of them, and nothing tells how a fire begins.
 */
public enum Caso {
	/** A cat up a tree that does not come down any more. No siren: it would go higher. */
	GATTO(Dove.ALBERO, false, List.of(VehicleType.FURGONE_VVF), new Passo("gabbietta_gatto", 48, Gesto.REGGE)),
	/** A branch the wind has brought down on the street. */
	RAMO(Dove.STRADA, true, List.of(VehicleType.AUTOPOMPA), new Passo("ramo_caduto", 56, Gesto.SPALA)),
	/** Smoke from a kitchen: a pot forgotten on the stove. */
	PENTOLA(Dove.PORTA, true, List.of(VehicleType.AUTOPOMPA), new Passo("manichetta_stesa", 52, Gesto.TIRA_CORDA)),
	/** A car that smokes from its bonnet by the kerb. */
	AUTO(Dove.STRADA, true, List.of(VehicleType.AUTOPOMPA), new Passo("estintore", 46, Gesto.TIRA_CORDA)),
	/** An old person who has shut the door behind them, or does not hear the bell. */
	PORTA(Dove.PORTA, false, List.of(VehicleType.AUTOPOMPA), new Passo("scala_italiana", 40, Gesto.REGGE)),
	/** A cellar under water after a heavy rain. */
	CANTINA(Dove.PORTA, false, List.of(VehicleType.AUTOPOMPA), new Passo("manichetta_stesa", 60, Gesto.TIRA_CORDA)),
	/** Two cars that have hit each other, somebody who cannot get out: the traffic, the car, the door, the stretcher. */
	INCIDENTE(Dove.STRADA, true, List.of(VehicleType.AUTOPOMPA, VehicleType.CARRO_SOCCORSO), new Passo("cono_stradale", 12, Gesto.INDICA), new Passo("cunei_legno", 14, Gesto.SPALA),
			new Passo("cesoia_idraulica", 28, Gesto.TIRA_CORDA), new Passo("barella_vvf", 14, Gesto.REGGE)),
	/** A smell of gas on the stairs. */
	GAS(Dove.PORTA, true, List.of(VehicleType.AUTOPOMPA), new Passo("nastro_vvf", 12, Gesto.INDICA), new Passo("rilevatore_gas", 18, Gesto.SCRIVE), new Passo("contatore_gas", 22, Gesto.TIRA_CORDA)),
	/** A cornice of an old house that comes down piece by piece. */
	CORNICIONE(Dove.PORTA, true, List.of(VehicleType.AUTOSCALA, VehicleType.AUTOPOMPA), new Passo("nastro_vvf", 12, Gesto.INDICA), new Passo("calcinacci", 34, Gesto.SPALA), new Passo("puntelli_vvf", 18, Gesto.REGGE)),
	/** A whole tree across the street, after a day of maestrale. */
	ALBERO(Dove.STRADA, true, List.of(VehicleType.AUTOGRU, VehicleType.AUTOPOMPA), new Passo("nastro_vvf", 10, Gesto.INDICA), new Passo("albero_caduto", 34, Gesto.SPALA), new Passo("brache_gru", 24, Gesto.TIRA_CORDA)),
	/** A waste container that burns. */
	CASSONETTO(Dove.STRADA, true, List.of(VehicleType.AUTOPOMPA), new Passo("manichetta_stesa", 32, Gesto.TIRA_CORDA), new Passo("cassonetto_bruciato", 14, Gesto.SPALA)),
	/** Somebody in a lift between two floors. */
	ASCENSORE(Dove.PORTA, false, List.of(VehicleType.FURGONE_VVF), new Passo("valigetta_vvf", 44, Gesto.TIRA_CORDA)),
	/** A child in a car, with the keys. */
	CHIUSA(Dove.STRADA, true, List.of(VehicleType.FURGONE_VVF), new Passo("valigetta_vvf", 28, Gesto.REGGE)),
	/** A flat on fire, two or three floors up: the bottles of air, the hose, then the fan, the blankets for who is in the street ({@link InCasa}). */
	APPARTAMENTO(Dove.PORTA, true, List.of(VehicleType.AUTOSCALA, VehicleType.AUTOPOMPA, VehicleType.AUTOBOTTEPOMPA), new Passo("autorespiratori_vvf", 14, Gesto.REGGE), new Passo("manichetta_stesa", 60, Gesto.TIRA_CORDA),
			new Passo("ventilatore_vvf", 20, Gesto.INDICA), new Passo("cassa_coperte", 12, Gesto.PORGE)),
	/** A dog at the bottom of a dry well: the tape, the tripod and the rope, the basket. */
	POZZO(Dove.CAMPO, true, List.of(VehicleType.AUTOPOMPA), new Passo("nastro_vvf", 8, Gesto.INDICA), new Passo("pozzo_treppiede", 34, Gesto.TIRA_CORDA), new Passo("cesta_animali", 8, Gesto.PORGE)),
	/** A horse in the mud up to its belly: nobody shouts, the slings, the crane, then the water. */
	CAVALLO(Dove.CAMPO, false, List.of(VehicleType.AUTOGRU, VehicleType.AUTOPOMPA), new Passo("nastro_vvf", 8, Gesto.INDICA), new Passo("brache_gru", 34, Gesto.REGGE), new Passo("manichetta_stesa", 14, Gesto.TIRA_CORDA)),
	/** A hedgehog in the net of a garden. */
	RICCIO(Dove.CAMPO, false, List.of(VehicleType.FURGONE_VVF), new Passo("rete_orto", 26, Gesto.REGGE), new Passo("cesta_animali", 8, Gesto.PORGE)),
	/** A grass snake at the door of a garage: it does no harm, but nobody comes out. */
	BISCIA(Dove.PORTA, false, List.of(VehicleType.FURGONE_VVF), new Passo("cesta_animali", 32, Gesto.REGGE)),
	/** A gull on the quay with a fishing line round its leg. */
	GABBIANO(Dove.MOLO, false, List.of(VehicleType.FURGONE_VVF), new Passo("cesta_animali", 30, Gesto.REGGE)),
	/** A swarm of bees on a branch over the pavement: they go into a hive, and to a beekeeper. */
	SCIAME(Dove.ALBERO, false, List.of(VehicleType.FURGONE_VVF), new Passo("arnia", 42, Gesto.REGGE)),
	/** Somebody who has not come back from the country: the map, the dog, the blankets ({@link Dispersi}). */
	DISPERSO(Dove.CAMPO, false, List.of(VehicleType.FURGONE_VVF, VehicleType.AUTOPOMPA), new Passo("mappa_ricerca", 26, Gesto.INDICA), new Passo("zaino_ricerca", 150, Gesto.CHIACCHIERA), new Passo("cassa_coperte", 14, Gesto.PORGE)),
	/** Somebody the wind has taken out to sea: the rope of the dinghy, the ring, the blankets ({@link InMare}). */
	MARE(Dove.RIVA, true, List.of(VehicleType.FURGONE_VVF), new Passo("cima_gommone", 14, Gesto.TIRA_CORDA), new Passo("salvagente_vvf", 60, Gesto.INDICA), new Passo("cassa_coperte", 12, Gesto.PORGE)),
	/** An old house that has cracked: the tape, the glass across the crack, the raking shores, the suitcases of who has to sleep somewhere else ({@link Dissesto}). */
	CREPA(Dove.PORTA, true, List.of(VehicleType.AUTOPOMPA, VehicleType.CARRO_SOCCORSO), new Passo("nastro_vvf", 10, Gesto.INDICA), new Passo("vetrino_spia", 14, Gesto.SCRIVE), new Passo("puntone_legno", 28, Gesto.REGGE),
			new Passo("valigie_sgombero", 18, Gesto.PORGE)),
	/** Something on the sea bed that somebody wants back: the bottles, the line of the float, the blankets ({@link SulFondo}). */
	FONDALE(Dove.RIVA, false, List.of(VehicleType.FURGONE_VVF), new Passo("autorespiratori_vvf", 14, Gesto.REGGE), new Passo("boa_sub", 48, Gesto.TIRA_CORDA), new Passo("cassa_coperte", 10, Gesto.PORGE));

	/** By what one looks for a place for it. */
	public enum Dove {
		ALBERO, STRADA, PORTA,
		/** Open ground by a road; the kerb of a street by the sea. */
		CAMPO, MOLO,
		/** By the water, where a dinghy can be put out. */
		RIVA;

		/** Whether the thing is by the kerb, in the street. */
		public boolean bordo() {
			return this == STRADA || this == MOLO;
		}
	}

	/** One thing after the other: the piece one helps with, the seconds of the crew alone, what their hands do. */
	public record Passo(String pezzo, int secondi, Gesto gesto) {
	}

	/** The seconds of work of the crew alone, all the steps together; the siren; the trucks, the first one stops by the place. */
	public final int secondi;
	public final boolean sirena;
	public final List<VehicleType> mezzi;
	public final List<Passo> passi;
	public final Dove dove;

	Caso(Dove dove, boolean sirena, List<VehicleType> mezzi, Passo... passi) {
		this.dove = dove;
		this.sirena = sirena;
		this.mezzi = mezzi;
		this.passi = List.of(passi);
		secondi = this.passi.stream().mapToInt(Passo::secondi).sum();
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The end of the key of what is said of a step: its number, only where there is more than one. */
	String chiave(int passo) {
		return passi.size() == 1 ? id() : id() + "." + passo;
	}

	/** How many of the crew are about: three get off the first truck, two each of the others. */
	int squadra() {
		return Math.min(5, 1 + 2 * mezzi.size());
	}

	/** Whether it is about an animal; whether one must go slowly, for who runs frightens it. */
	public boolean animale() {
		return this == GATTO || this == POZZO || this == CAVALLO || this == RICCIO || this == BISCIA || this == GABBIANO || this == SCIAME;
	}

	public boolean piano() {
		return animale() && this != POZZO;
	}

	/** Whether something burns, and there must be water. */
	public boolean fuoco() {
		return this == PENTOLA || this == AUTO || this == CASSONETTO || this == APPARTAMENTO;
	}

	/** Every piece one may help with, in all of them. */
	static Set<String> pezzi() {
		Set<String> out = new TreeSet<>();
		for (Caso c : values()) {
			c.passi.forEach(p -> out.add(p.pezzo()));
		}
		return out;
	}

	/** By its name, or null. */
	public static Caso di(String id) {
		for (Caso c : values()) {
			if (c.id().equals(id)) {
				return c;
			}
		}
		return null;
	}
}
