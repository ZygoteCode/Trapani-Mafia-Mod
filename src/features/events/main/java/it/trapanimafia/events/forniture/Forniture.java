package it.trapanimafia.events.forniture;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.shop.ShopStock;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.events.corrieri.CorriereEntity;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The morning supplies to the shops (phase 19 [UL-12]). Between dawn and ten, at the hour of each kind of shop ({@link Rifornimenti}), the van of the supplies
 * stops in double file before the shops near the players; the driver carries the boxes to the door twice, with the rattle of the trolley on the paving,
 * and goes. To the shops of the players the driver brings the delivery note: the owner signs it talking to him, and the shop gets its whole stock that
 * day; unsigned, the fresh goods come half and the rest most of it ({@link ShopStock#refill}).
 */
public final class Forniture implements DialogueOptions.Provider {
	public static final SoundEvent CARRELLO = TrapaniSounds.register("carrello_casse");
	static final double SPEED = 0.33, APPROACH = 36;
	static final int TRIPS = 2, WALK = 360, AT_DOOR = 40;

	/** A van at a shop: where, the driver, the phase, the trips done, the owner and whether the note is signed. */
	private static final class Scarico {
		final Poi shop;
		final CorriereEntity van;
		final CityFeatures.Road road;
		final double px, pz, hx, hz;
		final float yaw;
		final UUID owner;
		final boolean fresh;
		UUID driver;
		int phase, trips;
		long at;
		boolean signed;

		Scarico(Poi shop, CorriereEntity van, CityFeatures.Road road, double[] park, UUID owner, boolean fresh, long at) {
			this.shop = shop;
			this.van = van;
			this.road = road;
			this.px = park[0] + park[4] * 2.0;
			this.pz = park[1] - park[3] * 2.0;
			this.yaw = (float) park[2];
			this.hx = park[3];
			this.hz = park[4];
			this.owner = owner;
			this.fresh = fresh;
			this.at = at;
		}
	}

	private static final List<Scarico> UNLOADING = new CopyOnWriteArrayList<>();
	private static final Set<Long> SUPPLIED = new HashSet<>(), UNSIGNED = new HashSet<>(), FRESH = new HashSet<>();
	private static long today = -1;

	private Forniture() {
	}

	public static void register() {
		DialogueOptions.register(new Forniture());
		ShopStock.refill = (shop, day) -> day == today && UNSIGNED.contains(shop) ? Rifornimenti.share(FRESH.contains(shop), false) : 1.0;
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!UNLOADING.isEmpty()) {
				drive(server);
			}
			if (server.getTickCount() % 200 == 83) {
				tick(server);
			}
		});
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		CityRepository.Loaded loaded = CityRepository.get();
		if (city == null || loaded == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (day != today) {
			today = day;
			SUPPLIED.clear();
			UNSIGNED.clear();
			FRESH.clear();
		}
		if (hour < 5.5 || hour >= 10 || CityCalendar.holiday(day) || UNLOADING.size() >= 2) {
			return;
		}
		int weekday = CityCalendar.weekday(day);
		for (Poi shop : loaded.data().pois()) {
			if (SUPPLIED.contains(shop.osmRef()) || !Rifornimenti.now(shop.kind(), weekday, hour) || city.getChunkSource().getChunkNow(shop.blockX() >> 4, shop.blockZ() >> 4) == null
					|| city.getNearestPlayer(shop.blockX(), 64, shop.blockZ(), 64, false) == null) {
				continue;
			}
			SUPPLIED.add(shop.osmRef());
			UUID owner = null;
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				if (RealEstateService.ownsShop(server, p.getUUID(), shop.osmRef())) {
					owner = p.getUUID();
				}
			}
			if (start(city, loaded, shop, owner)) {
				return;
			}
		}
	}

	private static boolean start(ServerLevel city, CityRepository.Loaded loaded, Poi shop, UUID owner) {
		CityLocator.StreetHit hit = CityLocator.nearestStreet(loaded, shop.blockX() + 0.5, shop.blockZ() + 0.5, 24);
		double[] park = hit == null ? null : RoadWalk.park(hit.road(), shop.blockX(), shop.blockZ());
		CorriereEntity van = park == null ? null : EventsFeature.CORRIERE.create(city, EntitySpawnReason.EVENT);
		if (van == null) {
			return false;
		}
		van.firm(3);
		boolean fresh = Rifornimenti.of(shop.kind()).fresh();
		Scarico s = new Scarico(shop, van, hit.road(), park, owner, fresh, city.getGameTime());
		double[] from = RoadWalk.along(s.road, s.px, s.pz, -s.hx, -s.hz, APPROACH);
		van.keep(from[0], CityTerrain.standY(from[0], from[1]), from[1], s.yaw);
		if (!city.addFreshEntity(van)) {
			return false;
		}
		UNLOADING.add(s);
		if (owner != null) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(owner);
			if (p != null) {
				PhoneService.notify(p, Component.translatable(Rifornimenti.of(shop.kind()).supplier()), "comune", Component.translatable("trapani_mafia.forniture.arriva"));
			}
		}
		return true;
	}

	/** Every tick: the van comes, the driver carries the boxes, the van goes. */
	private static void drive(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			UNLOADING.clear();
			return;
		}
		long now = city.getGameTime();
		for (Scarico s : UNLOADING) {
			long t = now - s.at;
			CittadinoEntity c = s.driver == null ? null : ResidentsFeature.director().entityOf(s.driver);
			switch (s.phase) {
				case 0 -> {
					double left = APPROACH - t * SPEED;
					if (left <= 0) {
						hold(s);
						s.van.open(true);
						s.driver = driver(city, s, now);
						next(s, now);
					} else {
						double[] at = RoadWalk.along(s.road, s.px, s.pz, -s.hx, -s.hz, left);
						s.van.keep(at[0], CityTerrain.standY(at[0], at[1]), at[1], s.yaw);
					}
				}
				case 1 -> {
					// to the door with a box, the trolley rattling
					hold(s);
					if (t % 30 == 0) {
						city.playSound(null, c == null ? s.van.blockPosition() : c.blockPosition(), CARRELLO, SoundSource.NEUTRAL, 0.7f, 1f);
					}
					if (c == null || Math.hypot(c.getX() - s.shop.blockX() - 0.5, c.getZ() - s.shop.blockZ() - 0.5) < 2.5 || t > WALK) {
						next(s, now);
					}
				}
				case 2 -> {
					hold(s);
					if (t > AT_DOOR) {
						if (c != null) {
							c.setTarget((int) Math.floor(s.px), (int) Math.floor(s.pz), Activity.WORK, 1);
						}
						next(s, now);
					}
				}
				case 3 -> {
					hold(s);
					if (c == null || c.distanceToSqr(s.van) < 9 || t > WALK) {
						s.trips++;
						if (s.trips < TRIPS && c != null) {
							c.setTarget(s.shop.blockX(), s.shop.blockZ(), Activity.TRASLOCO, 1);
							s.phase = 1;
							s.at = now;
						} else {
							end(city, s, c, now);
							next(s, now);
						}
					}
				}
				default -> {
					if (t < 20) {
						hold(s);
						continue;
					}
					double[] at = RoadWalk.along(s.road, s.px, s.pz, s.hx, s.hz, (t - 20) * SPEED);
					s.van.keep(at[0], CityTerrain.standY(at[0], at[1]), at[1], (float) at[2]);
					if ((t - 20) * SPEED > APPROACH + 20) {
						s.van.discard();
						UNLOADING.remove(s);
					}
				}
			}
		}
	}

	private static void hold(Scarico s) {
		s.van.keep(s.px, CityTerrain.standY(s.px, s.pz), s.pz, s.yaw);
	}

	private static void next(Scarico s, long now) {
		s.phase++;
		s.at = now;
	}

	/** The driver back in the van; for a shop of a player, the note signed or not, and what that means for today. */
	private static void end(ServerLevel city, Scarico s, CittadinoEntity c, long now) {
		if (c != null) {
			c.pinnedUntil = now;
			c.discard();
		}
		s.van.open(false);
		if (s.owner != null && !s.signed) {
			UNSIGNED.add(s.shop.osmRef());
			if (s.fresh) {
				FRESH.add(s.shop.osmRef());
			}
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(s.owner);
			if (p != null) {
				PhoneService.notify(p, Component.translatable(Rifornimenti.of(s.shop.kind()).supplier()), "comune",
						Component.translatable(s.fresh ? "trapani_mafia.forniture.non_firmata_fresca" : "trapani_mafia.forniture.non_firmata"));
			}
		}
	}

	/** The driver of the supplies: a worker of the town, out of the van with a box in the arms. */
	private static UUID driver(ServerLevel city, Scarico s, long now) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		List<Resident> fit = new ArrayList<>();
		for (Resident r : census.residents()) {
			int age = r.identity().age();
			if (r.alive && r.faction.isEmpty() && age >= 20 && age <= 58 && (r.profession() == Profession.OPERAIO || r.profession() == Profession.AUTISTA)
					&& ResidentsFeature.director().entityOf(r.id()) == null) {
				fit.add(r);
			}
		}
		if (fit.isEmpty()) {
			return null;
		}
		Resident r = fit.get((int) Math.floorMod(CityHash.mix(now ^ s.shop.osmRef()), (long) fit.size()));
		CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, BlockPos.containing(s.px - s.hz * 1.8, 64, s.pz + s.hx * 1.8), WALK * 6);
		if (e == null) {
			return null;
		}
		e.setTarget(s.shop.blockX(), s.shop.blockZ(), Activity.TRASLOCO, 1);
		return r.id();
	}

	// ------------------------------------------------------------------ the delivery note

	private static Scarico of(ServerPlayer p, Resident r) {
		for (Scarico s : UNLOADING) {
			if (r.id().equals(s.driver) && p.getUUID().equals(s.owner) && !s.signed) {
				return s;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) <= 8 && of(p, r) != null) {
			out.add(new DialogueOptions.Option("forniture_firma", Component.translatable("trapani_mafia.forniture.opzione.firma"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("forniture_firma")) {
			return null;
		}
		Scarico s = of(p, r);
		if (s == null) {
			return null;
		}
		s.signed = true;
		p.sendSystemMessage(Component.translatable("trapani_mafia.forniture.firmata").withStyle(ChatFormatting.GREEN));
		String key = "trapani_mafia.forniture.dice.firma";
		return DialogueOptions.Reply.of(new Spoken(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
