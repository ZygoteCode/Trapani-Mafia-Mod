package it.trapanimafia.events.processioni;

import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.world.city.CityEnums.PoiKind;

import java.util.List;
import java.util.Locale;

/**
 * What goes through the streets on the shoulders of the town: the twenty groups of the Misteri in their order, each with the guild that
 * has looked after it for centuries, and the vare of the other processions of the year. The sacred images are not reproduced: under the
 * cloth there are only shapes (tools/gen_vare.py). The guilds are those of the Unione Maestranze (docs/EVENTS.md has the sources).
 */
public enum Gruppo {
	SEPARAZIONE(List.of(Profession.ARTIGIANO, Profession.COMMERCIANTE), PoiKind.JEWELRY),
	LAVANDA(List.of(Profession.PESCATORE), PoiKind.FISHMONGER, PoiKind.MARINA),
	ORTO(List.of(Profession.FRUTTIVENDOLO), PoiKind.GREENGROCER),
	ARRESTO(List.of(Profession.MECCANICO, Profession.OPERAIO), PoiKind.CAR_REPAIR, PoiKind.HARDWARE),
	CEDRON(List.of(Profession.PORTUALE, Profession.PESCATORE), PoiKind.FERRY_TERMINAL, PoiKind.MARINA),
	HANNA(List.of(Profession.FRUTTIVENDOLO), PoiKind.GREENGROCER, PoiKind.FLORIST),
	NEGAZIONE(List.of(Profession.PARRUCCHIERE), PoiKind.HAIRDRESSER, PoiKind.BEAUTY),
	ERODE(List.of(Profession.PESCIVENDOLO), PoiKind.FISHMONGER),
	FLAGELLAZIONE(List.of(Profession.MURATORE), PoiKind.HARDWARE),
	SPINE(List.of(Profession.PANETTIERE), PoiKind.BAKERY),
	ECCE_HOMO(List.of(Profession.ARTIGIANO), PoiKind.SHOES),
	SENTENZA(List.of(Profession.MACELLAIO), PoiKind.BUTCHER),
	/** The people's: anybody carries it. */
	CALVARIO(List.of()),
	SPOGLIAZIONE(List.of(Profession.COMMERCIANTE), PoiKind.CLOTHES),
	CROCE(List.of(Profession.ARTIGIANO, Profession.OPERAIO), PoiKind.FURNITURE),
	COSTATO(List.of(Profession.ARTIGIANO, Profession.MURATORE), PoiKind.HARDWARE),
	DEPOSIZIONE(List.of(Profession.ARTIGIANO, Profession.COMMERCIANTE), PoiKind.CLOTHES, PoiKind.FURNITURE),
	TRASPORTO(List.of(Profession.SALINARO)),
	URNA(List.of(Profession.PANETTIERE, Profession.RISTORATORE), PoiKind.DELI, PoiKind.RESTAURANT),
	ADDOLORATA(List.of(Profession.BARISTA, Profession.ALBERGATORE, Profession.AUTISTA, Profession.PASTICCERE), PoiKind.BAR, PoiKind.CAFE, PoiKind.HOTEL, PoiKind.PASTRY),

	/** The painting of the porters of Piano San Rocco, on Holy Tuesday. */
	MASSARI(List.of(Profession.PORTUALE, Profession.OPERAIO)),
	/** The painting of the people, looked after by the greengrocers, on Holy Wednesday. */
	POPOLO(List.of(Profession.FRUTTIVENDOLO), PoiKind.GREENGROCER),
	RISORTO(List.of()),
	/** On a cart pulled by the faithful, on the seventh of August. */
	ALBERTO(List.of()),
	MADONNA(List.of(Profession.PESCATORE, Profession.PORTUALE), PoiKind.FISHMONGER),
	/** San Francesco di Paola, "Santu Patri", the patron of who goes to sea: on a cart, down to the port. */
	PAOLA(List.of(Profession.PESCATORE, Profession.PORTUALE), PoiKind.FISHMONGER, PoiKind.MARINA),
	/** The patrons of the towns of the province (phase 20 [PV-25]): a saint, a woman saint, the Madonna, the Crucifix; whoever offers their shoulders carries them. */
	SANTO(List.of()),
	SANTA(List.of()),
	MARIA(List.of()),
	CROCIFISSO(List.of());

	/** The twenty of Good Friday, in the order in which they leave. */
	public static final List<Gruppo> MISTERI = List.of(values()).subList(0, 20);

	/** Who carries it, by trade; nobody in particular when empty. */
	public final List<Profession> ceto;
	/** The shops of its guild, to which the vara turns as it goes by (the vutata). */
	public final List<PoiKind> botteghe;

	Gruppo(List<Profession> ceto, PoiKind... botteghe) {
		this.ceto = ceto;
		this.botteghe = List.of(botteghe);
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** It goes on wheels, and is pulled. */
	public boolean cart() {
		return this == ALBERTO || this == PAOLA;
	}

	/** One of the solemn ones: no music but the drums, no cheers. */
	public boolean mourning() {
		return ordinal() < 20 || this == MASSARI || this == POPOLO;
	}
}
