package it.trapanimafia.events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.DialogueOptions.Option;
import it.trapanimafia.dialogue.DialogueOptions.Reply;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Lontani;
import it.trapanimafia.residents.sim.Visitors;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Portami;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The parcel from home (phase 9 [20]): who has a child far away (Lontani) tells about them, and now and then fills a box with what is not to be found up there. They ask
 * the player for three things of the land, tie the string, and somebody has to take it to the post office; two days later the child writes on the phone.
 */
final class PaccoDaGiu implements DialogueOptions.Provider {
	/** A parcel on its way: whose, what state it is in (0 to be filled, 1 in the hands of the player, 2 sent), the day it was asked for and then the day it was sent. */
	record Pacco(UUID parent, int state, long day) {
		static final Codec<Pacco> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("parent").forGetter(Pacco::parent),
				Codec.INT.fieldOf("state").forGetter(Pacco::state), Codec.LONG.fieldOf("day").forGetter(Pacco::day)).apply(i, Pacco::new));
	}

	static final AttachmentType<Pacco> PARCEL = AttachmentRegistry.create(TrapaniIds.id("pacco_da_giu"), b -> b.persistent(Pacco.CODEC).copyOnDeath());
	private static final String MEMORY = "pacco_da_giu";
	private static final long POSTAGE = 980, THANKS = 3_500;
	private static Item box;

	private PaccoDaGiu() {
	}

	static void register() {
		box = TrapaniItems.register("pacco_da_giu", Item::new, new Item.Properties().stacksTo(1));
		DialogueOptions.register(new PaccoDaGiu());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 37) {
				tick(server);
			}
		});
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(TrapaniIds.id(id));
	}

	private static String names(List<String> goods, String language) {
		StringBuilder out = new StringBuilder();
		for (int k = 0; k < goods.size(); k++) {
			out.append(k == 0 ? "" : k < goods.size() - 1 ? ", " : language.equals(ModLang.ENGLISH) ? " and " : " e ").append(ModLang.text(language, item(goods.get(k)).getDescriptionId()));
		}
		return out.toString();
	}

	private static int slot(ServerPlayer p, Item wanted) {
		Inventory bag = p.getInventory();
		for (int i = 0; i < bag.getContainerSize(); i++) {
			if (bag.getItem(i).is(wanted)) {
				return i;
			}
		}
		return -1;
	}

	private static boolean hasAll(ServerPlayer p, List<String> goods) {
		return goods.stream().allMatch(g -> slot(p, item(g)) >= 0);
	}

	/** What the lines about a child have in their braces. */
	private static Map<String, String> vars(Lontani.Figlio f) {
		return Map.of("child", f.name(), "city", f.city());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<Option> out) {
		if (Visitors.kind(r.id()) == Visitors.Kind.RETURNING) {
			out.add(new Option("lontano_torna", Component.translatable("trapani_mafia.lontani.option.back"), 4));
			return;
		}
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		Pacco parcel = p.getAttached(PARCEL);
		if (parcel != null && parcel.state == 1 && r.profession() == Profession.IMPIEGATO && postOffice(r) && slot(p, box) >= 0) {
			out.add(new Option("pacco_spedisci", Component.translatable("trapani_mafia.lontani.option.post"), 1));
		}
		Lontani.Figlio f = Lontani.of(r);
		if (f == null) {
			return;
		}
		out.add(new Option("lontano_figlio", Component.translatable(Lontani.home(r, day) ? "trapani_mafia.lontani.option.home" : "trapani_mafia.lontani.option.child"), 5));
		if (parcel != null && parcel.parent.equals(r.id()) && parcel.state == 0) {
			boolean all = hasAll(p, Lontani.parcel(r.home().household(), parcel.day));
			out.add(new Option(all ? "pacco_riempi" : "pacco_ricorda", Component.translatable(all ? "trapani_mafia.lontani.option.fill" : "trapani_mafia.lontani.option.remind"), 1));
		} else if (parcel == null && !Lontani.home(r, day) && !r.relation(p.getUUID()).memories.contains(MEMORY + ":" + day / CityCalendar.CYCLE)) {
			out.add(new Option("pacco_offri", Component.translatable("trapani_mafia.lontani.option.offer"), 6));
		}
	}

	/** Whether somebody works in a post office. */
	private static boolean postOffice(Resident r) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || r.work().poiRef() == 0) {
			return false;
		}
		for (Poi q : city.data().pois()) {
			if (q.osmRef() == r.work().poiRef()) {
				return q.kind() == PoiKind.POST_OFFICE;
			}
		}
		return false;
	}

	@Override
	public Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("lontano_") && !id.startsWith("pacco_")) {
			return null;
		}
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		String language = ModLang.code(p);
		Pacco parcel = p.getAttached(PARCEL);
		if (id.equals("lontano_torna")) {
			Resident parent = Visitors.parent(r.id());
			Lontani.Figlio f = parent == null ? null : Lontani.of(parent);
			return Reply.of(f == null ? null : Dialogue.sayWith(npc, r, p, "lontani_torna", vars(f)).orElse(null));
		}
		if (id.equals("pacco_spedisci")) {
			int at = slot(p, box);
			if (parcel == null || parcel.state != 1 || at < 0) {
				return Reply.of(null);
			}
			if (!EconomyService.pay(p, POSTAGE, "trapani_mafia.lontani.postage", r.fullName())) {
				return Reply.of(Dialogue.sayWith(npc, r, p, "pacco_soldi", Map.of()).orElse(null));
			}
			p.getInventory().getItem(at).shrink(1);
			p.setAttached(PARCEL, new Pacco(parcel.parent, 2, day));
			p.sendSystemMessage(Component.translatable("trapani_mafia.lontani.sent").withStyle(ChatFormatting.GREEN));
			return Reply.of(Dialogue.sayWith(npc, r, p, "pacco_posta", Map.of()).orElse(null));
		}
		Lontani.Figlio f = Lontani.of(r);
		if (f == null) {
			return Reply.of(null);
		}
		List<String> goods = Lontani.parcel(r.home().household(), parcel == null ? day : parcel.day);
		switch (id) {
			case "lontano_figlio" -> {
				boolean home = Lontani.home(r, day);
				if (!home) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.lontani.who", f.name(), f.age(), Component.translatable("trapani_mafia.lontano.lavoro." + f.job()), f.city()).withStyle(ChatFormatting.GRAY));
				}
				return Reply.of(Dialogue.sayWith(npc, r, p, home ? "lontani_casa" : "lontani_figlio", vars(f)).orElse(null));
			}
			case "pacco_offri" -> {
				r.relation(p.getUUID()).remember(MEMORY + ":" + day / CityCalendar.CYCLE);
				ResidentsFeature.markDirty();
				p.setAttached(PARCEL, new Pacco(r.id(), 0, day));
				p.sendSystemMessage(Component.translatable("trapani_mafia.lontani.list", names(goods, language)).withStyle(ChatFormatting.AQUA));
				return Reply.of(Dialogue.sayWith(npc, r, p, "pacco_chiede", vars(f)).orElse(null));
			}
			case "pacco_ricorda" -> {
				p.sendSystemMessage(Component.translatable("trapani_mafia.lontani.list", names(goods, language)).withStyle(ChatFormatting.AQUA));
				return Reply.of(null);
			}
			case "pacco_riempi" -> {
				if (parcel == null || parcel.state != 0 || !hasAll(p, goods)) {
					return Reply.of(null);
				}
				goods.forEach(g -> p.getInventory().getItem(slot(p, item(g))).shrink(1));
				ItemStack made = new ItemStack(box);
				if (!p.getInventory().add(made)) {
					p.drop(made, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
				p.setAttached(PARCEL, new Pacco(r.id(), 1, parcel.day));
				EconomyService.earn(p, POSTAGE, false, "trapani_mafia.lontani.postage_given", r.fullName());
				int[] office = office(npc.getX(), npc.getZ());
				if (office != null) {
					Portami.send(p, Component.translatable("trapani_mafia.poi.post_office"), office[0], office[1], 0xD9A93A);
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.lontani.tied").withStyle(ChatFormatting.AQUA));
				return Reply.of(Dialogue.sayWith(npc, r, p, "pacco_chiuso", vars(f)).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}

	/** The nearest post office, {x, z}, or null. */
	private static int[] office(double x, double z) {
		int[] best = null;
		double least = Double.MAX_VALUE;
		for (Poi q : CityRepository.get().data().pois()) {
			double d = Math.hypot(q.blockX() - x, q.blockZ() - z);
			if (q.kind() == PoiKind.POST_OFFICE && d < least) {
				least = d;
				best = new int[] {q.blockX(), q.blockZ()};
			}
		}
		return best;
	}

	/** Two days after a parcel has left, the child writes, and the parent thanks. */
	private static void tick(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Pacco parcel = p.getAttached(PARCEL);
			if (parcel == null || parcel.state != 2 || day >= parcel.day && day < parcel.day + 2 || CityCalendar.hour(clock) < 12.5) {
				continue;
			}
			p.removeAttached(PARCEL);
			Resident parent = ResidentsFeature.resident(parcel.parent);
			Lontani.Figlio f = parent == null ? null : Lontani.of(parent);
			if (f == null) {
				continue;
			}
			PhoneService.notify(p, Component.literal(f.name() + " (" + f.city() + ")"), "lontani", Component.translatable("trapani_mafia.lontani.arrived." + Math.floorMod(f.name().hashCode(), 3), parent.identity().firstName()));
			EconomyService.earn(p, THANKS, false, "trapani_mafia.lontani.thanks", parent.fullName());
			parent.relation(p.getUUID()).changeAffinity(18);
			parent.relation(p.getUUID()).changeTrust(6);
			ResidentsFeature.markDirty();
		}
	}
}
