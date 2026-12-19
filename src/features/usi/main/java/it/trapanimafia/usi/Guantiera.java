package it.trapanimafia.usi;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.NameDayWishes;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * The wrapped tray of sweets one brings when one is expected somewhere (I-13): "one knocks with the feet", hands busy (docs/studi/CULTURA_SICILIANA.md, 5). Whoever has one in the bag can give it to
 * anybody they talk to: once a day to the same person, dearer on a Sunday, on a feast, on the day of their name. Who has company in the house puts the coffee on.
 */
final class Guantiera implements DialogueOptions.Provider {
	private static final String OPTION = "guantiera";

	/** What a tray is worth to somebody: {@code feast} a Sunday or a holiday, {@code name} the day of their name. */
	static int worth(boolean feast, boolean name, boolean wary) {
		return (wary ? 6 : 10) + (feast ? 5 : 0) + (name ? 5 : 0);
	}

	static String topic(boolean feast, boolean name, boolean wary) {
		return name ? "guantiera_onomastico" : feast ? "guantiera_domenica" : wary ? "guantiera_diffidente" : "guantiera_dono";
	}

	private static Item tray() {
		return ArrediInterni.all().get("guantiera").asItem();
	}

	private static int slot(ServerPlayer p) {
		Inventory bag = p.getInventory();
		for (int i = 0; i < bag.getContainerSize(); i++) {
			if (bag.getItem(i).is(tray())) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = RoutinePlanner.day(npc.level().getOverworldClockTime());
		if (r.profession() != Profession.TURISTA && slot(p) >= 0 && !r.relation(p.getUUID()).memories.contains(OPTION + ":" + day)) {
			out.add(new DialogueOptions.Option(OPTION, Component.translatable("trapani_mafia.usi.guantiera.option"), 3));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals(OPTION)) {
			return null;
		}
		long day = RoutinePlanner.day(npc.level().getOverworldClockTime());
		Resident.Relation rel = r.relation(p.getUUID());
		int at = slot(p);
		if (at < 0 || rel.memories.contains(OPTION + ":" + day)) {
			return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, "guantiera_niente", Map.of()).orElse(null));
		}
		p.getInventory().getItem(at).shrink(1);
		boolean feast = CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day), name = NameDayWishes.canWish(r, rel, day), wary = r.has(Trait.DIFFIDENTE);
		if (name) {
			NameDayWishes.wish(rel, day);
		}
		rel.remember(OPTION + ":" + day);
		rel.changeAffinity(worth(feast, name, wary));
		rel.changeTrust(2);
		ResidentsFeature.markDirty();
		// the tray goes from hand to hand, and stays there a little
		CitizenAccessories.part(npc, npc.occasion(), null, Accessorio.GUANTIERA_DOLCI, null, Gesto.PORTA);
		if (feast) {
			ItemStack coffee = new ItemStack(FoodFeature.CAFFE);
			if (!p.getInventory().add(coffee)) {
				Containers.dropItemStack(p.level(), p.getX(), p.getY(), p.getZ(), coffee);
			}
		}
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, topic(feast, name, wary), Map.of()).orElse(null));
	}
}
