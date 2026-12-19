package it.trapanimafia.residents.model;

import java.util.List;
import java.util.Set;

/**
 * Everything the citizens can look like and can wear: the layers of textures/entity/cittadino/strati, for whom they are and how often one
 * sees them. Who has what is decided by {@link Aspetto}. Written by tools/gen_aspetti.py: change it there.
 */
public final class Guardaroba {
	/**
	 * A piece: its layer, for whom (m, f), the ages (c child, t teenager, y young, a adult, e elder), the weather (h hot, m mild, c cold), how often, whether
	 * it is a whole dress, the parts of the body that go with it.
	 */
	public record Pezzo(String nome, String chi, String eta, String tempo, int peso, boolean intero, Set<Parte> parti) {
		public boolean fits(boolean female, char age, char weather) {
			return chi.indexOf(female ? 'f' : 'm') >= 0 && eta.indexOf(age) >= 0 && tempo.indexOf(weather) >= 0;
		}
	}

	private Guardaroba() {
	}

	private static Pezzo pezzo(String name, String who, String ages, String weather, int weight, boolean whole, Parte... parts) {
		return new Pezzo(name, who, ages, weather, weight, whole, Set.of(parts));
	}

	/** Eyes, brows and mouths. */
	public static final List<Pezzo> VISI = List.of(
			pezzo("viso_1", "m", "tyae", "hmc", 10, false),
			pezzo("viso_2", "m", "tyae", "hmc", 10, false),
			pezzo("viso_3", "m", "tyae", "hmc", 10, false),
			pezzo("viso_4", "m", "tyae", "hmc", 10, false),
			pezzo("viso_5", "m", "tyae", "hmc", 10, false),
			pezzo("viso_6", "m", "tyae", "hmc", 10, false),
			pezzo("viso_7", "m", "tyae", "hmc", 10, false),
			pezzo("viso_8", "m", "tyae", "hmc", 10, false),
			pezzo("viso_9", "f", "tyae", "hmc", 10, false),
			pezzo("viso_10", "f", "tyae", "hmc", 10, false),
			pezzo("viso_11", "f", "tyae", "hmc", 10, false),
			pezzo("viso_12", "f", "tyae", "hmc", 10, false),
			pezzo("viso_13", "f", "tyae", "hmc", 10, false),
			pezzo("viso_14", "f", "tyae", "hmc", 10, false),
			pezzo("viso_15", "f", "tyae", "hmc", 10, false),
			pezzo("viso_16", "f", "tyae", "hmc", 10, false),
			pezzo("viso_17", "mf", "c", "hmc", 10, false),
			pezzo("viso_18", "mf", "c", "hmc", 10, false),
			pezzo("viso_19", "mf", "c", "hmc", 10, false),
			pezzo("viso_20", "mf", "c", "hmc", 10, false));

	/** Beards and moustaches. */
	public static final List<Pezzo> BARBE = List.of(
			pezzo("barba_ombra", "m", "ya", "hmc", 22, false),
			pezzo("barba_baffi", "m", "ae", "hmc", 14, false),
			pezzo("barba_baffoni", "m", "e", "hmc", 8, false),
			pezzo("barba_baffetti", "m", "ae", "hmc", 4, false),
			pezzo("barba_piena", "m", "yae", "hmc", 14, false),
			pezzo("barba_pizzetto", "m", "ya", "hmc", 8, false),
			pezzo("barba_basette", "m", "ya", "hmc", 4, false));

	/** Hair. */
	public static final List<Pezzo> CAPELLI = List.of(
			pezzo("capelli_corti", "m", "ctya", "hmc", 22, false),
			pezzo("capelli_riga", "m", "ctyae", "hmc", 16, false),
			pezzo("capelli_indietro", "m", "yae", "hmc", 10, false),
			pezzo("capelli_ricci_corti", "m", "ctya", "hmc", 14, false),
			pezzo("capelli_rasati", "m", "tya", "hmc", 12, false),
			pezzo("capelli_stempiato", "m", "ae", "hmc", 18, false),
			pezzo("capelli_corona", "m", "ae", "hmc", 10, false),
			pezzo("capelli_riporto", "m", "e", "hmc", 6, false),
			pezzo("capelli_medi", "m", "cty", "hmc", 9, false),
			pezzo("capelli_ciuffo", "m", "ty", "hmc", 14, false),
			pezzo("capelli_afro", "mf", "ty", "hmc", 3, false),
			pezzo("capelli_lunghi", "f", "ctya", "hmc", 18, false, Parte.CHIOMA),
			pezzo("capelli_lunghi_mossi", "f", "tya", "hmc", 16, false, Parte.CHIOMA),
			pezzo("capelli_frangia", "f", "cty", "hmc", 9, false, Parte.CHIOMA),
			pezzo("capelli_caschetto", "f", "ctyae", "hmc", 14, false),
			pezzo("capelli_crocchia", "f", "tyae", "hmc", 12, false, Parte.CROCCHIA),
			pezzo("capelli_coda", "f", "ctya", "hmc", 18, false, Parte.CODA),
			pezzo("capelli_ricci_lunghi", "f", "tya", "hmc", 9, false, Parte.CHIOMA, Parte.COTONATURA),
			pezzo("capelli_maschietta", "f", "yae", "hmc", 11, false),
			pezzo("capelli_trecce", "f", "c", "hmc", 10, false, Parte.TRECCE),
			pezzo("capelli_cotonati", "f", "e", "hmc", 24, false, Parte.COTONATURA),
			pezzo("capelli_foulard", "f", "e", "hmc", 6, false));

	/** What one wears above; a dress is the whole thing. */
	public static final List<Pezzo> SOPRA = List.of(
			pezzo("sopra_maglietta", "mf", "ctya", "hm", 16, false),
			pezzo("sopra_righe", "mf", "cty", "hm", 9, false),
			pezzo("sopra_stampa", "mf", "cty", "hm", 10, false),
			pezzo("sopra_polo", "m", "tyae", "hm", 12, false),
			pezzo("sopra_camicia", "mf", "yae", "mc", 16, false),
			pezzo("sopra_camicia_corta", "m", "yae", "h", 14, false),
			pezzo("sopra_quadri", "m", "yae", "mc", 10, false),
			pezzo("sopra_camicia_righe", "m", "yae", "m", 8, false),
			pezzo("sopra_maglione", "mf", "ctyae", "mc", 12, false),
			pezzo("sopra_maglione_v", "m", "ae", "mc", 10, false),
			pezzo("sopra_dolcevita", "mf", "yae", "c", 6, false),
			pezzo("sopra_felpa", "mf", "cty", "mc", 16, false, Parte.CAPPUCCIO),
			pezzo("sopra_felpa_zip", "mf", "tya", "m", 10, false, Parte.CAPPUCCIO),
			pezzo("sopra_canottiera", "mf", "tyae", "h", 4, false),
			pezzo("sopra_granata", "m", "cty", "hm", 4, false),
			pezzo("sopra_gilet", "m", "ae", "m", 7, false),
			pezzo("sopra_camicetta", "f", "yae", "mc", 12, false),
			pezzo("sopra_fiori", "f", "yae", "hm", 10, false),
			pezzo("sopra_dolce_scollo", "f", "tya", "m", 10, false),
			pezzo("sopra_top", "f", "ty", "h", 9, false),
			pezzo("sopra_abito", "f", "cyae", "hm", 9, true, Parte.GONNA),
			pezzo("sopra_abito_fiori", "f", "cyae", "hm", 9, true, Parte.GONNA),
			pezzo("sopra_abito_pois", "f", "cyae", "h", 7, true, Parte.GONNA),
			pezzo("sopra_abito_lana", "f", "ae", "c", 8, true, Parte.GONNA));

	/** Trousers and skirts. */
	public static final List<Pezzo> SOTTO = List.of(
			pezzo("sotto_jeans", "mf", "ctya", "hmc", 26, false),
			pezzo("sotto_jeans_strappati", "mf", "ty", "hm", 6, false),
			pezzo("sotto_chino", "mf", "tyae", "hmc", 12, false),
			pezzo("sotto_eleganti", "mf", "ae", "mc", 14, false),
			pezzo("sotto_velluto", "m", "ae", "c", 9, false),
			pezzo("sotto_tuta", "mf", "cty", "mc", 10, false),
			pezzo("sotto_leggings", "f", "ty", "mc", 8, false),
			pezzo("sotto_pantaloncini", "mf", "cty", "h", 14, false),
			pezzo("sotto_bermuda", "m", "yae", "h", 14, false),
			pezzo("sotto_gonna_corta", "f", "ty", "hm", 8, false, Parte.GONNA),
			pezzo("sotto_gonna", "f", "yae", "hmc", 14, false, Parte.GONNA),
			pezzo("sotto_gonna_lunga", "f", "yae", "hm", 8, false, Parte.GONNA),
			pezzo("sotto_gonna_pieghe", "f", "cty", "mc", 6, false, Parte.GONNA),
			pezzo("sotto_gonna_scura", "f", "e", "mc", 12, false, Parte.GONNA));

	/** Shoes. */
	public static final List<Pezzo> SCARPE = List.of(
			pezzo("scarpe_ginnastica", "mf", "ctya", "hmc", 26, false),
			pezzo("scarpe_cuoio", "mf", "yae", "mc", 18, false),
			pezzo("scarpe_stivaletti", "mf", "tya", "c", 12, false),
			pezzo("scarpe_sandali", "mf", "cyae", "h", 16, false),
			pezzo("scarpe_infradito", "mf", "tya", "h", 8, false),
			pezzo("scarpe_ballerine", "f", "cya", "hm", 14, false),
			pezzo("scarpe_tacchi", "f", "ya", "hm", 8, false),
			pezzo("scarpe_ciabatte", "mf", "e", "hmc", 6, false));

	/** Jackets and coats. */
	public static final List<Pezzo> GIACCHE = List.of(
			pezzo("giacca_cardigan", "mf", "yae", "m", 12, false),
			pezzo("giacca_blazer", "mf", "yae", "mc", 14, false),
			pezzo("giacca_giubbotto", "mf", "ctya", "c", 14, false),
			pezzo("giacca_pelle", "mf", "tya", "mc", 7, false),
			pezzo("giacca_jeans", "mf", "ty", "m", 8, false),
			pezzo("giacca_piumino", "mf", "ctyae", "c", 12, false),
			pezzo("giacca_cappotto", "mf", "yae", "c", 12, false, Parte.GONNA),
			pezzo("giacca_gilet_lana", "m", "e", "m", 12, false),
			pezzo("giacca_scialle", "f", "e", "mc", 12, false));

	/** Glasses, scarves, bags. */
	public static final List<Pezzo> EXTRA = List.of(
			pezzo("extra_occhiali", "mf", "cyae", "hmc", 12, false),
			pezzo("extra_occhiali_sottili", "mf", "ae", "hmc", 10, false),
			pezzo("extra_occhiali_sole", "mf", "ya", "h", 6, false),
			pezzo("extra_sciarpa", "mf", "tyae", "c", 14, false, Parte.SCIARPA),
			pezzo("extra_borsa", "f", "tyae", "hmc", 24, false, Parte.BORSA),
			pezzo("extra_zaino", "mf", "ct", "hmc", 10, false, Parte.ZAINO),
			pezzo("extra_collana", "f", "yae", "hmc", 10, false),
			pezzo("extra_orecchini", "f", "yae", "hmc", 12, false));
}
