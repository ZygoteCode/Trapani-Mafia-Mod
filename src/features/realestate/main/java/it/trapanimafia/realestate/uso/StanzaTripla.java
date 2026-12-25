package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The same room let to three people (phase 21 [CI-41]), seen from the side of who looks for one: some mornings, more of them in autumn, three strangers with their cases stand before the same front
 * door, each with the same receipt. Who listens to all three can help them do what one does: keep the messages and the receipts and go to the police together. Nobody here shows how it is done.
 */
public final class StanzaTripla implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.stanza_tripla.";
	/** When it happens and where: without a server. */
	public static final class Quando {
		private Quando() {
		}

		/** Whether it happens on a day: about one in eight, almost one in two in September and October, when rooms are looked for; never on a feast. Pure. */
		public static boolean succede(long day) {
			int m = it.trapanimafia.core.provincia.Tempo.mese(day);
			return day > 3 && CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && Math.floorMod(CityHash.mix(day * 0x3F1DL + 41), 100L) < (m == 9 || m == 10 ? 45 : 12);
		}

		/** Where: a front door of the new city with no shop, another every time. Any thread. */
		public static Fronte dove(CityRepository.Loaded city, long day) {
			int x = 420 + (int) Math.floorMod(CityHash.mix(day * 7_907L), 1_200L), z = -60 + (int) Math.floorMod(CityHash.mix(day * 6_151L), 480L);
			return Facciate.del(city, (a, b) -> "trapani", x - 110, z - 110, 220).stream().filter(f -> f.luogo() == null && !f.bottega() && !f.intera())
					.min(java.util.Comparator.comparingDouble(f -> Math.hypot(f.ingresso().x() - x, f.ingresso().z() - z))).orElse(null);
		}
	}

	static final double DALLE = 10, ALLE = 13;
	/** Who has helped, and on which day: some days later the police write. */
	private static final DelMondo<Map<String, Long>> AIUTATI = new DelMondo<>("stanza_tripla", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	private static final CittadinoEntity[] LORO = new CittadinoEntity[3];
	/** Which of the three each player has listened to, by a bit for each; of the day it is about. */
	private static final Map<String, Integer> SENTITI = new HashMap<>();
	private static volatile Fronte porta;
	private static volatile long cercata = Long.MIN_VALUE;
	private static long giorno = Long.MIN_VALUE;

	private StanzaTripla() {
	}

	public static void register() {
		DialogueOptions.register(new StanzaTripla());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 33) {
				passa(level);
			}
		});
	}

	private static void passa(ServerLevel city) {
		MinecraftServer server = city.getServer();
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) { // what came of it
			Long when = AIUTATI.di(server).get(p.getUUID().toString());
			if (when != null && day >= when + 4 && hour >= 10) {
				Map<String, Long> left = new HashMap<>(AIUTATI.di(server));
				left.remove(p.getUUID().toString());
				AIUTATI.salva(server, Map.copyOf(left));
				PhoneService.notify(p, Component.translatable(K + "polizia"), "polizia", Component.translatable(K + "sms." + when % 2));
			}
		}
		if (day != giorno) {
			giorno = day;
			SENTITI.clear();
		}
		java.util.Arrays.fill(LORO, null);
		if (!Quando.succede(day) || hour < DALLE || hour >= ALLE) {
			return;
		}
		if (cercata != day) {
			cercata = day;
			porta = null;
			CityRepository.Loaded data = CityRepository.get();
			if (data != null) {
				Util.backgroundExecutor().execute(() -> porta = Quando.dove(data, day));
			}
		}
		Fronte f = porta;
		if (f == null) {
			return;
		}
		for (int k = 0; k < 3; k++) {
			int x = f.ingresso().x() + f.dx() * (k == 1 ? 1 : 0) + (f.dx() == 0 ? k - 1 : 0), z = f.ingresso().z() + f.dz() * (k == 1 ? 1 : 0) + (f.dz() == 0 ? k - 1 : 0);
			LORO[k] = InServizio.tiene(city, "stanza/" + k, x, z, null, k == 2 ? Accessorio.BORSA_SPESA : Accessorio.TROLLEY);
			if (LORO[k] != null && city.getRandom().nextInt(5) == 0) {
				LORO[k].gesture(city.getRandom().nextBoolean() ? Gesto.MANO_A_CARCIOFO : Gesto.INDICA);
			}
		}
	}

	private static int quale(CittadinoEntity npc) {
		for (int k = 0; k < 3; k++) {
			if (LORO[k] == npc) {
				return k;
			}
		}
		return -1;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		int k = quale(npc);
		if (k < 0 || AIUTATI.di(p.level().getServer()).containsKey(p.getUUID().toString())) {
			return;
		}
		out.add(new DialogueOptions.Option("stanza_racconta", Component.translatable(K + "opzione.racconta"), 60));
		if (SENTITI.getOrDefault(p.getUUID().toString(), 0) == 7) {
			out.add(new DialogueOptions.Option("stanza_aiuta", Component.translatable(K + "opzione.aiuta"), 61));
		}
	}

	private static DialogueOptions.Reply dice(String what) {
		String key = K + what;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "casa"));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		int k = quale(npc);
		if (k < 0 || !id.equals("stanza_racconta") && !id.equals("stanza_aiuta")) {
			return null;
		}
		if (id.equals("stanza_racconta")) {
			int heard = SENTITI.merge(p.getUUID().toString(), 1 << k, (a, b) -> a | b);
			if (heard == 7) {
				p.sendOverlayMessage(Component.translatable(K + "tutti_e_tre").withStyle(ChatFormatting.GOLD));
			}
			return dice("racconta." + k);
		}
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int n = 0; n < 3; n++) {
			int choice = n;
			options.add(new Scelte.Opzione(Component.translatable(K + "scelta." + n), q -> sceglie(q, choice)));
		}
		Scelte.chiedi(p, Component.translatable(K + "titolo"), Component.translatable(K + "domanda"), options);
		return dice("aspetta");
	}

	private static void sceglie(ServerPlayer p, int n) {
		boolean right = n == 0;
		p.sendSystemMessage(Component.translatable(K + "esito." + n).withStyle(right ? ChatFormatting.GREEN : ChatFormatting.GOLD));
		p.level().playSound(null, p.blockPosition(), right ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6f, 1);
		if (!right) {
			return;
		}
		MinecraftServer server = p.level().getServer();
		Map<String, Long> all = new HashMap<>(AIUTATI.di(server));
		all.put(p.getUUID().toString(), CityCalendar.day(server.overworld().getOverworldClockTime()));
		AIUTATI.salva(server, Map.copyOf(all));
		for (CittadinoEntity e : LORO) {
			Resident r = e == null ? null : e.resident();
			if (r != null) {
				r.relation(p.getUUID()).changeAffinity(14);
				r.relation(p.getUUID()).changeTrust(8);
				e.gesture(Gesto.STRETTA_DI_MANO);
			}
		}
	}
}
