package it.trapanimafia.quotidiano.giochi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The stickers of the children (phase 32 [AD-46]): «Facce da Corso», twenty-four of people of an invented Corso; one swaps the doubles, throws them against the wall, buys a packet at the newsagent's price. Number thirteen is hard to find, as
 * in every album. They are worth nothing, and everything.
 */
final class Figurine implements Pagine.Libro {
	static final int TUTTE = 24, RARA = 12;
	private static final long BUSTINA = 80;

	/** How many one has of each. */
	record Album(List<Integer> ho, long giorno, int scambi) {
		static final Codec<Album> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.listOf().fieldOf("ho").forGetter(Album::ho), Codec.LONG.optionalFieldOf("giorno", -1L).forGetter(Album::giorno), Codec.INT.optionalFieldOf("scambi", 0).forGetter(Album::scambi))
				.apply(i, Album::new));

		static Album nuovo() {
			return new Album(java.util.Collections.nCopies(TUTTE, 0), -1, 0);
		}

		int diverse() {
			return (int) ho.stream().filter(n -> n > 0).count();
		}

		int doppie() {
			return ho.stream().mapToInt(n -> Math.max(0, n - 1)).sum();
		}

		Album con(int k, int by) {
			List<Integer> now = new ArrayList<>(ho);
			now.set(k, Math.max(0, now.get(k) + by));
			return new Album(List.copyOf(now), giorno, scambi);
		}

		Album oggi(long day) {
			return giorno == day ? this : new Album(ho, day, 0);
		}

		Album scambiato() {
			return new Album(ho, giorno, scambi + 1);
		}
	}

	private static final AttachmentType<Album> DATO = AttachmentRegistry.create(TrapaniIds.id("figurine"), b -> b.persistent(Album.CODEC).copyOnDeath());
	private static final String K = "trapani_mafia.giochi.figurine.";

	static void init() {
		DATO.identifier();
	}

	static Album album(ServerPlayer p) {
		return p.getAttachedOrElse(DATO, Album.nuovo());
	}

	/** One out of a packet: the rare one, once in ninety-six. Pure. */
	static int esce(Random r) {
		int k = r.nextInt(TUTTE);
		return k == RARA && r.nextInt(4) > 0 ? (k + 1 + r.nextInt(TUTTE - 1)) % TUTTE : k;
	}

	/** What the children have today to swap: three numbers, always the same for the day. Pure. */
	static int[] banco(long day) {
		int[] out = new int[3];
		for (int k = 0; k < 3; k++) {
			out[k] = (int) Math.floorMod(CityHash.mix(day * 41 + k * 7L), (long) TUTTE);
		}
		if (Math.floorMod(CityHash.mix(day * 13), 6L) == 0) {
			out[2] = RARA;
		}
		return out;
	}

	static void comincia(ServerPlayer p, Momento m) {
		Pagine.mostra(p, "figurine:" + m.id());
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		long day = Vita.giorno(p);
		Album a = album(p).oggi(day);
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).dato(Component.translatable(K + "diverse"), Component.literal(a.diverse() + "/" + TUTTE)).dato(Component.translatable(K + "doppie"), Component.literal(String.valueOf(a.doppie())));
		w.disegno(pagina(a.ho));
		if (a.diverse() == TUTTE) {
			return w.buono(Component.translatable(K + "completo")).pagina("figurine");
		}
		w.riga().piccolo(Component.translatable(K + "banco"));
		int k = 0;
		for (int n : banco(day)) {
			int cost = n == RARA ? 4 : 2;
			Component name = Component.translatable(K + "nome." + n);
			if (a.ho.get(n) > 0) {
				w.testo(Component.translatable(K + "ce_lho", n + 1, name));
			} else if (a.doppie() >= cost) {
				w.tasto(Component.translatable(K + "scambia", n + 1, name, cost), "scambia/" + k);
			} else {
				w.testo(Component.translatable(K + "manca", n + 1, name, cost));
			}
			k++;
		}
		w.riga();
		if (a.doppie() > 0 && a.scambi < 5) {
			w.tasto(Component.translatable(K + "piano"), "muro/0").tasto(Component.translatable(K + "giusto"), "muro/1").tasto(Component.translatable(K + "forte"), "muro/2");
		}
		return w.tasto(Component.translatable(K + "bustina", it.trapanimafia.economy.Money.format(BUSTINA)), "bustina").pagina("figurine");
	}

	/** The album: six by four, a coloured square for each one has, its number for those one has not. */
	static Disegno pagina(List<Integer> have) {
		int w = Disegno.LARGO / 8, h = 21;
		Disegno d = new Disegno(3 * h + 3);
		for (int k = 0; k < TUTTE; k++) {
			int x = k % 8 * w, y = k / 8 * h + 1, tone = java.awt.Color.HSBtoRGB(k * 0.137f % 1, 0.42f, 0.82f) | 0x000000;
			if (have.get(k) > 0) {
				d.pieno(x + 1, y, x + 1 + w - 2, y + h - 2, 0xFBF7EA).pieno(x + 2, y + 1, x + 2 + w - 4, y + 1 + h - 7, tone); // a face, a jersey
				d.pieno(x + w / 2 - 2, y + 3, x + w / 2 - 2 + 5, y + 3 + 5, 0xE0B48E).pieno(x + w / 2 - 2, y + 2, x + w / 2 - 2 + 5, y + 2 + 2, k % 3 == 0 ? 0x2E2620 : k % 3 == 1 ? 0x8A5A3A : 0xD8D4CC).pieno(x + w / 2 - 4, y + 8, x + w / 2 - 4 + 9, y + 8 + 5, java.awt.Color.HSBtoRGB(k * 0.37f % 1, 0.6f, 0.6f) | 0x000000);
				if (have.get(k) > 1) {
					d.pieno(x + w - 6, y, x + w - 6 + 5, y + 5, 0xC2352B);
				}
			} else {
				d.cornice(x + 1, y, x + 1 + w - 2, y + h - 2, 0x8E949A).parola(x + 5, y + 5, String.valueOf(k + 1), 0x8E949A);
			}
		}
		return d;
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		long day = Vita.giorno(p);
		Album a = album(p).oggi(day);
		Random r = new Random(p.getRandom().nextLong());
		int before = a.diverse();
		if (action.startsWith("scambia/")) {
			int k = Math.clamp(action.charAt(8) - '0', 0, 2), n = banco(day)[k], cost = n == RARA ? 4 : 2;
			if (a.ho.get(n) > 0 || a.doppie() < cost) {
				return;
			}
			for (int c = 0; c < cost; c++) {
				a = a.con(doppia(a, r), -1);
			}
			a = a.con(n, 1);
			Vita.sotto(p, ChatFormatting.GREEN, "giochi.figurine.scambiata", Component.translatable(K + "nome." + n));
		} else if (action.startsWith("muro/") && a.doppie() > 0 && a.scambi < 5) {
			// one flicks it: too softly it stops short, too hard it comes back; the wind of the street does the rest
			int how = Math.clamp(action.charAt(5) - '0', 0, 2), mine = doppia(a, r), gust = r.nextInt(3);
			boolean won = how == 1 ? r.nextInt(100) < 62 : r.nextInt(100) < (gust == how ? 52 : 26);
			a = a.scambiato();
			if (won) {
				int n = esce(r);
				a = a.con(n, 1);
				Vita.sotto(p, ChatFormatting.GREEN, "giochi.figurine.vinta", Component.translatable(K + "nome." + n));
			} else {
				a = a.con(mine, -1);
				Vita.sotto(p, ChatFormatting.GOLD, how == 0 ? "giochi.figurine.corta" : how == 2 ? "giochi.figurine.rimbalza" : "giochi.figurine.persa", Component.translatable(K + "nome." + mine));
			}
		} else if (action.equals("bustina")) {
			if (!EconomyService.pay(p, BUSTINA, "trapani_mafia.ledger.figurine", "trapani_mafia.controparte.edicola")) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				return;
			}
			StringBuilder got = new StringBuilder();
			for (int c = 0; c < 3; c++) {
				int n = esce(r);
				got.append(got.isEmpty() ? "" : ", ").append(n + 1).append(a.ho.get(n) == 0 ? "!" : "");
				a = a.con(n, 1);
			}
			Vita.sotto(p, ChatFormatting.AQUA, "giochi.figurine.aperta", got.toString());
		} else {
			return;
		}
		p.setAttached(DATO, a);
		if (before < TUTTE && a.diverse() == TUTTE && !about.isEmpty()) {
			Giornate.compiuta(p, about, day);
			Vita.suona(p, it.trapanimafia.quotidiano.QuotidianoSuoni.APPLAUSI, 0.5f, 1.2f);
		}
		Pagine.mostra(p, "figurine:" + about);
	}

	private static int doppia(Album a, Random r) {
		List<Integer> all = new ArrayList<>();
		for (int k = 0; k < TUTTE; k++) {
			for (int c = 1; c < a.ho.get(k); c++) {
				all.add(k);
			}
		}
		return all.get(r.nextInt(all.size()));
	}
}
