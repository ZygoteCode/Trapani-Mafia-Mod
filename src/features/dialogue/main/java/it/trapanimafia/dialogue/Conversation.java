package it.trapanimafia.dialogue;

import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions.Option;
import it.trapanimafia.dialogue.DialogueOptions.Reply;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Server-side conversation logic between a player and a citizen, NPC reactions and NPC-to-NPC chats.
 */
public final class Conversation {
	static final double MAX_DISTANCE_SQ = 8 * 8;

	private Conversation() {
	}

	// ------------------------------------------------------------------ player <-> citizen

	static boolean open(ServerPlayer player, CittadinoEntity npc, Resident r) {
		long clock = npc.level().getOverworldClockTime();
		long day = RoutinePlanner.day(clock);
		Resident.Relation rel = r.relation(player.getUUID());
		if (rel.lastMetDay != day) {
			rel.lastMetDay = day;
			rel.timesMet++;
			rel.changeAffinity(r.has(Trait.SOCIEVOLE) ? 2 : r.has(Trait.DIFFIDENTE) ? 0 : 1);
			ResidentsFeature.markDirty();
		}
		String topic = rel.affinity <= -25 ? "greeting_cold" : rel.knowsName && rel.affinity >= 20 ? "greeting_friend" : "greeting";
		npc.ascolta(player);
		Spoken line = say(npc, r, player, topic, null).orElse(new Spoken("Salutamu.", "Salve.", "Hello.", "comune"));
		send(player, npc, r, line);
		return true;
	}

	static void choose(ServerPlayer player, int entityId, String optionId) {
		Entity e = player.level().getEntity(entityId);
		if (!(e instanceof CittadinoEntity npc) || !npc.isAlive() || npc.distanceToSqr(player) > MAX_DISTANCE_SQ) {
			ServerPlayNetworking.send(player, new DialoguePayloads.Close(entityId));
			return;
		}
		Resident r = npc.resident();
		if (r == null) {
			ServerPlayNetworking.send(player, new DialoguePayloads.Close(entityId));
			return;
		}
		npc.ascolta(player);
		npc.getLookControl().setLookAt(player, 30f, 30f);
		// only options currently offered can be chosen (never trust the client)
		boolean offered = options(player, npc, r).stream().anyMatch(o -> o.id().equals(optionId));
		if (!offered) {
			send(player, npc, r, null);
			return;
		}
		for (DialogueOptions.Provider p : DialogueOptions.providers()) {
			Reply reply = p.handle(player, npc, r, optionId);
			if (reply != null) {
				if (reply.line() != null) {
					npc.say(reply.line().main(), reply.line().it(), reply.line().en(), 100);
				}
				if (reply.close()) {
					npc.ascolta(null);
					ServerPlayNetworking.send(player, new DialoguePayloads.Close(entityId));
				} else {
					send(player, npc, r, reply.line());
				}
				return;
			}
		}
	}

	static List<Option> options(ServerPlayer player, CittadinoEntity npc, Resident r) {
		List<Option> out = new ArrayList<>();
		DialogueOptions.Provider alone = null;
		for (DialogueOptions.Provider p : DialogueOptions.providers()) {
			if (p.alone(player, npc, r)) {
				alone = p;
			}
		}
		for (DialogueOptions.Provider p : DialogueOptions.providers()) {
			if (alone == null || p == alone) {
				p.collect(player, npc, r, out);
			}
		}
		out.sort(Comparator.comparingInt(Option::order));
		return out;
	}

	static void send(ServerPlayer player, CittadinoEntity npc, Resident r, Spoken line) {
		Resident.Relation rel = r.relation(player.getUUID());
		// the job and "stranger" in the language of this player (also on a dedicated server, which knows only English)
		String lang = it.trapanimafia.core.ModLang.code(player);
		String title = it.trapanimafia.core.ModLang.text(lang, it.trapanimafia.core.Ruolo.title(r.id(), r.profession().key()));
		List<DialoguePayloads.View.Opt> opts = new ArrayList<>();
		for (Option o : options(player, npc, r)) {
			opts.add(new DialoguePayloads.View.Opt(o.id(), o.label()));
		}
		String name = rel.knowsName ? r.displayName() : it.trapanimafia.core.ModLang.text(lang, "trapani_mafia.dialogue.stranger");
		Spoken l = line == null ? new Spoken("…", "…", "…", "comune") : line;
		ServerPlayNetworking.send(player, new DialoguePayloads.View(npc.getId(), name, title, npc.look(),
				rel.affinity, rel.knowsName, l.main(), l.it(), l.en(), opts));
	}

	/** Picks, renders and voices a line of a topic. */
	static Optional<Spoken> say(CittadinoEntity npc, Resident r, ServerPlayer player, String topic, Resident other) {
		return say(npc, r, player, topic, other, Map.of());
	}

	static Optional<Spoken> say(CittadinoEntity npc, Resident r, ServerPlayer player, String topic, Resident other,
								Map<String, String> extra) {
		long clock = npc.level().getOverworldClockTime();
		double hour = RoutinePlanner.hour(clock);
		Resident.Relation rel = player == null ? null : r.relationOrNull(player.getUUID());
		int affinity = rel == null ? 0 : rel.affinity;
		boolean known = rel != null && rel.knowsName;
		Activity activity = r.activity;
		Optional<DialogueLine> line = DialogueLibrary.get().pick(r.profession() == Profession.TURISTA ? traveller(topic) : topic, r, affinity, known, hour, activity, npc.getRandom());
		if (line.isEmpty()) {
			return Optional.empty();
		}
		Map<String, String> vars = new java.util.HashMap<>(Spoken.vars(r, player == null ? null : player.getGameProfile().name(), other));
		vars.putAll(extra);
		Spoken s = Spoken.of(line.get(), vars);
		npc.say(s.main(), s.it(), s.en(), 100);
		it.trapanimafia.residents.model.Gesto gesture = Mimica.of(topic);
		if (gesture != null) {
			npc.gesture(gesture);
		}
		return Optional.of(s);
	}

	/** Who is visiting does not talk as if the town were theirs: lines of their own, or else what travellers say. */
	private static String traveller(String topic) {
		String own = "turista_" + topic;
		return DialogueLibrary.get().topics().containsKey(own) ? own : "turista_smalltalk";
	}

	/** The features with something the town is talking about now: they add their topics and how much they are talked of. */
	private static final List<java.util.function.BiConsumer<Resident, Map<String, Integer>>> TALKING = new java.util.concurrent.CopyOnWriteArrayList<>();

	public static void talking(java.util.function.BiConsumer<Resident, Map<String, Integer>> more) {
		TALKING.add(more);
	}

	/** What a citizen has just talked of with a player, for who has something to do with it (phase 23 [CC-19]). */
	public interface Detto {
		void parla(ServerPlayer player, Resident who, String topic);
	}

	public static volatile Detto detto = (player, who, topic) -> {
	};

	/** Topic chosen for small talk, weighted by the speaker's life. */
	static String smalltalkTopic(Resident r, RandomSource random) {
		Map<String, Integer> w = new LinkedHashMap<>();
		w.put("weather", 3);
		w.put("food", 3);
		w.put("complaint", 2);
		w.put("family", r.identity().age() >= 25 ? 2 : 0);
		w.put("work", r.profession().works() ? 2 : 0);
		Profession p = r.profession();
		w.put("sea", p == Profession.PESCATORE || p == Profession.PORTUALE || p == Profession.SALINARO || p == Profession.PESCIVENDOLO ? 4 : 1);
		w.put("football", r.identity().female() ? 1 : 2);
		w.put("proverb", r.identity().age() >= 60 ? 3 : 1);
		w.put("youth", r.identity().age() < 30 ? 3 : 0);
		// the drivers who wait for the evening ferry at the bar of the port (phase 19 [UL-42])
		w.put("camionisti", p == Profession.AUTISTA && r.activity == Activity.BAR ? 8 : 0);
		// the steps, the ramps, the lift (phase 19 [UL-39]): the old and those who push a pram
		w.put("barriere", r.identity().age() >= 70 ? 2 : r.identity().age() >= 28 && r.identity().age() <= 42 ? 1 : 0);
		w.put("spiaggia", r.activity == Activity.MARE ? 12 : 0);
		w.put("job_" + p.name().toLowerCase(java.util.Locale.ROOT), 4);
		for (java.util.function.BiConsumer<Resident, Map<String, Integer>> more : TALKING) {
			more.accept(r, w);
		}
		List<String> keys = new ArrayList<>();
		int total = 0;
		for (Map.Entry<String, Integer> e : w.entrySet()) {
			if (e.getValue() > 0 && DialogueLibrary.get().topics().containsKey(e.getKey())) {
				keys.add(e.getKey());
				total += e.getValue();
			}
		}
		if (keys.isEmpty()) {
			return "smalltalk";
		}
		int roll = random.nextInt(total);
		for (String k : keys) {
			roll -= w.get(k);
			if (roll < 0) {
				return k;
			}
		}
		return keys.getLast();
	}

	// ------------------------------------------------------------------ reactions and ambient chat

	static void aggression(ServerPlayer player, CittadinoEntity npc, Resident r) {
		Resident.Relation rel = r.relation(player.getUUID());
		rel.changeAffinity(-15);
		rel.changeTrust(-10);
		rel.remember("aggressione:" + RoutinePlanner.day(npc.level().getOverworldClockTime()));
		ResidentsFeature.markDirty();
		say(npc, r, player, "react_hit", null);
	}

	static void ambient(CittadinoEntity a, Resident ra, CittadinoEntity b, Resident rb) {
		double hour = RoutinePlanner.hour(a.level().getOverworldClockTime());
		DialogueLibrary.get().pickExchange(ra, rb, hour, ra.activity, a.getRandom()).ifPresent(ex -> {
			if (say(a, ra, null, ex.a(), rb).isEmpty()) {
				return;
			}
			// who talks to somebody looks at them
			a.face(b, 110);
			b.face(a, 110);
			TrapaniScheduler.later(55, server -> {
				if (b.isAlive() && a.isAlive() && b.distanceToSqr(a) < 25) {
					say(b, rb, null, ex.b(), ra);
				}
			});
		});
	}
}
