package it.trapanimafia.usi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Seating;
import it.trapanimafia.usi.cucina.Incocciata;
import it.trapanimafia.usi.cucina.Ricetta;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The kitchens (I-39…I-42, I-52): the stove with its book of recipes, the bowl where the semolina becomes couscous and the pot where it steams, the dishes already on the table. One cooks at home, at a
 * friend's and with the family; in the kitchen of a restaurant one only learns, from who cooks there.
 */
public final class Cucina {
	private static final String SEMOLA = "trapani_mafia:semola", RAW = "trapani_mafia:cuscusu_crudo", DISH = "trapani_mafia:cuscus_pesce";
	/** How far from the fire the cook may go and still find the dish in their hands when it is ready. */
	private static final double NEAR = 5;

	/** Something on the fire. */
	private static final class Pentola {
		final ServerLevel level;
		final BlockPos pos;
		final UUID cook;
		final Ricetta what;
		int left;

		Pentola(ServerLevel level, BlockPos pos, UUID cook, Ricetta what) {
			this.level = level;
			this.pos = pos;
			this.cook = cook;
			this.what = what;
			this.left = what.ticks();
		}
	}

	/** The bowl before a player: whose semolina it is, who teaches, when it began. */
	private record Ciotola(BlockPos pos, CittadinoEntity teacher, boolean restaurant, long began) {
	}

	private static final Map<BlockPos, Pentola> FIRES = new HashMap<>();
	private static final Map<UUID, BlockPos> BOOKS = new HashMap<>();
	private static final Map<UUID, Ciotola> BOWLS = new HashMap<>();
	/** Who works the couscous before a jury (the contest of the Cous Cous Fest), and who judges it: the portions that came out. */
	private static final Map<UUID, java.util.function.IntConsumer> CONTESTS = new HashMap<>();

	/** A contest: the bowl before the player wherever they are, no semolina of their own, the portions to the jury instead of the bag. */
	public static void contest(ServerPlayer p, java.util.function.IntConsumer jury) {
		CONTESTS.put(p.getUUID(), jury);
		BOWLS.put(p.getUUID(), new Ciotola(p.blockPosition(), null, false, p.level().getGameTime()));
		ServerPlayNetworking.send(p, new Madia(true, false, 0, ""));
	}

	private Cucina() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Madia.TYPE, Madia.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Ricettario.TYPE, Ricettario.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Madia.Mani.TYPE, Madia.Mani.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Ricettario.Cucina.TYPE, Ricettario.Cucina.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Madia.Mani.TYPE, (m, context) -> worked(context.player(), m.hands()));
		ServerPlayNetworking.registerGlobalReceiver(Ricettario.Cucina.TYPE, (c, context) -> cook(context.player(), c.id()));
		Usi.on((p, level, pos, state) -> it.trapanimafia.realestate.abitare.Abitare.manca(p, pos, it.trapanimafia.realestate.abitare.Utenze.GAS) || book(p, level, pos, "fornelli"), "cucina_fornelli_*");
		Usi.on((p, level, pos, state) -> book(p, level, pos, "cuscusiera"), "cuscusiera");
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> esce(handler.getPlayer()));
		Usi.on(Cucina::bowl, "mafaradda");
		Usi.on(Cucina::plate, "coperto_*");
	}

	/** Who leaves takes along what they had on the fire: afterwards nobody would know whose it is [NC3-323]. */
	static void esce(ServerPlayer p) {
		for (Pentola f : List.copyOf(FIRES.values())) {
			if (f.cook.equals(p.getUUID())) {
				serve(p, f);
				FIRES.remove(f.pos);
			}
		}
	}

	/** When the server closes, what is on the fire goes to who was cooking it. */
	static void clear() {
		for (Pentola f : List.copyOf(FIRES.values())) {
			if (f.level.getPlayerByUUID(f.cook) instanceof ServerPlayer p) {
				serve(p, f);
			}
		}
		FIRES.clear();
		BOOKS.clear();
		BOWLS.clear();
	}

	// ------------------------------------------------------------------ the things in the bag

	private static int count(ServerPlayer p, List<String> things) {
		int n = 0;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack stack = p.getInventory().getItem(k);
			if (!stack.isEmpty() && things.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
				n += stack.getCount();
			}
		}
		return n;
	}

	private static void take(ServerPlayer p, List<String> things, int many) {
		for (int k = 0; k < p.getInventory().getContainerSize() && many > 0; k++) {
			ItemStack stack = p.getInventory().getItem(k);
			if (!stack.isEmpty() && things.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
				int some = Math.min(many, stack.getCount());
				stack.shrink(some);
				many -= some;
			}
		}
	}

	private static void give(ServerPlayer p, String id, int many) {
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
		for (int left = many; left > 0; ) {
			ItemStack stack = new ItemStack(item, Math.min(left, item.getDefaultMaxStackSize()));
			left -= stack.getCount();
			if (!p.getInventory().add(stack) && !stack.isEmpty()) {
				Containers.dropItemStack(p.level(), p.getX(), p.getY(), p.getZ(), stack);
			}
		}
	}

	private static Component name(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id)).getDefaultInstance().getHoverName();
	}

	// ------------------------------------------------------------------ the fire

	/** Who cooks for a living near here, at their work, or null. */
	private static CittadinoEntity chef(ServerLevel level, BlockPos pos) {
		return Usi.near(level, pos, 9, e -> e.resident() != null && e.resident().profession() == Profession.RISTORATORE && e.activity() == Activity.WORK && e.occasion() == null);
	}

	private static boolean book(ServerPlayer p, ServerLevel level, BlockPos pos, String station) {
		Pentola on = FIRES.get(pos);
		if (on != null) {
			if (on.left > 0) {
				Usi.tell(p, "kitchen.wait", name(on.what.gives()), (on.left + 19) / 20);
			} else if (on.cook.equals(p.getUUID())) {
				serve(p, on);
				FIRES.remove(pos);
			} else {
				Usi.tell(p, "kitchen.others");
			}
			return true;
		}
		if (Permesso.of(p, pos) == Permesso.Casa.ALTRUI) {
			CittadinoEntity chef = chef(level, pos);
			if (chef == null || Dialogue.say(chef, chef.resident(), p, "cucina_fuori", null).isEmpty()) {
				Usi.tell(p, "kitchen.not_yours");
			}
			return true;
		}
		BOOKS.put(p.getUUID(), pos.immutable());
		ServerPlayNetworking.send(p, new Ricettario(station));
		return true;
	}

	private static void cook(ServerPlayer p, String id) {
		BlockPos pos = BOOKS.get(p.getUUID());
		Ricetta r = Ricetta.of(id);
		if (pos == null || r == null || FIRES.containsKey(pos) || p.distanceToSqr(Vec3.atCenterOf(pos)) > 64 || Permesso.of(p, pos) == Permesso.Casa.ALTRUI) {
			return;
		}
		String piece = BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(pos).getBlock()).getPath();
		if (!(r.station().equals("fornelli") ? piece.startsWith("cucina_fornelli") : piece.equals(r.station()))) {
			return;
		}
		Component list = null;
		for (Ricetta.Serve need : r.needs()) {
			int missing = need.many() - count(p, need.things());
			if (missing <= 0) {
				continue;
			}
			// the shopping list (phase 16): what is missing, how much, and where they sell it
			String thing = need.things().getFirst();
			List<it.trapanimafia.world.city.CityEnums.PoiKind> where = it.trapanimafia.economy.shop.ShopCatalog.sellersOf(thing.contains(":") ? thing : "trapani_mafia:" + thing);
			Component shops = Component.empty();
			for (int i = 0; i < Math.min(2, where.size()); i++) {
				shops = shops.copy().append(i == 0 ? "" : ", ").append(Component.translatable("trapani_mafia.poi." + where.get(i).name().toLowerCase(java.util.Locale.ROOT)));
			}
			Component line = Component.translatable(where.isEmpty() ? "trapani_mafia.kitchen.lista.riga_casa" : "trapani_mafia.kitchen.lista.riga", missing, name(thing), shops);
			list = list == null ? line : list.copy().append(" · ").append(line);
		}
		if (list != null) {
			it.trapanimafia.phone.PhoneService.notify(p, Component.translatable("trapani_mafia.kitchen.lista.mittente"), "spesa",
					Component.translatable("trapani_mafia.kitchen.lista", name(r.gives()), list));
			Usi.tell(p, "kitchen.lista_telefono");
			return;
		}
		r.needs().forEach(need -> take(p, need.things(), need.many()));
		FIRES.put(pos, new Pentola(p.level(), pos, p.getUUID(), r));
		p.level().playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.6f, 1.1f);
		Usi.tell(p, "kitchen.on", name(r.gives()));
	}

	private static void serve(ServerPlayer p, Pentola f) {
		give(p, f.what.gives(), f.what.many());
		Usi.tell(p, "kitchen.ready", name(f.what.gives()), f.what.many());
		f.level.playSound(null, f.pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.4f, 0.8f);
	}

	static void tick(MinecraftServer server) {
		for (Pentola f : List.copyOf(FIRES.values())) {
			if (f.left <= 0 || !it.trapanimafia.world.Arrivo.ce(f.level, f.pos)) {
				if (f.left <= 0 && server.getTickCount() % 40 == 7 && it.trapanimafia.world.Arrivo.ce(f.level, f.pos)) {
					f.level.sendParticles(ParticleTypes.WHITE_SMOKE, f.pos.getX() + 0.5, f.pos.getY() + 1.1, f.pos.getZ() + 0.5, 1, 0.1, 0.02, 0.1, 0.004);
				}
				continue;
			}
			f.left--;
			double y = f.pos.getY() + (f.what.station().equals("cuscusiera") ? 0.7 : 1.05);
			if (f.left % 3 == 0) {
				f.level.sendParticles(f.what.station().equals("cuscusiera") || f.left % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.WHITE_SMOKE, f.pos.getX() + 0.5, y, f.pos.getZ() + 0.5, 1, 0.14, 0.03, 0.14, 0.012);
			}
			if (f.left % 27 == 5) {
				f.level.playSound(null, f.pos, f.what.station().equals("cuscusiera") ? SoundEvents.BUBBLE_COLUMN_BUBBLE_POP : SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.7f, 0.9f + f.level.getRandom().nextFloat() * 0.3f);
			}
			if (f.left == 0) {
				f.level.playSound(null, f.pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25f, 1.4f);
				if (f.level.getPlayerByUUID(f.cook) instanceof ServerPlayer p) {
					if (p.distanceToSqr(Vec3.atCenterOf(f.pos)) < NEAR * NEAR) {
						serve(p, f);
						FIRES.remove(f.pos);
					} else {
						Usi.tell(p, "kitchen.come", name(f.what.gives())); // it waits there, under a lid
					}
				}
			}
		}
		if (server.getTickCount() % 20 == 3) {
			BOWLS.values().removeIf(b -> b.teacher != null && b.teacher.isRemoved());
			for (Map.Entry<UUID, Ciotola> e : new ArrayList<>(BOWLS.entrySet())) {
				ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
				if (p == null || p.distanceToSqr(Vec3.atCenterOf(e.getValue().pos)) > 49) {
					away(e.getKey());
					if (p != null) {
						ServerPlayNetworking.send(p, Madia.closed());
					}
				} else if (e.getValue().teacher != null) {
					e.getValue().teacher.pinnedUntil = Math.max(e.getValue().teacher.pinnedUntil, p.level().getGameTime() + 60);
				}
			}
		}
	}

	// ------------------------------------------------------------------ the couscous

	/** Who can teach at home: a woman of the house who has done it all her life, or who is in with the years. */
	private static CittadinoEntity grandmother(ServerLevel level, BlockPos pos) {
		return Usi.near(level, pos, 8, e -> e.resident() != null && e.occasion() == null && e.resident().identity().age() >= 45 && e.resident().identity().female());
	}

	private static boolean bowl(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		Permesso.Casa house = Permesso.of(p, pos);
		CittadinoEntity teacher = house == Permesso.Casa.ALTRUI ? chef(level, pos) : house == Permesso.Casa.AMICA ? grandmother(level, pos) : null;
		if (house == Permesso.Casa.ALTRUI && teacher == null) {
			Usi.tell(p, "kitchen.not_yours");
			return true;
		}
		if (teacher == null && count(p, List.of(SEMOLA)) == 0) {
			Usi.tell(p, "couscous.no_semolina");
			return true;
		}
		BOWLS.put(p.getUUID(), new Ciotola(pos.immutable(), teacher, house == Permesso.Casa.ALTRUI, level.getGameTime()));
		Resident who = teacher == null ? null : teacher.resident();
		if (who != null) {
			teacher.getNavigation().stop();
			teacher.face(p, 40);
			CitizenAccessories.part(teacher, house == Permesso.Casa.ALTRUI ? Abito.CUOCO : Abito.CIVILE, null, null, null, Gesto.INCOCCIA);
			teacher.pinnedUntil = level.getGameTime() + 20L * 40;
			Dialogue.say(teacher, who, p, "cuscusu_lezione", null);
		}
		Resident.Relation rel = who == null ? null : who.relationOrNull(p.getUUID());
		ServerPlayNetworking.send(p, new Madia(true, teacher != null, teacher == null ? 0 : teacher.look(), rel != null && rel.knowsName ? who.displayName() : ""));
		return true;
	}

	private static void away(UUID player) {
		Ciotola b = BOWLS.remove(player);
		if (b != null && b.teacher != null && !b.teacher.isRemoved()) {
			CitizenAccessories.release(b.teacher);
		}
	}

	/** The semolina has been worked: the server works it again with the same hand. */
	private static void worked(ServerPlayer p, byte[] hands) {
		Ciotola b = BOWLS.get(p.getUUID());
		if (b == null) {
			return;
		}
		away(p.getUUID());
		Incocciata work = Incocciata.of(hands);
		java.util.function.IntConsumer jury = CONTESTS.remove(p.getUUID());
		if (hands.length < 60 || p.level().getGameTime() - b.began < hands.length * 0.8) {
			if (jury != null) {
				jury.accept(0);
			}
			return; // up again before beginning; or a hand faster than time
		}
		if (jury != null) {
			jury.accept(work.portions());
			return;
		}
		if (b.teacher == null) {
			if (count(p, List.of(SEMOLA)) == 0) {
				return;
			}
			take(p, List.of(SEMOLA), 1);
		}
		int portions = work.portions();
		String how = portions == 3 ? "perfetto" : portions == 2 ? "buono" : portions == 1 ? "cosi" : "galline";
		p.level().playSound(null, b.pos, SoundEvents.BRUSH_SAND_COMPLETED, SoundSource.BLOCKS, 0.8f, 1.3f);
		Resident who = b.teacher == null || b.teacher.isRemoved() ? null : b.teacher.resident();
		if (who == null) {
			if (portions > 0) {
				give(p, RAW, portions);
			}
			Usi.tell(p, "couscous." + how, portions);
			return;
		}
		Dialogue.say(b.teacher, who, p, "cuscusu_" + how, null);
		b.teacher.gesture(portions == 3 && !b.restaurant ? Gesto.PIZZICA_GUANCIA : portions >= 2 ? Gesto.STRETTA_DI_MANO : portions == 1 ? Gesto.MANO_A_CARCIOFO : Gesto.RIDE);
		Resident.Relation rel = who.relation(p.getUUID());
		String today = "cuscusu:" + CityCalendar.day(p.level().getOverworldClockTime());
		if (rel.memories.contains(today)) {
			return; // one lesson a day earns a dish, the others are only practice
		}
		rel.remember(today);
		rel.changeAffinity(2 + portions * 2);
		rel.changeTrust(portions);
		ResidentsFeature.markDirty();
		if (portions > 0) {
			// in a restaurant it stays in the kitchen, and one is given a plate of the one already done; at home one takes it away
			give(p, b.restaurant ? DISH : RAW, b.restaurant ? 1 : portions);
		}
	}

	// ------------------------------------------------------------------ at table

	private static void sit(ServerPlayer p, ServerLevel level, BlockPos table) {
		if (p.isPassenger()) {
			return;
		}
		for (Direction d : Direction.Plane.HORIZONTAL) {
			for (int down = 0; down < 2; down++) { // the dish is on the table, the chair on the floor
				BlockPos chair = table.relative(d).below(down);
				if (Seating.height(level.getBlockState(chair)) > 0 && Seating.sit(level, chair, p, 0.1)) {
					return;
				}
			}
		}
	}

	/** The waiter comes with the dish: served when he is there, and anyway before it gets cold. */
	private static void bring(ServerPlayer p, CittadinoEntity waiter, ItemStack dish, int tries) {
		TrapaniScheduler.later(10, server -> {
			boolean there = !waiter.isRemoved() && !p.hasDisconnected() && waiter.level() == p.level() && waiter.distanceToSqr(p) < 9;
			if (!there && tries > 0 && !p.hasDisconnected() && !waiter.isRemoved()) {
				bring(p, waiter, dish, tries - 1);
				return;
			}
			if (!p.hasDisconnected() && !p.getInventory().add(dish)) {
				Containers.dropItemStack(p.level(), p.getX(), p.getY(), p.getZ(), dish);
			}
			if (!waiter.isRemoved()) {
				waiter.stopFollowing();
				if (there) {
					waiter.face(p, 40);
					waiter.gesture(Gesto.SERVE);
					Dialogue.say(waiter, waiter.resident(), p, "servito", null);
				}
				CitizenAccessories.release(waiter);
				waiter.placeSought = Long.MIN_VALUE;
			}
		});
	}

	/** A dish laid on a table: in a trattoria who serves brings one like it, at home one eats it. */
	private static boolean plate(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		String piece = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), dish = piece.equals("coperto_cuscus") ? DISH : "trapani_mafia:busiate_pesto";
		Permesso.Casa house = Permesso.of(p, pos);
		if (house == Permesso.Casa.ALTRUI) {
			CittadinoEntity waiter = Usi.near(level, pos, 14, e -> EconomyFeature.sells(e, dish));
			if (waiter == null) {
				Usi.tell(p, "nobody");
				return true;
			}
			if (waiter.occasion() != null) {
				return true;
			}
			ItemStack[] plate = {ItemStack.EMPTY};
			it.trapanimafia.dialogue.Spoken answer = EconomyFeature.buy(p, waiter, dish, stack -> plate[0] = stack);
			if (plate[0].isEmpty()) {
				waiter.say(answer.main(), answer.it(), answer.en(), 80);
				return true;
			}
			sit(p, level, pos);
			CitizenAccessories.part(waiter, waiter.resident() != null && waiter.resident().profession() == Profession.RISTORATORE ? Abito.CAMERIERE : Abito.CIVILE, null, null, null, Gesto.PORTA);
			CitizenAccessories.carry(waiter, plate[0]);
			waiter.follow(p, 0.6, 20 * 16);
			bring(p, waiter, plate[0], 32);
			return true;
		}
		if (!p.canEat(false)) {
			Usi.tell(p, "table.full");
			return true;
		}
		ItemStack food = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(dish)));
		var good = food.get(net.minecraft.core.component.DataComponents.FOOD);
		if (good != null) {
			p.getFoodData().eat(good);
		}
		level.playSound(null, pos, SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.8f, 1);
		level.removeBlock(pos, false);
		Usi.tell(p, "table.eaten");
		return true;
	}
}
