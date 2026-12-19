package it.trapanimafia.events;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The word given (phase 16 [NC-28, NC-29]): a neighbour who likes the player may accept a hand with the shopping — a kilo of semola, the salt of the
 * pans, ground coffee — to bring home by tomorrow. Who keeps their word is paid back for the shopping and trusted more; who does not is remembered for
 * that too. One favour at a time, a neighbour once a day.
 */
final class Favori implements DialogueOptions.Provider {
	static final String TEMPLATE = "favore";
	static final int AFFINITY = 25, KEPT = 6, BROKEN = 8;
	static final long REPAY = 400;
	static final List<String> THINGS = List.of("semola", "sale_trapani", "caffe_macinato", "pomodori", "basilico", "ricotta", "busiate", "mandorle");

	private static final Map<UUID, Long> ASKED = new HashMap<>();

	static void register() {
		DialogueOptions.register(new Favori());
	}

	/** What a neighbour needs on a day: always the same thing that day. */
	static String thing(UUID resident, long day) {
		return THINGS.get((int) Math.floorMod(CityHash.mix(resident.getLeastSignificantBits() ^ day * 0x7A0B1L), (long) THINGS.size()));
	}

	private static Item item(String thing) {
		return BuiltInRegistries.ITEM.getValue(TrapaniIds.id(thing));
	}

	private static ItemStack carried(ServerPlayer p, Item item) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(item)) {
				return s;
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Mission m = MissionsFeature.find(p, TEMPLATE);
		if (m != null) {
			if (m.giverResident().equals(r.id().toString()) && !carried(p, item(m.args().getLast())).isEmpty()) {
				out.add(new DialogueOptions.Option("favore_consegna", Component.translatable("trapani_mafia.favore.ecco",
						Component.translatable("trapani_mafia.favore.cosa." + m.args().getLast())), 4));
			}
			return;
		}
		long day = MissionsFeature.day(p);
		if (r.relation(p.getUUID()).affinity < AFFINITY || FactionsFeature.profile(p).family().contains(r.id()) || ASKED.getOrDefault(r.id(), Long.MIN_VALUE) == day
				|| r.home() == null || r.identity().age() < 16) {
			return;
		}
		out.add(new DialogueOptions.Option("favore_chiedi", Component.translatable("trapani_mafia.favore.offri"), 55));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		switch (id) {
			case "favore_chiedi" -> {
				long day = MissionsFeature.day(p);
				String thing = thing(r.id(), day);
				ASKED.put(r.id(), day);
				MissionsFeature.add(p, new Mission(MissionsFeature.newId(p), TEMPLATE,
						List.of("trapani_mafia.favore.cosa." + thing, r.displayName(), r.home().street() + " " + r.home().number(), thing),
						0, r.home().doorX(), r.home().doorZ(), r.id().toString(), r.id().toString(), 0, day + 1, ""));
				p.sendSystemMessage(Component.translatable("trapani_mafia.favore.parola", Component.translatable("trapani_mafia.favore.cosa." + thing), r.displayName())
						.withStyle(ChatFormatting.GOLD));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "favore_chiesto", null).orElse(null));
			}
			case "favore_consegna" -> {
				Mission m = MissionsFeature.find(p, TEMPLATE);
				if (m == null) {
					return null;
				}
				ItemStack s = carried(p, item(m.args().getLast()));
				if (s.isEmpty()) {
					return null;
				}
				s.shrink(1);
				MissionsFeature.finish(p, m, "ok", false);
				EconomyService.earn(p, REPAY, false, "trapani_mafia.ledger.favore", r.displayName());
				Resident.Relation rel = r.relation(p.getUUID());
				rel.changeAffinity(KEPT);
				rel.changeTrust(KEPT);
				rel.remember("parola_mantenuta");
				ResidentsFeature.markDirty();
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "favore_grazie", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}
}
