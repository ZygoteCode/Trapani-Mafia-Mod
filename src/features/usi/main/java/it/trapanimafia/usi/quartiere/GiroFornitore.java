package it.trapanimafia.usi.quartiere;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.bottega.Serrande;
import it.trapanimafia.realestate.bottega.Serrande.Chi;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The goods at dawn (phase 22 [CO-52]): by the port, from half past four, Peppe loads the crates for the shops of the old town and always lacks two arms. Who gives them to him gets four shops, one
 * after the other, on foot or with whatever they have; at each one crouches before the shutter and the crate is down. All before eight, and there is something more; and in those shops, for that day,
 * things cost less to who brought them. Server thread, but for the search of the shops.
 */
public final class GiroFornitore implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.ingrosso.";
	static final double DALLE = 4.5, ALLE = 8;
	static final int TAPPE = 4;
	static final long CASSA = 350, PRESTO = 600;
	private static final String VIA = "Via Ammiraglio Staiti";
	private static volatile int[] dove;
	private static volatile List<Fronte> botteghe;
	private static volatile boolean chiesti;
	private static CittadinoEntity peppe;
	private static final Oggi FATTO = new Oggi("giro_fornitore");

	private static final class Giro {
		final List<Fronte> tappe;
		int n;
		boolean giu;

		Giro(List<Fronte> stops) {
			tappe = stops;
		}
	}

	private static final Map<UUID, Giro> GIRI = new HashMap<>();

	private GiroFornitore() {
	}

	public static void register() {
		DialogueOptions.register(new GiroFornitore());
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			GIRI.clear();
			peppe = null;
		});
		SetUps.register(day -> {
			int[] at = dove();
			return at == null || CityCalendar.weekday(day) == 6 ? List.of() : List.of(new SetUps.SetUp("ingrosso/casse", at[0], at[1], DALLE - 0.3, ALLE, () -> new Pieces().add("pallet", at[0], at[2] + 1, at[1], 0)
					.add("cassetta_frutta_arance", at[0], at[2] + 2, at[1], 0).add("cassetta_frutta_pomodori", at[0] + 1, at[2] + 1, at[1], 1).add("pila_scatoloni", at[0] + 2, at[2] + 1, at[1], 2).blocks()));
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 10 == 4) {
				passa(level);
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** Where the crates are: a level bit of pavement by the port, looked for once. */
	private static int[] dove() {
		CityRepository.Loaded city = CityRepository.get();
		if (dove == null && city != null && !chiesti) {
			chiesti = true;
			Util.backgroundExecutor().execute(() -> {
				try {
					int[] at = city.streetMidpointNear(VIA, -200, 430, 600);
					botteghe = fermate(city);
					if (at != null) {
						for (int[] free : liberi(city, at[0], at[1])) {
							dove = free;
							break;
						}
					}
				} catch (RuntimeException e) {
					TrapaniMafiaMod.LOGGER.warn("Ingrosso", e);
				}
			});
		}
		return dove;
	}

	/** Where three crates stand one beside the other: {x, z, the level of the ground}. */
	static List<int[]> liberi(CityRepository.Loaded city, int x, int z) {
		List<int[]> out = new ArrayList<>();
		for (int r = 0; r <= 40 && out.isEmpty(); r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz : new int[] {-r, r}) {
					int y = OpenGround.level(city.data(), city.index(), x + dx, z + dz, x + dx + 2, z + dz + 1, OpenGround.Where.PEOPLE);
					if (y != Integer.MIN_VALUE) {
						out.add(new int[] {x + dx, z + dz, y});
					}
				}
			}
		}
		return out;
	}

	/** The shops of the old town that sell what comes at dawn. Any thread. */
	static List<Fronte> fermate(CityRepository.Loaded city) {
		List<Fronte> out = new ArrayList<>();
		for (int x = -640; x < 256; x += 128) {
			for (int z = 0; z < 512; z += 128) {
				for (Fronte f : Serrande.vetrine(city, x, z, 128)) {
					if (!f.saracinesche().isEmpty()) {
						out.add(f);
					}
				}
			}
		}
		return List.copyOf(out);
	}

	private static boolean mangia(PoiKind k) {
		return k == PoiKind.CONVENIENCE || k == PoiKind.GREENGROCER || k == PoiKind.BAR || k == PoiKind.BAKERY || k == PoiKind.PASTRY;
	}

	/** The four shops of a round: different ones each day, one after the other by the nearest. Pure. */
	static List<Fronte> giro(List<Fronte> all, long day, long who, int fromX, int fromZ) {
		List<Fronte> left = new ArrayList<>(all.stream().filter(f -> {
			Chi c = Serrande.chi(f, day);
			return c != null && c.contratto() == null && mangia(c.mestiere());
		}).sorted(Comparator.comparingLong(f -> it.trapanimafia.world.gen.CityHash.mix(f.seme() ^ day * 31 ^ who))).limit(TAPPE).toList());
		List<Fronte> out = new ArrayList<>();
		int x = fromX, z = fromZ;
		while (!left.isEmpty()) {
			int fx = x, fz = z;
			Fronte next = left.stream().min(Comparator.comparingDouble(f -> Math.hypot(f.davanti()[0] - fx, f.davanti()[1] - fz))).orElseThrow();
			left.remove(next);
			out.add(next);
			x = next.davanti()[0];
			z = next.davanti()[1];
		}
		return out;
	}

	private static void passa(ServerLevel city) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		int[] at = dove();
		if (at == null) {
			return;
		}
		boolean there = hour >= DALLE && hour < ALLE && CityCalendar.weekday(day) != 6;
		if (there && city.getGameTime() % 40 == 4) {
			peppe = InServizio.tiene(city, "ingrosso", at[0] + 1, at[1] + 1, Abito.FRUTTIVENDOLO, null);
			if (peppe != null && city.getGameTime() % 200 == 4) {
				peppe.gesture(city.getGameTime() % 400 == 4 ? Gesto.INDICA : Gesto.BRACCIA_CONSERTE);
			}
		} else if (!there) {
			peppe = null;
		}
		for (UUID id : List.copyOf(GIRI.keySet())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
			Giro g = GIRI.get(id);
			if (p == null) {
				continue;
			}
			if (hour >= ALLE + 1.5) {
				GIRI.remove(id);
				p.sendSystemMessage(t("tardi", g.n, TAPPE).copy().withStyle(ChatFormatting.GOLD));
				continue;
			}
			int[] shop = g.tappe.get(g.n).davanti();
			boolean down = p.isShiftKeyDown();
			if (down && !g.giu && p.level() == city && Math.hypot(p.getX() - shop[0] - 0.5, p.getZ() - shop[1] - 0.5) < 3.5) {
				consegna(p, g, day, hour);
			}
			g.giu = down;
		}
	}

	private static void consegna(ServerPlayer p, Giro g, long day, double hour) {
		Fronte f = g.tappe.get(g.n++);
		EconomyService.earn(p, CASSA, false, "trapani_mafia.ledger.ingrosso", f.via());
		p.level().playSound(null, p.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.PLAYERS, 0.8f, 0.9f);
		Banco.RIFORNITI.put(p.getUUID() + "/" + Serrande.numero(f.id()), day);
		if (g.n < g.tappe.size()) {
			p.sendSystemMessage(t("consegnata", g.n, g.tappe.size(), Money.format(CASSA)).copy().withStyle(ChatFormatting.GREEN));
			avanti(p, g);
			return;
		}
		GIRI.remove(p.getUUID());
		boolean early = hour < ALLE;
		if (early) {
			EconomyService.earn(p, PRESTO, false, "trapani_mafia.ledger.ingrosso", "Peppe");
		}
		p.sendSystemMessage(t(early ? "finito_presto" : "finito", Money.format(PRESTO)).copy().withStyle(ChatFormatting.GREEN));
	}

	private static void avanti(ServerPlayer p, Giro g) {
		Fronte f = g.tappe.get(g.n);
		Pagine.portami(p, Component.literal(f.via()), f.davanti()[0], f.davanti()[1]);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc == peppe) {
			out.add(new DialogueOptions.Option("ingrosso_giro", t("opzione"), 75));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (npc != peppe || !id.equals("ingrosso_giro")) {
			return null;
		}
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		String key;
		List<Fronte> shops = botteghe == null ? List.of() : giro(botteghe, day, p.getUUID().getLeastSignificantBits(), p.getBlockX(), p.getBlockZ());
		if (GIRI.containsKey(p.getUUID())) {
			key = "gia_in_giro";
		} else if (FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day || shops.size() < TAPPE) {
			key = "domani";
		} else {
			FATTO.put(p.getUUID(), day);
			Giro g = new Giro(shops);
			GIRI.put(p.getUUID(), g);
			key = "vai";
			avanti(p, g);
			p.sendSystemMessage(t("come", TAPPE, Money.format(CASSA), Money.format(PRESTO)).copy().withStyle(ChatFormatting.GRAY));
		}
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, K + key), ModLang.text(ModLang.ITALIAN, K + key), ModLang.text(ModLang.ENGLISH, K + key), "bottega"));
	}
}
