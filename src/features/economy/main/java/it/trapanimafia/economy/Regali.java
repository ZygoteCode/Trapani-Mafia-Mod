package it.trapanimafia.economy;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Presents (phase 22 [CO-32, CO-38]): flowers, a small bottle of perfume, a book, a puppet, taken to somebody. Not everybody likes the same things, and the second bunch of the week counts for less than
 * the first; one a day to the same person.
 */
public final class Regali implements DialogueOptions.Provider {
	/** What a present counts for, at the most. */
	static final Map<String, Integer> DONI = new LinkedHashMap<>();

	static {
		DONI.put("trapani_mafia:mazzo_fiori", 9);
		DONI.put("trapani_mafia:profumo", 11);
		DONI.put("trapani_mafia:ciondolo_corallo", 16);
		DONI.put("trapani_mafia:pupo", 8);
		DONI.put("trapani_mafia:torrone", 5);
		DONI.put("minecraft:book", 7);
		DONI.put("trapani_mafia:sapone_sale", 5);
		DONI.put("trapani_mafia:bambola_pezza", 6);
		DONI.put("trapani_mafia:trenino_legno", 6);
		DONI.put("trapani_mafia:gioco_oca", 6);
		DONI.put("trapani_mafia:strummula", 5);
		// what one has made or grown (phase 25 [IT-24]): it counts for more than it costs
		DONI.put("trapani_mafia:marmellata_arance", 6);
		DONI.put("trapani_mafia:marmellata_limoni", 6);
		DONI.put("trapani_mafia:fichi_secchi", 5);
		DONI.put("trapani_mafia:melanzane_sottolio", 6);
		DONI.put("trapani_mafia:strattu", 7);
		DONI.put("trapani_mafia:vino_bianco", 7);
		DONI.put("trapani_mafia:vino_rosso", 7);
		DONI.put("trapani_mafia:vino_liquoroso", 10);
	}

	static void register() {
		for (String name : List.of("mazzo_fiori", "profumo", "copia_chiavi")) {
			TrapaniItems.register(name, Item::new, new Item.Properties().stacksTo(name.equals("copia_chiavi") ? 1 : 16).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore")))));
		}
		DialogueOptions.register(new Regali());
	}

	/** What a present is worth to somebody: their taste is always the same, a feast makes everything dearer, one after the other they tire. Pure. */
	static int vale(int most, long person, String gift, boolean feast, int lately) {
		int taste = (int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(person ^ gift.hashCode() * 31L), 3L); // not much, well, just what they wanted
		return Math.max(1, (most * (taste + 2) / 4 + (feast ? 3 : 0)) / (1 + lately));
	}

	/** Whether it is just what somebody wanted. */
	static boolean adora(long person, String gift) {
		return Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(person ^ gift.hashCode() * 31L), 3L) == 2;
	}

	private static int slot(ServerPlayer p, String gift) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (BuiltInRegistries.ITEM.getKey(p.getInventory().getItem(i).getItem()).toString().equals(gift)) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		if (r.relation(p.getUUID()).memories.contains("regalo:" + day)) {
			return;
		}
		int n = 0;
		for (String gift : DONI.keySet()) {
			int at = slot(p, gift);
			if (at >= 0 && n++ < 3) {
				out.add(new DialogueOptions.Option("regalo:" + gift, Component.translatable("trapani_mafia.regalo.option", p.getInventory().getItem(at).getHoverName()), 60 + n));
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("regalo:")) {
			return null;
		}
		String gift = id.substring(7);
		long day = CityCalendar.day(npc.level().getOverworldClockTime()), who = r.id().getLeastSignificantBits();
		Resident.Relation rel = r.relation(p.getUUID());
		int at = DONI.containsKey(gift) ? slot(p, gift) : -1;
		if (at < 0 || rel.memories.contains("regalo:" + day)) {
			return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, "regalo_niente", Map.of()).orElse(null));
		}
		p.getInventory().getItem(at).shrink(1);
		int lately = 0;
		for (long d = day - 7; d < day; d++) {
			lately += rel.memories.contains("regalo:" + d) ? 1 : 0;
		}
		boolean feast = CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) || !CityCalendar.festa(day).isEmpty(), birthday = it.trapanimafia.residents.model.Eta.compie(r.id(), day);
		rel.remember("regalo:" + day);
		boolean toy = it.trapanimafia.economy.shop.Articoli.GIOCATTOLI.contains(gift) && r.identity().age() < 12;
		if (toy) { // the parents see it too (phase 22 [CO-34])
			for (java.util.UUID parent : r.family().parents()) {
				Resident of = ResidentsFeature.resident(parent);
				if (of != null) {
					of.relation(p.getUUID()).changeAffinity(3);
				}
			}
		}
		rel.changeAffinity(vale(DONI.get(gift), who, gift, feast || birthday, lately) * (toy ? 2 : 1) + (birthday ? 4 : 0)); // on a birthday it is the thought that counts, and the present too
		ResidentsFeature.markDirty();
		boolean loved = adora(who, gift);
		npc.gesture(loved ? Gesto.STRETTA_DI_MANO : Gesto.SALUTA);
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, lately > 1 ? "regalo_troppi" : loved ? "regalo_adora" : "regalo_grazie", Map.of()).orElse(null));
	}
}
