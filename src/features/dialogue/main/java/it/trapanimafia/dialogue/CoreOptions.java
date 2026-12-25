package it.trapanimafia.dialogue;

import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/** Built-in conversation options: introduce yourself, the greeting of respect, name-day wishes, small talk, local news, goodbye. */
final class CoreOptions implements DialogueOptions.Provider {
	@Override
	public void collect(ServerPlayer player, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Resident.Relation rel = r.relation(player.getUUID());
		if (!rel.knowsName) {
			out.add(new DialogueOptions.Option("presentati", Component.translatable("trapani_mafia.dialogue.option.introduce"), 10));
		}
		// the old greeting of respect to an elder ("bless me"), rare today: see docs/studi/CULTURA_SICILIANA.md
		long today = RoutinePlanner.day(npc.level().getOverworldClockTime());
		boolean visiting = r.profession() == Profession.TURISTA;
		if (r.identity().age() >= 65 && !visiting && !rel.memories.contains("sabbinirica:" + today)) {
			out.add(new DialogueOptions.Option("sabbinirica", Component.translatable("trapani_mafia.dialogue.option.sabbinirica"), 5));
		}
		// the name day: wishes to someone the player knows by name
		if (!visiting && NameDayWishes.canWish(r, rel, today)) {
			out.add(new DialogueOptions.Option("auguri", Component.translatable("trapani_mafia.dialogue.option.name_day"), 4));
		}
		out.add(new DialogueOptions.Option("chiacchiera", Component.translatable("trapani_mafia.dialogue.option.smalltalk"), 20));
		if (!visiting) {
			out.add(new DialogueOptions.Option("notizie", Component.translatable("trapani_mafia.dialogue.option.news"), 30));
			for (Resident o : WhereIs.askable(player, r)) {
				out.add(new DialogueOptions.Option("unni:" + o.id(), Component.translatable("trapani_mafia.dialogue.option.where", o.identity().firstName()), 35));
			}
		}
		out.add(new DialogueOptions.Option("saluta", Component.translatable("trapani_mafia.dialogue.option.bye"), 1000));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer player, CittadinoEntity npc, Resident r, String id) {
		Resident.Relation rel = r.relation(player.getUUID());
		long day = RoutinePlanner.day(npc.level().getOverworldClockTime());
		if (id.startsWith("unni:")) {
			return DialogueOptions.Reply.of(WhereIs.answer(npc, r, player, ResidentsFeature.resident(UUID.fromString(id.substring(5)))));
		}
		switch (id) {
			case "presentati" -> {
				rel.knowsName = true;
				rel.changeAffinity(r.has(Trait.DIFFIDENTE) ? 1 : 3);
				rel.remember("presentati:" + day);
				ResidentsFeature.markDirty();
				it.trapanimafia.core.TrapaniEvents.RESIDENT_INTRODUCED.invoker().onIntroduced(player, r.id(), r.displayName(), it.trapanimafia.core.Ruolo.title(r.id(), r.profession().key()));
				return DialogueOptions.Reply.of(Conversation.say(npc, r, player, "introduce", null).orElse(null));
			}
			case "sabbinirica" -> {
				String memory = "sabbinirica:" + day;
				if (!rel.memories.contains(memory)) {
					rel.remember(memory);
					rel.changeAffinity(3);
					ResidentsFeature.markDirty();
				}
				return DialogueOptions.Reply.of(Conversation.say(npc, r, player, "sabbinirica", null).orElse(null));
			}
			case "auguri" -> {
				if (NameDayWishes.canWish(r, rel, day)) {
					NameDayWishes.wish(rel, day);
				}
				return DialogueOptions.Reply.of(Conversation.say(npc, r, player, "name_day", null).orElse(null));
			}
			case "chiacchiera" -> {
				it.trapanimafia.core.CityWeather.Wind wind = it.trapanimafia.core.CityWeather.of(day);
				String town = it.trapanimafia.core.TalkOfTheTown.topic(day);
				String topic = town != null && npc.getRandom().nextBoolean() ? town
						: it.trapanimafia.core.CityCalendar.quiet(day) && npc.getRandom().nextBoolean() ? "memoria"
						: it.trapanimafia.core.CityCalendar.holiday(day) && npc.getRandom().nextBoolean() ? "sant_alberto"
						: wind == it.trapanimafia.core.CityWeather.Wind.SCIROCCO && npc.getRandom().nextInt(10) < 4 ? "scirocco"
						: wind == it.trapanimafia.core.CityWeather.Wind.MAESTRALE && npc.getRandom().nextInt(10) < 3 ? "maestrale"
						: Conversation.smalltalkTopic(r, npc.getRandom());
				String memory = "chiacchiera:" + day;
				if (!rel.memories.contains(memory)) {
					rel.remember(memory);
					rel.changeAffinity(r.has(Trait.SOCIEVOLE) || r.has(Trait.PETTEGOLO) ? 2 : 1);
					ResidentsFeature.markDirty();
				}
				Conversation.detto.parla(player, r, topic);
				return DialogueOptions.Reply.of(Conversation.say(npc, r, player, topic, null).orElse(null));
			}
			case "notizie" -> {
				Resident other = null;
				List<UUID> friends = r.family().friends();
				if (!friends.isEmpty()) {
					other = ResidentsFeature.resident(friends.get(npc.getRandom().nextInt(friends.size())));
				}
				String topic = other != null && npc.getRandom().nextInt(10) < 6 ? "gossip" : "city_fact";
				return DialogueOptions.Reply.of(Conversation.say(npc, r, player, topic, other).orElse(null));
			}
			case "saluta" -> {
				return new DialogueOptions.Reply(Conversation.say(npc, r, player, "farewell", null).orElse(null), true);
			}
			default -> {
				return null;
			}
		}
	}
}
