package it.trapanimafia.provincia.cava;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Opificio;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.cava.Parete.Taglio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The quarry of Custonaci at work (phase 20 [PV-23]): on the floor below a step of six metres the machine with its diamond wire, the excavator, the loader, four men with their helmets, a lorry that
 * waits. The foreman has one read the face before the wire goes in ({@link Parete}), and gives a load to whoever may drive a lorry: to the works in the town, or down to the port of Trapani.
 */
public final class Cava implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.cava.", TEAM = "cava";
	/** The yard: about its middle; the floor; what stands where, {x, z, yaw}. */
	public static final int X = 14_518, Z = -6782, PIANO = 243;
	static final double[] FILO = {14_516.5, -6774, 0}, ESCAVATORE = {14_531.5, -6776.5, 25}, PALA = {14_524, -6789, 90};
	/** Where the men are: the foreman first. */
	private static final double[][] UOMINI = {{14_512.5, -6786.5}, {14_522.5, -6778.5}, {14_535.5, -6781.5}, {14_508.5, -6776.5}};
	/** The lorry that waits, and where the one of a player stands, at the way in. */
	private static final double[] CAMION = {14_504, -6791, 90}, PARTENZA = {14_503, -6795.5, 90};
	/** Where a load is wanted at the port of Trapani; how near is near enough, how slow is still. */
	public static final double PORTO_X = 594.5, PORTO_Z = 762;
	private static final double QUI = 14, FERMO = 0.06, APRE = 7, CHIUDE = 15.6, ULTIMA = 14.5;
	private static final long AL_PAESE = 3_400, AL_PORTO = 9_800;

	public static SoundEvent FILO_SUONO, BAGNA;

	/** To the screen: the face with this number. */
	public record Leggi(long seme) implements CustomPacketPayload {
		public static final Type<Leggi> TYPE = new Type<>(TrapaniIds.id("cava_leggi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Leggi> CODEC = StreamCodec.composite(ByteBufCodecs.LONG, Leggi::seme, Leggi::new);

		@Override
		public Type<Leggi> type() {
			return TYPE;
		}
	}

	/** Back: the blocks one has drawn, four numbers each. */
	public record Tagli(List<Integer> numeri) implements CustomPacketPayload {
		public static final Type<Tagli> TYPE = new Type<>(TrapaniIds.id("cava_tagli"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Tagli> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(4 * Parete.BLOCCHI)), Tagli::numeri, Tagli::new);

		@Override
		public Type<Tagli> type() {
			return TYPE;
		}
	}

	private record Viaggio(UUID lorry, boolean porto, long day) {
	}

	private static final Map<UUID, Long> LETTURE = new HashMap<>();
	private static final Map<UUID, Viaggio> VIAGGI = new HashMap<>();
	private static final Oggi FATTA = new Oggi("cava_parete"), PORTATO = new Oggi("cava_carico");
	private static final MacchinaCavaEntity[] MACCHINE = new MacchinaCavaEntity[3];

	private Cava() {
	}

	public static void register() {
		FILO_SUONO = TrapaniSounds.register("filo_diamantato");
		BAGNA = TrapaniSounds.register("spruzzo_parete");
		PayloadTypeRegistry.clientboundPlay().register(Leggi.TYPE, Leggi.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Tagli.TYPE, Tagli.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Tagli.TYPE, (q, context) -> taglia(context.player(), q.numeri()));
		DialogueOptions.register(new Cava());
		SetUps.register(Cava::arredo);
		Soste.register(day -> lavora(day) ? List.of(new Soste.Sosta(VehicleType.PIANALE, 1, CAMION[0], CAMION[1], (float) CAMION[2], false, "", APRE, CHIUDE)) : List.of());
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LETTURE.remove(handler.player.getUUID()));
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 13) {
				tick(level);
			}
		});
	}

	/** Whether the quarry works on a day: from Monday to Friday, not on the feasts, not when it pours. */
	public static boolean lavora(long day) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.solemn(day) && Tempo.di(day).pioggia() < 12;
	}

	static boolean aperta(long clock) {
		double hour = CityCalendar.hour(clock);
		return lavora(CityCalendar.day(clock)) && hour >= APRE && hour < CHIUDE;
	}

	/** What stands in the yard day and night. */
	static List<SetUps.SetUp> arredo(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		String id = SetUps.FAR + "cava/";
		Object[][] pieces = {{"gruppo_elettrogeno", 14_511, -6777, 0}, {"serbatoio_cava", 14_509, -6771, 0}, {"serbatoio_cava", 14_510, -6771, 0}, {"cartello_dpi", 14_505, -6787, 0}, {"cartello_cava", 14_496, -6793, 3},
				{"blocco_marmo", 14_538, -6795, 0}, {"blocco_marmo", 14_538, -6792, 0}, {"blocco_marmo", 14_541, -6795, 0}, {"blocco_marmo", 14_541, -6792, 0}, {"masso_marmo", 14_529, -6771, 0}, {"masso_marmo", 14_530, -6770, 1},
				{"masso_marmo", 14_531, -6771, 2}, {"masso_marmo", 14_532, -6770, 3}, {"masso_marmo", 14_533, -6771, 0}, {"masso_marmo", 14_528, -6770, 2}, {"masso_marmo", 14_534, -6770, 1}, {"masso_marmo", 14_536, -6772, 0},
				{"faro_cortile", 14_507, -6790, 0}, {"tubi_cantiere", 14_507, -6773, 0}};
		for (Object[] q : pieces) {
			int x = (int) q[1], z = (int) q[2], way = (int) q[3];
			out.add(new SetUps.SetUp(id + q[0] + "_" + x + "_" + z, x, z, 0, 24, () -> new Pieces().add((String) q[0], x, CityTerrain.streetY(x, z) + 1, z, way).blocks()));
		}
		// on the quay of Trapani the blocks wait until there are enough of them for a ship
		for (int k = 0; k < inBanchina(day); k++) {
			int x = BANCHINA[0] + 3 * (k % 3), z = BANCHINA[1] + 3 * (k / 3);
			out.add(new SetUps.SetUp("cava/banchina_" + k, x, z, 0, 24, () -> new Pieces().add("blocco_marmo", x, CityTerrain.streetY(x, z) + 1, z, 0).blocks()));
		}
		return out;
	}

	/** The first of the blocks on the quay, {x, z}: three in a row, a row behind the other. */
	static final int[] BANCHINA = {606, 742};
	private static final int NAVE = 14;

	/** How many blocks wait on the quay: two more each working day, until the ship of every other week takes them. */
	static int inBanchina(long day) {
		int n = 0;
		for (long d = day - Math.floorMod(day, (long) NAVE); d <= day; d++) {
			n += lavora(d) ? 2 : 0;
		}
		return n;
	}

	// ------------------------------------------------------------------ the men and the machines

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		boolean open = aperta(clock), seen = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - X, p.getZ() - Z) < 150);
		if (seen) {
			macchina(city, MacchinaCavaEntity.FILO, FILO, open);
			macchina(city, MacchinaCavaEntity.ESCAVATORE, ESCAVATORE, open);
			macchina(city, MacchinaCavaEntity.PALA, PALA, open);
			if (open && city.getGameTime() % 100 < 20) {
				city.playSound(null, FILO[0], PIANO + 1.5, FILO[1], FILO_SUONO, SoundSource.BLOCKS, 1.4f, 1f);
			}
		}
		Volontari.tiene(city, TEAM, (int) UOMINI[0][0], (int) UOMINI[0][1], UOMINI.length, open, (e, k) -> {
			double[] at = UOMINI[Math.min(k, UOMINI.length - 1)];
			e.setTarget((int) Math.floor(at[0]), (int) Math.floor(at[1]), e.activity(), 1);
			CitizenAccessories.part(e, Abito.MURATORE, Accessorio.ELMETTO_CANTIERE, k == 0 ? Accessorio.TACCUINO : k == 2 ? Accessorio.BADILE : null, null, null);
		});
		for (Iterator<Map.Entry<UUID, Viaggio>> i = VIAGGI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Viaggio> e = i.next();
			Viaggio v = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Entity found = city.getEntity(v.lorry);
			if (p == null || v.day != day || CityCalendar.hour(clock) >= 19) {
				if (p != null) {
					meta(p, null);
					p.sendSystemMessage(Component.translatable(KEY + "tardi").withStyle(ChatFormatting.GRAY));
				}
				VehiclesFeature.ritira(v.lorry);
				i.remove();
				continue;
			}
			double[] to = arrivo(v.porto);
			if (to != null && found instanceof VehicleEntity lorry && p.getVehicle() == lorry && Math.hypot(lorry.getX() - to[0], lorry.getZ() - to[1]) <= QUI && lorry.passo() < FERMO) {
				i.remove();
				consegna(city, p, v);
			}
		}
	}

	private static void macchina(ServerLevel city, int which, double[] at, boolean open) {
		MacchinaCavaEntity m = MACCHINE[which];
		if (m == null || m.isRemoved() || m.level() != city) {
			if (city.getChunkSource().getChunkNow((int) at[0] >> 4, (int) Math.floor(at[1]) >> 4) == null) {
				return;
			}
			m = MacchinaCavaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
			if (m == null) {
				return;
			}
			m.snapTo(at[0], PIANO, at[1], (float) at[2], 0);
			if (!city.addFreshEntity(m)) {
				return;
			}
			MACCHINE[which] = m;
		}
		m.set(which, open);
	}

	// ------------------------------------------------------------------ the foreman

	private static boolean capo(Resident r) {
		List<UUID> team = Volontari.chi(TEAM);
		return !team.isEmpty() && team.getFirst().equals(r.id());
	}

	private static Item casco() {
		return PersonaggiFeature.item(Accessorio.ELMETTO_CANTIERE);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) > 8 || !Volontari.chi(TEAM).contains(r.id())) {
			return;
		}
		long clock = npc.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (capo(r) && aperta(clock) && CityCalendar.hour(clock) < ULTIMA) {
			if (FATTA.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				out.add(new DialogueOptions.Option("cava_parete", Component.translatable(KEY + "opzione.parete"), 12));
			}
			if (!VIAGGI.containsKey(p.getUUID()) && PORTATO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				out.add(new DialogueOptions.Option("cava_paese", Component.translatable(KEY + "opzione.paese"), 13));
				out.add(new DialogueOptions.Option("cava_porto", Component.translatable(KEY + "opzione.porto"), 14));
			}
		}
		out.add(new DialogueOptions.Option("cava_come", Component.translatable(KEY + "opzione.come"), 27));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("cava_") || !Volontari.chi(TEAM).contains(r.id()) || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (id.equals("cava_come")) {
			return dice("come." + Math.floorMod(r.identity().index() + day, 6L));
		}
		if (!capo(r) || !aperta(clock)) {
			return null;
		}
		if (id.equals("cava_parete")) {
			if (FATTA.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day || !ServerPlayNetworking.canSend(p, Leggi.TYPE)) {
				return null;
			}
			if (!p.getInventory().contains(s -> s.is(casco())) && !p.getItemBySlot(EquipmentSlot.HEAD).is(casco())) {
				p.getInventory().placeItemBackInInventory(new ItemStack(casco()), net.minecraft.util.Prediction.SERVER_ONLY);
				return dice("casco");
			}
			if (!p.getItemBySlot(EquipmentSlot.HEAD).is(casco())) {
				return dice("mettilo");
			}
			long seed = CityHash.mix(day * 7_919 + p.getUUID().getLeastSignificantBits());
			LETTURE.put(p.getUUID(), seed);
			ServerPlayNetworking.send(p, new Leggi(seed));
			return dice("parete");
		}
		return prendi(city, p, id.equals("cava_porto"), day);
	}

	private static DialogueOptions.Reply dice(String what, Object... args) {
		String key = KEY + "dice." + what;
		return DialogueOptions.Reply.of(new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune"));
	}

	/** The wire goes in where one has drawn. */
	private static void taglia(ServerPlayer p, List<Integer> numbers) {
		Long seed = LETTURE.remove(p.getUUID());
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (seed == null || !aperta(clock) || FATTA.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day || numbers.size() % 4 != 0) {
			return;
		}
		List<Taglio> cuts = new ArrayList<>();
		for (int k = 0; k + 3 < numbers.size(); k += 4) {
			cuts.add(new Taglio(numbers.get(k), numbers.get(k + 1), numbers.get(k + 2), numbers.get(k + 3)));
		}
		if (!Parete.validi(cuts)) {
			return;
		}
		FATTA.put(p.getUUID(), day);
		Parete face = new Parete(seed);
		long pay = Parete.GIORNATA;
		int whole = 0;
		for (Taglio t : cuts) {
			boolean cracked = face.crepato(t);
			whole += cracked ? 0 : 1;
			pay += face.valore(t);
			p.sendSystemMessage(Component.translatable(KEY + (cracked ? "informe" : "intero"), Parete.metri(t.l()), Parete.metri(t.a())).withStyle(cracked ? ChatFormatting.GOLD : ChatFormatting.GREEN));
		}
		long best = Parete.GIORNATA + face.migliori().stream().mapToLong(face::valore).sum();
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.cava", "Custonaci");
		p.sendSystemMessage(Component.translatable(KEY + (pay * 10 >= best * 8 ? "bravo" : whole == 0 ? "peccato" : "bene"), Money.format(pay)).withStyle(ChatFormatting.YELLOW));
		if (pay * 10 >= best * 8) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		}
	}

	// ------------------------------------------------------------------ the lorry

	private static double[] arrivo(boolean port) {
		if (port) {
			return new double[] {PORTO_X, PORTO_Z};
		}
		Opificio o = Opificio.di("custonaci", "segheria");
		return o == null ? null : new double[] {o.arrivoX(), o.arrivoZ()};
	}

	private static void meta(ServerPlayer p, double[] to) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, to == null ? new Autisti.Meta(0, 0, "", 0) : new Autisti.Meta((int) to[0], (int) to[1], KEY + "meta", 0xFFE9DDC4));
		}
	}

	private static DialogueOptions.Reply prendi(ServerLevel city, ServerPlayer p, boolean port, long day) {
		if (VIAGGI.containsKey(p.getUUID()) || PORTATO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			return null;
		}
		if (!Autoscuola.licensed(p, VehicleType.PIANALE)) {
			return dice("patente");
		}
		VehicleEntity lorry = VehiclesFeature.type(VehicleType.PIANALE).create(city, EntitySpawnReason.EVENT);
		double[] to = arrivo(port);
		if (lorry == null || to == null) {
			return null;
		}
		lorry.snapTo(PARTENZA[0], CityTerrain.surfaceY(city, PARTENZA[0], PARTENZA[1]), PARTENZA[1], (float) PARTENZA[2], 0f);
		lorry.setYBodyRot((float) PARTENZA[2]);
		lorry.setYHeadRot((float) PARTENZA[2]);
		lorry.setColor((int) Math.floorMod(p.getUUID().getLeastSignificantBits(), 2L));
		VehiclesFeature.affida(lorry, p.getUUID());
		if (!city.addFreshEntity(lorry)) {
			return null;
		}
		VIAGGI.put(p.getUUID(), new Viaggio(lorry.getUUID(), port, day));
		meta(p, to);
		PhoneService.notify(p, Component.translatable(KEY + "mittente"), "comune", Component.translatable(KEY + (port ? "istruzioni_porto" : "istruzioni_paese"), Money.format(port ? AL_PORTO : AL_PAESE)));
		return dice(port ? "porto" : "paese");
	}

	private static void consegna(ServerLevel city, ServerPlayer p, Viaggio v) {
		PORTATO.put(p.getUUID(), v.day);
		meta(p, null);
		VehiclesFeature.ritira(v.lorry);
		long pay = v.porto ? AL_PORTO : AL_PAESE;
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.cava_carico", v.porto ? "Porto di Trapani" : "Custonaci");
		p.sendSystemMessage(Component.translatable(KEY + (v.porto ? "consegnato_porto" : "consegnato_paese"), Money.format(pay)).withStyle(ChatFormatting.GREEN));
	}
}
