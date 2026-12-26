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
		DONI.put("trapani_mafia:orecchini_corallo", 18);
		DONI.put("trapani_mafia:spilla_corallo", 17);
		DONI.put("trapani_mafia:specchietto_corallo", 20);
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

	/** Something else one may take to somebody (phase 29 [AR-26]: what one has cooked, or brought home). */
	public static void anche(String thing, int worth) {
		DONI.put(thing, worth);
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

	/** Something with one's own name behind it counts double; with somebody else's, next to nothing. Pure. */
	static int suMisura(int worth, int whose) {
		return whose > 0 ? worth * 2 : whose < 0 ? Math.max(1, worth / 4) : worth;
	}

	/** Whether it is just what somebody wanted. */
	static boolean adora(long person, String gift) {
		return Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(person ^ gift.hashCode() * 31L), 3L) == 2;
	}

	/** Whom something was made for, written behind it (phase 25 [IT-45]): 1 this one, -1 somebody else, 0 nobody. */
	private static int per(net.minecraft.world.item.ItemStack s, Resident r) {
		String whose = s.getOrDefault(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getStringOr("per", "");
		return whose.isEmpty() ? 0 : whose.equals(r.id().toString()) ? 1 : -1;
	}

	/** Where a present is in the pockets: the one made for them before the others, and one made for somebody else last. */
	private static int slot(ServerPlayer p, String gift, Resident r) {
		int best = -1, how = -2;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			net.minecraft.world.item.ItemStack s = p.getInventory().getItem(i);
			if (BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(gift) && per(s, r) > how) {
				best = i;
				how = per(s, r);
			}
		}
		return best;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		if (r.relation(p.getUUID()).memories.contains("regalo:" + day)) {
			return;
		}
		int n = 0;
		for (String gift : DONI.keySet()) {
			int at = slot(p, gift, r);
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
		int at = DONI.containsKey(gift) ? slot(p, gift, r) : -1;
		if (at < 0 || rel.memories.contains("regalo:" + day)) {
			return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, "regalo_niente", Map.of()).orElse(null));
		}
		int made = per(p.getInventory().getItem(at), r);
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
		rel.changeAffinity(suMisura(vale(DONI.get(gift), who, gift, feast || birthday, lately) * (toy ? 2 : 1), made) + (birthday ? 4 : 0)); // on a birthday it is the thought that counts, and the present too
		ResidentsFeature.markDirty();
		boolean loved = made > 0 || made == 0 && adora(who, gift);
		npc.gesture(loved ? Gesto.STRETTA_DI_MANO : Gesto.SALUTA);
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, made > 0 ? "regalo_su_misura" : made < 0 ? "regalo_altrui" : lately > 1 ? "regalo_troppi" : loved ? "regalo_adora" : "regalo_grazie", Map.of()).orElse(null));
	}
}
