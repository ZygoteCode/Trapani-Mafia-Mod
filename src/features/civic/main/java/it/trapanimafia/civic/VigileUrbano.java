package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.Lutto;
import it.trapanimafia.events.processioni.Processioni;
import it.trapanimafia.events.processioni.Rito;
import it.trapanimafia.events.processioni.VaraEntity;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.vita.Vigili;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.TrafficDirector;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.signals.Incroci;
import it.trapanimafia.world.signals.Incroci.Incrocio;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A player in the Polizia Municipale (phase 19 [UL-44], TurnoVigile): in the busy hours the officer of a crossing without lights gives the place, the paddle,
 * the whistle and the ticket book to whoever is clean of the organisations and not looked for. In the middle, paddle in hand, the body directs the cars: who
 * sees the front or the back waits, who sees the side goes; the whistle before each change; a street left waiting too long blows its horns. With the paddle
 * one stops a car, with the ticket book one looks at its papers (in the ZTL the permit too) or at the parking ticket on a dashboard; the cars of the players
 * are looked at as the rounds do. On the days of a procession an officer asks for a hand along it. Paid by the hour, never by the ticket; three grades, the
 * cap with the second.
 */
final class VigileUrbano implements DialogueOptions.Provider {
	/** How near the middle one directs; how far from it the shift is lost; how near the vara one is on duty; ticks of work a check is worth. */
	static final double MIDDLE = 2.4, LEFT = 90, ALONG = 18;
	static final int CHECK = 120, WHISTLE = 100;
	/** How far from the church one is still on duty at a funeral. */
	static final double CHURCH = 40;

	/** A shift under way. */
	private static final class Turno {
		final long day;
		/** The crossing, or null along a procession. */
		final Incrocio at;
		final Rito rito;
		/** The church, at a funeral; null otherwise. */
		final int[] funerale;
		final String main, other;
		int ticks, points, checks, irregular;
		/** Who goes now: null before the first hand is given. */
		Boolean go;
		long since, changing, whistled = Long.MIN_VALUE / 2;
		boolean horns;
		final Set<UUID> passed = new HashSet<>();
		UUID stopped;

		Turno(long day, Incrocio at, Rito rito, int[] funerale, String main, String other) {
			this.funerale = funerale;
			this.day = day;
			this.at = at;
			this.rito = rito;
			this.main = main;
			this.other = other;
		}
	}

	private static final Map<UUID, Turno> SHIFTS = new ConcurrentHashMap<>();
	/** The last busy hours each player has done: day and hour of the start, so as not to begin again the same. */
	private static final it.trapanimafia.core.Oggi WORKED = new it.trapanimafia.core.Oggi("vigile");
	private static final Set<String> CHECKED = new HashSet<>();

	private VigileUrbano() {
	}

	static void register() {
		DialogueOptions.register(new VigileUrbano());
		UseItemCallback.EVENT.register((player, level, hand) -> player instanceof ServerPlayer p && level instanceof ServerLevel city && p.getItemInHand(hand).is(CivicFeature.FISCHIETTO)
				? whistle(city, p) : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city
				&& entity instanceof VehicleEntity v ? check(city, p, v) : InteractionResult.PASS);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 5 == 2 && !SHIFTS.isEmpty()) {
				tick(server);
			}
		});
	}

	// ------------------------------------------------------------------ the officer who gives the place

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	/** The shifts done, from the profile: {@code vigile:<shifts>}; -1 for who was never sworn in. */
	static int shifts(Profile p) {
		for (String f : p.flags()) {
			if (f.startsWith("vigile:")) {
				return Integer.parseInt(f.substring("vigile:".length()));
			}
		}
		return -1;
	}

	private static Profile withShifts(Profile p, int shifts) {
		for (String f : List.copyOf(p.flags())) {
			if (f.startsWith("vigile:")) {
				p = p.withoutFlag(f);
			}
		}
		return p.withFlag("vigile:" + shifts);
	}

	private static Rito procession() {
		for (Rito r : Rito.values()) {
			if (Processioni.running(r)) {
				return r;
			}
		}
		return null;
	}

	/** Which busy hours these are: the day and the part of it, one shift for each. */
	private static long part(long day, double hour) {
		return day * 4 + (hour < 11 ? 0 : hour < 16 ? 1 : 2);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() != Profession.VIGILE || SHIFTS.containsKey(p.getUUID())) {
			return;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (WORKED.getOrDefault(p.getUUID(), Long.MIN_VALUE) == part(day, hour)) {
			return;
		}
		Incrocio at = Vigili.crossing(r.id());
		if (at != null && Vigili.hours(day, hour) && r.activity == Activity.WORK && SHIFTS.values().stream().noneMatch(t -> at.equals(t.at))) {
			out.add(new DialogueOptions.Option("vigile_cambio", Component.translatable("trapani_mafia.vigile.opzione.incrocio"), 8));
		}
		if (procession() != null) {
			out.add(new DialogueOptions.Option("vigile_processione", Component.translatable("trapani_mafia.vigile.opzione.processione"), 9));
		}
		if (Lutto.funerale(day, hour) != null) {
			out.add(new DialogueOptions.Option("vigile_funerale", Component.translatable("trapani_mafia.vigile.opzione.funerale"), 7));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		boolean crossing = id.equals("vigile_cambio");
		boolean funeral = id.equals("vigile_funerale");
		if (!crossing && !funeral && !id.equals("vigile_processione") || r.profession() != Profession.VIGILE || SHIFTS.containsKey(p.getUUID())) {
			return null;
		}
		if (it.trapanimafia.core.Lucidita.ferma(p)) {
			return null;
		}
		Profile profile = FactionsFeature.profile(p);
		if (!TurnoVigile.admitted(profile.faction(), profile.heat())) {
			return DialogueOptions.Reply.of(say("trapani_mafia.vigile.dice.no"));
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Incrocio at = crossing ? Vigili.crossing(r.id()) : null;
		Rito rito = crossing || funeral ? null : procession();
		int[] church = funeral ? Lutto.funerale(day, CityCalendar.hour(clock)) : null;
		if (at == null && rito == null && church == null) {
			return null;
		}
		boolean first = shifts(profile) < 0;
		if (first) {
			FactionsFeature.setProfile(p, withShifts(profile, 0));
			p.sendSystemMessage(Component.translatable("trapani_mafia.vigile.giuramento").withStyle(ChatFormatting.GOLD));
		}
		String[] names = at == null ? new String[] {"", ""} : names(at);
		SHIFTS.put(p.getUUID(), new Turno(day, at, rito, church, names[0], names[1]));
		for (ItemStack tool : tools()) {
			if (!p.getInventory().add(tool)) {
				p.drop(tool, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		if (at != null) {
			Vigili.relieve(at);
			p.sendSystemMessage(Component.translatable("trapani_mafia.vigile.come", names[0], names[1]).withStyle(ChatFormatting.AQUA));
			return DialogueOptions.Reply.of(say("trapani_mafia.vigile.dice.incrocio"));
		}
		if (church != null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.vigile.come_funerale").withStyle(ChatFormatting.AQUA));
			return DialogueOptions.Reply.of(say("trapani_mafia.vigile.dice.funerale"));
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.vigile.come_processione").withStyle(ChatFormatting.AQUA));
		return DialogueOptions.Reply.of(say("trapani_mafia.vigile.dice.processione"));
	}

	/** The names of the two streets of a crossing, the main one first: read twelve blocks along each. */
	private static String[] names(Incrocio c) {
		CityRepository.Loaded data = CityRepository.get();
		String[] out = {"", ""};
		for (int k = 0; k < 2; k++) {
			double dx = k == 0 ? c.ax() : -c.az(), dz = k == 0 ? c.az() : c.ax();
			for (int side = 1; side >= -1 && out[k].isEmpty(); side -= 2) {
				CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, c.x() + 0.5 + dx * 14 * side, c.z() + 0.5 + dz * 14 * side, 6);
				if (hit != null && hit.name() != null) {
					out[k] = hit.name();
				}
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ the tools

	private static ItemStack named(net.minecraft.world.item.Item item, String key) {
		ItemStack s = new ItemStack(item);
		s.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.vigile.attrezzo." + key).withStyle(ChatFormatting.WHITE));
		return s;
	}

	static List<ItemStack> tools() {
		return List.of(named(PersonaggiFeature.item(Accessorio.PALETTA_VIGILE), "paletta"), named(CivicFeature.FISCHIETTO, "fischietto"), named(CivicFeature.BLOCCHETTO_VERBALI, "blocchetto"));
	}

	private static void takeBack(ServerPlayer p) {
		for (ItemStack tool : tools()) {
			for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++) {
				if (ItemStack.isSameItemSameComponents(p.getInventory().getItem(slot), tool)) {
					p.getInventory().setItem(slot, ItemStack.EMPTY);
				}
			}
		}
	}

	private static InteractionResult whistle(ServerLevel city, ServerPlayer p) {
		Turno t = SHIFTS.get(p.getUUID());
		if (p.getCooldowns().isOnCooldown(p.getMainHandItem())) {
			return InteractionResult.PASS;
		}
		city.playSound(null, p.blockPosition(), PersonaggiFeature.FISCHIETTO, SoundSource.PLAYERS, 1.0f, 1.0f);
		p.getCooldowns().addCooldown(new ItemStack(CivicFeature.FISCHIETTO), 20);
		if (t != null) {
			t.whistled = city.getGameTime();
		}
		return InteractionResult.SUCCESS;
	}

	// ------------------------------------------------------------------ in the middle of the crossing

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Iterator<Map.Entry<UUID, Turno>> it = SHIFTS.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<UUID, Turno> e = it.next();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			Turno t = e.getValue();
			if (p == null || p.level() != city) {
				if (t.at != null) {
					Vigili.back(t.at);
				}
				if (p != null) {
					takeBack(p);
				}
				it.remove();
				continue;
			}
			boolean over = t.ticks >= TurnoVigile.SHIFT || day != t.day || (t.at != null ? !Vigili.hours(day, hour) || Math.hypot(p.getX() - t.at.x(), p.getZ() - t.at.z()) > LEFT
					: t.funerale != null ? Lutto.funerale(day, hour) == null : !Processioni.running(t.rito));
			if (over) {
				it.remove();
				finish(p, t, part(day, hour));
				continue;
			}
			if (t.at != null) {
				crossing(city, p, t);
			} else if (t.funerale != null) {
				funerale(city, p, t);
			} else if (beside(p, t.rito)) {
				t.ticks += 5;
				if (t.ticks % 100 == 0) {
					t.points++;
					p.sendOverlayMessage(Component.translatable("trapani_mafia.vigile.lungo", t.ticks * 100 / TurnoVigile.SHIFT));
				}
			}
		}
	}

	/** Before the church of a funeral: whoever stands there with the paddle keeps the street quiet, and the cars wait while the people go in and come out. Nothing is counted, nothing is said. */
	private static void funerale(ServerLevel city, ServerPlayer p, Turno t) {
		if (Math.hypot(p.getX() - t.funerale[0], p.getZ() - t.funerale[1]) > CHURCH) {
			return;
		}
		t.ticks += 5;
		if (t.ticks % 20 == 0 && (p.getMainHandItem().is(PersonaggiFeature.item(Accessorio.PALETTA_VIGILE)) || p.getOffhandItem().is(PersonaggiFeature.item(Accessorio.PALETTA_VIGILE)))) {
			for (VehicleEntity v : city.getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(14, 4, 14), VehicleEntity::isTraffic)) {
				TrafficDirector.get().hold(v, city.getGameTime() + 60);
			}
		}
	}

	/** Whether one walks by a vara of a procession: the crowd kept off, the crossings closed as it comes. */
	private static boolean beside(ServerPlayer p, Rito rito) {
		for (int k = 0; k < 24; k++) {
			VaraEntity v = Processioni.vara(rito, k);
			if (v != null && v.distanceTo(p) <= ALONG) {
				return true;
			}
		}
		return false;
	}

	private static void crossing(ServerLevel city, ServerPlayer p, Turno t) {
		long now = city.getGameTime();
		boolean there = Math.hypot(p.getX() - t.at.x() - 0.5, p.getZ() - t.at.z() - 0.5) <= MIDDLE && p.getMainHandItem().is(PersonaggiFeature.item(Accessorio.PALETTA_VIGILE))
				|| Math.hypot(p.getX() - t.at.x() - 0.5, p.getZ() - t.at.z() - 0.5) <= MIDDLE && p.getOffhandItem().is(PersonaggiFeature.item(Accessorio.PALETTA_VIGILE));
		if (!there) {
			Vigili.leave(t.at);
			return;
		}
		t.ticks += 5;
		boolean next = TurnoVigile.mainGoes(p.getYRot(), t.at.ax(), t.at.az(), t.go == null || t.go);
		int seconds = (int) ((now - t.since) / 20);
		if (t.go == null) {
			t.go = next;
			t.since = now;
			t.changing = now + Incroci.CHANGE * 20L;
		} else if (next != t.go) {
			TurnoVigile.Cambio c = TurnoVigile.judge(seconds);
			t.points += TurnoVigile.points(c, now - t.whistled <= WHISTLE);
			t.go = next;
			t.since = now;
			t.changing = now + Incroci.CHANGE * 20L;
			t.horns = false;
			p.sendSystemMessage(Component.translatable("trapani_mafia.vigile.cambio." + c.name().toLowerCase(Locale.ROOT), seconds)
					.withStyle(c == TurnoVigile.Cambio.GIUSTO ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
			seconds = 0;
		}
		Vigili.direct(t.at, now < t.changing ? null : t.go);
		String goes = t.go ? t.main : t.other, waits = t.go ? t.other : t.main;
		if (now % 20 < 5) {
			p.sendOverlayMessage(now < t.changing ? Component.translatable("trapani_mafia.vigile.fermi") : Component.translatable("trapani_mafia.vigile.passa", goes, seconds, waits));
		}
		// who waits too long says so
		if (seconds > TurnoVigile.HORNS && !t.horns) {
			t.horns = true;
			city.playSound(null, t.at.x() + (t.go ? -t.at.az() : t.at.ax()) * 12, p.getY(), t.at.z() + (t.go ? t.at.ax() : t.at.az()) * 12, VehiclesFeature.CLACSON, SoundSource.NEUTRAL, 1.4f, 0.95f);
			p.sendSystemMessage(Component.translatable("trapani_mafia.vigile.clacson", waits).withStyle(ChatFormatting.RED));
		}
		if (now % 20 < 5) {
			for (VehicleEntity v : city.getEntitiesOfClass(VehicleEntity.class, new AABB(t.at.x() - 4, p.getY() - 3, t.at.z() - 4, t.at.x() + 5, p.getY() + 4, t.at.z() + 5))) {
				if (v.isTraffic()) {
					t.passed.add(v.getUUID());
				}
			}
		}
	}

	// ------------------------------------------------------------------ the papers and the parking tickets

	private static InteractionResult check(ServerLevel city, ServerPlayer p, VehicleEntity v) {
		Turno t = SHIFTS.get(p.getUUID());
		boolean paddle = p.getMainHandItem().is(PersonaggiFeature.item(Accessorio.PALETTA_VIGILE)), book = p.getMainHandItem().is(CivicFeature.BLOCCHETTO_VERBALI);
		if (t == null || !paddle && !book) {
			return InteractionResult.PASS;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (paddle) {
			if (v.isTraffic() && !v.kind().bus() && TrafficDirector.get().hold(v, city.getGameTime() + 400)) {
				t.stopped = v.getUUID();
				p.sendOverlayMessage(Component.translatable("trapani_mafia.vigile.alt"));
			}
			return InteractionResult.SUCCESS;
		}
		if (v.owner() != null) {
			ServerPlayer owner = city.getServer().getPlayerList().getPlayer(v.owner());
			String kind = owner == null || owner == p || v.isVehicle() ? null : Sosta.inspect(city, v, owner);
			note(city, p, t, v, day, kind == null ? "sosta.in_regola" : "giocatore." + kind, kind != null);
			return InteractionResult.SUCCESS;
		}
		CityRepository.Loaded data = CityRepository.get();
		CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, v.getX(), v.getZ(), 10);
		if (v.isTraffic()) {
			if (!v.getUUID().equals(t.stopped)) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.vigile.prima_alt"));
				return InteractionResult.SUCCESS;
			}
			boolean zone = hit != null && ZTL.active(day, hour) && ZTL.inside(hit.road().flags(), hit.name());
			TurnoVigile.Controllo c = TurnoVigile.papers(v.getUUID().getLeastSignificantBits(), day, zone);
			note(city, p, t, v, day, (zone ? "ztl." : "documenti.") + c.name().toLowerCase(Locale.ROOT), !c.regular());
			TrafficDirector.get().release(v);
			t.stopped = null;
			return InteractionResult.SUCCESS;
		}
		if (v.isParked()) {
			boolean blue = data != null && Sosta.blue(data, hit), paid = SostaPagamento.paid(day, hour);
			TurnoVigile.Controllo c = TurnoVigile.parked(v.getUUID().getLeastSignificantBits(), day * 24 + (long) hour, blue && paid);
			note(city, p, t, v, day, blue ? "sosta." + c.name().toLowerCase(Locale.ROOT) : "sosta.libera", !c.regular());
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	/** What a check found, written in the book: worth some minutes of the shift, once a day for a car. */
	private static void note(ServerLevel city, ServerPlayer p, Turno t, Entity car, long day, String key, boolean irregular) {
		p.sendSystemMessage(Component.translatable("trapani_mafia.vigile.controllo." + key).withStyle(irregular ? ChatFormatting.GOLD : ChatFormatting.GRAY));
		if (CHECKED.size() > 2_000) {
			CHECKED.clear();
		}
		if (CHECKED.add(car.getUUID() + "@" + day)) {
			t.checks++;
			t.irregular += irregular ? 1 : 0;
			t.ticks += CHECK;
			city.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, irregular ? 0.85f : 1.3f);
		}
	}

	/** The end of the shift: the hours paid by the Comune, the esteem, the grade and the cap that comes with the second. */
	private static void finish(ServerPlayer p, Turno t, long part) {
		if (t.at != null) {
			Vigili.back(t.at);
		}
		takeBack(p);
		if (t.ticks < TurnoVigile.PAID_FROM) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.vigile.lasciato").withStyle(ChatFormatting.GRAY));
			return;
		}
		WORKED.put(p.getUUID(), part);
		Profile profile = FactionsFeature.profile(p);
		int before = Math.max(0, shifts(profile)), grade = TurnoVigile.grade(before);
		long pay = TurnoVigile.pay(grade, t.ticks);
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.turno_vigile", "trapani_mafia.controparte.polizia_municipale");
		boolean counts = TurnoVigile.counts(t.ticks, t.funerale != null ? TurnoVigile.COUNTS : t.points, t.checks);
		Profile after = withShifts(FactionsFeature.profile(p), counts ? before + 1 : before);
		FactionsFeature.setProfile(p, counts ? after.withReputation(Profile.CITY, 1).withReputation(Profile.JUSTICE, 1) : after);
		p.sendSystemMessage((t.at != null ? Component.translatable("trapani_mafia.vigile.finito", Money.format(pay), t.passed.size(), t.points, t.checks, t.irregular)
				: Component.translatable(t.funerale != null ? "trapani_mafia.vigile.finito_funerale" : "trapani_mafia.vigile.finito_processione", Money.format(pay))).withStyle(t.funerale != null ? ChatFormatting.GRAY : ChatFormatting.GREEN));
		int next = TurnoVigile.grade(counts ? before + 1 : before);
		if (next > grade) {
			if (next == 1) {
				ItemStack cap = new ItemStack(PersonaggiFeature.item(Accessorio.BERRETTO_VIGILE));
				if (!p.getInventory().add(cap)) {
					p.drop(cap, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.vigile.grado." + TurnoVigile.GRADES[next]).withStyle(ChatFormatting.GOLD));
		}
	}
}
