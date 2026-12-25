package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
 * A home given back (phase 21 [CI-44]): a flat of the Comune, taken long ago from who should not have had it, is to be lived in again. The town asks what it should be, the volunteers furnish it, some
 * days later the shutters are up. Whose it was is never said, nor hinted: it does not matter any more. No money for who helps.
 */
public final class CasaAccoglienza implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.casa_accoglienza.";
	/** The day of the world it begins, how long the town may answer, how many boxes there are and by when it opens in any case. */
	static final int COMINCIA = 16, RISPOSTE = 5, SCATOLE = 10, ENTRO = 16;
	/** How many boxes one takes in on a morning. */
	private static final int AL_GIORNO = 3;

	/** @param fase 0 not begun, 1 the town is asked, 2 it is being furnished, 3 open; {@code che} what it is to be: 0 for families, 1 for who starts again, 2 for students and grandparents together */
	record Casa(int fase, long dal, int che, int scatole, Map<String, Integer> voti) {
		static final Codec<Casa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("fase").forGetter(Casa::fase), Codec.LONG.fieldOf("dal").forGetter(Casa::dal), Codec.INT.optionalFieldOf("che", 0).forGetter(Casa::che),
				Codec.INT.optionalFieldOf("scatole", 0).forGetter(Casa::scatole), Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("voti", Map.of()).forGetter(Casa::voti)).apply(i, Casa::new));
		static final Casa NIENTE = new Casa(0, 0, 0, 0, Map.of());

		/** The days go by. */
		Casa passa(long day) {
			if (fase == 0 && day >= COMINCIA) {
				return new Casa(1, day, 0, 0, Map.of());
			}
			if (fase == 1 && day >= dal + RISPOSTE) {
				int[] n = new int[3];
				voti.values().forEach(v -> n[v]++);
				int best = n[1] > n[0] ? 1 : 0;
				return new Casa(2, day, n[2] > n[best] ? 2 : best, 0, voti);
			}
			if (fase == 2 && (scatole >= SCATOLE || day >= dal + ENTRO)) {
				return new Casa(3, day, che, scatole, voti);
			}
			return this;
		}
	}

	private static final class Stato {
		static final DelMondo<Casa> CASA = new DelMondo<>("casa_accoglienza", Casa.CODEC, Casa.NIENTE);
	}

	private static volatile Fronte porta;
	private static volatile boolean chiesta;
	private static long giorno = Long.MIN_VALUE;
	private static final Map<String, Integer> OGGI = new HashMap<>();
	private static CittadinoEntity sulla;

	private CasaAccoglienza() {
	}

	static void register() {
		Stato.CASA.noto();
		DialogueOptions.register(new CasaAccoglienza());
		NewsDesk.addSpecial(day -> Stato.CASA.noto().fase == 3 && Stato.CASA.noto().dal == day - 1 ? "trapani_mafia.news.special.casa_accoglienza" : null);
		SetUps.register(day -> cose(porta(), Stato.CASA.noto(), day));
		Tocco.on((p, city, pos, state) -> porta != null && Math.hypot(porta.ingresso().x() - pos.getX(), porta.ingresso().z() - pos.getZ()) < 8 && scatola(p, city), "pila_scatoloni");
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 21) {
				passa(level);
			}
		});
	}

	/** Its front door: looked for once, aside. */
	private static Fronte porta() {
		CityRepository.Loaded city = CityRepository.get();
		if (porta == null && !chiesta && city != null) {
			chiesta = true;
			Util.backgroundExecutor().execute(() -> {
				try {
					porta = cerca(city);
				} catch (RuntimeException e) {
					TrapaniMafiaMod.LOGGER.warn("Casa di accoglienza", e);
				}
			});
		}
		return porta;
	}

	/** A door of the new city, away from the squares, with room beside it. Any thread. */
	static Fronte cerca(CityRepository.Loaded city) {
		return Facciate.del(city, (x, z) -> "trapani", 1_240, 260, 260).stream().filter(f -> f.luogo() == null && !f.bottega() && f.vicine(1).size() >= 3)
				.min(java.util.Comparator.comparingDouble(f -> Math.hypot(f.ingresso().x() - 1_370, f.ingresso().z() - 390))).orElse(null);
	}

	/** What the street sees: the boxes while it is being furnished, the banner on the day, then two pots of geraniums. */
	static List<SetUps.SetUp> cose(Fronte f, Casa c, long day) {
		if (f == null || c.fase < 2) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		if (c.fase == 2) {
			out.add(f.allestisce("accoglienza/scatole", 1, (at, y) -> new Pieces().add("pila_scatoloni", at.x(), y, at.z(), f.verso())));
		} else {
			out.add(f.allestisce("accoglienza/vaso", 1, (at, y) -> new Pieces().add("vaso_gerani", at.x(), y, at.z(), f.verso())));
			out.add(f.allestisce("accoglienza/vaso2", 2, (at, y) -> new Pieces().add("vaso_basilico", at.x(), y, at.z(), f.verso())));
		}
		return out;
	}

	private static MutableComponent t(String what, Object... args) {
		return Component.translatable(K + what, args);
	}

	private static void passa(ServerLevel city) {
		MinecraftServer server = city.getServer();
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (giorno != day) {
			giorno = day;
			OGGI.clear();
		}
		Casa was = Stato.CASA.di(server), now = hour >= 9 ? was.passa(day) : was;
		if (now != was) {
			Stato.CASA.salva(server, now);
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				switch (now.fase) {
					case 1 -> PhoneService.notify(p, t("comune"), "comune", t("sms.chiede"));
					case 2 -> PhoneService.notify(p, t("comune"), "comune", t("sms.scelta." + now.che));
					default -> PhoneService.notify(p, t("comune"), "comune", t("sms.aperta." + now.che));
				}
			}
		}
		if (now.fase == 1 && hour >= 10) { // the question, once, to who is there
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				if (!now.voti.containsKey(p.getUUID().toString()) && OGGI.putIfAbsent("voto/" + p.getUUID(), 1) == null) {
					chiede(p);
				}
			}
		}
		Fronte f = porta;
		sulla = null;
		if (f == null || now.fase < 2) {
			return;
		}
		boolean works = now.fase == 2 && hour >= 9 && hour < 13 && CityCalendar.weekday(day) < 6, home = now.fase == 3 && hour >= 17 && hour < 19.5;
		if (works) {
			sulla = InServizio.tiene(city, "accoglienza/0", f.ingresso().x(), f.ingresso().z(), Abito.MURATORE, Accessorio.SCATOLA_TRASLOCO);
			InServizio.tiene(city, "accoglienza/1", f.ingresso().x() + f.dx() * 2, f.ingresso().z() + f.dz() * 2, null, null);
		} else if (home) {
			sulla = InServizio.tiene(city, "accoglienza/casa", f.ingresso().x() + f.dx(), f.ingresso().z() + f.dz(), null, null);
		}
	}

	private static void chiede(ServerPlayer p) {
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int k = 0; k < 3; k++) {
			int choice = k;
			options.add(new Scelte.Opzione(t("scelta." + k), q -> {
				MinecraftServer server = q.level().getServer();
				Casa c = Stato.CASA.di(server);
				if (c.fase == 1) {
					Map<String, Integer> all = new HashMap<>(c.voti);
					all.put(q.getUUID().toString(), choice);
					Stato.CASA.salva(server, new Casa(1, c.dal, 0, 0, Map.copyOf(all)));
					q.sendSystemMessage(t("votato").withStyle(ChatFormatting.GREEN));
				}
			}));
		}
		Scelte.chiedi(p, t("titolo"), t("domanda"), options);
	}

	/** One box of the pile goes up. */
	private static boolean scatola(ServerPlayer p, ServerLevel city) {
		MinecraftServer server = city.getServer();
		Casa c = Stato.CASA.di(server);
		double hour = CityCalendar.hour(server.overworld().getOverworldClockTime());
		if (c.fase != 2) {
			return false;
		}
		if (hour < 9 || hour >= 13) {
			p.sendOverlayMessage(t("di_mattina").withStyle(ChatFormatting.GRAY));
			return true;
		}
		int today = OGGI.merge("scatole/" + p.getUUID(), 1, Integer::sum);
		if (today > AL_GIORNO) {
			p.sendOverlayMessage(t("domani").withStyle(ChatFormatting.GRAY));
			return true;
		}
		Stato.CASA.salva(server, new Casa(2, c.dal, c.che, c.scatole + 1, c.voti));
		city.playSound(null, p.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.PLAYERS, 0.8f, 0.8f);
		p.sendOverlayMessage(t("scatola." + c.scatole % 5, c.scatole + 1, SCATOLE).withStyle(ChatFormatting.GOLD));
		return true;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc == sulla && npc != null) {
			out.add(new DialogueOptions.Option("accoglienza", t(Stato.CASA.noto().fase == 2 ? "opzione.lavori" : "opzione.casa"), 62));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("accoglienza")) {
			return null;
		}
		Casa c = Stato.CASA.noto();
		String key = K + (c.fase == 2 ? "lavori" : "vive." + c.che + "." + giorno % 2);
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "casa"));
	}
}
