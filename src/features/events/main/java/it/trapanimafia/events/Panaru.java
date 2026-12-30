package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.vita.PanaruEntity;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.signals.Balconi;
import it.trapanimafia.world.signals.Premises.Spot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * "Picciò!": the lady who lets down her basket from the balcony (P-13). In the morning and before supper an old lady at home calls whoever walks under her balcony, and the panaru comes down with
 * a note: some bread, a piece of cheese. Who puts it in gets the money back, a pastry for the trouble, and somebody on that street who will remember it. The street vendor
 * serves her in the same way ({@link Ambulante}).
 */
public final class Panaru {
	/** What she may want: the thing, its price in cents. */
	private record Voglia(Item thing, long cents) {
	}

	private static List<Voglia> wants() {
		return List.of(new Voglia(Items.BREAD, 180), new Voglia(Items.BREAD, 180), new Voglia(FoodFeature.PANE_CUNZATO, 450), new Voglia(FoodFeature.PECORINO, 520), new Voglia(FoodFeature.OLIVE_CONDITE, 280), new Voglia(FoodFeature.FICODINDIA, 120),
				new Voglia(Items.COD, 350));
	}

	private enum Fase {
		CHIAMA, CALA, ASPETTA, SALE, PREMIO, VIA
	}

	/** One basket on its rope. */
	private static final class Scena {
		final Resident who;
		final CittadinoEntity lady;
		final Spot balcony;
		final Voglia wants;
		/** Whether it is for the vendor in the street, and not for whoever passes. */
		final boolean vendor;
		final double x, z, street;
		PanaruEntity basket;
		Fase phase = Fase.CHIAMA;
		int ticks;
		UUID giver;
		final Set<UUID> told = new HashSet<>();

		Scena(Resident who, CittadinoEntity lady, Spot balcony, Voglia wants, boolean vendor) {
			this.who = who;
			this.lady = lady;
			this.balcony = balcony;
			this.wants = wants;
			this.vendor = vendor;
			double[] at = giu(balcony);
			x = at[0];
			z = at[1];
			street = CityTerrain.streetStandY(x, z);
		}

		void to(Fase next) {
			phase = next;
			ticks = 0;
		}
	}

	private static final int NEAR = 15, CLEAR = 70, PAUSE = 20 * 60 * 3, PATIENCE = 20 * 60 * 4, REWARD = 20 * 90;
	private static final List<Scena> SCENES = new ArrayList<>();
	/** The ladies who live over the street, and their balconies as soon as somebody has looked at the plan of the house. */
	private static List<Resident> ladies = List.of();
	private static Object of;
	private static final Map<UUID, CompletableFuture<List<Spot>>> BALCONIES = new HashMap<>();
	private static final Set<UUID> DONE = new HashSet<>();
	private static long day = Long.MIN_VALUE, nextAt;

	private Panaru() {
	}

	/** When one hears them call. */
	static boolean hours(long day, double hour) {
		return CityWeather.of(day) == CityWeather.Wind.CALMO && !CityCalendar.quiet(day) && CityCalendar.cycleDay(day) != CityCalendar.MISTERI_DAY && (hour >= 8.8 && hour < 12.4 || hour >= 17 && hour < 19.2);
	}

	static void clear() {
		SCENES.clear();
		BALCONIES.clear();
		DONE.clear();
		of = null;
		day = Long.MIN_VALUE;
		nextAt = 0;
	}

	static void tick(ServerLevel city) {
		for (Scena s : List.copyOf(SCENES)) {
			if (!play(city, s)) {
				end(s);
			}
		}
		long clock = city.getOverworldClockTime(), today = CityCalendar.day(clock);
		if (today != day) {
			day = today;
			DONE.clear();
		}
		if (city.getGameTime() % 60 != 11 || city.getGameTime() < nextAt || !hours(today, CityCalendar.hour(clock))) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (p.onGround() && !p.isPassenger() && SCENES.stream().noneMatch(s -> Math.hypot(s.x - p.getX(), s.z - p.getZ()) < CLEAR) && start(city, p.getX(), p.getZ(), NEAR, false)) {
				nextAt = city.getGameTime() + PAUSE;
			}
		}
	}

	private static List<Resident> ladies() {
		var census = ResidentsFeature.census();
		if (census != of) {
			of = census;
			BALCONIES.clear();
			ladies = census == null ? List.of() : census.residents().stream().filter(r -> r.alive && r.identity().female() && r.identity().age() >= 58 && r.home().floor() >= 1).toList();
		}
		return ladies;
	}

	/** The balconies of the house of somebody, or null while nobody has looked yet. */
	private static List<Spot> balconies(Resident r) {
		CityRepository.Loaded city = CityRepository.get();
		CompletableFuture<List<Spot>> found = BALCONIES.computeIfAbsent(r.id(), k -> CompletableFuture.supplyAsync(() -> {
			for (int b : city.index().buildings(r.home().doorX() - 1, r.home().doorZ() - 1, r.home().doorX() + 1, r.home().doorZ() + 1)) {
				Building bd = city.data().buildings().get(b);
				for (int li = 0; li < bd.lots().size(); li++) {
					if (bd.lots().get(li).doorX() == r.home().doorX() && bd.lots().get(li).doorZ() == r.home().doorZ()) {
						return Balconi.of(city.data(), city.index(), b, li);
					}
				}
			}
			return List.<Spot>of();
		}, Util.backgroundExecutor()).exceptionally(error -> List.of()));
		return found.isDone() ? found.join() : null;
	}

	/** Somebody who lives about there comes to the balcony; false when nobody can, or not yet. */
	static boolean start(ServerLevel city, double x, double z, double within, boolean vendor) {
		for (Resident r : ladies()) {
			if (Math.hypot(r.home().doorX() - x, r.home().doorZ() - z) > within + 8 || r.activity != Activity.HOME || DONE.contains(r.id()) || ResidentsFeature.director().entityOf(r.id()) != null) {
				continue;
			}
			List<Spot> spots = balconies(r);
			if (spots == null) {
				continue;
			}
			for (Spot s : spots) {
				if (Math.hypot(s.x() + 0.5 - x, s.z() + 0.5 - z) > within || !clear(city, s)) {
					continue;
				}
				CittadinoEntity lady = ResidentsFeature.director().placeAt(city, r, s, 20 * 60 * 12);
				if (lady == null) {
					continue;
				}
				DONE.add(r.id());
				List<Voglia> all = wants();
				SCENES.add(new Scena(r, lady, s, all.get((int) Math.floorMod(r.id().getLeastSignificantBits() + day, (long) all.size())), vendor));
				CitizenAccessories.part(lady, Abito.VESTAGLIA, null, null, null, null);
				lady.gesture(Gesto.SALUTA);
				Dialogue.say(lady, r, null, vendor ? "panaru_ambulante" : "panaru_chiama", null);
				return true;
			}
		}
		return false;
	}

	/** Where the basket goes down: a step before the railing, on the balcony as it is drawn. */
	private static double[] giu(Spot s) {
		return it.trapanimafia.world.gen.Pieghe.posto(s, s.x() + 0.5 + s.dx() * 0.95, s.z() + 0.5 + s.dz() * 0.95);
	}

	/** The balcony is there as the plan says, and the way down is free to the street. */
	private static boolean clear(ServerLevel city, Spot s) {
		BlockPos feet = new BlockPos(s.x(), s.y(), s.z());
		if (!it.trapanimafia.world.Arrivo.ce(city, feet) || city.getBlockState(feet.below()).isAir() || !city.getBlockState(feet.above()).getCollisionShape(city, feet.above()).isEmpty()) {
			return false;
		}
		double[] at = giu(s);
		int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]), street = CityTerrain.streetStandY(x, z);
		if (s.y() - street < 3 || s.y() - street > 12) {
			return false;
		}
		for (int y = street; y <= s.y() + 1; y++) {
			BlockPos p = new BlockPos(x, y, z);
			if (!city.getBlockState(p).getCollisionShape(city, p).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ the scene

	/** One tick of it; false when it is over. */
	private static boolean play(ServerLevel city, Scena s) {
		s.ticks++;
		if (s.lady.isRemoved() || s.basket != null && s.basket.isRemoved() || nearest(city, s) > 96) {
			return false;
		}
		boolean pulling = s.basket != null && s.basket.moving();
		s.lady.habit(pulling ? Gesto.TIRA_CORDA : null);
		if (s.basket != null && !pulling && s.ticks % 10 == 0 && s.phase != Fase.VIA) {
			city.players().stream().filter(p -> p.distanceToSqr(s.x, s.street, s.z) < 12 * 12).findFirst().ifPresent(p -> s.lady.getLookControl().setLookAt(p));
		}
		switch (s.phase) {
			case CHIAMA -> {
				if (s.ticks > 45) {
					s.basket = PersonaggiFeature.PANARU.create(city, EntitySpawnReason.EVENT);
					if (s.basket == null) {
						return false;
					}
					s.basket.hang(s.x, s.balcony.y() + 1.05, s.z, (player, hand) -> touched(s, player, hand));
					s.basket.put(PanaruEntity.Inside.NOTE);
					if (!city.addFreshEntity(s.basket)) {
						return false;
					}
					s.basket.go(s.street + 0.05);
					s.to(Fase.CALA);
				}
			}
			case CALA -> {
				if (!pulling) {
					s.to(Fase.ASPETTA);
				}
			}
			case ASPETTA -> {
				if (s.vendor) {
					if (s.ticks > 90) {
						s.basket.put(PanaruEntity.Inside.THINGS);
						s.basket.go(99);
						s.to(Fase.SALE);
					}
				} else {
					hint(city, s);
					if (s.ticks > PATIENCE) {
						Dialogue.say(s.lady, s.who, null, "panaru_pazienza", null);
						s.basket.go(99);
						s.to(Fase.SALE);
					}
				}
			}
			case SALE -> {
				if (!pulling) {
					if (s.giver == null) {
						s.to(Fase.VIA);
					} else if (s.ticks > 60) {
						s.basket.put(PanaruEntity.Inside.THINGS);
						s.basket.go(s.street + 0.05);
						Dialogue.say(s.lady, s.who, null, "panaru_premio", null);
						s.to(Fase.PREMIO);
					}
				}
			}
			case PREMIO -> {
				if (!pulling && s.ticks > REWARD) {
					s.basket.go(99);
					s.to(Fase.VIA);
				}
			}
			case VIA -> {
				if (!pulling && s.ticks == 1 || s.ticks == 20) {
					s.lady.gesture(Gesto.SALUTA);
				}
				return pulling || s.ticks < 60;
			}
		}
		return true;
	}

	private static void hint(ServerLevel city, Scena s) {
		for (ServerPlayer p : city.players()) {
			if (p.distanceToSqr(s.x, s.street, s.z) < 7 * 7 && s.told.add(p.getUUID())) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.panaru.hint").withStyle(ChatFormatting.GOLD));
			}
		}
	}

	private static InteractionResult touched(Scena s, Player by, InteractionHand hand) {
		if (!(by instanceof ServerPlayer p) || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (s.phase == Fase.ASPETTA && !s.vendor) {
			ItemStack held = p.getMainHandItem();
			if (!held.is(s.wants.thing())) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.panaru.note", new ItemStack(s.wants.thing()).getHoverName(), s.who.identity().firstName()).withStyle(ChatFormatting.ITALIC));
				return InteractionResult.SUCCESS;
			}
			held.consume(1, p);
			s.giver = p.getUUID();
			s.basket.put(PanaruEntity.Inside.THINGS);
			s.basket.go(99);
			s.to(Fase.SALE);
			Dialogue.say(s.lady, s.who, p, "panaru_grazie", null);
			Resident.Relation rel = s.who.relation(p.getUUID());
			rel.changeAffinity(8);
			rel.changeTrust(5);
			rel.remember("panaru:" + day);
			ResidentsFeature.markDirty();
			return InteractionResult.SUCCESS;
		}
		if (s.phase == Fase.PREMIO && p.getUUID().equals(s.giver)) {
			long cents = s.wants.cents() + 200;
			EconomyService.earn(p, cents, false, "trapani_mafia.ledger.gift", s.who.displayName());
			ItemStack pastry = new ItemStack(FoodFeature.CASSATELLA);
			if (!p.getInventory().add(pastry)) {
				net.minecraft.world.Containers.dropItemStack(p.level(), p.getX(), p.getY(), p.getZ(), pastry);
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.panaru.reward", Money.format(cents), new ItemStack(FoodFeature.CASSATELLA).getHoverName()).withStyle(ChatFormatting.GREEN));
			s.basket.put(PanaruEntity.Inside.NOTHING);
			s.basket.go(99);
			s.to(Fase.VIA);
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	private static double nearest(ServerLevel city, Scena s) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : city.players()) {
			best = Math.min(best, Math.hypot(p.getX() - s.x, p.getZ() - s.z));
		}
		return best;
	}

	private static void end(Scena s) {
		SCENES.remove(s);
		if (s.basket != null) {
			s.basket.discard();
		}
		s.lady.discard(); // she goes in again
	}

	/** Whether a basket is out near a point: the vendor waits for it. */
	static boolean busy(Vec3 at, double within) {
		return SCENES.stream().anyMatch(s -> Math.hypot(s.x - at.x, s.z - at.z) < within);
	}

	/** For operators and the autotest: the nearest lady comes out now. */
	static boolean now(ServerPlayer p) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		DONE.clear();
		return city != null && start(city, p.getX(), p.getZ(), 30, false);
	}
}
