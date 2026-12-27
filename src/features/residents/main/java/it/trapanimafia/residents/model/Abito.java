package it.trapanimafia.residents.model;

import java.util.List;
import java.util.Set;

/**
 * The clothes for an occasion: one's own, those of a job, those for the beach. Generic colours and cuts, no badge of anybody.
 * Written by tools/gen_aspetti.py: change them there.
 */
public enum Abito {
	/** One's own clothes. */
	CIVILE("", "", "sopra sotto scarpe giacca extra"),
	POLIZIA("divisa_polizia", "divisa_polizia_giacca", "", Parte.FONDINA),
	CARABINIERI("divisa_carabinieri", "divisa_carabinieri_giacca", "", Parte.FONDINA),
	MARESCIALLO("divisa_maresciallo divisa_maresciallo_giacca", "", ""),
	VIGILE("divisa_vigile", "divisa_vigile_giacca", ""),
	FINANZA("divisa_finanza", "divisa_finanza_giacca", "", Parte.FONDINA),
	GUARDIA_COSTIERA("divisa_guardia_costiera", "divisa_guardia_costiera_giacca", ""),
	GUARDIA_GIURATA("divisa_guardia_giurata", "divisa_guardia_giurata_giacca", "", Parte.FONDINA),
	MEDICO("divisa_medico", "", "sopra sotto scarpe", Parte.GONNA),
	FARMACISTA("divisa_farmacista", "", "sopra sotto scarpe", Parte.GONNA),
	ARMIERE("divisa_armiere", "", "sopra sotto scarpe", Parte.GONNA),
	INFERMIERE("divisa_infermiere", "", ""),
	PRETE("divisa_prete", "", "", Parte.GONNA),
	SPOSA("divisa_sposa", "", "", Parte.GONNA),
	SPOSO("divisa_sposo", "", ""),
	COMUNICANDO("divisa_comunicando", "", "", Parte.GONNA),
	FRATE("divisa_frate", "", "", Parte.GONNA),
	SUORA("divisa_suora", "", "", Parte.GONNA),
	GRUPPO("divisa_gruppo", "", ""),
	TOGA("divisa_toga", "", "", Parte.GONNA),
	PESCATORE("divisa_pescatore", "", ""),
	PESCATORE_2("divisa_pescatore_2", "", ""),
	BARISTA("divisa_barista", "", "", Parte.GONNA),
	CUOCO("divisa_cuoco", "", "", Parte.GONNA),
	CAMERIERE("divisa_cameriere", "", "", Parte.GONNA),
	PORTUALE("divisa_portuale", "", ""),
	PESCIVENDOLO("divisa_pescivendolo", "", "", Parte.GONNA),
	MACELLAIO("divisa_macellaio", "", "", Parte.GONNA),
	PANETTIERE("divisa_panettiere", "", "", Parte.GONNA),
	FRUTTIVENDOLO("divisa_fruttivendolo", "", "sopra sotto scarpe giacca", Parte.GONNA),
	MECCANICO("divisa_meccanico", "", ""),
	MURATORE("divisa_muratore", "", ""),
	SALINARO("divisa_salinaro", "", ""),
	CONTADINO("divisa_contadino", "", ""),
	AUTISTA("divisa_autista", "", ""),
	PARRUCCHIERE("divisa_parrucchiere", "", ""),
	BANDISTA("divisa_bandista", "", ""),
	VOLONTARIO_SPALLA("divisa_spalla", "", "sotto scarpe"),
	VOLONTARIO_COOPERATIVA("divisa_cooperativa", "", ""),
	PROTEZIONE_CIVILE("divisa_protezione", "", ""),
	POMPIERE("divisa_pompiere", "", ""),
	SOCCORRITORE("divisa_soccorritore", "", ""),
	OSS("divisa_oss", "", ""),
	SALA_OPERATORIA("divisa_sala", "", ""),
	DEGENTE("divisa_pigiama", "", ""),
	VOLONTARIO_OSPEDALE("divisa_volontario_ospedale", "", "sopra sotto scarpe"),
	EQUIPAGGIO_VOLO("divisa_volo", "", ""),
	INGESSATO("divisa_gesso", "", "sopra sotto scarpe giacca extra"),
	FASCIATO("divisa_fascia", "", "sopra sotto scarpe giacca extra"),
	POMPIERE_FESTA("divisa_pompiere_festa", "", ""),
	MIMETICA("divisa_mimetica", "", ""),
	ESERCITAZIONE("divisa_mimetica divisa_giubbotto_azzurro", "", ""),
	ESERCITAZIONE_ARANCIO("divisa_mimetica divisa_giubbotto_arancio", "", ""),
	ESERCITAZIONE_MACCHIATA("divisa_mimetica divisa_giubbotto_azzurro divisa_vernice", "", ""),
	BERSAGLIERE("divisa_bersagliere", "", ""),
	AVIERE("divisa_aviere", "divisa_aviere_giacca", ""),
	MARINAIO("divisa_marinaio", "", ""),
	TUTA_VOLO("divisa_tuta_volo", "", ""),
	SERVIZIO_CIVILE("divisa_servizio_civile", "", "sotto scarpe"),
	PASSO_ACCANTO("divisa_passo", "", "sopra sotto scarpe"),
	FORESTALE("divisa_forestale", "", ""),
	ISTRUTTORE_TIRO("divisa_istruttore_tiro", "", "sopra sotto scarpe"),
	CACCIATORE("divisa_cacciatore", "", ""),
	GUARDIA_VENATORIA("divisa_guardia_venatoria", "", ""),
	GIORNALISTA("divisa_giornalista", "", "sopra sotto scarpe"),
	AVVOCATO("divisa_avvocato", "", ""),
	ABITO_SCURO("divisa_abito_scuro", "", ""),
	SINDACO("divisa_sindaco", "", ""),
	MASSARO("divisa_massaro", "", ""),
	PROCESSIONANTE("divisa_processionante", "", ""),
	AMBULANTE("divisa_ambulante", "", "sotto scarpe"),
	ZU_AL_FRESCO("divisa_zu_al_fresco", "", ""),
	VESTAGLIA("divisa_vestaglia", "", "", Parte.GONNA),
	SCOLARO("divisa_scolaro", "", "sotto scarpe", Parte.GONNA),
	CALCIATORE_CASA("divisa_calciatore_casa", "", ""),
	CALCIATORE_OSPITI("divisa_calciatore_ospiti", "", ""),
	CANOTTA_ROSSA("divisa_canotta_rossa", "", ""),
	CANOTTA_BIANCA("divisa_canotta_bianca", "", ""),
	TENNISTA("divisa_tennista", "", ""),
	JUDOKA("divisa_judoka", "", ""),
	MAESTRO_JUDO("divisa_maestro_judo", "", ""),
	BENZINAIO("divisa_benzinaio", "", ""),
	TURISTA("divisa_turista", "", "sopra sotto scarpe extra"),
	MARE_UOMO("divisa_mare_uomo", "", ""),
	MARE_DONNA("divisa_mare_donna", "", "", Parte.GONNA),
	MARE_BIMBI("divisa_mare_bimbi", "", "");

	private static final Abito[] ALL = values();

	/** The layers it is made of, and those that are added on the cold days. */
	private final List<String> layers, cold;
	/** What stays of one's own clothes under it: the kinds of the wardrobe. */
	private final String keeps;
	private final Set<Parte> parts;

	Abito(String layers, String cold, String keeps, Parte... parts) {
		this.layers = layers.isEmpty() ? List.of() : List.of(layers.split(" "));
		this.cold = cold.isEmpty() ? List.of() : List.of(cold.split(" "));
		this.keeps = keeps;
		this.parts = Set.of(parts);
	}

	public List<String> layers() {
		return layers;
	}

	public List<String> cold() {
		return cold;
	}

	public boolean keeps(String kind) {
		return keeps.contains(kind);
	}

	public Set<Parte> parts() {
		return parts;
	}

	public static Abito byNumber(int number) {
		return number < 0 || number >= ALL.length ? CIVILE : ALL[number];
	}
}
