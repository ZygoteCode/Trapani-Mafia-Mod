package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.missions.PizzinoItem;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityTerrain;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The mission «A Cena di San Giuseppe» (phase 11 [7]; docs/studi/CULTURA_SICILIANA.md, 1): on the 19th of March a woman who made a vow prepares the dinner of the
 * saints. The player helps her: the questua from door to door in her quarter («San Giusippuzzu, ci dati nenti?»), three offerings; the laurel on her door, which
 * says that the house is open; at one o'clock the lunch of the three «saints», three children of the neighbourhood, every course greeted by «Viva Gesù, Giuseppe
 * e Maria!». What one gets is the blessed bread, and the thanks of a house.
 */
final class CenaSanGiuseppe implements DialogueOptions.Provider {
	static final String TEMPLATE = "cena_san_giuseppe";
	static final int OFFERINGS = 3;
	static final double ASK_FROM = 9, ASK_TO = 12, LUNCH_FROM = 12.75, LUNCH_TO = 15;
	/** What the neighbours give for the dinner, in turn. */
	private static final String[] GIFTS = {"minecraft:bread", "trapani_mafia:semola", "trapani_mafia:ricotta", "trapani_mafia:mandorle", "trapani_mafia:basilico"};
	/** Who helped a dinner already today: once a year is enough. */
	private static final Map<UUID, Long> DONE = new HashMap<>();
	/** The laurels on the doors: where, until which day. */
	private static final Map<Long, Long> LAURELS = new HashMap<>();

	private CenaSanGiuseppe() {
	}

	static void register() {
		DialogueOptions.register(new CenaSanGiuseppe());
		Programme.register(CenaSanGiuseppe::saints);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 100 == 51) {
				tick(level);
			}
		});
	}

	private static boolean today(long day) {
		return CityCalendar.cycleDay(day) == CityCalendar.SAN_GIUSEPPE_DAY;
	}

	/** Whether a woman made the vow this year: those who go round for the offerings (Calendario). */
	static boolean vowed(Resident r) {
		return r.identity().female() && r.identity().age() >= 40 && Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(r.id().getMostSignificantBits() ^ 0x5A61L), 60L) == 0;
	}

	private static Resident giver(Mission m) {
		try {
			return ResidentsFeature.resident(UUID.fromString(m.giverResident()));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (!today(day) || npc.distanceTo(p) > 8) {
			return;
		}
		Mission m = MissionsFeature.find(p, TEMPLATE);
		if (m == null) {
			if (vowed(r) && hour >= ASK_FROM && hour < ASK_TO && DONE.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				out.add(new DialogueOptions.Option("cena_aiuto", Component.translatable("trapani_mafia.cena.opzione_aiuto"), 30));
			}
			return;
		}
		Resident giver = giver(m);
		if (giver == null) {
			return;
		}
		boolean herself = r.id().equals(giver.id());
		if (m.stage() == 0 && !herself && r.identity().age() >= 18 && !m.args().contains(r.id().toString())
				&& Quartiere.at(r.home().doorX(), r.home().doorZ()) == Quartiere.at(giver.home().doorX(), giver.home().doorZ())) {
			out.add(new DialogueOptions.Option("cena_questua", Component.translatable("trapani_mafia.cena.opzione_questua"), 25));
		}
		if (herself && m.stage() == 1) {
			out.add(new DialogueOptions.Option("cena_alloro", Component.translatable("trapani_mafia.cena.opzione_alloro"), 25));
		}
		if (herself && m.stage() == 2 && hour >= LUNCH_FROM && hour < LUNCH_TO) {
			out.add(new DialogueOptions.Option("cena_pranzo", Component.translatable("trapani_mafia.cena.opzione_pranzo"), 25));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Mission m = MissionsFeature.find(p, TEMPLATE);
		switch (id) {
			case "cena_aiuto" -> {
				if (m != null) {
					return null;
				}
				String id2 = MissionsFeature.newId(p);
				Mission started = new Mission(id2, TEMPLATE, List.of(r.fullName(), r.home().street(), "0"), 0, r.home().doorX(), r.home().doorZ(), "", r.id().toString(), 0, day, "");
				MissionsFeature.add(p, started);
				give(p, PizzinoItem.create(PersonaggiFeature.item(Accessorio.RAMO_ALLORO), "", "", id2));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "cena_voto", null).orElse(null));
			}
			case "cena_questua" -> {
				if (m == null || m.stage() != 0) {
					return null;
				}
				int got = m.args().size() - 3;
				Item gift = BuiltInRegistries.ITEM.getValue(Identifier.parse(GIFTS[Math.floorMod(r.identity().index() + got, GIFTS.length)]));
				give(p, PizzinoItem.create(gift, "", "", m.id()));
				List<String> args = new java.util.ArrayList<>(m.args());
				args.set(2, Integer.toString(got + 1));
				args.add(r.id().toString());
				MissionsFeature.update(p, withStage(m, args, got + 1 >= OFFERINGS ? 1 : 0));
				r.relation(p.getUUID()).changeAffinity(2);
				ResidentsFeature.markDirty();
				p.sendSystemMessage(Component.translatable("trapani_mafia.cena.offerta", got + 1, OFFERINGS).withStyle(ChatFormatting.GOLD));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "cena_questua", null).orElse(null));
			}
			case "cena_alloro" -> {
				if (m == null || m.stage() != 1 || !MissionsFeature.hasItem(p, PersonaggiFeature.item(Accessorio.RAMO_ALLORO), m.id())) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.cena.manca_alloro"));
					return null;
				}
				MissionsFeature.takeItem(p, PersonaggiFeature.item(Accessorio.RAMO_ALLORO), m.id());
				for (String g : GIFTS) {
					Item gift = BuiltInRegistries.ITEM.getValue(Identifier.parse(g));
					while (MissionsFeature.hasItem(p, gift, m.id())) {
						MissionsFeature.takeItem(p, gift, m.id());
					}
				}
				MissionsFeature.update(p, withStage(m, m.args(), 2));
				hang((ServerLevel) p.level(), r, day);
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "cena_alloro", null).orElse(null));
			}
			case "cena_pranzo" -> {
				if (m == null || m.stage() != 2) {
					return null;
				}
				ItemStack bread = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:bread")));
				bread.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.cena.pane").withStyle(ChatFormatting.GOLD));
				bread.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("trapani_mafia.cena.pane_lore"))));
				give(p, bread);
				r.relation(p.getUUID()).changeAffinity(10);
				r.relation(p.getUUID()).remember("cena_san_giuseppe");
				ResidentsFeature.markDirty();
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
				MissionsFeature.finish(p, m, "ok", false);
				DONE.put(p.getUUID(), day);
				p.sendSystemMessage(Component.translatable("trapani_mafia.cena.viva").withStyle(ChatFormatting.GOLD));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "cena_pranzo", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}

	private static Mission withStage(Mission m, List<String> args, int stage) {
		return new Mission(m.id(), m.template(), List.copyOf(args), stage, m.targetX(), m.targetZ(), m.targetResident(), m.giverResident(), m.reward(), m.deadlineDay(), m.faction());
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	/** The laurel on the door of the house: over the door, on the side of the street, until the day is over. */
	private static void hang(ServerLevel city, Resident giver, long day) {
		Block laurel = it.trapanimafia.arredi.ArrediInterni.all().get("alloro_porta");
		if (laurel == null) {
			return;
		}
		int x = giver.home().doorX(), z = giver.home().doorZ(), y = CityTerrain.standY(x, z);
		for (Direction out : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
			BlockPos front = new BlockPos(x + out.getStepX(), y + 2, z + out.getStepZ()), wall = new BlockPos(x, y + 2, z);
			if (city.getBlockState(front).isAir() && city.getBlockState(front.below(2)).isAir() && city.getBlockState(wall).isCollisionShapeFullBlock(city, wall)) {
				city.setBlock(front, laurel.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, out), Block.UPDATE_ALL);
				LAURELS.put(front.asLong(), day);
				return;
			}
		}
	}

	/** Every five seconds: the missions of who let the day go by; the laurels taken down the day after. */
	private static void tick(ServerLevel city) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		for (ServerPlayer p : city.players()) {
			Mission m = MissionsFeature.find(p, TEMPLATE);
			if (m != null && day > m.deadlineDay()) {
				MissionsFeature.finish(p, m, "fail", false);
				DONE.put(p.getUUID(), m.deadlineDay());
			}
		}
		Block laurel = it.trapanimafia.arredi.ArrediInterni.all().get("alloro_porta");
		LAURELS.entrySet().removeIf(e -> {
			if (e.getValue() >= day) {
				return false;
			}
			BlockPos pos = BlockPos.of(e.getKey());
			if (city.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
				return false;
			}
			if (laurel != null && city.getBlockState(pos).is(laurel)) {
				city.removeBlock(pos, false);
			}
			return true;
		});
	}

	private static Map<UUID, int[]> saints = Map.of();
	private static Object saintsOf;

	/** For every woman who made the vow, the three children who live nearest: the «saints» of her lunch, and her door. */
	static synchronized Map<UUID, int[]> saints() {
		it.trapanimafia.residents.model.Census census = ResidentsFeature.census();
		if (census == null) {
			return Map.of();
		}
		if (saintsOf != census) {
			saintsOf = census;
			Map<UUID, int[]> out = new HashMap<>();
			List<Resident> children = census.residents().stream().filter(c -> c.alive && c.identity().age() >= 6 && c.identity().age() <= 12).toList();
			for (Resident w : census.residents()) {
				if (!w.alive || !vowed(w)) {
					continue;
				}
				int x = w.home().doorX(), z = w.home().doorZ();
				children.stream().filter(c -> !out.containsKey(c.id()))
						.sorted(java.util.Comparator.comparingDouble(c -> Math.hypot(c.home().doorX() - x, c.home().doorZ() - z)))
						.limit(3).forEach(c -> out.put(c.id(), new int[] {x, z}));
			}
			saints = Map.copyOf(out);
		}
		return saints;
	}

	/** The three «saints» at the lunch: at the door of the woman who made the vow, from a quarter to one. */
	private static Programme.Duty saints(Resident r, long day, double hour) {
		if (!today(day) || hour < LUNCH_FROM || hour >= LUNCH_TO || r.identity().age() < 6 || r.identity().age() > 12) {
			return null;
		}
		int[] door = saints().get(r.id());
		return door == null ? null : new Programme.Duty(Activity.VISIT, door[0] + Math.floorMod(r.identity().index(), 3) - 1, door[1] + 1);
	}
}
