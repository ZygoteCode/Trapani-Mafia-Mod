package it.trapanimafia.civic.lavori;

import it.trapanimafia.arredi.SemaforoBlock;
import it.trapanimafia.civic.edilizia.CantiereEdile;
import it.trapanimafia.civic.edilizia.Ponteggi;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.vehicles.TrafficDirector;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SensiAlternati;
import it.trapanimafia.world.live.SensiAlternati.Lavoro;
import it.trapanimafia.world.live.SensiAlternati.Sito;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The road works that take half a street, alive (phase 19 [UL-19], SensiAlternati): the lamps of the lights on wheels follow their turns, three masons of the
 * town work there in the hours of the works, the excavator digs or the roller goes up and down, with their noise. The foreman takes on a flagman: the lights
 * off, a paddle green on one side and red on the other, a right click to change who goes; paid by the hour and by how the changes come.
 */
public final class CantieriAperti implements DialogueOptions.Provider {
	public static final SoundEvent ESCAVATORE = TrapaniSounds.register("escavatore"), CICALINO = TrapaniSounds.register("cicalino_retromarcia"), RULLO = TrapaniSounds.register("rullo_compressore");
	public static final Item PALETTA = TrapaniItems.register("paletta_moviere", Item::new, new Item.Properties().stacksTo(1));
	public static final EntityType<MezzoLavoriEntity> MEZZO = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("mezzo_lavori"),
			EntityType.Builder.<MezzoLavoriEntity>of(MezzoLavoriEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(1.6f, 2.4f).clientTrackingRange(8).updateInterval(20)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("mezzo_lavori"))));
	static final int MEN = 3, SEEN = 72, HEARD = 40;
	/** How near one of the two lines the flagman stands; how far one may go before the shift is lost. */
	static final double POST = 6, LEFT = 60;

	/** A flagman's shift: the site, the way that has the green, since when, whether both wait while the last one comes out. */
	private static final class Turno {
		final Sito site;
		final long day;
		int way;
		long since;
		boolean clearing;
		int ticks, good;
		boolean horns;

		Turno(Sito site, long day, int way, long now) {
			this.site = site;
			this.day = day;
			this.way = way;
			this.since = now;
		}
	}

	private static final Map<UUID, Turno> SHIFTS = new ConcurrentHashMap<>();
	private static final it.trapanimafia.core.Oggi WORKED = new it.trapanimafia.core.Oggi("cantiere");
	private static final Map<Integer, MezzoLavoriEntity> MACHINES = new HashMap<>();
	/** Which man is at which site, and his place there: 0 the foreman. */
	private static Map<UUID, int[]> men = Map.of();
	private static Object menOf;
	private static long menDay = Long.MIN_VALUE;

	private CantieriAperti() {
	}

	public static void register() {
		DialogueOptions.register(new CantieriAperti());
		Programme.register(CantieriAperti::duty);
		SensiAlternati.hand = s -> {
			for (Turno t : SHIFTS.values()) {
				if (t.site.tratto().road() == s.tratto().road()) {
					return t.clearing ? 0 : t.way;
				}
			}
			return SensiAlternati.AUTOMATIC;
		};
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SHIFTS.clear();
			MACHINES.clear();
			TrafficDirector.favoured = -1;
		});
		UseItemCallback.EVENT.register((player, level, hand) -> player instanceof ServerPlayer p && level instanceof ServerLevel city && p.getItemInHand(hand).is(PALETTA) ? change(city, p) : InteractionResult.PASS);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 5 == 1) {
				tick(server);
			}
		});
	}

	// ------------------------------------------------------------------ the men

	/** The masons at the sites of a day, never those of the scaffolds. */
	private static synchronized Map<UUID, int[]> men(long day) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return Map.of();
		}
		if (menOf != census || menDay != day) {
			menOf = census;
			menDay = day;
			Map<UUID, int[]> out = new HashMap<>();
			Set<UUID> busy = new HashSet<>(Ponteggi.men(day).keySet());
			List<Sito> sites = SensiAlternati.today(day);
			for (int k = 0; k < sites.size(); k++) {
				long seed = sites.get(k).tratto().road() * 6_151L;
				List<Resident> crew = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.profession() == Profession.MURATORE && !busy.contains(r.id()))
						.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ seed))).limit(MEN).sorted(Comparator.comparingInt(r -> -r.identity().age())).toList();
				for (int j = 0; j < crew.size(); j++) {
					busy.add(crew.get(j).id());
					out.put(crew.get(j).id(), new int[] {k, j});
				}
			}
			men = Map.copyOf(out);
		}
		return men;
	}

	private static Sito site(Resident r, long day) {
		int[] at = men(day).get(r.id());
		List<Sito> sites = SensiAlternati.today(day);
		return at == null || at[0] >= sites.size() ? null : sites.get(at[0]);
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		Sito s = CantiereEdile.working(day, hour) ? site(r, day) : null;
		if (s == null) {
			return null;
		}
		double half = s.tratto().half();
		int place = men(day).get(r.id())[1];
		for (Turno t : SHIFTS.values()) {
			if (t.site.tratto().road() == s.tratto().road() && place == 2) {
				// the colleague of the flagman, at the end where the player is not
				ServerPlayer p = player(t);
				boolean start = p == null || s.along(p.getX(), p.getZ()) < SensiAlternati.CLOSED / 2;
				int[] at = start ? s.cell(SensiAlternati.CLOSED + SensiAlternati.LINE, -half - 1.2) : s.cell(-SensiAlternati.LINE, half + 1.2);
				return new Programme.Duty(Activity.WORK, at[0], at[1]);
			}
		}
		int[] at = switch (place) {
			case 0 -> s.cell(SensiAlternati.CLOSED / 2, s.side() * (half + 0.9)); // the foreman, from the pavement
			case 1 -> s.cell(SensiAlternati.mirrored(s, 8), s.side() * 0.95);
			default -> s.cell(SensiAlternati.mirrored(s, 12.5), s.side() * 0.95);
		};
		return new Programme.Duty(Activity.WORK, at[0], at[1]);
	}

	private static ServerPlayer player(Turno t) {
		for (Map.Entry<UUID, Turno> e : SHIFTS.entrySet()) {
			if (e.getValue() == t) {
				MinecraftServer server = running;
				return server == null ? null : server.getPlayerList().getPlayer(e.getKey());
			}
		}
		return null;
	}

	private static MinecraftServer running;

	// ------------------------------------------------------------------ the course of things

	private static void tick(MinecraftServer server) {
		running = server;
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		if (!SHIFTS.isEmpty()) {
			shifts(server, city, day, hour, now);
		}
		if (server.getTickCount() % 20 != 1) {
			return;
		}
		boolean working = CantiereEdile.working(day, hour);
		for (Sito s : SensiAlternati.today(day)) {
			double[] middle = s.point(SensiAlternati.CLOSED / 2, 0);
			if (city.getNearestPlayer(middle[0], CityTerrain.streetY((int) middle[0], (int) middle[1]) + 1, middle[1], SEEN, false) == null) {
				continue;
			}
			boolean manual = SensiAlternati.hand.applyAsInt(s) != SensiAlternati.AUTOMATIC;
			for (int way = 1; way >= -1; way -= 2) {
				SemaforoBlock.Luce lamp = manual ? SemaforoBlock.Luce.SPENTO : switch (SensiAlternati.lamp(s, way, now / 20)) {
					case VERDE -> SemaforoBlock.Luce.VERDE;
					case GIALLO -> SemaforoBlock.Luce.GIALLO;
					case ROSSO -> SemaforoBlock.Luce.ROSSO;
				};
				for (int[] foot : SensiAlternati.lights(s, way)) {
					if (city.getChunkSource().getChunkNow(foot[0] >> 4, foot[1] >> 4) != null && SemaforoBlock.show(city, new BlockPos(foot[0], CityTerrain.streetY(foot[0], foot[1]) + 1, foot[1]), lamp)) {
						break;
					}
				}
			}
			machine(city, s, day, working);
			if (working && server.getTickCount() % 80 == 1 && city.getNearestPlayer(middle[0], CityTerrain.streetY((int) middle[0], (int) middle[1]) + 1, middle[1], HEARD, false) != null) {
				boolean roller = s.lavoro() == Lavoro.ASFALTO;
				double y = CityTerrain.streetY((int) middle[0], (int) middle[1]) + 1;
				city.playSound(null, middle[0], y, middle[1], roller ? RULLO : ESCAVATORE, SoundSource.BLOCKS, 1.1f, 1f);
				if (roller && server.getTickCount() % 320 == 1) {
					city.playSound(null, middle[0], y, middle[1], CICALINO, SoundSource.BLOCKS, 0.7f, 1f);
				}
			}
		}
	}

	/** The excavator at the head of the hole, the heap of earth on its right; the roller on the asphalt. */
	private static void machine(ServerLevel city, Sito s, long day, boolean working) {
		boolean roller = s.lavoro() == Lavoro.ASFALTO;
		double[] at = s.point(SensiAlternati.mirrored(s, roller ? 6 : 3), s.side() * (roller ? s.tratto().half() / 2 + 0.3 : 1.75));
		int bx = (int) Math.floor(at[0]), bz = (int) Math.floor(at[1]);
		if (city.getChunkSource().getChunkNow(bx >> 4, bz >> 4) == null) {
			return;
		}
		MezzoLavoriEntity m = MACHINES.get(s.tratto().road());
		if (m == null || m.isRemoved()) {
			m = MEZZO.create(city, EntitySpawnReason.EVENT);
			if (m == null) {
				return;
			}
			float yaw = (float) Math.toDegrees(Math.atan2(-s.tratto().ux() * s.side(), s.tratto().uz() * s.side()));
			m.snapTo(at[0], CityTerrain.surfaceY(city, at[0], at[1]), at[1], yaw, 0f);
			m.set(roller, working);
			if (!city.addFreshEntity(m)) {
				return;
			}
			MACHINES.put(s.tratto().road(), m);
		}
		m.set(roller, working);
		m.keep();
	}

	// ------------------------------------------------------------------ the flagman

	private static ItemStack paddle() {
		ItemStack s = new ItemStack(PALETTA);
		s.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.moviere.paletta").withStyle(ChatFormatting.WHITE));
		return s;
	}

	private static void takeBack(ServerPlayer p) {
		ItemStack tool = paddle();
		for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++) {
			if (ItemStack.isSameItemSameComponents(p.getInventory().getItem(slot), tool)) {
				p.getInventory().setItem(slot, ItemStack.EMPTY);
			}
		}
	}

	/** Whether the player is at one of the two ends, with the paddle in a hand. */
	private static boolean atPost(ServerPlayer p, Sito s) {
		double along = s.along(p.getX(), p.getZ()), off = Math.abs(s.across(p.getX(), p.getZ()));
		boolean end = Math.abs(along + SensiAlternati.LINE) < POST || Math.abs(along - SensiAlternati.CLOSED - SensiAlternati.LINE) < POST;
		return end && off < s.tratto().half() + 3 && (p.getMainHandItem().is(PALETTA) || p.getOffhandItem().is(PALETTA));
	}

	private static InteractionResult change(ServerLevel city, ServerPlayer p) {
		Turno t = SHIFTS.get(p.getUUID());
		if (t == null || t.clearing || p.getCooldowns().isOnCooldown(p.getMainHandItem())) {
			return InteractionResult.PASS;
		}
		if (!atPost(p, t.site)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.moviere.posto").withStyle(ChatFormatting.GOLD));
			return InteractionResult.SUCCESS;
		}
		long now = city.getGameTime();
		int seconds = (int) ((now - t.since) / 20);
		TurnoMoviere.Cambio c = TurnoMoviere.judge(seconds);
		t.good += c == TurnoMoviere.Cambio.GIUSTO ? 1 : 0;
		t.clearing = true;
		t.since = now;
		p.getCooldowns().addCooldown(new ItemStack(PALETTA), 20);
		p.sendSystemMessage(Component.translatable("trapani_mafia.moviere.cambio." + c.name().toLowerCase(java.util.Locale.ROOT), seconds).withStyle(c == TurnoMoviere.Cambio.GIUSTO ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		return InteractionResult.SUCCESS;
	}

	private static void shifts(MinecraftServer server, ServerLevel city, long day, double hour, long now) {
		for (Iterator<Map.Entry<UUID, Turno>> it = SHIFTS.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<UUID, Turno> e = it.next();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			Turno t = e.getValue();
			double[] middle = t.site.point(SensiAlternati.CLOSED / 2, 0);
			if (p == null || p.level() != city || day != t.day || !CantiereEdile.working(day, hour) || t.ticks >= TurnoMoviere.SHIFT || Math.hypot(p.getX() - middle[0], p.getZ() - middle[1]) > LEFT) {
				it.remove();
				TrafficDirector.favoured = -1;
				if (p != null) {
					finish(p, t);
				}
				continue;
			}
			if (t.clearing && now - t.since >= (SensiAlternati.CLEAR - SensiAlternati.AMBER) * 20L) {
				t.clearing = false;
				t.way = -t.way;
				t.since = now;
				t.horns = false;
			}
			boolean there = atPost(p, t.site);
			if (there) {
				t.ticks += 5;
			}
			if (now % 20 >= 5) {
				continue;
			}
			int seconds = (int) ((now - t.since) / 20);
			boolean mine = t.way > 0 == t.site.along(p.getX(), p.getZ()) < SensiAlternati.CLOSED / 2;
			p.sendOverlayMessage(!there ? Component.translatable("trapani_mafia.moviere.posto").withStyle(ChatFormatting.GOLD) : t.clearing ? Component.translatable("trapani_mafia.moviere.fermi")
					: Component.translatable(mine ? "trapani_mafia.moviere.verde_mia" : "trapani_mafia.moviere.verde_altra", seconds, t.ticks * 100 / TurnoMoviere.SHIFT).withStyle(mine ? ChatFormatting.GREEN : ChatFormatting.RED));
			if (!t.clearing && seconds > TurnoMoviere.HORNS && !t.horns) {
				t.horns = true;
				double[] waits = t.site.point(t.way > 0 ? SensiAlternati.CLOSED + SensiAlternati.LINE + 3 : -SensiAlternati.LINE - 3, 0);
				city.playSound(null, waits[0], p.getY(), waits[1], VehiclesFeature.CLACSON, SoundSource.NEUTRAL, 1.4f, 0.95f);
				p.sendSystemMessage(Component.translatable("trapani_mafia.moviere.clacson").withStyle(ChatFormatting.RED));
			}
		}
	}

	private static void finish(ServerPlayer p, Turno t) {
		takeBack(p);
		long pay = TurnoMoviere.pay(t.ticks, t.good);
		if (pay <= 0) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.moviere.niente").withStyle(ChatFormatting.GRAY));
			return;
		}
		WORKED.put(p.getUUID(), t.day);
		EconomyService.earn(p, pay, false, "trapani_mafia.ledger.moviere", "trapani_mafia.cantiere.impresa");
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		p.sendSystemMessage(Component.translatable("trapani_mafia.moviere.pagato", Money.format(pay), t.good).withStyle(ChatFormatting.GOLD));
	}

	// ------------------------------------------------------------------ the foreman

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Sito s = r.activity == Activity.WORK && CantiereEdile.working(day, CityCalendar.hour(clock)) ? site(r, day) : null;
		if (s != null && men(day).get(r.id())[1] == 0 && !SHIFTS.containsKey(p.getUUID()) && !Long.valueOf(day).equals(WORKED.get(p.getUUID()))
				&& SHIFTS.values().stream().noneMatch(t -> t.site.tratto().road() == s.tratto().road())) {
			out.add(new DialogueOptions.Option("moviere_turno", Component.translatable("trapani_mafia.moviere.opzione", Money.format(TurnoMoviere.HOURLY)), 10));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("moviere_turno")) {
			return null;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Sito s = site(r, day);
		if (s == null || SHIFTS.containsKey(p.getUUID())) {
			return null;
		}
		if (!CantiereEdile.working(day, CityCalendar.hour(clock) + 1)) {
			return DialogueOptions.Reply.of(say("trapani_mafia.moviere.dice.tardi"));
		}
		SHIFTS.put(p.getUUID(), new Turno(s, day, 1, p.level().getGameTime()));
		TrafficDirector.favoured = s.tratto().road();
		ItemStack tool = paddle();
		if (!p.getInventory().add(tool)) {
			p.drop(tool, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.moviere.come").withStyle(ChatFormatting.AQUA));
		return DialogueOptions.Reply.of(say("trapani_mafia.moviere.dice.si"));
	}
}
