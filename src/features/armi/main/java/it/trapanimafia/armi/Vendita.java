package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.armi.Catalogo.Arma;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What a gunsmith may sell to somebody, and the book in which it is written (phase 29 [AR-12]). Pure. */
public final class Vendita {
	/** What the gunsmith answers. */
	public enum Esito {
		SI, SENZA_LICENZA, SOSPESA, DIVIETO, DA_DENUNCIARE, TROPPE, TETTO;

		/** Said to who asks for a thing: without a licence, which one it takes. */
		net.minecraft.network.chat.Component dice(String thing) {
			String which = this != SENZA_LICENZA ? "" : thing.endsWith("_caccia") ? ".caccia" : Catalogo.arma(thing) != null ? ".tiro" : ".colpi";
			return net.minecraft.network.chat.Component.translatable("trapani_mafia.armi.vendita." + name().toLowerCase(Locale.ROOT) + which);
		}
	}

	/** How many one may have in all. */
	static final int TETTO_ARMI = 3;

	/** A line of the book: which day, in which shop, out or in, what, its number or how many, to whom, with which paper. */
	public record Riga(long giorno, String bottega, String cosa, int matricola, int quanti, String chi, String carta) {
		static final Codec<Riga> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("giorno").forGetter(Riga::giorno), Codec.STRING.fieldOf("bottega").forGetter(Riga::bottega), Codec.STRING.fieldOf("cosa").forGetter(Riga::cosa),
				Codec.INT.optionalFieldOf("matricola", 0).forGetter(Riga::matricola), Codec.INT.optionalFieldOf("quanti", 1).forGetter(Riga::quanti), Codec.STRING.optionalFieldOf("chi", "").forGetter(Riga::chi), Codec.STRING.optionalFieldOf("carta", "").forGetter(Riga::carta))
				.apply(i, Riga::new));
	}

	/** The books of all the shops, the last lines of each, and the number the next thing will have. */
	public record Registro(int prossima, List<Riga> righe) {
		public static final Registro VUOTO = new Registro(130_117, List.of());
		public static final Codec<Registro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("prossima", 130_117).forGetter(Registro::prossima), Riga.CODEC.listOf().optionalFieldOf("righe", List.of()).forGetter(Registro::righe)).apply(i, Registro::new));
		private static final int MASSIMO = 400;

		public Registro {
			righe = List.copyOf(righe);
		}

		Registro scrive(Riga line) {
			List<Riga> all = new ArrayList<>(righe);
			all.add(line);
			while (all.size() > MASSIMO) {
				all.removeFirst();
			}
			return new Registro(line.matricola >= prossima ? line.matricola + 13 : prossima, all);
		}

		/** The last lines of a shop, the newest first. */
		List<Riga> di(String shop, int most) {
			List<Riga> out = new ArrayList<>();
			for (int k = righe.size() - 1; k >= 0 && out.size() < most; k--) {
				if (righe.get(k).bottega.equals(shop)) {
					out.add(righe.get(k));
				}
			}
			return out;
		}
	}

	private Vendita() {
	}

	private static Esito licenza(Documenti d, List<Documento> papers, long day) {
		if (day < d.divieto()) {
			return Esito.DIVIETO;
		}
		boolean stopped = false;
		for (Documento p : papers) {
			if (d.ha(p, day)) {
				return Esito.SI;
			}
			stopped |= d.stato(p, day) == Documenti.Stato.SOSPESO;
		}
		return stopped ? Esito.SOSPESA : Esito.SENZA_LICENZA;
	}

	/** With which of the papers it is sold: a licence before the permit for one thing, that is used up. */
	static Documento con(Documenti d, Arma a, long day) {
		return a.licenze().stream().filter(p -> d.ha(p, day)).min(java.util.Comparator.comparing(p -> p == Documento.NULLA_OSTA)).orElse(null);
	}

	/** One of the things of the catalogue. */
	static Esito arma(Documenti d, Arma a, long day) {
		Esito paper = licenza(d, a.licenze(), day);
		return paper != Esito.SI ? paper : d.inRitardo(day) ? Esito.DA_DENUNCIARE : d.armi().size() >= TETTO_ARMI ? Esito.TROPPE : Esito.SI;
	}

	/** A box, or a magazine: whoever may have what they go in, and not more than so many in the pockets. */
	static Esito scatola(Documenti d, String box, int carried, long day) {
		List<Documento> papers = box.equals("scatola_caccia") ? List.of(Documento.PORTO_CACCIA, Documento.PORTO_SPORTIVO) : List.of(Documento.PORTO_SPORTIVO);
		Esito paper = licenza(d, papers, day);
		if (paper != Esito.SI) {
			return paper;
		}
		return Catalogo.scatola(box) != null && carried >= Catalogo.scatola(box).tetto() ? Esito.TETTO : Esito.SI;
	}
}
