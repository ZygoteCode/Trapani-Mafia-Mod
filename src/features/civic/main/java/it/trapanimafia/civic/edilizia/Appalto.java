package it.trapanimafia.civic.edilizia;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * A front that a player has taken on as a builder (phase 19 [UL-38]): the building, how many square metres, for how many days one has asked the Comune for the pavement, with how many men. The permit costs by the day and by the metre; the men are
 * paid by the day, when they work; it does not rain on scaffolds for free: who asks for too few days pays for each one over, who asks for too many has paid for a pavement that nobody used. Pure.
 */
public record Appalto(UUID chi, int building, String via, int colonne, int metri, int permesso, int uomini, long chiesto, long inizio, double fatto, long spese, int sforati) {
	public static final Codec<Appalto> CODEC = RecordCodecBuilder.create(i -> i.group(net.minecraft.core.UUIDUtil.CODEC.fieldOf("chi").forGetter(Appalto::chi), Codec.INT.fieldOf("building").forGetter(Appalto::building),
			Codec.STRING.fieldOf("via").forGetter(Appalto::via), Codec.INT.fieldOf("colonne").forGetter(Appalto::colonne), Codec.INT.fieldOf("metri").forGetter(Appalto::metri),
			Codec.INT.fieldOf("permesso").forGetter(Appalto::permesso), Codec.INT.fieldOf("uomini").forGetter(Appalto::uomini), Codec.LONG.fieldOf("chiesto").forGetter(Appalto::chiesto),
			Codec.LONG.fieldOf("inizio").forGetter(Appalto::inizio), Codec.DOUBLE.fieldOf("fatto").forGetter(Appalto::fatto), Codec.LONG.fieldOf("spese").forGetter(Appalto::spese),
			Codec.INT.fieldOf("sforati").forGetter(Appalto::sforati)).apply(i, Appalto::new));

	/** The figures of the game, in cents (data/trapani_mafia/servizi/suolo_pubblico.json). */
	public record Prezzi(long bollo, long canone, int profondita, long sforamento, long operaio, int resa, long ponteggio, long materiali, long contratto) {
	}

	/** How many days one may ask for, and with how many men. */
	public static final int[] GIORNI = {6, 8, 11, 15}, SQUADRE = {2, 3, 4, 6};
	/** The days to put the scaffold up and to take it down, when nobody works on the front. */
	static final int MONTAGGIO = CantiereEdile.SETTING_UP;
	private static Prezzi prezzi;

	public static synchronized Prezzi prezzi() {
		if (prezzi == null) {
			try (InputStream in = Appalto.class.getResourceAsStream("/data/trapani_mafia/servizi/suolo_pubblico.json")) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				prezzi = new Prezzi(o.get("bollo_cent").getAsLong(), o.get("canone_cent_mq_giorno").getAsLong(), o.get("profondita_m").getAsInt(), o.get("sforamento_cent_giorno").getAsLong(), o.get("operaio_cent_giorno").getAsLong(),
						o.get("mq_operaio_giorno").getAsInt(), o.get("ponteggio_cent_giorno").getAsLong(), o.get("materiali_cent_mq").getAsLong(), o.get("contratto_cent_mq").getAsLong());
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return prezzi;
	}

	/** What the Comune asks for so many metres of pavement for so many days, with the stamp. */
	public static long canone(int columns, int days) {
		return prezzi().bollo + prezzi().canone * columns * prezzi().profondita * days;
	}

	/** What the condominium pays when it is done, what the paint and the plaster cost. */
	public static long contratto(int metres) {
		return prezzi().contratto * metres;
	}

	public static long materiali(int metres) {
		return prezzi().materiali * metres;
	}

	/** How many days of work there are for a man. */
	public static double giornate(int metres) {
		return metres / (double) prezzi().resa;
	}

	/** How many days of sunshine it takes with so many men, the scaffold too. */
	public static int previsti(int metres, int men) {
		return 2 * MONTAGGIO + (int) Math.ceil(giornate(metres) / men - 1e-9);
	}

	/** The next working day the office lets one begin. */
	public boolean aperto(long day) {
		return day >= inizio;
	}

	public boolean finito() {
		return fatto >= giornate(metri) - 1e-9;
	}

	/** What a man, or the builder with their own hands, adds to the work. */
	public Appalto lavora(double days, long cost) {
		return new Appalto(chi, building, via, colonne, metri, permesso, uomini, chiesto, inizio, Math.min(giornate(metri), fatto + days), spese + cost, sforati);
	}

	/** Whether on a day the men can work on the front: the scaffold is up, there is something to do. */
	public boolean daFare(long day) {
		return day >= inizio + MONTAGGIO && !finito();
	}

	/** The end of a day: the scaffold is paid for, and the pavement when the permit is over. Working is whether the men have been at it, all paid. */
	public Appalto sera(long day, boolean working) {
		if (!aperto(day)) {
			return this;
		}
		boolean over = day >= inizio + permesso;
		Appalto a = working && daFare(day) ? lavora(uomini, uomini * prezzi().operaio) : this;
		return new Appalto(a.chi, a.building, a.via, a.colonne, a.metri, a.permesso, a.uomini, a.chiesto, a.inizio, a.fatto, a.spese + prezzi().ponteggio + (over ? prezzi().sforamento : 0), a.sforati + (over ? 1 : 0));
	}

	/** What is left of the contract at the end of it all. */
	public long guadagno() {
		return contratto(metri) - spese;
	}
}
