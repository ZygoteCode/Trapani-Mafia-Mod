package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.DialogueOptions.Option;
import it.trapanimafia.dialogue.DialogueOptions.Reply;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Visitors;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.guide.Atlante;
import it.trapanimafia.world.guide.Portami;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Showing the town to who is here for a day: one offers to guide a party of visitors, they say where they would like to go and walk behind; before the monument they
 * ask something about it, and whoever knows Trapani knows the answer (it is in the Guide of the phone). They pay for the walk, and better for the answer.
 */
public final class Cicerone implements DialogueOptions.Provider {
	/** The sights they ask for, each with a question and three answers in the lang files, the first one right: trapani_mafia.cicerone.<id>.q, .0, .1, .2. */
	static final List<String> SIGHTS = List.of("torre_di_ligny", "cattedrale", "purgatorio", "collegio", "torre_orologio", "palazzo_senatorio", "mercato_pesce", "fontana_saturno", "villa_margherita",
			"via_garibaldi", "casina_palme", "sant_agostino", "giudecca", "fontana_tritone");
	/** How near the sight is near enough, how far from each other they lose themselves, in blocks; for how long they wait, in ticks. */
	private static final double THERE = 22, LOST = 56;
	private static final int PATIENCE = 400, EVERY = 20;
	private static final long WALK = 1_000, EACH = 300, KNOWS = 800;

	/** A party behind a player: who speaks, the others, where they go, whether they are there and have asked; since when they do not see the guide. */
	private static final class Walk {
		final UUID speaker;
		final List<UUID> party;
		final String sight;
		final int x, z;
		boolean asked;
		long lostAt = -1;

		Walk(UUID speaker, List<UUID> party, String sight, int x, int z) {
			this.speaker = speaker;
			this.party = party;
			this.sight = sight;
			this.x = x;
			this.z = z;
		}
	}

	private static final Map<UUID, Walk> WALKS = new HashMap<>();
	/** The parties that have had their walk today. */
	private static final it.trapanimafia.core.Oggi SERVED = new it.trapanimafia.core.Oggi("cicerone");
	private static long day = Long.MIN_VALUE;

	private Cicerone() {
	}

	static void register() {
		DialogueOptions.register(new Cicerone());
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % EVERY == 11) {
				tick(level);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> WALKS.remove(handler.player.getUUID()));
	}

	static void clear() {
		WALKS.clear();
	}

	/** Where a player is taking somebody, or null (for the autotest). */
	public static String sight(UUID player) {
		Walk w = WALKS.get(player);
		return w == null ? null : w.sight;
	}

	private static boolean visitor(Resident r) {
		return r.profession() == Profession.TURISTA && r.identity().age() >= 18 && Visitors.kind(r.id()) != null;
	}

	/** The sights from the nearest on, not the one they are standing before. */
	static List<String> near(double x, double z) {
		List<String> out = new ArrayList<>(SIGHTS);
		out.removeIf(s -> Atlante.get(s) == null || Math.hypot(Atlante.get(s).x() - x, Atlante.get(s).z() - z) < 70);
		out.sort(Comparator.comparingDouble(s -> Math.hypot(Atlante.get(s).x() - x, Atlante.get(s).z() - z)));
		return out;
	}

	/** What a party pays: the walk, so much a head, and more when the answer was right. */
	static long pay(int heads, boolean right) {
		return WALK + EACH * heads + (right ? KNOWS : 0);
	}

	/** The order the three answers are shown in, the same until they are given: which of them is at each place. */
	static int[] order(UUID speaker, String sight) {
		int k = Math.floorMod(speaker.hashCode() * 31 + sight.hashCode(), 6);
		return new int[][] {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}}[k];
	}

	private static Spoken spoken(String key, Object... args) {
		String it = ModLang.text(ModLang.ITALIAN, key, args);
		return new Spoken(it, it, ModLang.text(ModLang.ENGLISH, key, args), "comune"); // who is not from here speaks Italian as well as they can
	}

	private static String name(String sight, String language) {
		return Atlante.get(sight).name(language);
	}

	// ------------------------------------------------------------------ what one says

	@Override
	public boolean alone(ServerPlayer player, CittadinoEntity npc, Resident r) {
		Walk w = WALKS.get(player.getUUID());
		return w != null && w.asked && w.speaker.equals(r.id());
	}

	@Override
	public void collect(ServerPlayer player, CittadinoEntity npc, Resident r, List<Option> out) {
		Walk w = WALKS.get(player.getUUID());
		if (w != null && w.speaker.equals(r.id())) {
			if (w.asked) {
				String language = ModLang.code(player);
				int[] order = order(w.speaker, w.sight);
				for (int k = 0; k < 3; k++) {
					out.add(new Option("cicerone_risposta:" + order[k], Component.literal(ModLang.text(language, "trapani_mafia.cicerone." + w.sight + "." + order[k])), k));
				}
			} else {
				out.add(new Option("cicerone_basta", Component.translatable("trapani_mafia.cicerone.option.enough"), 3));
			}
			return;
		}
		double hour = CityCalendar.hour(npc.level().getOverworldClockTime());
		if (w == null && visitor(r) && hour >= 8.8 && hour < 16.2 && npc.following() == null && npc.place() == null && r.activity == Activity.PASSEGGIATA && SERVED.getOrDefault(r.home().household(), -1) != CityCalendar.day(npc.level().getOverworldClockTime())) {
			out.add(new Option("cicerone", Component.translatable("trapani_mafia.cicerone.option"), 2));
		}
	}

	@Override
	public Reply handle(ServerPlayer player, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("cicerone")) {
			return null;
		}
		Walk w = WALKS.get(player.getUUID());
		if (id.equals("cicerone")) {
			return w != null || !visitor(r) ? Reply.of(null) : new Reply(start(player, npc, r), true);
		}
		if (w == null || !w.speaker.equals(r.id())) {
			return new Reply(null, true);
		}
		if (id.equals("cicerone_basta")) {
			end(player, (ServerLevel) npc.level());
			return new Reply(spoken("trapani_mafia.cicerone.enough"), true);
		}
		return new Reply(answer(player, npc, r, w, id.endsWith(":0")), true);
	}

	private static Spoken start(ServerPlayer player, CittadinoEntity npc, Resident r) {
		List<String> near = near(npc.getX(), npc.getZ());
		// one of the nearest four: not always the same walk
		String sight = near.get(player.getRandom().nextInt(Math.min(4, near.size())));
		int x = Atlante.get(sight).x(), z = Atlante.get(sight).z();
		List<UUID> party = new ArrayList<>();
		for (CittadinoEntity e : ResidentsFeature.director().activeEntities()) {
			Resident o = e.resident();
			if (o != null && o != r && o.home().household() == r.home().household() && e.distanceToSqr(npc) < 24 * 24) {
				party.add(o.id());
			}
		}
		SERVED.put(r.home().household(), CityCalendar.day(npc.level().getOverworldClockTime()));
		Walk w = new Walk(r.id(), party, sight, x, z);
		WALKS.put(player.getUUID(), w);
		behind(player, (ServerLevel) npc.level(), w);
		Component where = Component.literal(name(sight, ModLang.code(player)));
		Portami.send(player, where, x, z, 0x2F86AE);
		player.sendSystemMessage(Component.translatable("trapani_mafia.cicerone.go", where).withStyle(ChatFormatting.AQUA));
		String it = ModLang.text(ModLang.ITALIAN, "trapani_mafia.cicerone.start", name(sight, ModLang.ITALIAN));
		return new Spoken(it, it, ModLang.text(ModLang.ENGLISH, "trapani_mafia.cicerone.start", name(sight, ModLang.ENGLISH)), "comune");
	}

	private static Spoken answer(ServerPlayer player, CittadinoEntity npc, Resident r, Walk w, boolean right) {
		int heads = 1 + w.party.size();
		long cents = pay(heads, right);
		EconomyService.earn(player, cents, false, "trapani_mafia.cicerone.wage", r.fullName());
		r.relation(player.getUUID()).changeAffinity(right ? 12 : 4);
		player.sendSystemMessage(Component.translatable(right ? "trapani_mafia.cicerone.right" : "trapani_mafia.cicerone.wrong", Component.literal(ModLang.text(ModLang.code(player), "trapani_mafia.cicerone." + w.sight + ".0")),
				String.format(java.util.Locale.ROOT, "%.2f", cents / 100.0)).withStyle(right ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		end(player, (ServerLevel) npc.level());
		return spoken(right ? "trapani_mafia.cicerone.thanks" : "trapani_mafia.cicerone.hm");
	}

	// ------------------------------------------------------------------ the walk

	private static List<CittadinoEntity> bodies(Walk w) {
		List<CittadinoEntity> out = new ArrayList<>();
		CittadinoEntity speaker = ResidentsFeature.director().entityOf(w.speaker);
		if (speaker != null) {
			out.add(speaker);
		}
		for (UUID id : w.party) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			if (e != null) {
				out.add(e);
			}
		}
		return out;
	}

	private static void behind(ServerPlayer player, ServerLevel level, Walk w) {
		for (CittadinoEntity e : bodies(w)) {
			e.follow(player, 1.05, 600);
		}
	}

	private static void end(ServerPlayer player, ServerLevel level) {
		Walk w = WALKS.remove(player.getUUID());
		if (w != null) {
			for (CittadinoEntity e : bodies(w)) {
				e.stopFollowing();
				e.pinnedUntil = level.getGameTime() + 100;
			}
		}
	}

	private static void tick(ServerLevel level) {
		long today = CityCalendar.day(level.getOverworldClockTime());
		if (today != day) {
			day = today;
		}
		for (ServerPlayer p : level.players()) {
			Walk w = WALKS.get(p.getUUID());
			if (w == null || ResidentsFeature.director() == null) {
				continue;
			}
			CittadinoEntity speaker = ResidentsFeature.director().entityOf(w.speaker);
			boolean lost = speaker == null || speaker.distanceToSqr(p) > LOST * LOST;
			if (lost) {
				w.lostAt = w.lostAt < 0 ? level.getGameTime() : w.lostAt;
				if (level.getGameTime() - w.lostAt > PATIENCE) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.cicerone.lost").withStyle(ChatFormatting.YELLOW));
					end(p, level);
				}
				continue;
			}
			w.lostAt = -1;
			if (!w.asked && Math.hypot(speaker.getX() - w.x, speaker.getZ() - w.z) < THERE) {
				w.asked = true;
				String key = "trapani_mafia.cicerone." + w.sight + ".q";
				Spoken q = spoken(key);
				speaker.say(q.main(), q.it(), q.en(), 200);
				p.sendSystemMessage(Component.translatable("trapani_mafia.cicerone.there", speaker.resident().fullName(), Component.translatable(key)).withStyle(ChatFormatting.AQUA));
			}
			if (w.asked) {
				for (CittadinoEntity e : bodies(w)) {
					e.stopFollowing();
					e.pinnedUntil = level.getGameTime() + 400;
				}
			} else {
				behind(p, level, w);
			}
		}
	}
}
