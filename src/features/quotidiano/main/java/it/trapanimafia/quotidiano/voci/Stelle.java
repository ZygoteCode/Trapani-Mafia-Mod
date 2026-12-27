package it.trapanimafia.quotidiano.voci;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * «Tre Stelle», where everybody is a judge (phase 32 [AD-26]): places of the game and things of the town, with the votes and the words of who has been there or says so. A player gives stars and picks a sentence; who runs the place answers the next
 * day, as they can. No real shop is in it: the wind is, and the queue at the post office. Server thread; the reckoning is pure.
 */
public final class Stelle {
	/** Somebody's judgement: of what, how many stars, which sentence, on which day, whether it has been answered. */
	record Voto(String di, String cosa, int stelle, int frase, long giorno, boolean risposto) {
		static final Codec<Voto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("di").forGetter(Voto::di), Codec.STRING.fieldOf("cosa").forGetter(Voto::cosa), Codec.INT.fieldOf("stelle").forGetter(Voto::stelle), Codec.INT.fieldOf("frase").forGetter(Voto::frase),
				Codec.LONG.fieldOf("giorno").forGetter(Voto::giorno), Codec.BOOL.optionalFieldOf("risposto", false).forGetter(Voto::risposto)).apply(i, Voto::new));
	}

	/** One of the things that are judged: its name, the votes it had before (one to five stars), whether somebody answers for it. */
	public record Cosa(String id, int[] voti, boolean risponde) {
		int quanti() {
			int n = 0;
			for (int v : voti) {
				n += v;
			}
			return n;
		}
	}

	public static final List<Cosa> COSE = List.of(new Cosa("maestrale", new int[] {41, 6, 3, 9, 88}, false), new Cosa("coda_posta", new int[] {120, 31, 12, 4, 7}, false), new Cosa("bottega_corallo", new int[] {2, 1, 4, 21, 60}, true), new Cosa("autoscuola_libeccio", new int[] {14, 9, 11, 12, 19}, true),
			new Cosa("tramonto_mura", new int[] {1, 0, 2, 5, 240}, false), new Cosa("caf_penna", new int[] {9, 12, 30, 22, 11}, true), new Cosa("festa_peppe", new int[] {3, 4, 6, 18, 44}, true), new Cosa("parcheggio_centro", new int[] {210, 12, 3, 1, 2}, false),
			new Cosa("coda_dritta", new int[] {1, 2, 3, 14, 51}, true), new Cosa("circolo_pensionati", new int[] {0, 1, 9, 30, 33}, true), new Cosa("scirocco", new int[] {97, 20, 6, 2, 9}, false), new Cosa("mare_novembre", new int[] {5, 3, 4, 11, 72}, false));
	/** How many words of others each has, how many sentences there are for each kind of vote, every how many days one may say it again. */
	static final int PAROLE = 3, FRASI = 4, OGNI = 7;
	static final String APP = "stelle", K = "trapani_mafia.stelle.";
	private static DelMondo<List<Voto>> voti;
	private static final Map<UUID, int[]> SCELTA = new HashMap<>();

	private Stelle() {
	}

	static void clear() {
		SCELTA.clear();
	}

	/** The mean of all the votes, in tenths. Pure. */
	static int media(Cosa c, List<Integer> players) {
		long sum = 0, n = 0;
		for (int k = 0; k < 5; k++) {
			sum += (long) c.voti[k] * (k + 1);
			n += c.voti[k];
		}
		for (int v : players) {
			sum += v * 3L; // those who play here are heard a little more
			n += 3;
		}
		return n == 0 ? 0 : (int) Math.round(sum * 10.0 / n);
	}

	/** Which kind of vote it is: bad, so so, good. Pure. */
	static String genere(int stars) {
		return stars <= 2 ? "male" : stars == 3 ? "cosi" : "bene";
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static String stelle(int n) {
		return "★".repeat(n) + "☆".repeat(5 - n);
	}

	static void register() {
		voti = new DelMondo<>("tre_stelle", Voto.CODEC.listOf(), List.of());
		Pagine.app(APP, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				List<Voto> all = voti.di(p.level().getServer());
				Cosa c = COSE.stream().filter(o -> o.id.equals(about)).findFirst().orElse(null);
				return c == null ? elenco(all) : una(c, all, p.getUUID().toString(), Vita.giorno(p), SCELTA.get(p.getUUID()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("indietro")) {
					SCELTA.remove(p.getUUID());
					Pagine.apri(p, APP + ":");
				} else if (action.startsWith("apri/")) {
					SCELTA.remove(p.getUUID());
					Pagine.apri(p, APP + ":" + action.substring(5));
				} else if (action.startsWith("stelle/")) {
					SCELTA.put(p.getUUID(), new int[] {Integer.parseInt(action.substring(7))});
				} else if (action.startsWith("frase/") && SCELTA.containsKey(p.getUUID())) {
					vota(p, about, SCELTA.remove(p.getUUID())[0], Integer.parseInt(action.substring(6)));
				}
			}
		});
	}

	/** The list, the best first. Pure. */
	static Pagina elenco(List<Voto> all) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).piccolo(t("motto"));
		COSE.stream().sorted((a, b) -> media(b, di(all, b)) - media(a, di(all, a))).forEach(c -> {
			int m = media(c, di(all, c));
			w.riga().dato(t(c.id), Component.literal(String.format(java.util.Locale.ITALY, "%.1f", m / 10.0) + " ★")).piccolo(t("giudizi", c.quanti() + di(all, c).size())).tasto(t("leggi"), APP + ":apri/" + c.id);
		});
		return w.pagina(APP);
	}

	private static List<Integer> di(List<Voto> all, Cosa c) {
		return all.stream().filter(v -> v.cosa.equals(c.id)).map(Voto::stelle).toList();
	}

	/** One of them, with what people say. Pure. */
	static Pagina una(Cosa c, List<Voto> all, String me, long day, int[] stars) {
		int m = media(c, di(all, c));
		Pagina.Penna w = new Pagina.Penna().titolo(t(c.id)).dato(Component.literal(stelle(Math.clamp(Math.round(m / 10f), 1, 5))), Component.literal(String.format(java.util.Locale.ITALY, "%.1f", m / 10.0)));
		Voto mine = all.stream().filter(v -> v.di.equals(me) && v.cosa.equals(c.id)).max(java.util.Comparator.comparingLong(Voto::giorno)).orElse(null);
		if (mine != null) {
			w.riga().buono(t("tua", stelle(mine.stelle))).testo(t("frase." + genere(mine.stelle) + "." + mine.frase));
			if (mine.risposto && c.risponde) {
				w.piccolo(t("risponde", t("risposta." + genere(mine.stelle) + "." + Math.floorMod(mine.giorno + mine.frase, 3L))));
			}
		}
		for (int k = 0; k < PAROLE; k++) {
			w.riga().piccolo(t(c.id + ".chi." + k)).testo(t(c.id + ".parola." + k));
		}
		if (mine == null || day - mine.giorno >= OGNI) {
			w.riga();
			if (stars == null) {
				w.piccolo(t("vota"));
				for (int s = 5; s >= 1; s--) {
					w.tasto(Component.literal(stelle(s)), APP + ":stelle/" + s);
				}
			} else {
				w.piccolo(t("scrivi", stelle(stars[0])));
				for (int f = 0; f < FRASI; f++) {
					w.tasto(t("frase." + genere(stars[0]) + "." + f), APP + ":frase/" + f);
				}
			}
		}
		return w.riga().tasto(t("indietro"), APP + ":indietro").pagina(APP);
	}

	private static void vota(ServerPlayer p, String what, int stars, int sentence) {
		if (COSE.stream().noneMatch(c -> c.id.equals(what)) || stars < 1 || stars > 5 || sentence < 0 || sentence >= FRASI) {
			return;
		}
		String me = p.getUUID().toString();
		long day = Vita.giorno(p);
		List<Voto> all = new ArrayList<>(voti.di(p.level().getServer()));
		if (all.stream().anyMatch(v -> v.di.equals(me) && v.cosa.equals(what) && day - v.giorno < OGNI)) {
			return;
		}
		all.removeIf(v -> v.di.equals(me) && v.cosa.equals(what));
		all.add(new Voto(me, what, stars, sentence, day, false));
		while (all.size() > 400) {
			all.removeFirst();
		}
		voti.salva(p.level().getServer(), List.copyOf(all));
		Vita.sotto(p, ChatFormatting.AQUA, "stelle.pubblicata");
	}

	/** Once in a while: who runs the place has read it, and answers. */
	static void secondo(net.minecraft.server.level.ServerLevel city, long day, double hour) {
		if (hour < 10 || city.getGameTime() % 400 >= 20) {
			return;
		}
		List<Voto> all = voti.di(city.getServer());
		List<Voto> out = new ArrayList<>(all);
		boolean changed = false;
		for (int k = 0; k < out.size(); k++) {
			Voto v = out.get(k);
			Cosa c = COSE.stream().filter(o -> o.id.equals(v.cosa)).findFirst().orElse(null);
			if (v.risposto || day <= v.giorno || c == null) {
				continue;
			}
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(UUID.fromString(v.di));
			if (p == null && c.risponde) {
				continue; // when they are here to read it
			}
			if (c.risponde) {
				PhoneService.notify(p, t(c.id), "tre_stelle", t("risposta." + genere(v.stelle) + "." + Math.floorMod(v.giorno + v.frase, 3L)));
			}
			out.set(k, new Voto(v.di, v.cosa, v.stelle, v.frase, v.giorno, true));
			changed = true;
		}
		if (changed) {
			voti.salva(city.getServer(), List.copyOf(out));
		}
	}
}
