package it.trapanimafia.quotidiano.voci;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The chat of the neighbourhood (phase 32 [AD-27]): the lost cat, the rubbish on the wrong evening, whoever has parked before the gate; and every two or three days something that is not true and goes round very fast. A player may say how things
 * are, or pass it on; the day after one hears what came of it. Every false piece of news has its denial. Nobody in it exists. The course of the talk is pure.
 */
public final class Chat {
	/** A thread: which one, whether it is a tale, at what hour each of its lines comes. */
	public record Filo(boolean bufala, int quale, double[] ore) {
	}

	/** How many ordinary threads there are and how many lines each has; how many tales; how many people write. */
	public static final int FILI = 12, RIGHE = 4, BUFALE = 8, GENTE = 10;
	static final String APP = "chat", K = "trapani_mafia.chat.";
	/** What one has answered, by the day of the tale: «si» for a denial, «no» for having passed it on. */
	private static final AttachmentType<Map<String, String>> RISPOSTE = AttachmentRegistry.create(TrapaniIds.id("chat_quartiere"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING)).copyOnDeath());

	private Chat() {
	}

	private static long caso(long day, int what, int sides) {
		return Math.floorMod(CityHash.mix(day * 6_151 + what * 389L + 11), (long) sides);
	}

	/** Whether there is a tale going round on a day: about two days in five, never two days running. Pure. */
	public static boolean bufala(long day) {
		return caso(day, 1, 5) < 2 && caso(day - 1, 1, 5) >= 2;
	}

	/** The threads of a day: two ordinary ones, and the tale when there is one. Pure. */
	public static List<Filo> giorno(long day) {
		List<Filo> out = new ArrayList<>();
		int first = (int) caso(day, 2, FILI), second = (first + 1 + (int) caso(day, 3, FILI - 1)) % FILI;
		out.add(new Filo(false, first, new double[] {7.4, 7.9, 8.2, 9.1}));
		if (bufala(day)) {
			out.add(new Filo(true, (int) Math.floorMod(day / 2 + caso(day / 16, 4, BUFALE), (long) BUFALE), new double[] {12.2, 12.5, 16.5}));
		}
		out.add(new Filo(false, second, new double[] {18.1, 18.4, 19, 20.6}));
		return out;
	}

	/** Who writes the n-th line of a thread. Pure. */
	static int chi(Filo f, int line) {
		return Math.floorMod((f.bufala ? 40 : 0) + f.quale * 3 + line * 4 + (line == 2 ? 1 : 0), GENTE);
	}

	static void register() {
		RISPOSTE.identifier();
		Pagine.app(APP, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = Vita.giorno(p);
				Map<String, String> said = p.getAttachedOrElse(RISPOSTE, Map.of());
				return Chat.pagina(day, Vita.ora(p), said.get(String.valueOf(day)), said.get(String.valueOf(day - 1)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				long day = Vita.giorno(p);
				Map<String, String> said = p.getAttachedOrElse(RISPOSTE, Map.of());
				if (!bufala(day) || said.containsKey(String.valueOf(day)) || Vita.ora(p) < 12.2 || !action.equals("si") && !action.equals("no")) {
					return;
				}
				java.util.HashMap<String, String> next = new java.util.HashMap<>();
				said.forEach((k, v) -> {
					if (Long.parseLong(k) > day - 3) {
						next.put(k, v);
					}
				});
				next.put(String.valueOf(day), action);
				p.setAttached(RISPOSTE, Map.copyOf(next));
				Vita.sotto(p, action.equals("si") ? ChatFormatting.GREEN : ChatFormatting.GOLD, action.equals("si") ? "chat.smentita" : "chat.inoltrata");
				if (action.equals("si")) {
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
				}
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static void riga(Pagina.Penna w, int who, double hour, Component what) {
		w.piccolo(who < 0 ? t("io") : t("chi", t("nome." + who), Vita.orologio(hour))).testo(what);
	}

	/** What there is to read at an hour. Pure. */
	static Pagina pagina(long day, double hour, String said, String yesterday) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).piccolo(t("regole"));
		if (yesterday != null) {
			w.riga();
			Filo old = giorno(day - 1).stream().filter(Filo::bufala).findFirst().orElse(null);
			if (old != null) {
				riga(w, chi(old, 5), 7.1, t("ieri." + yesterday + "." + Math.floorMod(old.quale, 4)));
			}
		}
		for (Filo f : giorno(day)) {
			if (hour < f.ore[0]) {
				continue;
			}
			w.riga();
			String key = (f.bufala ? "bufala." : "filo.") + f.quale + ".";
			for (int k = 0; k < f.ore.length; k++) {
				if (hour >= f.ore[k]) {
					riga(w, chi(f, k), f.ore[k], t(key + k));
				}
			}
			if (f.bufala) {
				if (said != null) {
					riga(w, -1, 0, t(said.equals("si") ? "bufala." + f.quale + ".smentita" : "io_inoltro"));
				} else if (hour < f.ore[2]) {
					w.tasto(t("tasto.si"), APP + ":si").tasto(t("tasto.no"), APP + ":no");
				}
			}
		}
		return w.pagina(APP);
	}
}
