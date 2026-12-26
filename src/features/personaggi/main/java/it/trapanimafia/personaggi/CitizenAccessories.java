package it.trapanimafia.personaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.personaggi.Abitudini.Abitudine;
import it.trapanimafia.phone.PhoneFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Aspetto;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Visitors;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Fair;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Looks after the citizens near the players as their habits say ({@link Abitudini}): every two seconds, what is on the head and in the hands, changed only when it
 * differs, what the hands keep doing, and now and then something done once; and whoever stands about beside somebody talks with them. Nothing is ever dropped.
 */
public final class CitizenAccessories {
	static final int PERIOD = 40;
	/** How near a player a citizen must be, in blocks: the citizens exist only near the players. */
	static final double RANGE = 64;
	/** How near two people stand to talk, in blocks. */
	private static final double BESIDE = 2.7;

	private CitizenAccessories() {
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % PERIOD != 21) {
			return;
		}
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		Set<UUID> seen = new HashSet<>();
		List<CittadinoEntity> about = new ArrayList<>();
		for (ServerPlayer p : city.players()) {
			about.addAll(city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(RANGE), x -> seen.add(x.getUUID())));
		}
		List<CittadinoEntity> idle = new ArrayList<>();
		for (CittadinoEntity e : about) {
			dress(e);
			if (idle(e)) {
				idle.add(e);
			}
		}
		gather(idle, city.getGameTime() / 100);
	}

	/** What the habits of a citizen say for this moment; null when it is not somebody of the town, or has a part in an event. */
	public static Abitudine habits(CittadinoEntity e) {
		Resident r = e.resident();
		if (r == null || e.occasion() != null) {
			return null;
		}
		long clock = e.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Abitudini.Momento now = new Abitudini.Momento(r.profession(), e.activity(), r.identity().female(), r.identity().age(), r.identity().index(), e.seated(), e.arrived(),
				Aspetto.weather(NameDays.dayOfYear(CityCalendar.cycleDay(day))), CityCalendar.weekday(day) == 6, CityCalendar.hour(clock), e.level().getGameTime() / 600,
				CityCalendar.festa(day), e.level().isRainingAt(e.blockPosition().above(2)));
		Fair.Stall stall = e.activity() == Activity.WORK && r.onDuty && e.arrived() ? Fair.stall(r.targetX, r.targetZ) : null;
		if (e.arrived() && it.trapanimafia.personaggi.vita.Scalo.lavora(r, day, CityCalendar.hour(clock))) {
			return Abitudine.does(Accessorio.MARTELLETTO, it.trapanimafia.residents.model.Gesto.BATTE_FILTRO); // three blows on the wood, and one looks at it
		}
		return stall == null ? Abitudini.of(now) : Abitudini.stall(stall.goods(), now);
	}

	/** A part given by another feature for the day, by who it is: what on the head and what in the hand, either null; null for nothing (phase 16: the school trip). */
	public static volatile java.util.function.Function<java.util.UUID, Accessorio[]> part = id -> null;

	/** Who else has a suitcase now, by who they are and the clock: those of the towns who come home for the holidays (phase 20 [PV-16]). */
	public static volatile java.util.function.BiPredicate<java.util.UUID, Long> valigia = (id, clock) -> false;

	/** What it should have on the head, in the right hand and in the left one now. */
	public static ItemStack[] things(CittadinoEntity e, Abitudine habits) {
		Accessorio[] given = e.residentId() == null ? null : part.apply(e.residentId());
		if (given != null) {
			return new ItemStack[] {given[0] != null ? stack(given[0]) : stack(habits.head()), given[1] != null ? stack(given[1]) : stack(habits.hand()), ItemStack.EMPTY};
		}
		ItemStack hand = habits.telephone() ? new ItemStack(PhoneFeature.TELEFONO) : habits.food() != null ? cibo(habits.food()) : stack(habits.hand());
		// a traveller between the train and the hotel has the suitcase
		if (Visitors.carrying(e.residentId(), CityCalendar.hour(e.level().getOverworldClockTime())) || e.residentId() != null && e.resident() != null && valigia.test(e.residentId(), e.level().getOverworldClockTime())) {
			int which = Math.floorMod(e.resident().identity().index(), 4);
			hand = which == 3 ? stack(Accessorio.TROLLEY) : new ItemStack(it.trapanimafia.arredi.ArrediInterni.all().get("valigia_" + new String[] {"rosso", "azzurro", "grigio"}[which]));
		}
		Accessorio head = habits.head() == Accessorio.BERRETTO_MIMETICO || habits.head() == Accessorio.FEZ_BERSAGLIERE ? it.trapanimafia.residents.model.Vestire.aviere(e.resident()) ? Accessorio.BUSTINA_AVIERE : habits.head() : habits.head();
		return new ItemStack[] {stack(head), hand, stack(habits.other())};
	}

	/** Something to eat, by its name. */
	public static ItemStack cibo(String food) {
		return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id(food)));
	}

	private static ItemStack stack(Accessorio thing) {
		return thing == null ? ItemStack.EMPTY : new ItemStack(PersonaggiFeature.item(thing));
	}

	public static void dress(CittadinoEntity e) {
		// on foot in the aisle of a bus: the hands to the rail (phase 16)
		if (e.getVehicle() instanceof it.trapanimafia.residents.entity.InPiedi aisle && aisle.standing(e)) {
			put(e, EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			put(e, EquipmentSlot.OFFHAND, ItemStack.EMPTY);
			e.habit(it.trapanimafia.residents.model.Gesto.REGGE);
			return;
		}
		Abitudine habits = habits(e);
		if (habits == null) {
			return;
		}
		if (e.arrived()) {
			e.dress();
		}
		ItemStack[] things = things(e, habits);
		if (e.carrozzina()) { // the hands are for the wheels
			things[1] = things[2] = ItemStack.EMPTY;
			habits = null;
		}
		put(e, EquipmentSlot.HEAD, things[0]);
		put(e, EquipmentSlot.MAINHAND, things[1]);
		put(e, EquipmentSlot.OFFHAND, things[2]);
		if (habits == null) {
			e.habit(null);
			return;
		}
		e.habit(habits.habit());
		if (habits.act() != null && !e.speaking() && e.getNavigation().isDone() && e.getRandom().nextInt(6) == 0) {
			e.gesture(habits.act());
		}
	}

	/**
	 * Gives a citizen a part in something (a procession, the band, a day of volunteers): the clothes, the things and what the hands do, until {@link #release}. With one's own
	 * clothes and nothing else it only means that this is no moment for jokes. Any of the things may be null.
	 */
	public static void part(CittadinoEntity e, Abito dress, Accessorio head, Accessorio hand, Accessorio other, Gesto habit) {
		if (e.occasion() != dress) {
			e.wear(dress);
		}
		put(e, EquipmentSlot.HEAD, stack(head));
		put(e, EquipmentSlot.MAINHAND, stack(hand));
		put(e, EquipmentSlot.OFFHAND, stack(other));
		e.habit(habit);
	}

	/** Puts in the right hand of who has a part something that is not among their things: the dish the waiter brings. */
	public static void carry(CittadinoEntity e, ItemStack what) {
		put(e, EquipmentSlot.MAINHAND, what.copyWithCount(1));
	}

	/** The part is over: the habits take care of the rest. */
	public static void release(CittadinoEntity e) {
		e.wear(null);
	}

	// ------------------------------------------------------------------ in company

	/** Whether somebody has nothing in hand and nowhere to go: good company. */
	private static boolean idle(CittadinoEntity e) {
		Activity a = e.activity();
		return e.occasion() == null && e.resident() != null && (a == Activity.PASSEGGIATA || a == Activity.BAR || a == Activity.MARKET || a == Activity.VISIT || a == Activity.CHURCH && !e.arrived() || a == Activity.FRESCO || a == Activity.RESTAURANT)
				&& e.getNavigation().isDone() && !e.speaking() && e.following() == null && (e.hands().habit() == null || e.hands().habit().free() || e.hands().habit() == Gesto.CHIACCHIERA) && e.getMainHandItem().isEmpty();
	}

	/** Two by two, whoever stands beside somebody turns to them: one talks and the other listens, by turns. */
	private static void gather(List<CittadinoEntity> idle, long beat) {
		Set<CittadinoEntity> taken = new HashSet<>();
		for (CittadinoEntity a : idle) {
			if (taken.contains(a)) {
				continue;
			}
			CittadinoEntity near = null;
			for (CittadinoEntity b : idle) {
				if (b != a && !taken.contains(b) && a.distanceToSqr(b) < BESIDE * BESIDE && (near == null || a.distanceToSqr(b) < a.distanceToSqr(near))) {
					near = b;
				}
			}
			if (near == null) {
				continue;
			}
			taken.add(a);
			taken.add(near);
			boolean first = Math.floorMod(beat + a.getId() + near.getId(), 2) == 0;
			CittadinoEntity talks = first ? a : near, listens = first ? near : a;
			talks.face(listens, PERIOD + 10);
			listens.face(talks, PERIOD + 10);
			talks.habit(Gesto.CHIACCHIERA);
			listens.habit(listens.seated() ? Gesto.GINOCCHIA : listens.resident().identity().age() >= 60 ? Gesto.MANI_DIETRO : Gesto.BRACCIA_CONSERTE);
			int what = talks.getRandom().nextInt(9);
			if (what < 2) {
				talks.gesture(what == 0 ? Gesto.MANO_A_CARCIOFO : Gesto.INDICA);
			} else if (what < 5) {
				listens.gesture(what == 2 ? Gesto.NZU : Gesto.RIDE);
			}
		}
	}

	private static void put(CittadinoEntity e, EquipmentSlot slot, ItemStack want) {
		ItemStack has = e.getItemBySlot(slot);
		if (has.isEmpty() && want.isEmpty() || !has.isEmpty() && !want.isEmpty() && ItemStack.isSameItem(has, want)) {
			return;
		}
		e.setItemSlot(slot, want);
		e.setDropChance(slot, 0f);
	}
}
