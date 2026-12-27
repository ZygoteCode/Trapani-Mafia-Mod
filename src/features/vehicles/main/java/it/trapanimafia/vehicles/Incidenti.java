package it.trapanimafia.vehicles;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.dialogue.Voci;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The minor crashes (phase 19 [UL-24]). When the vehicle of a player knocks into a car of the traffic or one parked, the knock is weighed
 * ({@link IncidenteLieve}): a kiss of the bumpers is nothing; otherwise the thud, the damage, the other car stopped with the hazard lights and the triangle,
 * its driver out by the door. With them one fills in the friendly report (the CAI form, on paper in the pocket with the box of what happened), or calls
 * the vigile, who writes the ticket of whoever caused it; the insurance does the rest, the class of merit two worse for whoever was at fault, the damage
 * paid back to whoever was not. A light injury brings the vigile by itself; nobody is ever badly hurt. Who drives off after causing it leaves without
 * stopping: the other took the plate, the ticket comes home. A parked car that was hit wants a note on its windscreen. Now and then two cars of the
 * traffic bump into each other near a player: they stand with the hazard lights, the two drivers argue between them, the vigile comes, then all goes on.
 */
public final class Incidenti implements DialogueOptions.Provider {
	/** Who writes the tickets of the town (the civic feature): the player, the kind, the street, the amount. */
	public interface Verbale {
		void issue(ServerPlayer p, String kind, String street, long cents);
	}

	public static final List<Verbale> TICKETS = new CopyOnWriteArrayList<>();

	/** Who looks after somebody who has got a knock in a crash (phase 27 [OS-31]). */
	@FunctionalInterface
	public interface Ferito {
		void fatto(ServerLevel level, UUID who, double x, double z);
	}

	public static volatile Ferito ferito = (level, who, x, z) -> {
	};
	public static final SoundEvent TAMPONAMENTO = TrapaniSounds.register("tamponamento");
	static final AttachmentType<Integer> CLASSE = AttachmentRegistry.create(TrapaniIds.id("classe_merito"), b -> b.persistent(Codec.INT).copyOnDeath());
	public static Item CAI;

	static final double FLEE = 40, TALK = 8;
	static final int VIGILE_TICKS = 900, WAIT_TICKS = 4800, AFTER = 160, SCENE_TICKS = 2400, SCENE_VIGILE = 700, PIN = 9000;

	/** What a crash one has caused costs, by the policy of the vehicle one was driving (phase 32 [AD-16]): told when it is settled. */
	public interface Polizza {
		void paga(ServerPlayer p, UUID vehicle, int danno, IncidenteLieve.Colpa colpa);
	}

	public static volatile Polizza polizza;

	/** A crash of a player under way. */
	static final class Sinistro {
		/** What the player was driving. */
		UUID mio;
		final UUID player;
		final VehicleEntity other;
		final UUID driver;
		final IncidenteLieve.Colpa colpa;
		final IncidenteLieve.Esito esito;
		final int casella, danno;
		final String street, kind, otherKind;
		final double x, y, z;
		final long started, day;
		final boolean parked;
		UUID vigile;
		long called = -1, closing = -1;
		boolean apologised;

		Sinistro(UUID player, VehicleEntity other, UUID driver, IncidenteLieve.Colpa colpa, IncidenteLieve.Esito esito, int casella, int danno, String street, String kind,
				 String otherKind, double x, double y, double z, long started, long day, boolean parked) {
			this.player = player;
			this.other = other;
			this.driver = driver;
			this.colpa = colpa;
			this.esito = esito;
			this.casella = casella;
			this.danno = danno;
			this.street = street;
			this.kind = kind;
			this.otherKind = otherKind;
			this.x = x;
			this.y = y;
			this.z = z;
			this.started = started;
			this.day = day;
			this.parked = parked;
		}
	}

	/** Two cars of the traffic that bumped into each other: the cars, the drivers, the vigile, where and since when. */
	static final class Scena {
		final VehicleEntity a, b;
		final UUID ra, rb;
		final String street;
		final double x, z;
		final long started;
		UUID vigile;

		Scena(VehicleEntity a, VehicleEntity b, UUID ra, UUID rb, String street, double x, double z, long started) {
			this.a = a;
			this.b = b;
			this.ra = ra;
			this.rb = rb;
			this.street = street;
			this.x = x;
			this.z = z;
			this.started = started;
		}
	}

	private static final Map<UUID, Sinistro> OPEN = new ConcurrentHashMap<>();
	private static final List<Scena> SCENES = new CopyOnWriteArrayList<>();
	private static final Map<UUID, Long> LAST = new HashMap<>();

	private Incidenti() {
	}

	static void register() {
		CAI = TrapaniItems.register("constatazione_amichevole", Item::new, new Item.Properties().stacksTo(16));
		DialogueOptions.register(new Incidenti());
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> player instanceof ServerPlayer sp && entity instanceof VehicleEntity v && note(sp, v)
				? InteractionResult.SUCCESS : InteractionResult.PASS);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 10 == 7) {
				tick(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			OPEN.clear();
			SCENES.clear();
			LAST.clear();
		});
	}

	// ------------------------------------------------------------------ who knows what

	/** Whether a stopped car belongs to a crash under way. */
	static boolean active(VehicleEntity v) {
		for (Sinistro s : OPEN.values()) {
			if (s.other == v) {
				return true;
			}
		}
		for (Scena s : SCENES) {
			if (s.a == v || s.b == v) {
				return true;
			}
		}
		return false;
	}

	/** The streets where cars stand after a crash now: for the «Viabilità» app. */
	public static List<String> streets() {
		List<String> out = new ArrayList<>();
		for (Sinistro s : OPEN.values()) {
			if (!s.parked && !s.street.isEmpty() && !out.contains(s.street)) {
				out.add(s.street);
			}
		}
		for (Scena s : SCENES) {
			if (!s.street.isEmpty() && !out.contains(s.street)) {
				out.add(s.street);
			}
		}
		return out;
	}

	public static int classe(ServerPlayer p) {
		return p.getAttachedOrElse(CLASSE, IncidenteLieve.START);
	}

	private static String street(double x, double z) {
		CityRepository.Loaded city = CityRepository.get();
		CityLocator.StreetHit hit = city == null ? null : CityLocator.nearestStreet(city, x, z, 24);
		return hit == null ? "" : hit.name();
	}

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	// ------------------------------------------------------------------ the knock

	/** Called by a vehicle a player drives: whether it is touching another, and with what. */
	static void check(ServerPlayer driver, VehicleEntity mine) {
		if (OPEN.containsKey(driver.getUUID()) || mine.kind().pedals() || !(mine.level() instanceof ServerLevel level) || level != TrapaniWorld.level(level.getServer())) {
			return;
		}
		long now = level.getGameTime();
		Long last = LAST.get(driver.getUUID());
		if (last != null && now - last < 100) {
			return;
		}
		for (VehicleEntity other : level.getEntitiesOfClass(VehicleEntity.class, mine.getBoundingBox().inflate(0.25), v -> v != mine && !v.isIncident() && !v.isSchool() && !v.kind().pedals()
				&& (v.isParked() || v.isTraffic() && !v.kind().bus() && !v.isTaxi() && !v.isSeller()))) {
			double kmh = Patente.kmh(Math.hypot(mine.paceX() - other.paceX(), mine.paceZ() - other.paceZ()));
			LAST.put(driver.getUUID(), now);
			crash(driver, mine, other, kmh, level);
			return;
		}
	}

	private static void crash(ServerPlayer p, VehicleEntity mine, VehicleEntity other, double kmh, ServerLevel level) {
		IncidenteLieve.Esito esito = IncidenteLieve.esito(kmh, p.getRandom().nextDouble());
		if (esito == IncidenteLieve.Esito.NULLA) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.incidente.bacio"));
			return;
		}
		boolean parked = other.isParked();
		IncidenteLieve.Colpa colpa = parked ? IncidenteLieve.Colpa.A
				: IncidenteLieve.colpa(mine.getX(), mine.getZ(), mine.paceX(), mine.paceZ(), other.getX(), other.getZ(), other.paceX(), other.paceZ());
		int casella = colpa == IncidenteLieve.Colpa.CONCORSO ? IncidenteLieve.PRECEDENZA : IncidenteLieve.casella(IncidenteLieve.sameWay(mine.getYRot(), other.getYRot()));
		int danno = IncidenteLieve.danno(kmh);
		level.playSound(null, mine.blockPosition(), TAMPONAMENTO, SoundSource.NEUTRAL, 1f, 0.9f + p.getRandom().nextFloat() * 0.2f);
		mine.damage(danno, p);
		long now = level.getGameTime(), day = CityCalendar.day(level.getOverworldClockTime());
		String street = street(mine.getX(), mine.getZ());
		UUID driver = null;
		if (!parked) {
			TrafficDirector.get().hold(other, now + PIN);
			other.setIncident(true);
			other.putTriangle();
			Resident r = someone(level, now, null);
			if (r != null) {
				CittadinoEntity e = ResidentsFeature.director().materializeAt(level, r, beside(other), PIN);
				driver = e == null ? null : r.id();
			}
		}
		Sinistro s = new Sinistro(p.getUUID(), other, driver, colpa, esito, casella, danno, street, mine.kind().nameKey(), other.kind().nameKey(), mine.getX(), mine.getY(),
				mine.getZ(), now, day, parked);
		s.mio = p.getUUID().equals(mine.owner()) ? mine.getUUID() : null;
		OPEN.put(p.getUUID(), s);
		String key = parked ? "trapani_mafia.incidente.sosta" : switch (colpa) {
			case A -> "trapani_mafia.incidente.tuo";
			case B -> "trapani_mafia.incidente.suo";
			case CONCORSO -> "trapani_mafia.incidente.entrambi";
		};
		p.sendSystemMessage(Component.translatable(key, street).withStyle(ChatFormatting.GOLD));
		if (esito == IncidenteLieve.Esito.FERITO_LIEVE && !parked) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.incidente.ferito").withStyle(ChatFormatting.YELLOW));
			call(level, s);
			if (s.driver != null) {
				ferito.fatto(level, s.driver, mine.getX(), mine.getZ());
			}
		}
		Voci.nasce("trapani_mafia.voce.tamponamento", (int) mine.getX(), (int) mine.getZ(), day, street);
	}

	/** Beside a car, on the side of the kerb, where its driver gets out. */
	private static BlockPos beside(VehicleEntity v) {
		double yaw = Math.toRadians(v.getYRot());
		return BlockPos.containing(v.getX() - Math.cos(yaw) * 2, v.getY(), v.getZ() - Math.sin(yaw) * 2);
	}

	/** Somebody of the town of driving age who is not about now, the same for the same moment; of a trade when one is given. */
	private static Resident someone(ServerLevel level, long seed, Profession trade) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		PopulationDirector director = ResidentsFeature.director();
		List<Resident> fit = new ArrayList<>();
		for (Resident r : census.residents()) {
			int age = r.identity().age();
			if (r.alive && age >= 20 && age <= 76 && r.faction.isEmpty() && director.entityOf(r.id()) == null && (trade == null ? r.profession() != Profession.BAMBINO
					&& r.profession() != Profession.TURISTA : r.profession() == trade)) {
				fit.add(r);
			}
		}
		return fit.isEmpty() ? null : fit.get((int) Math.floorMod(CityHash.mix(seed), (long) fit.size()));
	}

	/** The vigile of the Polizia Municipale walks to the crash from the end of the street. */
	private static UUID vigile(ServerLevel level, double x, double z, long now) {
		Resident r = someone(level, now ^ 0x51611EL, Profession.VIGILE);
		if (r == null) {
			return null;
		}
		CittadinoEntity e = ResidentsFeature.director().materializeAt(level, r, BlockPos.containing(x + 12, 64, z + 9), PIN);
		if (e == null) {
			return null;
		}
		e.setTarget((int) Math.floor(x), (int) Math.floor(z), Activity.WORK, 1);
		return r.id();
	}

	private static void call(ServerLevel level, Sinistro s) {
		if (s.vigile == null) {
			s.vigile = vigile(level, s.x, s.z, level.getGameTime());
			s.called = level.getGameTime();
		}
	}

	// ------------------------------------------------------------------ what one says with the other driver

	private static Sinistro with(ServerPlayer p, CittadinoEntity npc, Resident r) {
		Sinistro s = OPEN.get(p.getUUID());
		return s != null && s.closing < 0 && r.id().equals(s.driver) && npc.distanceTo(p) <= TALK ? s : null;
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return with(p, npc, r) != null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Sinistro s = with(p, npc, r);
		if (s == null) {
			return;
		}
		out.add(new DialogueOptions.Option("incidente_cai", Component.translatable("trapani_mafia.incidente.opzione.cai"), 3));
		if (s.vigile == null) {
			out.add(new DialogueOptions.Option("incidente_vigili", Component.translatable("trapani_mafia.incidente.opzione.vigili"), 4));
		}
		if (s.colpa != IncidenteLieve.Colpa.B && !s.apologised) {
			out.add(new DialogueOptions.Option("incidente_scuse", Component.translatable("trapani_mafia.incidente.opzione.scuse"), 5));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("incidente_")) {
			return null;
		}
		Sinistro s = with(p, npc, r);
		if (s == null) {
			return new DialogueOptions.Reply(null, true);
		}
		switch (id) {
			case "incidente_cai" -> {
				settle(p, s, false);
				return new DialogueOptions.Reply(say("trapani_mafia.incidente.dice.cai_" + s.colpa.name().toLowerCase(Locale.ROOT)), true);
			}
			case "incidente_vigili" -> {
				call((ServerLevel) npc.level(), s);
				return DialogueOptions.Reply.of(say("trapani_mafia.incidente.dice.vigili"));
			}
			case "incidente_scuse" -> {
				s.apologised = true;
				r.relation(p.getUUID()).changeAffinity(1);
				ResidentsFeature.markDirty();
				return DialogueOptions.Reply.of(say("trapani_mafia.incidente.dice.scuse"));
			}
			default -> {
				return null;
			}
		}
	}

	/** A note with one's name under the wiper of the parked car that was hit: the crash is settled as one at fault. */
	private static boolean note(ServerPlayer p, VehicleEntity v) {
		Sinistro s = OPEN.get(p.getUUID());
		if (s == null || !s.parked || s.other != v || s.closing >= 0) {
			return false;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.incidente.biglietto").withStyle(ChatFormatting.GREEN));
		settle(p, s, false);
		return true;
	}

	/** The crash settled: the form in the pocket, the insurance, the ticket of the vigile when he wrote one. */
	private static void settle(ServerPlayer p, Sinistro s, boolean byVigile) {
		s.closing = p.level().getGameTime();
		if (!s.parked) {
			give(p, form(p, s));
		}
		int before = classe(p), after = IncidenteLieve.classe(before, s.colpa);
		if (after != before) {
			p.setAttached(CLASSE, after);
			p.sendSystemMessage(Component.translatable("trapani_mafia.incidente.malus", before, after).withStyle(ChatFormatting.GOLD));
		}
		long back = IncidenteLieve.risarcimento(s.danno, s.colpa);
		if (back > 0) {
			EconomyService.earn(p, back, false, "trapani_mafia.ledger.risarcimento_danno", "trapani_mafia.controparte.assicurazione");
			p.sendSystemMessage(Component.translatable("trapani_mafia.incidente.risarcito", Money.format(back)).withStyle(ChatFormatting.GREEN));
		}
		if (polizza != null && s.colpa != IncidenteLieve.Colpa.B && s.mio != null) {
			polizza.paga(p, s.mio, s.danno, s.colpa);
		}
		if (byVigile) {
			if (s.colpa == IncidenteLieve.Colpa.B) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.incidente.verbale_altro").withStyle(ChatFormatting.AQUA));
			} else {
				long fine = IncidenteLieve.multa(s.casella);
				for (Verbale t : TICKETS) {
					t.issue(p, s.casella == IncidenteLieve.TAMPONAVA ? "tamponamento" : "precedenza", s.street, fine);
				}
			}
		}
	}

	/** The friendly report on paper: where and when, the two vehicles, the box of whoever caused it, both signatures. */
	private static ItemStack form(ServerPlayer p, Sinistro s) {
		ItemStack form = new ItemStack(CAI);
		String box = "trapani_mafia.incidente.casella." + s.casella;
		Component who = Component.translatable(s.colpa == IncidenteLieve.Colpa.A ? "trapani_mafia.incidente.veicolo_a" : s.colpa == IncidenteLieve.Colpa.B
				? "trapani_mafia.incidente.veicolo_b" : "trapani_mafia.incidente.veicoli_ab");
		form.set(DataComponents.LORE, new ItemLore(List.of(
				Component.translatable("item.trapani_mafia.constatazione_amichevole.dove", s.street, s.day + 1).withStyle(ChatFormatting.GRAY),
				Component.translatable("item.trapani_mafia.constatazione_amichevole.veicoli", Component.translatable(s.kind), Component.translatable(s.otherKind)).withStyle(ChatFormatting.GRAY),
				Component.translatable("item.trapani_mafia.constatazione_amichevole.casella", who, s.casella, Component.translatable(box)).withStyle(ChatFormatting.GRAY),
				Component.translatable("item.trapani_mafia.constatazione_amichevole.firme", p.getName().getString()).withStyle(ChatFormatting.DARK_GRAY))));
		return form;
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack) || !stack.isEmpty()) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	// ------------------------------------------------------------------ the course of things

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long now = city.getGameTime();
		for (Sinistro s : List.copyOf(OPEN.values())) {
			ServerPlayer p = server.getPlayerList().getPlayer(s.player);
			if (p == null || s.other.isRemoved() && !s.parked) {
				end(city, s);
				continue;
			}
			if (s.closing >= 0) {
				if (now - s.closing > AFTER) {
					end(city, s);
				}
				continue;
			}
			if (s.vigile != null) {
				CittadinoEntity v = ResidentsFeature.director().entityOf(s.vigile);
				if (v != null && Math.hypot(v.getX() - s.x, v.getZ() - s.z) < 4 || now - s.called > VIGILE_TICKS) {
					Resident who = ResidentsFeature.resident(s.vigile);
					p.sendSystemMessage(Component.translatable("trapani_mafia.incidente.vigile_arriva", who == null ? "" : who.fullName()).withStyle(ChatFormatting.AQUA));
					settle(p, s, true);
					continue;
				}
			}
			if (p.level() != city || Math.hypot(p.getX() - s.x, p.getZ() - s.z) > FLEE) {
				if (s.colpa != IncidenteLieve.Colpa.B) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.incidente.fuga", Money.format(IncidenteLieve.FUGA)).withStyle(ChatFormatting.RED));
					for (Verbale t : TICKETS) {
						t.issue(p, "fuga_incidente", s.street, IncidenteLieve.FUGA);
					}
					Resident other = s.driver == null ? null : ResidentsFeature.resident(s.driver);
					if (other != null) {
						other.relation(p.getUUID()).changeAffinity(-3);
						other.relation(p.getUUID()).remember("trapani_mafia.ricordo.fuga_incidente");
						ResidentsFeature.markDirty();
					}
				} else {
					p.sendSystemMessage(Component.translatable("trapani_mafia.incidente.andato").withStyle(ChatFormatting.GRAY));
				}
				end(city, s);
				continue;
			}
			if (s.vigile == null && now - s.started > WAIT_TICKS && !s.parked) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.incidente.chiama_lui").withStyle(ChatFormatting.YELLOW));
				call(city, s);
			}
		}
		for (Scena s : SCENES) {
			if (s.vigile == null && now - s.started > SCENE_VIGILE) {
				s.vigile = vigile(city, s.x, s.z, now);
			}
			if (now - s.started > SCENE_TICKS || s.a.isRemoved() || s.b.isRemoved()) {
				endScene(s, now);
			}
		}
		if (server.getTickCount() % 200 == 47) {
			scenes(city, now);
		}
	}

	/** The end of a crash of a player: the other car goes on its way, its driver back in it, the vigile back to his rounds. */
	private static void end(ServerLevel city, Sinistro s) {
		OPEN.remove(s.player);
		long now = city.getGameTime();
		if (!s.parked && !s.other.isRemoved()) {
			s.other.takeTriangle();
			s.other.setIncident(false);
			TrafficDirector.get().release(s.other);
		}
		for (UUID who : new UUID[] {s.driver, s.vigile}) {
			CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
			if (e != null) {
				e.pinnedUntil = now;
			}
		}
		// the driver gets back in: out of sight with the car
		CittadinoEntity e = s.driver == null ? null : ResidentsFeature.director().entityOf(s.driver);
		if (e != null && !s.parked) {
			e.discard();
		}
	}

	// ------------------------------------------------------------------ two cars of the traffic

	/** Now and then two cars of the traffic bump into each other near a player, behind them, on a street that carries cars, by day. */
	private static void scenes(ServerLevel city, long now) {
		long clock = city.getOverworldClockTime();
		double hour = CityCalendar.hour(clock);
		if (!SCENES.isEmpty() || hour < 7 || hour >= 21) {
			return;
		}
		CityRepository.Loaded loaded = CityRepository.get();
		if (loaded == null) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			long day = CityCalendar.day(clock);
			double traffic = ProfiloTraffico.factor(day, hour, "", false);
			// a roll of the ten minutes of the game this check covers
			double roll = Math.floorMod(CityHash.mix(now ^ p.getUUID().getLeastSignificantBits()), 10_000L) / 10_000.0;
			if (roll >= IncidenteLieve.chance(traffic, city.isRaining()) * 200 / 1000.0) {
				continue;
			}
			Vec3 look = p.getLookAngle();
			List<Patente.Punto> points = Autoscuola.streets(loaded, p.getBlockX(), p.getBlockZ(), 70);
			Patente.Punto at = null;
			for (Patente.Punto q : points) {
				double dx = q.x() - p.getX(), dz = q.z() - p.getZ(), d = Math.hypot(dx, dz);
				if (d >= 30 && d <= 70 && (dx * look.x + dz * look.z) / d < -0.2) {
					at = q;
					break;
				}
			}
			if (at == null) {
				continue;
			}
			Patente.Punto ahead = null;
			for (Patente.Punto q : points) {
				double d = Math.hypot(q.x() - at.x(), q.z() - at.z());
				if (q.street().equals(at.street()) && d >= 4 && d <= 8) {
					ahead = q;
					break;
				}
			}
			if (ahead == null) {
				continue;
			}
			spawnScene(city, at, ahead, now);
			return;
		}
	}

	private static void spawnScene(ServerLevel city, Patente.Punto at, Patente.Punto ahead, long now) {
		double dx = ahead.x() - at.x(), dz = ahead.z() - at.z(), d = Math.hypot(dx, dz);
		dx /= d;
		dz /= d;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		// in the right-hand lane: a block and a half to the right of the middle of the street
		double rx = -dz * 1.5, rz = dx * 1.5;
		double ax = at.x() + 0.5 + rx + dx * 4.6, az = at.z() + 0.5 + rz + dz * 4.6, bx = at.x() + 0.5 + rx, bz = at.z() + 0.5 + rz;
		VehicleEntity a = car(city, ax, az, yaw, now), b = car(city, bx, bz, yaw + 6, now ^ 77);
		if (a == null || b == null) {
			if (a != null) {
				a.discard();
			}
			if (b != null) {
				b.discard();
			}
			return;
		}
		b.putTriangle();
		Resident ra = someone(city, now, null), rb = someone(city, now ^ 0xABCDL, null);
		UUID ida = null, idb = null;
		if (ra != null && ResidentsFeature.director().materializeAt(city, ra, BlockPos.containing(ax - rx * 1.6, 64, az - rz * 1.6), SCENE_TICKS + 200) != null) {
			ida = ra.id();
		}
		if (rb != null && !rb.id().equals(ida) && ResidentsFeature.director().materializeAt(city, rb, BlockPos.containing((ax + bx) / 2 - rx * 1.6, 64, (az + bz) / 2 - rz * 1.6),
				SCENE_TICKS + 200) != null) {
			idb = rb.id();
		}
		String street = at.street();
		SCENES.add(new Scena(a, b, ida, idb, street, (ax + bx) / 2, (az + bz) / 2, now));
		Voci.nasce("trapani_mafia.voce.tamponamento", (int) bx, (int) bz, CityCalendar.day(city.getOverworldClockTime()), street);
	}

	private static VehicleEntity car(ServerLevel city, double x, double z, float yaw, long seed) {
		VehicleEntity v = VehiclesFeature.type(VehicleType.UTILITARIA).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return null;
		}
		v.snapTo(x, it.trapanimafia.world.CityTerrain.surfaceY(city, x, z), z, yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
		v.setColor((int) Math.floorMod(CityHash.mix(seed), (long) VehicleType.COLORS));
		v.setIncident(true);
		return city.addFreshEntity(v) ? v : null;
	}

	private static void endScene(Scena s, long now) {
		SCENES.remove(s);
		s.b.takeTriangle();
		s.a.discard();
		s.b.discard();
		for (UUID who : new UUID[] {s.ra, s.rb, s.vigile}) {
			CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
			if (e != null) {
				e.pinnedUntil = now;
			}
		}
	}
}
