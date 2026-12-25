package it.trapanimafia.provincia.orto;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** On Sundays the neighbours exchange what is first of the season (phase 25 [IT-1]): three of one's vegetables for something of theirs, once a Sunday with each. Server thread. */
final class Primizie {
	/** How many vegetables of a kind it takes, how near a neighbour lives, how much they like it. */
	static final int QUANTI = 3, SIMPATIA = 2;
	private static final double VICINI = 170;
	/** What a neighbour has in the house: one thing each, always the same. */
	static final List<String> LORO = List.of("minecraft:egg", "trapani_mafia:arance", "trapani_mafia:ricotta", "minecraft:honey_bottle", "trapani_mafia:mandorle", "trapani_mafia:basilico", "trapani_mafia:mostarda", "trapani_mafia:olive_condite");
	private static final Set<String> FATTI = new HashSet<>();

	private Primizie() {
	}

	/** What a neighbour gives, by who they are. Pure. */
	static String di(long who) {
		return LORO.get((int) Math.floorMod(CityHash.mix(who * 11 + 25), (long) LORO.size()));
	}

	private static Item cosa(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	/** The vegetable one has most of, or null when there are too few. */
	private static Ortaggio meglio(ServerPlayer p) {
		return Ortaggio.tutti().stream().filter(o -> p.getInventory().countItem(cosa(o.oggetto())) >= QUANTI).max(java.util.Comparator.comparingInt(o -> p.getInventory().countItem(cosa(o.oggetto())))).orElse(null);
	}

	private static String segno(ServerPlayer p, Resident r, long day) {
		return p.getUUID() + "/" + r.id() + "/" + day;
	}

	static boolean puo(ServerPlayer p, Resident r) {
		long day = Orti.giorno(p);
		if (CityCalendar.weekday(day) != 6 || r.identity().age() < 18 || Orti.del(p) == null && OrtiCasa.di(p) == null || FATTI.contains(segno(p, r, day))) {
			return false;
		}
		return Math.hypot(r.home().doorX() - p.getX(), r.home().doorZ() - p.getZ()) < VICINI && meglio(p) != null;
	}

	static DialogueOptions.Reply scambia(ServerPlayer p, CittadinoEntity npc, Resident r) {
		Ortaggio mine = puo(p, r) ? meglio(p) : null;
		if (mine == null) {
			return null;
		}
		FATTI.add(segno(p, r, Orti.giorno(p)));
		Item give = cosa(mine.oggetto());
		p.getInventory().clearOrCountMatchingItems(s -> s.is(give), false, QUANTI, p.inventoryMenu.getCraftSlots());
		String theirs = di(r.id().getLeastSignificantBits());
		p.getInventory().placeItemBackInInventory(new ItemStack(cosa(theirs), theirs.equals("minecraft:egg") ? 3 : 1), Prediction.SERVER_ONLY);
		r.relation(p.getUUID()).changeAffinity(SIMPATIA);
		ResidentsFeature.markDirty();
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "orto_primizie", null).orElse(null));
	}
}
