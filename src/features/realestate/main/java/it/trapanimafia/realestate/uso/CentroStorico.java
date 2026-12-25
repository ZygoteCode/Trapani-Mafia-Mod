package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The old town and the homes for holidays (phase 21 [CI-33]): beside one door in nine there is the little safe with the keys, and who still lives there has something to say about it, more in August
 * than in November. Who listens may sign: with enough names the Comune writes a rule, and for some years there are fewer. Nobody is the villain of it: some rent because they have to.
 */
public final class CentroStorico implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.centro_storico.";
	/** Where it is, who has a safe, when it weighs: without a server. */
	public static final class Quartiere {
		private Quartiere() {
		}

		/** Whether a place is in the old town, west of the street that closes it. */
		public static boolean centro(double x, double z) {
			return x < 160 && x > -1_900 && z > -500 && z < 700;
		}

		/** Whether a front has the little safe beside its door: one in nine, one in sixteen while the rule holds. Pure. */
		public static boolean cassetta(long seed, boolean rule) {
			return Math.floorMod(CityHash.mix(seed * 0x2545F4914F6CDD1DL + 33), 144L) < (rule ? 9 : 16);
		}

		/** How much who lives there feels it in a month: 0 little, 1 so and so, 2 in the summer, when they cannot sleep. */
		public static int pressione(int month) {
			return month >= 6 && month <= 9 ? 2 : month == 4 || month == 5 || month == 10 || month == 12 ? 1 : 0;
		}

		/** The homes of a square that might have one: no shop, a free stretch of wall beside the door. Any thread. */
		public static List<Fronte> fronti(CityRepository.Loaded city, int x0, int z0, int side) {
			return Facciate.del(city, (x, z) -> centro(x, z) ? "trapani" : null, x0, z0, side).stream().filter(f -> f.luogo() == null && !f.bottega() && !f.vicine(1).isEmpty() && cassetta(f.seme(), false)).toList();
		}
	}

	/** How many signatures it takes, and for how many days the rule holds. */
	public static final int FIRME = 3, VALE = 3 * CityCalendar.CYCLE;
	/** The signatures by who has given them, with the day; under {@code regola} the day the rule was written. */
	private static final DelMondo<Map<String, Long>> CARTE = new DelMondo<>("centro_storico", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	private static final String REGOLA = "regola";
	private static final Map<Long, List<Fronte>> TROVATI = new ConcurrentHashMap<>();
	private static final Set<Long> CHIESTI = ConcurrentHashMap.newKeySet();

	private CentroStorico() {
	}

	public static void register() {
		DialogueOptions.register(new CentroStorico());
		SetUps.register((SetUps.Around) CentroStorico::intorno);
		Tocco.on((p, city, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(K + "cassetta." + Math.floorMod(CityHash.mix(pos.asLong() ^ city.getGameTime() / 200), 4L)).withStyle(ChatFormatting.GRAY));
			city.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.6f, 1.6f);
			return true;
		}, "cassetta_chiavi");
	}

	private static boolean regola(long day) {
		Long since = CARTE.noto().get(REGOLA);
		return since != null && day - since < VALE;
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		if (!Quartiere.centro(x0 + side / 2.0, z0 + side / 2.0)) {
			return List.of();
		}
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		long square = (long) x0 << 32 ^ z0 & 0xFFFFFFFFL;
		List<Fronte> fronts = TROVATI.get(square);
		if (fronts == null) {
			if (CHIESTI.add(square)) {
				Util.backgroundExecutor().execute(() -> {
					List<Fronte> found = List.of();
					try {
						found = Quartiere.fronti(city, x0, z0, side);
					} catch (RuntimeException e) {
						TrapaniMafiaMod.LOGGER.warn("Centro storico: {} {}", x0, z0, e);
					}
					TROVATI.put(square, found);
				});
			}
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fronte f : fronts) {
			if (Quartiere.cassetta(f.seme(), regola(day))) {
				out.add(f.allestisce("centro/chiavi/" + f.id(), 1, (at, y) -> new Pieces().add("cassetta_chiavi", at.x(), y + 1, at.z(), f.verso())));
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ who still lives there

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.home() == null || r.identity().age() < 20 || !Quartiere.centro(r.home().doorX(), r.home().doorZ()) || r.identity().index() % 3 != 0) {
			return;
		}
		out.add(new DialogueOptions.Option("centro_vivere", Component.translatable(K + "opzione.vivere"), 31));
		MinecraftServer server = p.level().getServer();
		Long signed = CARTE.di(server).get(p.getUUID().toString());
		if (!regola(giorno(server)) && (signed == null || giorno(server) - signed >= CityCalendar.CYCLE)) {
			out.add(new DialogueOptions.Option("centro_firma", Component.translatable(K + "opzione.firma"), 30));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("centro_vivere") && !id.equals("centro_firma")) {
			return null;
		}
		MinecraftServer server = p.level().getServer();
		long day = giorno(server);
		String what;
		if (id.equals("centro_vivere")) {
			what = regola(day) ? "dopo." + r.identity().index() / 3 % 2 : "vivere." + Quartiere.pressione(Tempo.mese(day)) + "." + r.identity().index() / 3 % 3;
		} else {
			firma(p, server, day);
			what = "firmato." + r.identity().index() / 3 % 2;
		}
		String key = K + what;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "casa"));
	}

	private static void firma(ServerPlayer p, MinecraftServer server, long day) {
		Map<String, Long> all = new HashMap<>(CARTE.di(server));
		all.put(p.getUUID().toString(), day);
		// the player's name opens the way: the others sign in the days that follow, faster where more people have already
		long names = all.entrySet().stream().filter(e -> !e.getKey().equals(REGOLA) && day - e.getValue() < 2L * CityCalendar.CYCLE).count();
		if (names >= FIRME || Math.floorMod(CityHash.mix(day * 31 + names), 3L) == 0) {
			all.put(REGOLA, day);
			PhoneService.notify(p, Component.translatable(K + "comune"), "comune", Component.translatable(K + "sms.regola"));
		} else {
			PhoneService.notify(p, Component.translatable(K + "comitato"), "comitato", Component.translatable(K + "sms.firma"));
		}
		CARTE.salva(server, Map.copyOf(all));
	}
}
