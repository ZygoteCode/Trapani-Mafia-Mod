package it.trapanimafia.provincia.pompieri;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.pompieri.Manutenzione.Lettura;
import it.trapanimafia.provincia.pompieri.Manutenzione.Voce;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The sheet of the morning, in the hands of a player (phase 26 [VF-41]): seven gauges to read, what is out of its range to mark, the signature. What is found goes to the workshop; what is not is found out on the road, during the next
 * shift. Server thread.
 */
final class Officina {
	private static final String K = Pompieri.K + "controlli.";
	private static final Oggi FATTO = new Oggi("vvf_controlli");
	private static final long PAGA = 900;
	/** From when to when the trucks are looked over. */
	static final double DALLE = 7, ALLE = 12;

	private static DelMondo<Map<String, Long>> segnalati;
	private static final Map<UUID, Set<Voce>> SEGNI = new HashMap<>();
	/** How the sheet of somebody has been judged: the end of a key. */
	private static final Map<UUID, String> ESITI = new HashMap<>();
	/** What somebody has let go by this morning, by the station: it will come out during the shift. */
	private static final Map<UUID, Sfuggito> SFUGGITI = new HashMap<>();

	private record Sfuggito(String sede, long day, Voce voce) {
	}

	private Officina() {
	}

	static void clear() {
		SEGNI.clear();
		ESITI.clear();
		SFUGGITI.clear();
		Manutenzione.segnalati(Map.of());
	}

	static void register() {
		segnalati = new DelMondo<>("vvf_officina", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> Manutenzione.segnalati(segnalati.di(s)));
		Pagine.register("vvf_controlli", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Sedi.Sede s = Sedi.di(about);
				return s == null ? Pagina.VUOTA : PaginaOfficina.di(Manutenzione.foglio(about, giorno(p)), SEGNI.computeIfAbsent(p.getUUID(), u -> EnumSet.noneOf(Voce.class)), ESITI.get(p.getUUID()), Money.format(PAGA));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Sedi.Sede s = Sedi.di(about);
				if (s == null || ESITI.containsKey(p.getUUID()) || !puo(p, giorno(p), ora(p))) {
					return;
				}
				Set<Voce> marks = SEGNI.computeIfAbsent(p.getUUID(), u -> EnumSet.noneOf(Voce.class));
				if (action.equals("firma")) {
					firma(p, s, marks);
				} else if (action.length() == 1 && action.charAt(0) >= '0' && action.charAt(0) < '0' + Voce.values().length) {
					Voce one = Voce.values()[action.charAt(0) - '0'];
					if (!marks.remove(one)) {
						marks.add(one);
					}
				}
			}
		});
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** Whether somebody may look the truck over now: one of the crews, once a day, in the morning. */
	static boolean puo(ServerPlayer p, long day, double hour) {
		return hour >= DALLE && hour < ALLE && (Pompieri.volontario(p) || Carriere.di(p).inServizio()) && FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day;
	}

	/** The sheet is taken from the board. */
	static void apre(ServerPlayer p, Sedi.Sede s) {
		if (puo(p, giorno(p), ora(p))) {
			SEGNI.remove(p.getUUID());
			ESITI.remove(p.getUUID());
			Pagine.apri(p, "vvf_controlli:" + s.id());
		}
	}

	private static void firma(ServerPlayer p, Sedi.Sede s, Set<Voce> marks) {
		long day = giorno(p);
		FATTO.put(p.getUUID(), day);
		List<Lettura> sheet = Manutenzione.foglio(s.id(), day);
		Set<Voce> wrong = Manutenzione.guasti(sheet), missed = EnumSet.copyOf(wrong.isEmpty() ? EnumSet.noneOf(Voce.class) : wrong);
		missed.removeAll(marks);
		boolean more = !wrong.containsAll(marks);
		p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 1f, 0.8f);
		String how = !missed.isEmpty() ? "sfuggito" : more ? "troppo" : wrong.isEmpty() ? "bene" : "trovato";
		ESITI.put(p.getUUID(), how);
		SFUGGITI.remove(p.getUUID());
		if (!missed.isEmpty()) {
			SFUGGITI.put(p.getUUID(), new Sfuggito(s.id(), day, missed.iterator().next()));
			return;
		}
		if (!wrong.isEmpty()) { // it is mended today, and is back tomorrow
			segnala(p.level().getServer(), s, day);
		}
		if (!more) {
			EconomyService.earn(p, PAGA, true, "trapani_mafia.ledger.vigile_controlli", "Vigili del fuoco");
		}
	}

	/** The pumper of a station is in the workshop on a day: another goes in its place. A station with one truck keeps it, and is lent one. */
	static void segnala(MinecraftServer server, Sedi.Sede s, long day) {
		if (Flotta.di(s).size() > 1) {
			Map<String, Long> all = new HashMap<>(segnalati.di(server));
			all.values().removeIf(d -> d < day);
			all.put(s.id(), day);
			segnalati.salva(server, Map.copyOf(all));
			Manutenzione.segnalati(all);
		}
	}

	/** What somebody who begins a shift at a station has let go by there this morning, or null: it is asked for once. */
	static Voce sfuggito(ServerPlayer p, Sedi.Sede s, long day) {
		Sfuggito f = SFUGGITI.get(p.getUUID());
		if (f == null || f.day != day || !f.sede.equals(s.id())) {
			return null;
		}
		SFUGGITI.remove(p.getUUID());
		return f.voce;
	}

	/** It comes out: the truck stops where it is. */
	static void siFerma(ServerPlayer p, Voce what) {
		p.sendSystemMessage(Component.translatable(K + "era", Component.translatable(K + "voce." + what.id())).withStyle(ChatFormatting.RED));
	}
}
