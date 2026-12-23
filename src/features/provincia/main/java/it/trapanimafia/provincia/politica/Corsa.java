package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.provincia.Amministrazione;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * A player who runs for mayor (phase 24 [PE-6 to PE-13]): the list, the three promises, the signatures, what they have done in the campaign; and, once chosen, how the town stood on the first day, to say
 * at the end which promises were kept. Saved with the province, as its fields. Pure.
 */
public final class Corsa {
	/** Names for a list of one's own: things of nobody, a little silly; nothing recalls a party. */
	public static final List<String> NOMI = List.of("Il Pesce Fuor d'Acqua", "Insieme per le Buche", "La Sedia in Strada", "Comitato del Parcheggio", "Il Cappero Testardo", "L'Ascensore", "Sale q.b.", "Chi Offre il Caffè");
	private static final int[] COLORI = {0xFF1F7A8C, 0xFF7A6A53, 0xFFB56B2A, 0xFF5A5F73, 0xFF6E8B3D, 0xFF9C5B6B, 0xFFB9A27A, 0xFF6B4226};
	/** What the most of each part of a campaign is worth, in points. */
	public static final double FIRME = 10, MANIFESTI = 12, PORTE = 20, COMIZI = 26, CONFRONTO = 12, STIMA = 20;
	/** How many boards there are in a town for the posters. */
	public static final int TABELLONI = 6;

	/** Whose it is, by the identity of the game; the name; as they want to be called, sindaco or sindaca. */
	public String chi = "", nome = "";
	public boolean sindaca;
	public int lista;
	public List<Problema> promesse = new ArrayList<>();
	public int firme, porte, porteOggi, comiziFatti, multe;
	/** Which boards have the poster; the points of the rallies and of the debate; what was thought of them when they began, 0 to 1. */
	/** Who has already been asked, for the signature and then for the vote; the signatures of a day: with the world, not with the evening one plays [NC3-308]. */
	public TreeSet<String> chiesti = new TreeSet<>();
	public int firmeOggi;
	public long giornoFirme = -1;
	public TreeSet<Integer> tabelloni = new TreeSet<>();
	public double comizi, confronto, stima;
	public long spesa, giornoPorte = -1, comizio = -1;
	/** Who has been left out and sides with them at the runoff, by the number of the candidate. */
	public TreeSet<Integer> alleati = new TreeSet<>();
	/** Whether somebody has offered them votes that are not theirs to give; and what they did: 0 nothing yet, 1 told the police, 2 said no, 3 said yes. */
	public int offerta;
	public boolean offerto;
	/** Whether the signatures were enough on the day the lists closed. */
	public boolean ammessa;
	/** Found out selling or buying votes: nobody can choose them any more, but the name stays on the sheet, because everything counts the candidates by their place [NC3-301]. */
	public boolean decaduta;
	/** The last day they were fined for not being quiet: once a day is enough. */
	public long multata = -1;
	/** How many mandates in a row one has had already, and what the kept and the broken promises of the last one weigh, in points. */
	public int mandati;
	public double memoria;
	/** What they have decided since they govern; null for who has never been chosen. */
	public Governo governo;
	/** How the problems stood on the first day of the mandate. */
	public Map<Problema, Double> partenza = new EnumMap<>(Problema.class);

	public static Corsa nuova(String who, String name, double esteem) {
		Corsa c = new Corsa();
		c.chi = who;
		c.nome = name;
		c.stima = Math.clamp(esteem, 0, 1);
		return c;
	}

	public Amministrazione.Lista lista() {
		return new Amministrazione.Lista(NOMI.get(Math.floorMod(lista, NOMI.size())), COLORI[Math.floorMod(lista, COLORI.length)]);
	}

	/** Who they are, for the lists of the others. */
	public Amministrazione.Persona persona() {
		return new Amministrazione.Persona(nome, "", sindaca, 35);
	}

	/** The way they would govern: that of who is good at what they promise first. */
	public Amministrazione.Stile stile() {
		Problema first = promesse.isEmpty() ? Problema.STRADE : promesse.getFirst();
		for (Amministrazione.Stile s : Amministrazione.Stile.values()) {
			if (s.forte == first) {
				return s;
			}
		}
		return Amministrazione.Stile.IMPIEGATO;
	}

	/** Each part of the campaign, in points, in the order it is shown: signatures, posters, doors, rallies, the debate, what people already thought, the promises of before. */
	public double[] parti(int needed) {
		return new double[] {Math.min(FIRME, firme * FIRME / Math.max(1, needed * 1.5)), tabelloni.size() * MANIFESTI / TABELLONI, PORTE * (1 - Math.exp(-porte / 18.0)), Math.min(COMIZI, comizi), Math.min(CONFRONTO, confronto), STIMA * stima, memoria};
	}

	/** How strong it is, from 0 to 100. */
	public double forza(int needed) {
		if (decaduta) {
			return 0;
		}
		double sum = 0;
		for (double d : parti(needed)) {
			sum += d;
		}
		return Math.clamp(sum - multe * 7 + (offerta == 1 ? 5 : 0), 0, 100);
	}

	public boolean completa() {
		return promesse.size() == Regole.get().promesse();
	}

	/** The points of a mandate: a promise kept is worth something, one betrayed costs more. */
	public double bilancio(Map<Problema, Double> now) {
		double out = 0;
		for (Problema p : promesse) {
			out += mantenuta(p, now) ? 6 : -9;
		}
		return out;
	}

	/** Whether a problem one had promised to work on is clearly better than on the first day, or no longer a problem. */
	public boolean mantenuta(Problema p, Map<Problema, Double> now) {
		double was = partenza.getOrDefault(p, 50.0), is = now.getOrDefault(p, 50.0);
		return is >= was + 6 || is >= 86;
	}
}
