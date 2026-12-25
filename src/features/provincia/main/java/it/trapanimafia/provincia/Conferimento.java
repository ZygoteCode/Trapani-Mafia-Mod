package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * A load of grapes to the winery, one of olives to the mill (phase 20 [PV-20, PV-21]): out in the country a farmer lends the tractor with the full trailer; one drives it to the weighbridge,
 * slowly because it leans, and there it is weighed, a sample is taken, and the ticket says how much, how good and at which price. The money of the load is the farmer's; who drives has the day.
 */
public final class Conferimento {
	private static final String KEY = "trapani_mafia.conferimento.";
	private static final double QUI = 11, STILL = 0.05, FUORI = 800;

	/** The ticket of the weighbridge: what the trailer and the tractor weigh, what is left, how good it is, what it is worth. Pure. */
	public record Bolletta(int lordo, int tara, double qualita, long alChilo, long valore) {
		public int netto() {
			return lordo - tara;
		}

		/** @param damage how much was lost on the way, of a hundred: who takes the bends too fast leaves grapes in the ditch */
		static Bolletta pesa(Filiera f, long day, long seed, int damage) {
			int tare = 3_120 + (int) Math.floorMod(seed, 9L) * 20, net = 2_300 + (int) Math.floorMod(seed >> 7, 70L) * 20;
			net = net * (100 - Math.clamp(damage, 0, 60)) / 100;
			net -= net % 20;
			double year = f.annata(day), spread = Math.floorMod(seed >> 15, 100L) / 100.0 - 0.5;
			// the grapes by their sugar, the olives by what they give: a rich year is a little thinner
			double quality = f.id().equals("vino") ? 20.6 - (year - 1) * 4 + spread * 3 : 15.4 - (year - 1) * 5 + spread * 4;
			double usual = f.id().equals("vino") ? 20.6 : 15.4;
			long price = Math.max(1, Math.round(f.quota(day) * (1 + (quality - usual) * 0.055)));
			return new Bolletta(tare + net, tare, Math.round(quality * 10) / 10.0, price, price * net);
		}

		/** The ticket of a load of one's own: so many kilos, that good. */
		public static Bolletta mia(Filiera f, long day, int kilos, double quality, double kind, int damage) {
			int net = kilos * (100 - Math.clamp(damage, 0, 60)) / 100;
			long price = Math.max(1, Math.round(f.quota(day) * kind * (1 + Math.clamp((quality - (f.id().equals("vino") ? 20.6 : 15.4)) * 0.055, -0.4, 0.3))));
			return new Bolletta(3_200 + net, 3_200, quality, price, price * net);
		}
	}

	/** A load of one's own land: how much, how good, and what happens to the money when it has been weighed (phase 25 [IT-17, IT-18]). */
	public interface Carico {
		int chili();

		double qualita();

		/** How dear what it carries is, one being the usual kind. */
		default double pregio() {
			return 1;
		}

		void arriva(ServerPlayer p, Bolletta b);
	}

	/** Client -> server: from the page of the harvests, «I take a load there». */
	public record Prendi(String comune, String cosa) implements CustomPacketPayload {
		public static final Type<Prendi> TYPE = new Type<>(TrapaniIds.id("conferimento_prendi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Prendi> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(40), Prendi::comune, ByteBufCodecs.stringUtf8(16), Prendi::cosa, Prendi::new);

		@Override
		public Type<Prendi> type() {
			return TYPE;
		}
	}

	private static final class Viaggio {
		final UUID tractor;
		final Opificio to;
		final long day;
		final double way;
		final Carico own;
		/** How many times it was too fast in a bend, and when the last. */
		int persi;
		long last;
		float yaw = Float.NaN;

		Viaggio(UUID tractor, Opificio to, long day, double way, Carico own) {
			this.tractor = tractor;
			this.to = to;
			this.day = day;
			this.way = way;
			this.own = own;
		}
	}

	private static final Map<UUID, Viaggio> VIAGGI = new HashMap<>();

	private Conferimento() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Prendi.TYPE, Prendi.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Prendi.TYPE, (c, context) -> prendi(context.player(), c));
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 5 == 2 && !VIAGGI.isEmpty()) {
				tick(level);
			}
		});
	}

	/** Sets off with a load of one's own from a field to the nearest winery or mill. */
	public static void parte(ServerPlayer p, String works, Carico own) {
		Opificio o = Opificio.vicino(works, p.getX(), p.getZ());
		if (o != null) {
			prendi(p, new Prendi(o.comune(), o.cosa()), own);
		}
	}

	private static void prendi(ServerPlayer p, Prendi q) {
		prendi(p, q, null);
	}

	private static void prendi(ServerPlayer p, Prendi q, Carico own) {
		if (!(p.level() instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		Opificio o = Opificio.di(q.comune(), q.cosa());
		double way = o == null ? 0 : Math.hypot(p.getX() - o.arrivoX(), p.getZ() - o.arrivoZ());
		String why = o == null || !Opifici.aperto(o, day, CityCalendar.hour(clock)) || own == null && !Opifici.filiera(o).alLavoro(day) ? "non_ora" : VIAGGI.containsKey(p.getUUID()) ? "gia" : !Autoscuola.licensed(p, VehicleType.TRATTORE) ? "patente"
				: own != null ? null : way < FUORI ? "in_campagna" : way > 14_000 ? "lontano" : null;
		CityRepository.Loaded data = why != null ? null : CityRepository.at(p.getBlockX(), p.getBlockZ());
		CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, p.getX(), p.getZ(), 70);
		double[] park = hit == null ? null : RoadWalk.park(hit.road(), p.getBlockX(), p.getBlockZ());
		VehicleEntity tractor = park == null ? null : VehiclesFeature.type(VehicleType.TRATTORE).create(city, EntitySpawnReason.EVENT);
		String name = Comuni.of(q.comune()) == null ? "" : Comuni.of(q.comune()).nome();
		if (tractor == null) {
			p.sendSystemMessage(Component.translatable(KEY + (why == null ? "niente_strada" : why), name).withStyle(ChatFormatting.GRAY));
			return;
		}
		tractor.snapTo(park[0], CityTerrain.surfaceY(city, park[0], park[1]), park[1], (float) park[2], 0f);
		tractor.setYBodyRot((float) park[2]);
		tractor.setYHeadRot((float) park[2]);
		tractor.setColor((int) Math.floorMod(CityHash.mix(day * 31 + p.getUUID().getLeastSignificantBits()), (long) VehicleType.COLORS));
		VehiclesFeature.affida(tractor, p.getUUID());
		if (!city.addFreshEntity(tractor)) {
			return;
		}
		VIAGGI.put(p.getUUID(), new Viaggio(tractor.getUUID(), o, day, way, own));
		meta(p, o);
		PhoneService.notify(p, Component.translatable(KEY + "mittente"), "comune", Component.translatable(KEY + "partenza." + o.cosa(), name, o.via(), CityCalendar.clock(Opifici.chiude(o))));
	}

	private static void meta(ServerPlayer p, Opificio o) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, o == null ? new Autisti.Meta(0, 0, "", 0) : new Autisti.Meta((int) o.arrivoX(), (int) o.arrivoZ(), KEY + "meta." + o.cosa(), 0xFF8A2F4A));
		}
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		for (Iterator<Map.Entry<UUID, Viaggio>> i = VIAGGI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Viaggio> e = i.next();
			Viaggio v = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || v.day != day || !Opifici.aperto(v.to, day, CityCalendar.hour(clock))) {
				if (p != null) {
					meta(p, null);
					p.sendSystemMessage(Component.translatable(KEY + "tardi").withStyle(ChatFormatting.GRAY));
				}
				VehiclesFeature.ritira(v.tractor);
				i.remove();
				continue;
			}
			Entity found = city.getEntity(v.tractor);
			if (!(found instanceof VehicleEntity tractor) || p.getVehicle() != tractor) {
				continue;
			}
			// a bend taken at full speed with the trailer full: some of it stays on the road
			float turn = Float.isNaN(v.yaw) ? 0 : Math.abs(net.minecraft.util.Mth.wrapDegrees(tractor.getYRot() - v.yaw));
			v.yaw = tractor.getYRot();
			if (turn > 11 && tractor.passo() > 0.1 && city.getGameTime() - v.last > 60) {
				v.last = city.getGameTime();
				v.persi++;
				city.playSound(null, tractor.getX(), tractor.getY() + 1, tractor.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.8f, 0.5f);
				p.sendOverlayMessage(Component.translatable(KEY + "perde." + v.to.cosa()).withStyle(ChatFormatting.GOLD));
			}
			if (Math.hypot(tractor.getX() - v.to.arrivoX(), tractor.getZ() - v.to.arrivoZ()) <= QUI && tractor.passo() < STILL) {
				pesa(city, p, v, day);
				i.remove();
			}
		}
	}

	private static void pesa(ServerLevel city, ServerPlayer p, Viaggio v, long day) {
		Filiera f = Opifici.filiera(v.to);
		Bolletta b = v.own != null ? Bolletta.mia(f, day, v.own.chili(), v.own.qualita(), v.own.pregio(), v.persi * 4) : Bolletta.pesa(f, day, CityHash.mix(day * 977 + p.getUUID().getLeastSignificantBits()), v.persi * 4);
		String town = Comuni.of(v.to.comune()).nome();
		meta(p, null);
		VehiclesFeature.ritira(v.tractor);
		city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.8f, 1.4f);
		p.sendSystemMessage(Component.translatable(KEY + "bolletta", town, chili(b.lordo()), chili(b.tara()), chili(b.netto())).withStyle(ChatFormatting.YELLOW));
		p.sendSystemMessage(Component.translatable(KEY + "qualita." + v.to.cosa(), String.format(java.util.Locale.ITALY, "%.1f", b.qualita()), Money.format(b.alChilo()), Money.format(b.valore())).withStyle(ChatFormatting.YELLOW));
		if (v.own != null) { // it is one's own: the money is of who has grown it
			v.own.arriva(p, b);
			return;
		}
		long pay = 1_500 + Math.min(4_500, (long) (v.way * 0.45)) - Math.min(1_200, v.persi * 200L);
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.conferimento", town);
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		s.muovi(v.to.comune(), Problema.SPOPOLAMENTO, 0.4);
		ProvinciaServer.save(city.getServer());
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		p.sendSystemMessage(Component.translatable(KEY + (v.persi == 0 ? "bravo" : v.persi < 4 ? "bene" : "meta_carico"), Money.format(pay), v.persi).withStyle(v.persi < 4 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
	}

	private static String chili(int kilos) {
		return String.format(java.util.Locale.ITALY, "%,d", kilos);
	}
}
