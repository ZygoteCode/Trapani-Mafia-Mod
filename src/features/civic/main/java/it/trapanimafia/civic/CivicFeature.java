package it.trapanimafia.civic;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Civic life against organised crime: when an investigation ends with the arrest of a member of a (fictional)
 * organisation, a building of that organisation near the member's home is seized and, two days later, confiscated
 * and given to an association for a social use (after-school club, library, youth centre, anti-racket office,
 * cooperative), as Italian law 109/1996 provides. A plaque goes up by the door, volunteers work there in the day and
 * players can lend a hand. See docs/CIVIC.md.
 */
public final class CivicFeature implements ModInitializer {
	/** The tower crane of a restoration (phase 19 [UL-38]). */
	public static final net.minecraft.world.entity.EntityType<it.trapanimafia.civic.edilizia.GruEntity> GRU = net.minecraft.core.Registry.register(
			net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE, it.trapanimafia.core.TrapaniIds.id("gru"),
			net.minecraft.world.entity.EntityType.Builder.<it.trapanimafia.civic.edilizia.GruEntity>of(it.trapanimafia.civic.edilizia.GruEntity::new,
							net.minecraft.world.entity.MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(1.6f, 4f).clientTrackingRange(16).updateInterval(20)
					.build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, it.trapanimafia.core.TrapaniIds.id("gru"))));
	public static final AttachmentType<CivicData> CIVIC = AttachmentRegistry.create(TrapaniIds.id("civic"),
			b -> b.persistent(CivicData.CODEC));
	/** The register of the committee of free trade (see {@link Committee}). */
	/** The bins of the collection in the street (see Rifiuti). */
	static final AttachmentType<Rifiuti.Data> RIFIUTI = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("rifiuti"), b -> b.persistent(Rifiuti.Data.CODEC)));
	/** The potholes open and those already counted (see Buche). */
	static final AttachmentType<Buche.Data> BUCHE = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("buche"), b -> b.persistent(Buche.Data.CODEC)));
	/** The jackhammer of the road works. */
	static final net.minecraft.sounds.SoundEvent MARTELLO_PNEUMATICO = it.trapanimafia.core.TrapaniSounds.register("martello_pneumatico");
	/** The open tickets of the Polizia Municipale (see Verbali). */
	static final AttachmentType<Verbali.Data> VERBALI = AttachmentRegistry.create(TrapaniIds.id("verbali"), b -> b.persistent(Verbali.Data.CODEC));
	/** The ZTL gates already put at the kerb (see VarchiZtl). */
	static final AttachmentType<List<Long>> ZTL_VARCHI = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("ztl_varchi_a_terra"), b -> b.persistent(VarchiZtl.PLACED)));
	/** The day the ladder and the watering cans were put at the gate of the cemetery (see Cimitero). */
	static final AttachmentType<Long> CIMITERO = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("cimitero"), b -> b.persistent(Cimitero.DONE)));
	/** The leaves taken by the pruning and the heaps of branches (see Giardinieri). */
	static final AttachmentType<Giardinieri.Data> POTATURE = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("potature"), b -> b.persistent(Giardinieri.Data.CODEC)));
	/** The chainsaw of the crew of the public gardens. */
	public static final net.minecraft.sounds.SoundEvent MOTOSEGA = it.trapanimafia.core.TrapaniSounds.register("motosega");
	/** The lamp posts gone out (see Luci). */
	static final AttachmentType<Luci.Data> LUCI = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("luci"), b -> b.persistent(Luci.Data.CODEC)));
	/** The buzz of a street lamp gone out. */
	static final net.minecraft.sounds.SoundEvent RONZIO_LAMPIONE = it.trapanimafia.core.TrapaniSounds.register("ronzio_lampione");
	/** The tanks of the family homes of the players (see Acqua). */
	static final AttachmentType<Acqua.Data> ACQUA = AttachmentRegistry.create(TrapaniIds.id("acqua"), b -> b.persistent(Acqua.Data.CODEC));
	/** The whistle of the air in the pipes of a dry tap. */
	static final net.minecraft.sounds.SoundEvent FISCHIO_TUBI = it.trapanimafia.core.TrapaniSounds.register("fischio_tubi");
	/** The jerrycan of twenty litres from the water tanker of the Protezione civile (see Autobotte). */
	static final net.minecraft.world.item.Item TANICA_ACQUA = it.trapanimafia.core.TrapaniItems.register("tanica_acqua", net.minecraft.world.item.Item::new,
			new net.minecraft.world.item.Item.Properties().stacksTo(1));
	/** The numbered work gloves of the collection crew (see OperatoreEcologico). */
	static final net.minecraft.world.item.Item GUANTI_LAVORO = it.trapanimafia.core.TrapaniItems.register("guanti_lavoro", net.minecraft.world.item.Item::new,
			new net.minecraft.world.item.Item.Properties().stacksTo(1));
	/** The tools of the road crew (see SquadraStrade): the bucket of hot asphalt, the hand roller, the bulb of the street lamps. */
	static final net.minecraft.world.item.Item SECCHIO_BITUME = it.trapanimafia.core.TrapaniItems.register("secchio_bitume", net.minecraft.world.item.Item::new,
			new net.minecraft.world.item.Item.Properties().stacksTo(1));
	static final net.minecraft.world.item.Item RULLO_ASFALTO = it.trapanimafia.core.TrapaniItems.register("rullo_asfalto", net.minecraft.world.item.Item::new,
			new net.minecraft.world.item.Item.Properties().stacksTo(1));
	static final net.minecraft.world.item.Item LAMPADINA = it.trapanimafia.core.TrapaniItems.register("lampadina", net.minecraft.world.item.Item::new,
			new net.minecraft.world.item.Item.Properties().stacksTo(16));
	/** The whistle and the ticket book of who takes the place of an officer (see VigileUrbano). */
	static final net.minecraft.world.item.Item FISCHIETTO = it.trapanimafia.core.TrapaniItems.register("fischietto", net.minecraft.world.item.Item::new,
			new net.minecraft.world.item.Item.Properties().stacksTo(1));
	static final net.minecraft.world.item.Item BLOCCHETTO_VERBALI = it.trapanimafia.core.TrapaniItems.register("blocchetto_verbali", net.minecraft.world.item.Item::new,
			new net.minecraft.world.item.Item.Properties().stacksTo(1));
	static final net.minecraft.sounds.SoundEvent BITUME_VERSATO = it.trapanimafia.core.TrapaniSounds.register("bitume_versato"),
			RULLO = it.trapanimafia.core.TrapaniSounds.register("rullo_asfalto");
	/** The traffic plan in force and the one before the council (see PianoComune). */
	static final AttachmentType<PianoComune.Data> PIANO = AttachmentRegistry.create(TrapaniIds.id("piano_traffico"), b -> b.persistent(PianoComune.Data.CODEC));
	/** The barriers of the crew standing in a street, to be put back as it was (see SquadraStrade). */
	static final AttachmentType<List<SquadraStrade.Posata>> TRANSENNE = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("transenne_squadra"),
			b -> b.persistent(SquadraStrade.Posata.CODEC.listOf())));
	/** The bags and the bulky things left in the outskirts (see Cumuli). */
	static final AttachmentType<Cumuli.Data> CUMULI = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("cumuli"), b -> b.persistent(Cumuli.Data.CODEC)));
	static final AttachmentType<Committee.Data> COMMITTEE = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("committee"),
			b -> b.persistent(Committee.Data.CODEC)), d -> new Committee.Data(d.shops(), d.support(), d.nextThreshold(), d.supported(), List.of()));
	/** The places named after imaginary people who resisted (see {@link Targhe}). */
	static final AttachmentType<List<String>> TARGHE = AttachmentRegistry.create(TrapaniIds.id("targhe"),
			b -> b.persistent(Targhe.CODEC));
	/** An officer's file on a member's money (see {@link Patrimonio}). */
	static final AttachmentType<Patrimonio.Data> PATRIMONIO = AttachmentRegistry.create(TrapaniIds.id("patrimonio"),
			b -> b.persistent(Patrimonio.Data.CODEC).copyOnDeath());
	/** The Comune and the Prefecture: rigged contracts, inspections, dissolution, interdictions (see {@link Comune}). */
	static final AttachmentType<Comune.Data> COMUNE = AttachmentRegistry.create(TrapaniIds.id("comune"),
			b -> b.persistent(Comune.Data.CODEC));
	/** The young: the memory project, the recruiting (see {@link Giovani}). */
	static final AttachmentType<Giovani.Data> GIOVANI = AttachmentRegistry.create(TrapaniIds.id("giovani"),
			b -> b.persistent(Giovani.Data.CODEC));
	/** The register of the neighbourhood radio (see {@link Radio}). */
	static final AttachmentType<Radio.Data> RADIO = AttachmentRegistry.create(TrapaniIds.id("radio"),
			b -> b.persistent(Radio.Data.CODEC));
	private static volatile MinecraftServer running;

	/** The server running now, or null. */
	static MinecraftServer server() {
		return running;
	}

	/** The register of the confiscated concrete works (see {@link Impresa}). */
	static final AttachmentType<Impresa.Data> IMPRESA = AttachmentRegistry.create(TrapaniIds.id("impresa"),
			b -> b.persistent(Impresa.Data.CODEC));
	/** The reports followed by the antiracket association (see {@link Antiracket}). */
	static final AttachmentType<Antiracket.Data> ANTIRACKET = AttachmentRegistry.create(TrapaniIds.id("antiracket"),
			b -> b.persistent(Antiracket.Data.CODEC));
	/** The stickers at dawn (see {@link Stickers}). */
	static final AttachmentType<Stickers.Data> STICKERS = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("stickers"),
			b -> b.persistent(Stickers.Data.CODEC)), d -> new Stickers.Data(d.eventDay(), List.of(), d.rolls()));
	/** Days between the seizure and the opening (seals, confiscation and call for projects, building works). */
	static final int ASSIGN_AFTER_DAYS = 3;
	/** Volunteers working at each reused building while a player is near, in the day. */
	static final int VOLUNTEERS = 2;
	private static volatile long lastSeizedDay = Long.MIN_VALUE, lastAssignedDay = Long.MIN_VALUE, lastCallDay = Long.MIN_VALUE,
			lastAbandonedDay = Long.MIN_VALUE;
	/** Buildings whose abandonment already made the news (not saved: after a restart it may be told again). */
	private static final java.util.Set<Integer> ABANDONMENT_TOLD = java.util.concurrent.ConcurrentHashMap.newKeySet();
	/** The use written on the plaque. */
	static final Map<String, String> PLAQUE_USE = Map.of("doposcuola", "Doposcuola", "biblioteca", "Biblioteca", "centro_giovanile",
			"Centro giovanile", "antiracket", "Sportello antiracket", "cooperativa", "Cooperativa sociale", "centro_anziani", "Centro anziani", "presidio", "Presidio della Polizia Municipale",
			"palestra", "Palestra popolare", "campetto", "Scuola calcio popolare", "laboratorio_arco", "Sala dei ragazzi");
	/** Residents volunteering now, by confiscation id. */
	static final Map<Integer, List<UUID>> ON_DUTY = new HashMap<>();

	/** Whether some property given back to the town is open with one of these uses. */
	public static boolean opened(net.minecraft.server.MinecraftServer server, java.util.Collection<String> uses) {
		return data(server).confiscations().stream().anyMatch(c -> c.assigned() && uses.contains(c.use()));
	}

	/** The ground floors the town could give away now, by their doors (phase 29 [AR-46]): first those nobody has asked for, the nearest to a point before the others, then some the State had taken long ago. */
	public static List<int[]> liberi(MinecraftServer server, int x, int z, int many, long day) {
		CityRepository.Loaded city = CityRepository.get();
		List<int[]> out = new java.util.ArrayList<>();
		if (city == null) {
			return out;
		}
		CivicData d = data(server);
		d.confiscations().stream().filter(c -> aspetta(c, day)).sorted(java.util.Comparator.comparingDouble(c -> Math.hypot(c.x() - x, c.z() - z))).forEach(c -> out.add(new int[] {c.x(), c.z()}));
		java.util.Set<String> taken = new java.util.HashSet<>(d.takenKeys());
		for (int[] step : new int[][] {{0, 0}, {420, 0}, {-420, 0}, {0, 420}, {0, -420}, {840, 0}, {840, -420}, {1_260, -200}}) {
			ConfiscationPlanner.Pick pick = ConfiscationPlanner.pick(city.data(), city.index(), x + step[0], z + step[1], taken);
			for (int k = 0; k < 6 && pick != null && out.size() < many; k++) {
				taken.add(pick.key());
				out.add(new int[] {pick.doorX(), pick.doorZ()});
				pick = ConfiscationPlanner.pick(city.data(), city.index(), x + step[0], z + step[1], taken);
			}
		}
		return out;
	}

	private static boolean aspetta(CivicData.Confiscation c, long day) {
		CivicData.Phase phase = CivicData.Phase.of(c, day);
		return (phase == CivicData.Phase.CONFISCATED || phase == CivicData.Phase.ABANDONED) && c.proposals().isEmpty() && !c.decided();
	}

	/**
	 * The town gives one of them to an association that has come with its own project. The works begin tomorrow, the day after it opens. Whoever comes second finds the first one's.
	 *
	 * @return it, or null where that door is nobody's to give
	 */
	public static CivicData.Confiscation affida(MinecraftServer server, int doorX, int doorZ, String use, String association, long day) {
		CivicData.Confiscation mine = bene(server, use);
		CityRepository.Loaded city = CityRepository.get();
		if (mine != null || city == null) {
			return mine;
		}
		CivicData d = data(server);
		CivicData.Confiscation it = d.confiscations().stream().filter(c -> c.x() == doorX && c.z() == doorZ && aspetta(c, day)).findFirst().orElse(null);
		if (it == null) {
			java.util.Set<String> taken = new java.util.HashSet<>(d.takenKeys());
			ConfiscationPlanner.Pick pick = ConfiscationPlanner.pick(city.data(), city.index(), doorX, doorZ, taken);
			while (pick != null && (pick.doorX() != doorX || pick.doorZ() != doorZ) && taken.size() < d.takenKeys().size() + 4) {
				taken.add(pick.key());
				pick = ConfiscationPlanner.pick(city.data(), city.index(), doorX, doorZ, taken);
			}
			if (pick == null) {
				return null;
			}
			it = new CivicData.Confiscation(d.nextId(), pick.key(), pick.doorX(), pick.doorZ(), pick.label(), use, association, "", day - 9, false, false, -1);
		}
		CivicData.Confiscation given = it.affidato(use, association, day);
		save(server, d.with(given));
		return given;
	}

	/** The property with that use, or null. */
	public static CivicData.Confiscation bene(net.minecraft.server.MinecraftServer server, String use) {
		return data(server).confiscations().stream().filter(c -> c.use().equals(use) && c.decided()).findFirst().orElse(null);
	}

	/** The uses of a confiscated property that are a service for the young. */
	public static List<String> youthServices() {
		return Giovani.SERVICES;
	}

	/** The social uses a call for projects can choose among. */
	public static final List<String> CALL_USES = List.of("doposcuola", "biblioteca", "centro_giovanile", "centro_anziani", "antiracket", "cooperativa", "presidio", "palestra", "campetto", "rifugio");

	/** Whether a use is one nobody is told the address of: a home for women and children who have had to leave theirs. No plaque, no place on the map, no volunteers at the door. */
	public static boolean riservato(String use) {
		return "rifugio".equals(use);
	}

	/** Client -> server: refresh the "Comune" app ("aggiorna") or propose a use for a building ("proponi"). */
	public record CallAction(String action, int id, String use) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<CallAction> TYPE = new Type<>(TrapaniIds.id("civic_call_action"));
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, CallAction> CODEC =
				net.minecraft.network.codec.StreamCodec.of((buf, a) -> {
					buf.writeUtf(a.action, 16);
					buf.writeVarInt(a.id);
					buf.writeUtf(a.use, 32);
				}, buf -> new CallAction(buf.readUtf(16), buf.readVarInt(), buf.readUtf(32)));

		@Override
		public Type<CallAction> type() {
			return TYPE;
		}
	}

	/**
	 * One line of the app: a building, its phase ("bando" while the call is open), the proposals so far as
	 * "use=count;...", the player's own proposal or "" and the use (chosen or decided).
	 */
	public record Call(int id, String label, String phase, String tallies, String mine, String use, int x, int z) {
	}

	/** Server -> client: the calls for projects and the buildings already given back to the city. */
	public record Calls(List<Call> calls) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<Calls> TYPE = new Type<>(TrapaniIds.id("civic_calls"));
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Calls> CODEC =
				net.minecraft.network.codec.StreamCodec.of((buf, l) -> {
					buf.writeVarInt(Math.min(40, l.calls.size()));
					for (Call c : l.calls.subList(0, Math.min(40, l.calls.size()))) {
						buf.writeVarInt(c.id());
						buf.writeUtf(c.label(), 128);
						buf.writeUtf(c.phase(), 16);
						buf.writeUtf(c.tallies(), 256);
						buf.writeUtf(c.mine(), 32);
						buf.writeUtf(c.use(), 32);
						buf.writeVarInt(c.x());
						buf.writeVarInt(c.z());
					}
				}, buf -> {
					int n = Math.min(40, buf.readVarInt());
					List<Call> out = new ArrayList<>(n);
					for (int i = 0; i < n; i++) {
						out.add(new Call(buf.readVarInt(), buf.readUtf(128), buf.readUtf(16), buf.readUtf(256), buf.readUtf(32), buf.readUtf(32),
								buf.readVarInt(), buf.readVarInt()));
					}
					return new Calls(List.copyOf(out));
				});

		@Override
		public Type<Calls> type() {
			return TYPE;
		}
	}

	/** One line of the «Viabilità» app: its text key and its arguments (keys themselves when they begin with trapani_mafia.). */
	public record Riga(String key, List<String> args) {
	}

	/** Server -> client: the lines of the «Viabilità» app (phase 19 [UL-13]). */
	public record ViabilitaRighe(List<Riga> righe) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<ViabilitaRighe> TYPE = new Type<>(TrapaniIds.id("civic_viabilita"));
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ViabilitaRighe> CODEC =
				net.minecraft.network.codec.StreamCodec.of((buf, l) -> {
					buf.writeVarInt(Math.min(24, l.righe.size()));
					for (Riga r : l.righe.subList(0, Math.min(24, l.righe.size()))) {
						buf.writeUtf(r.key(), 96);
						buf.writeVarInt(Math.min(6, r.args().size()));
						for (String a : r.args().subList(0, Math.min(6, r.args().size()))) {
							buf.writeUtf(a, 96);
						}
					}
				}, buf -> {
					int n = Math.min(24, buf.readVarInt());
					List<Riga> out = new ArrayList<>(n);
					for (int i = 0; i < n; i++) {
						String key = buf.readUtf(96);
						int m = Math.min(6, buf.readVarInt());
						List<String> args = new ArrayList<>(m);
						for (int k = 0; k < m; k++) {
							args.add(buf.readUtf(96));
						}
						out.add(new Riga(key, List.copyOf(args)));
					}
					return new ViabilitaRighe(List.copyOf(out));
				});

		@Override
		public Type<ViabilitaRighe> type() {
			return TYPE;
		}
	}

	/** What the "Comune" app shows to this player: open calls first, then the buildings already open. */
	static Calls calls(ServerPlayer p) {
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		List<Call> open = new ArrayList<>(), done = new ArrayList<>();
		String me = p.getUUID().toString();
		for (CivicData.Confiscation c : data(p.level().getServer()).confiscations()) {
			CivicData.Phase phase = CivicData.Phase.of(c, day);
			StringBuilder t = new StringBuilder();
			for (Map.Entry<String, Integer> e : c.proposals().entrySet()) {
				t.append(e.getKey()).append('=').append(e.getValue()).append(';');
			}
			String mine = "";
			if (c.proposers().contains(me)) {
				mine = "?";
			}
			// an abandoned building is still an open call: a project can bring it back
			boolean call = phase == CivicData.Phase.CONFISCATED || phase == CivicData.Phase.ABANDONED;
			boolean hidden = !call && riservato(c.use());
			Call entry = new Call(c.id(), hidden ? "trapani_mafia.civic.riservato" : c.label(), call ? "bando" : phase.name().toLowerCase(java.util.Locale.ROOT),
					t.toString(), mine, phase == CivicData.Phase.ABANDONED ? "abbandono" : call ? "" : c.use(), hidden ? 0 : c.x(), hidden ? 0 : c.z());
			(call ? open : done).add(entry);
		}
		java.util.Collections.reverse(done);
		open.addAll(done);
		// the committee of the free shops: the support so far, then every shop with its place on the map
		Committee.Data cd = Committee.data(p.level().getServer());
		if (!cd.shops().isEmpty()) {
			open.add(new Call(-2, "", "sostegno", cd.support() + "/" + cd.nextThreshold(), "", "", 0, 0));
			java.util.Map<Long, Resident> staffed = Committee.staffedShops();
			CityRepository.Loaded city = CityRepository.get();
			for (long ref : cd.shops()) {
				Resident keeper = staffed.get(ref);
				it.trapanimafia.world.city.CityFeatures.Poi poi = null;
				if (city != null) {
					for (var q : city.data().pois()) {
						if (q.osmRef() == ref) {
							poi = q;
							break;
						}
					}
				}
				String name = keeper != null && !keeper.work().placeName().isEmpty() ? keeper.work().placeName() : "trapani_mafia.civic.shop";
				open.add(new Call(-1, name, "libero", "", "", "", poi == null ? 0 : poi.blockX(), poi == null ? 0 : poi.blockZ()));
			}
		}
		// the young and the organisations: where the services are few, the risk is high (phase 10 [15])
		long today = RoutinePlanner.day(p.level().getOverworldClockTime());
		Comune.Data comune = Comune.data(p.level().getServer());
		if (comune.dissolved(today)) {
			open.add(0, new Call(-4, "", "commissione", Long.toString(comune.dissolvedUntil() - today), "", "", 0, 0));
		}
		// the budget of the month, for everyone to read (phase 16)
		open.add(new Call(-5, "", "bilancio", Bilancio.tallies(p.level().getServer(), today), "", "", 0, 0));
		java.util.Map<it.trapanimafia.residents.gen.Quartiere, Integer> services = Giovani.services(p.level().getServer(), today);
		for (it.trapanimafia.residents.gen.Quartiere q : it.trapanimafia.residents.gen.Quartiere.values()) {
			if (q.reach > 0) {
				int n = services.getOrDefault(q, 0);
				open.add(new Call(-3, q.key(), "giovani", Giovani.level(Giovani.risk(q, n)) + "/" + n, "", "", q.x, q.z));
			}
		}
		return new Calls(open);
	}

	/** A player's proposal for an open call: once per building, +2 civic reputation, a thank-you from the Comune. */
	static boolean propose(ServerPlayer p, int id, String use) {
		if (!CALL_USES.contains(use)) {
			return false;
		}
		MinecraftServer server = p.level().getServer();
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		CivicData d = data(server);
		for (CivicData.Confiscation c : d.confiscations()) {
			if (c.id() != id) {
				continue;
			}
			String me = p.getUUID().toString();
			CivicData.Phase phase = CivicData.Phase.of(c, day);
			if ((phase != CivicData.Phase.CONFISCATED && phase != CivicData.Phase.ABANDONED) || c.proposers().contains(me)) {
				return false;
			}
			CivicData.Confiscation proposed = c.withProposal(me, use);
			// a project after the call should have closed: the works start tomorrow
			if (day - c.seizedDay() >= 2 && c.restartDay() == Long.MIN_VALUE && !c.decided()) {
				proposed = proposed.restartedOn(day);
			}
			save(server, d.with(proposed));
			it.trapanimafia.factions.FactionsFeature.setProfile(p, it.trapanimafia.factions.FactionsFeature.profile(p)
					.withReputation(it.trapanimafia.factions.Profile.CITY, 2));
			PhoneService.notify(p, Component.literal("Comune di Trapani"), "comune",
					Component.translatable("trapani_mafia.civic.proposal_thanks", Component.translatable("trapani_mafia.civic.use." + use), c.label()));
			return true;
		}
		return false;
	}

	/** The shops of the committee of free trade (OSM references), for the autotest. */
	public static List<Long> committeeShops(MinecraftServer server) {
		return Committee.shops(server);
	}

	/** White sheets on the balconies around (x, z) (as after an attempted extortion); for the autotest. */
	public static int hangSheets(ServerLevel city, int x, int z) {
		return Committee.hangSheets(city, x, z);
	}

	/** The first sheet hanging, or null. */
	public static BlockPos firstSheet(MinecraftServer server) {
		List<Long> sheets = Committee.data(server).sheets();
		return sheets.isEmpty() ? null : BlockPos.of(sheets.getFirst());
	}

	/** Sheets still hanging. */
	public static int sheetsHanging(MinecraftServer server) {
		return Committee.data(server).sheets().size();
	}

	/** Purchases supporting the committee so far. */
	public static int committeeSupport(MinecraftServer server) {
		return Committee.data(server).support();
	}

	/** The posts of the municipal police open in confiscated buildings, as columns; refreshed every minute by the server. */
	private static volatile List<int[]> presidi = List.of();

	/** Whether a column is within 300 blocks of a post of the municipal police in a confiscated building. */
	static boolean presidio(double x, double z) {
		for (int[] p : presidi) {
			if (Math.hypot(p[0] - x, p[1] - z) <= 300) {
				return true;
			}
		}
		return false;
	}

	private static void refreshPresidi(MinecraftServer server) {
		List<int[]> out = new java.util.ArrayList<>();
		for (CivicData.Confiscation c : data(server).confiscations()) {
			if (c.assigned() && "presidio".equals(c.use())) {
				out.add(new int[] {c.x(), c.z()});
			}
		}
		presidi = List.copyOf(out);
	}

	public static CivicData data(MinecraftServer server) {
		CivicData d = server.overworld().getAttached(CIVIC);
		return d == null ? CivicData.EMPTY : d;
	}

	static void save(MinecraftServer server, CivicData d) {
		server.overworld().setAttached(CIVIC, d);
	}

	@Override
	public void onInitialize() {
		it.trapanimafia.world.live.mare.Navigazione.CANTIERE = it.trapanimafia.civic.edilizia.CantiereEdile::chiatta;
		Rifiuti.register();
		Cumuli.register();
		OperatoreEcologico.register();
		Acqua.register();
		Autobotte.register();
		Luci.register();
		PuliziaStrade.register();
		Giardinieri.register();
		Cimitero.register();
		Viabilita.register();
		VarchiZtl.register();
		Sosta.register();
		Buche.register();
		ControlliPatente.register();
		Cantieri.register();
		it.trapanimafia.civic.edilizia.Ponteggi.register();
		it.trapanimafia.civic.edilizia.ImpresaEdile.register();
		it.trapanimafia.civic.lavori.CantieriAperti.register();
		SquadraStrade.register();
		VigileUrbano.register();
		PianoComune.register();
		Velocita.register();
		Pannelli.register();
		TrapaniEvents.CULPRIT_ARRESTED.register((officer, resident, faction, homeX, homeZ) -> {
			if (faction != null && !faction.isEmpty()) {
				seize(officer, faction, homeX, homeZ, false);
			}
		});
		Riparo.server(server -> {
			if (server.getTickCount() % 100 == 61) {
				ServerLevel city = TrapaniWorld.level(server);
				if (city != null) {
					tick(city);
					CasaComune.tick(server, data(server), RoutinePlanner.day(city.getOverworldClockTime()), RoutinePlanner.hour(city.getOverworldClockTime()));
					Committee.stickers(city);
					Impresa.tick(server);
					Radio.tick(city);
					Giovani.tick(server, RoutinePlanner.day(city.getOverworldClockTime()), RoutinePlanner.hour(city.getOverworldClockTime()));
					Comune.tick(server, RoutinePlanner.day(city.getOverworldClockTime()));
					Targhe.tick(city);
					Committee.takeSheetsDown(city);
					Antiracket.tick(server);
					Stickers.tick(server);
				}
			}
		});
		NewsDesk.addSpecial(day -> day == lastAssignedDay ? "trapani_mafia.news.special.bene_confiscato"
				: day == lastAbandonedDay ? "trapani_mafia.news.special.abbandono"
				: day == lastCallDay ? "trapani_mafia.news.special.bando"
				: day == lastSeizedDay ? "trapani_mafia.news.special.sequestro" : null);
		DialogueOptions.register(new VolunteerOptions());
		Campo.register();
		Deposizione.register();
		Terre.register();
		Protezione.register();
		Impresa.register();
		Radio.register();
		Giovani.register();
		Comune.register();
		DialogueOptions.register(new Patrimonio());
		Targhe.register();
		CasaAccoglienza.register();
		Scorta.register();
		Sportello.register();
		WhiteList.register();
		RelazioneDia.register();
		FondoAntiusura.register();
		Paura.register();
		// the damages of the trials (phase 13 [7]): the Comune spends them on the works of a confiscated building left to decay
		it.trapanimafia.core.Risarcimenti.paid = (cents, day) -> {
			Bilancio.DAMAGES.addAndGet(cents);
			MinecraftServer server = server();
			if (server == null) {
				return 0;
			}
			CivicData d = data(server);
			for (CivicData.Confiscation c : d.confiscations()) {
				if (CivicData.Phase.of(c, day) == CivicData.Phase.ABANDONED) {
					save(server, d.with(c.restartedOn(day)));
					it.trapanimafia.core.Risarcimenti.lastBuilding = c.label();
					return 1;
				}
			}
			it.trapanimafia.core.Risarcimenti.lastBuilding = "";
			return 0;
		};
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> running = server);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> running = null);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> BANDI_DETTI.clear());
		// a confiscated building that is now a post of the municipal police: the patrols come round sooner (docs/studi/MAFIA_E_ANTIMAFIA.md, 6.3)
		it.trapanimafia.core.Presidi.near = (x, z) -> presidio(x, z);
		Riparo.server(server -> {
			if (server.getTickCount() % 1200 == 3) {
				refreshPresidi(server);
			}
		});
		CasaComune.register();
		// "commercio libero": the committee of the shops that never pay the envelope
		it.trapanimafia.core.ShopCommittee.setRegister(Committee::member);
		it.trapanimafia.core.ShopCommittee.quanti = () -> running == null ? 0 : Committee.shops(running).size();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Committee::seed);
		TrapaniEvents.CRIME_COMMITTED.register((player, kind, severity, where, victim) -> {
			if ("estorsione".equals(kind)) {
				Committee.onExtortion(player.level().getServer(), victim, where);
				Antiracket.onExtortion(player, victim);
			}
		});
		TrapaniEvents.PURCHASE_MADE.register((player, shopRef, price) -> {
			Committee.onPurchase(player, shopRef);
			Antiracket.onPurchase(player, shopRef);
		});
		NewsDesk.addSpecial(day -> day == Committee.lastJoinDay ? "trapani_mafia.news.special.comitato" : null);
		// accompanying those who report: the antiracket association
		NewsDesk.addSpecial(Antiracket::newsKey);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Antiracket.reset();
			Stickers.reset();
			CasaComune.clear();
		});
		// the stickers at dawn
		NewsDesk.addSpecial(Stickers::newsKey);
		it.trapanimafia.core.TalkOfTheTown.register(day -> Stickers.up(day) ? "adesivi" : null);
		DialogueOptions.register(new Stickers.Options());
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer sp) || !Stickers.isRoll(player.getItemInHand(hand))) {
				return net.minecraft.world.InteractionResult.PASS;
			}
			return Stickers.putUp(sp, player.getItemInHand(hand), hit.getBlockPos(), hit.getDirection())
					? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.FAIL;
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("adesivi").requires(TrapaniCommands.ADMIN).executes(c -> {
			MinecraftServer server = c.getSource().getServer();
			Stickers.start(server, true);
			ServerPlayer p = c.getSource().getPlayer();
			int n = p == null ? 0 : Stickers.putUpAround(TrapaniWorld.level(server), p.getBlockX(), p.getBlockZ(), 20, p.getRandom());
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.civic.stickers.forced", n), false);
			return 1;
		})));
		DialogueOptions.register(new Antiracket.Options());
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("denuncia").requires(TrapaniCommands.ADMIN).executes(c -> {
			Antiracket.Case done = Antiracket.attempt(c.getSource().getServer());
			if (done == null) {
				c.getSource().sendFailure(Component.translatable("trapani_mafia.civic.antiracket.none"));
				return 0;
			}
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.civic.antiracket.forced", done.street()), false);
			return 1;
		})));
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(CallAction.TYPE, CallAction.CODEC);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(Calls.TYPE, Calls.CODEC);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(ViabilitaRighe.TYPE, ViabilitaRighe.CODEC);
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(CallAction.TYPE, (payload, context) -> {
			ServerPlayer p = context.player();
			if ("viabilita".equals(payload.action())) {
				net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, Viabilita.righe(p));
				return;
			}
			if (payload.action().startsWith("piano")) {
				PianoComune.request(p, payload.action(), payload.id());
				return;
			}
			if ("proponi".equals(payload.action())) {
				propose(p, payload.id(), payload.use());
			}
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, calls(p));
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("confisca").requires(TrapaniCommands.ADMIN).executes(c -> {
			ServerPlayer p = c.getSource().getPlayerOrException();
			CivicData.Confiscation done = seize(p, "", p.getBlockX(), p.getBlockZ(), true);
			if (done == null) {
				c.getSource().sendFailure(Component.translatable("trapani_mafia.civic.nothing_to_seize"));
				return 0;
			}
			return 1;
		}).then(Commands.literal("fasi").executes(c -> {
			// a seizure that goes through every phase, one game day each
			ServerPlayer p = c.getSource().getPlayerOrException();
			if (seize(p, "", p.getBlockX(), p.getBlockZ(), false) == null) {
				c.getSource().sendFailure(Component.translatable("trapani_mafia.civic.nothing_to_seize"));
				return 0;
			}
			return 1;
		}))));
	}

	/** A report followed by the antiracket association, as the autotest sees it. */
	public record ReportCase(int id, long shop, java.util.UUID keeper, long hearing, int support, String outcome) {
	}

	private static ReportCase view(Antiracket.Case c) {
		return c == null ? null : new ReportCase(c.id(), c.shop(), java.util.UUID.fromString(c.keeper()), c.hearing(), c.support(), c.outcome());
	}

	/** The organisations try a shop now and the shopkeeper reports it (admin command, autotest). */
	public static ReportCase reportAttempt(MinecraftServer server) {
		return view(Antiracket.attempt(server));
	}

	public static ReportCase reportCase(MinecraftServer server, int id) {
		return view(Antiracket.data(server).cases().stream().filter(c -> c.id() == id).findFirst().orElse(null));
	}

	/** Runs the association's checks now (hearing, escort, outcome), for the autotest. */
	public static void reportTick(MinecraftServer server) {
		Antiracket.tick(server);
	}

	/** The town wakes up with the stickers now (admin command, autotest). */
	public static void stickersStart(MinecraftServer server) {
		Stickers.start(server, true);
	}

	/** Stickers up in the town (packed positions), for the autotest. */
	public static List<Long> stickersUp(MinecraftServer server) {
		return Stickers.data(server).placed();
	}

	/** One round of the stickers (put up near players, or taken down after five days), for the autotest. */
	public static void stickersTick(MinecraftServer server) {
		Stickers.tick(server);
	}

	/** A roll of stickers for the player (as from a shop of the committee), for the autotest. */
	public static boolean stickersRoll(ServerPlayer p) {
		return Stickers.giveRoll(p);
	}

	/** The player puts up a sticker from {@code roll} on a face of a block, for the autotest. */
	public static boolean stickerPutUp(ServerPlayer p, net.minecraft.world.item.ItemStack roll, BlockPos clicked, net.minecraft.core.Direction face) {
		return Stickers.putUp(p, roll, clicked, face);
	}

	public static boolean isStickerRoll(net.minecraft.world.item.ItemStack stack) {
		return Stickers.isRoll(stack);
	}

	/** True on a building where stickers are acceptable (not a church, a monument or a ruin). */
	public static boolean stickersAllowedOn(int x, int z) {
		return Stickers.plainBuilding(x, z);
	}

	public static boolean isSticker(ServerLevel city, BlockPos pos) {
		return Stickers.isSticker(city, pos);
	}

	/** True where the stickers may go: a plain building, not a church, a monument or a ruin. */
	public static boolean stickerSpot(ServerLevel city, BlockPos pos, net.minecraft.core.Direction toWall) {
		return Stickers.spotFor(city, pos, toWall);
	}

	/** Shops in the committee now, for the autotest. */
	public static boolean committeeMember(long ref) {
		return Committee.member(ref);
	}

	/** The door of the courthouse nearest to (x, z): {x, z}, or null. */
	public static int[] courtDoor(int x, int z) {
		return Antiracket.courtDoor(x, z);
	}

	/**
	 * Seizes the building chosen by {@link ConfiscationPlanner} near (x, z); with {@code assignNow} it is assigned
	 * at once (admin command, autotest). @return the new confiscation, or null if no building is suitable
	 */
	public static CivicData.Confiscation seize(ServerPlayer officer, String faction, int x, int z, boolean assignNow) {
		MinecraftServer server = officer.level().getServer();
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		CivicData d = data(server);
		ConfiscationPlanner.Pick pick = ConfiscationPlanner.pick(city.data(), city.index(), x, z, d.takenKeys());
		if (pick == null) {
			return null;
		}
		long day = RoutinePlanner.day(officer.level().getOverworldClockTime());
		int n = d.nextId();
		String use = neighbourhoodUse(city, pick.doorX(), pick.doorZ(), n);
		CivicData.Confiscation c = new CivicData.Confiscation(n, pick.key(), pick.doorX(), pick.doorZ(), pick.label(),
				use, ConfiscationPlanner.association(n, use), faction, day, assignNow, false, -1);
		save(server, d.with(c));
		lastSeizedDay = day;
		PhoneService.notify(officer, Component.translatable("trapani_mafia.justice.prosecutor_office"), "procura",
				Component.translatable("trapani_mafia.civic.seized_message", pick.label()));
		if (assignNow) {
			announceAssignment(server, c, day);
		}
		TrapaniMafiaMod.LOGGER.info("Bene sequestrato: {} ({})", pick.label(), pick.key());
		return c;
	}

	/** The social use the neighbourhood needs most, from the census around the building and the shops nearby. */
	static String neighbourhoodUse(CityRepository.Loaded city, int x, int z, int n) {
		int[] local = new int[4], all = new int[4];
		if (ResidentsFeature.census() != null) {
			for (Resident r : ResidentsFeature.census().residents()) {
				if (!r.alive) {
					continue;
				}
				int age = r.identity().age();
				int group = age >= 6 && age <= 13 ? 0 : age >= 14 && age <= 19 ? 1 : age >= 65 ? 2 : -1;
				boolean near = Math.hypot(r.home().doorX() - x, r.home().doorZ() - z) <= 200;
				all[3]++;
				if (near) {
					local[3]++;
				}
				if (group >= 0) {
					all[group]++;
					if (near) {
						local[group]++;
					}
				}
			}
		}
		int shops = 0;
		for (int pi : city.index().pois(x - 150, z - 150, x + 150, z + 150)) {
			var p = city.data().pois().get(pi);
			if (ConfiscationPlanner.business(p.kind()) && Math.hypot(p.blockX() - x, p.blockZ() - z) <= 150) {
				shops++;
			}
		}
		// a quarter far from every police station: the building becomes a post of the municipal police (docs/studi/MAFIA_E_ANTIMAFIA.md, 6.3)
		double police = Double.MAX_VALUE;
		for (var p : city.data().pois()) {
			if (p.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.POLICE) {
				police = Math.min(police, Math.hypot(p.blockX() - x, p.blockZ() - z));
			}
		}
		if (ConfiscationPlanner.farFromPolice(police, local[3])) {
			return "presidio";
		}
		return ConfiscationPlanner.useFor(local, all, shops, n);
	}

	private static void announceAssignment(MinecraftServer server, CivicData.Confiscation c, long day) {
		lastAssignedDay = day;
		Component use = Component.translatable("trapani_mafia.civic.use." + c.use());
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			p.sendSystemMessage((riservato(c.use()) ? Component.translatable("trapani_mafia.civic.assigned_riservato")
					: c.use().equals(ConfiscationPlanner.PRESIDIO) ? Component.translatable("trapani_mafia.civic.assigned_presidio", c.label(), use) : Component.translatable("trapani_mafia.civic.assigned", c.label(), use, c.association())).withStyle(ChatFormatting.GOLD));
		}
	}

	/** The calls that have been told of, by building and number. */
	private static final java.util.Set<String> BANDI_DETTI = new java.util.HashSet<>();

	private static void tellAll(MinecraftServer server, Component words) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			p.sendSystemMessage(words.copy().withStyle(ChatFormatting.GOLD));
		}
	}

	/** Every five seconds: assignments due, plaques by the doors, volunteers at work. */
	static void tick(ServerLevel city) {
		MinecraftServer server = city.getServer();
		CivicData d = data(server);
		if (d.confiscations().isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime();
		long day = RoutinePlanner.day(clock);
		double hour = RoutinePlanner.hour(clock);
		CivicData next = d;
		for (CivicData.Confiscation c : d.confiscations()) {
			CivicData.Confiscation now = c;
			CivicData.Phase phase = CivicData.Phase.of(now, day);
			// under the extraordinary commission the files go slowly: every other day
			if (phase == CivicData.Phase.OPEN && !now.assigned() && !Comune.slow(day)) {
				now = now.assignedNow();
				announceAssignment(server, now, day);
			}
			if (phase == CivicData.Phase.CONFISCATED && lastCallDay != day) {
				lastCallDay = day; // the Comune's call for projects makes the news
			}
			if (phase == CivicData.Phase.ABANDONED && ABANDONMENT_TOLD.add(now.id())) {
				lastAbandonedDay = day; // nobody brought a project: the building stays shut
			}
			if (phase == CivicData.Phase.ABANDONED && now.proposals().isEmpty()) {
				int call = CivicData.Phase.bando(now, day);
				if (call > CivicData.Phase.BANDI) { // five calls for nothing: it goes to who watches over the quarter
					now = now.decidedAs("presidio").restartedOn(day);
					tellAll(server, Component.translatable("trapani_mafia.civic.bandi_finiti", now.label()));
				} else if (BANDI_DETTI.add(now.id() + "/" + call)) {
					lastCallDay = day;
					tellAll(server, Component.translatable("trapani_mafia.civic.nuovo_bando", now.label(), call, CivicData.Phase.BANDI));
				}
			}
			// the call closes when the works begin: the most proposed use wins
			if (!now.decided() && !now.assigned() && (phase == CivicData.Phase.WORKS || phase == CivicData.Phase.OPEN)) {
				String winner = now.winner();
				boolean proposed = !now.proposals().isEmpty();
				now = now.decidedAs(winner);
				if (proposed) {
					for (ServerPlayer p : server.getPlayerList().getPlayers()) {
						if (now.proposers().contains(p.getUUID().toString())) {
							p.sendSystemMessage(Component.translatable("trapani_mafia.civic.call_closed", now.label(),
									Component.translatable("trapani_mafia.civic.use." + winner)).withStyle(ChatFormatting.GOLD));
						}
					}
				}
			}
			boolean playerNear = false;
			for (ServerPlayer p : city.players()) {
				if (p.distanceToSqr(now.x() + 0.5, p.getY(), now.z() + 0.5) < 64 * 64) {
					playerNear = true;
					break;
				}
			}
			// the plaque is looked at once more in each session: older worlds have a wooden sign there
			boolean plaque = phase == CivicData.Phase.OPEN && !PLAQUED.contains(now.id()) && !riservato(now.use());
			if ((now.sign() != phase.ordinal() || plaque) && playerNear && city.getChunkSource().getChunkNow(now.x() >> 4, now.z() >> 4) != null) {
				if (placeSign(city, now, phase)) {
					now = now.withSign(phase);
					if (plaque) {
						PLAQUED.add(now.id());
					}
				}
			}
			if (now.assigned()) {
				keepVolunteers(city, now, playerNear && hour >= 9 && hour < 19 && !riservato(now.use()));
			}
			if (now != c) {
				next = next.with(now);
			}
		}
		if (next != d) {
			save(server, next);
		}
	}

	/** The text of the sign by the door in each phase (Italian, as a real sign in Trapani). */
	static List<Component> signText(CivicData.Confiscation c, CivicData.Phase phase) {
		String[] lines = switch (phase) {
			case SEIZED -> new String[]{"SOTTO SEQUESTRO", "Autorità", "giudiziaria", ""};
			case CONFISCATED -> new String[]{"BENE CONFISCATO", "Bando del Comune", "per il riuso", "sociale"};
			case WORKS -> new String[]{"LAVORI IN CORSO", "riuso sociale:", PLAQUE_USE.getOrDefault(c.use(), ""), ""};
			case OPEN -> riservato(c.use()) ? new String[]{"", "", "", ""} : new String[]{"BENE CONFISCATO", "restituito alla", "collettività", PLAQUE_USE.getOrDefault(c.use(), "")};
			case ABANDONED -> new String[]{"BENE CONFISCATO", "in abbandono:", "nessun progetto", "al bando"};
		};
		List<Component> out = new ArrayList<>(4);
		for (String l : lines) {
			out.add(Component.literal(l));
		}
		return out;
	}

	/** The properties whose plaque has been seen to since the server started. */
	private static final java.util.Set<Integer> PLAQUED = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/** What is cut in the marble beside the door of a property given back: the law is the one of 1996, for which a million Italians signed. */
	static List<String> plaqueText(CivicData.Confiscation c) {
		return List.of("BENE CONFISCATO", "restituito alla collettività", PLAQUE_USE.getOrDefault(c.use(), "Uso sociale").toUpperCase(java.util.Locale.ITALIAN), "legge 109 del 1996");
	}

	/**
	 * The plaque of marble on the wall beside the door, at the height of the eyes: on the nearest free stretch, up to four blocks away.
	 *
	 * @param front the cell of the street before the door
	 * @param out   the way the front looks
	 * @return whether there is one now
	 */
	static boolean placePlaque(ServerLevel city, CivicData.Confiscation c, BlockPos front, Direction out) {
		Block plaque = it.trapanimafia.arredi.ArrediInterni.all().get("targa_restituita");
		BlockPos best = null;
		for (int far = 1; far <= 4; far++) {
			for (Direction side : new Direction[]{out.getClockWise(), out.getCounterClockWise()}) {
				for (int up = 1; up <= 2; up++) {
					BlockPos cell = front.relative(side, far).above(up), wall = cell.relative(out.getOpposite());
					if (city.getBlockState(cell).is(plaque)) {
						return true;
					}
					if (best == null && city.getBlockState(cell).isAir() && city.getBlockState(wall).isCollisionShapeFullBlock(city, wall)) {
						best = cell;
					}
				}
			}
		}
		if (best == null) {
			return false;
		}
		city.setBlock(best, plaque.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, out), Block.UPDATE_ALL);
		if (city.getBlockEntity(best) instanceof it.trapanimafia.arredi.ScrittaEntity words) {
			words.write(plaqueText(c), 0, "");
		}
		return true;
	}

	private static boolean free(ServerLevel city, BlockPos pos) {
		BlockState s = city.getBlockState(pos);
		return s.isAir() || s.is(Blocks.PALE_OAK_SIGN) || s.is(Blocks.SCAFFOLDING);
	}

	/**
	 * The sign of the phase on a post beside the door: seals, call for projects, works (with scaffolding on the other
	 * side of the door). When the property opens, the plaque of marble on the wall takes its place: "Bene confiscato,
	 * restituito alla collettività", the use.
	 */
	static boolean placeSign(ServerLevel city, CivicData.Confiscation c, CivicData.Phase phase) {
		for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
			// on the real terrain each side of the door has its own ground: the street, or the floor of the lot
			int fx = c.x() + d.getStepX(), fz = c.z() + d.getStepZ();
			BlockPos front = new BlockPos(fx, it.trapanimafia.world.CityTerrain.standY(fx, fz), fz);
			if (!city.getBlockState(front).isAir() || !city.getBlockState(front.above()).isAir()) {
				continue; // not the street side of the door
			}
			// beside the doorway, not in front of it: the cell next to the front cell along the wall
			BlockPos pos = null, other = null;
			for (Direction side : new Direction[]{d.getClockWise(), d.getCounterClockWise()}) {
				BlockPos candidate = front.relative(side);
				if (pos == null && city.getBlockState(candidate).is(Blocks.PALE_OAK_SIGN)) {
					pos = candidate; // the sign of the previous phase
				} else if (pos == null && free(city, candidate) && free(city, candidate.above()) && !city.getBlockState(candidate.below()).isAir()
						&& !city.getBlockState(candidate).is(Blocks.SCAFFOLDING)) {
					pos = candidate;
				} else if (other == null) {
					other = candidate;
				}
			}
			// the scaffolding of the works stands along the facade (the other side of the door, or two steps away on
			// either side where the doorway is narrow), and comes down at the opening
			List<BlockPos> columns = new ArrayList<>();
			if (other != null) {
				columns.add(other);
			}
			columns.add(front.relative(d.getClockWise(), 2));
			columns.add(front.relative(d.getCounterClockWise(), 2));
			int placed = 0;
			for (BlockPos col : columns) {
				boolean standing = phase == CivicData.Phase.WORKS && placed < 2 && !city.getBlockState(col.below()).isAir()
						&& (city.getBlockState(col).isAir() || city.getBlockState(col).is(Blocks.SCAFFOLDING));
				for (int k = 0; k < 3; k++) {
					BlockPos s = col.above(k);
					if (standing && city.getBlockState(s).isAir()) {
						city.setBlock(s, Blocks.SCAFFOLDING.defaultBlockState(), Block.UPDATE_ALL);
					} else if (!standing && city.getBlockState(s).is(Blocks.SCAFFOLDING)) {
						city.setBlock(s, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
					}
				}
				if (standing) {
					placed++;
				}
			}
			if (phase == CivicData.Phase.OPEN && !riservato(c.use()) && placePlaque(city, c, front, d)) {
				for (Direction side : new Direction[]{d.getClockWise(), d.getCounterClockWise()}) {
					if (city.getBlockState(front.relative(side)).is(Blocks.PALE_OAK_SIGN)) {
						city.setBlock(front.relative(side), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
					}
				}
				clearWebs(city, front, d, phase);
				return true;
			}
			if (pos == null) {
				if (city.getBlockState(front.below()).isAir()) {
					continue;
				}
				pos = front;
			}
			// facing away from the door, towards the street
			int rotation = Math.floorMod(Math.round(d.toYRot() / 22.5f), 16);
			BlockState sign = Blocks.PALE_OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rotation);
			city.setBlock(pos, sign, Block.UPDATE_ALL);
			if (city.getBlockEntity(pos) instanceof SignBlockEntity be) {
				// a real sign in Trapani: written in Italian, the same for every player
				List<Component> plain = signText(c, phase);
				SignText text = new SignText(plain, plain, phase == CivicData.Phase.SEIZED ? DyeColor.RED : DyeColor.BLACK, false);
				be.setText(text, SignTextSlot.FRONT);
				be.setText(text, SignTextSlot.BACK);
				be.setWaxed(true);
				be.setChanged();
				city.sendBlockUpdated(pos, sign, sign, Block.UPDATE_CLIENTS);
			}
			clearWebs(city, front, d, phase);
			return true;
		}
		return false;
	}

	/** Left to itself the doorway gathers cobwebs; they go when the works begin. */
	private static void clearWebs(ServerLevel city, BlockPos front, Direction d, CivicData.Phase phase) {
		for (BlockPos web : new BlockPos[]{front.relative(d.getClockWise()).above(), front.relative(d.getCounterClockWise()).above()}) {
			if (phase == CivicData.Phase.ABANDONED && city.getBlockState(web).isAir() && !city.getBlockState(web.relative(d.getOpposite())).isAir()) {
				city.setBlock(web, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_ALL);
			} else if (phase != CivicData.Phase.ABANDONED && city.getBlockState(web).is(Blocks.COBWEB)) {
				city.setBlock(web, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	/** Two residents volunteer by the door in the day while a player is near; they go back to their lives otherwise. */
	static void keepVolunteers(ServerLevel city, CivicData.Confiscation c, boolean active) {
		List<UUID> crew = ON_DUTY.computeIfAbsent(c.id(), k -> new ArrayList<>());
		if (!active) {
			for (UUID id : crew) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(id);
				if (e != null) {
					e.pinnedUntil = Long.MIN_VALUE;
					CitizenAccessories.release(e);
				}
			}
			crew.clear();
			return;
		}
		crew.removeIf(id -> ResidentsFeature.director().entityOf(id) == null);
		if (crew.size() >= VOLUNTEERS || ResidentsFeature.census() == null) {
			for (UUID id : crew) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(id);
				if (e != null) {
					e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 400);
				}
			}
			return;
		}
		List<Resident> all = ResidentsFeature.census().residents();
		int start = Math.floorMod(c.id() * 97 + (int) (city.getGameTime() / 24000), all.size());
		for (int i = 0; i < all.size() && crew.size() < VOLUNTEERS; i++) {
			Resident r = all.get((start + i) % all.size());
			if (!r.alive || !r.faction.isEmpty() || r.profession().lawEnforcement() || r.identity().age() < 18 || r.identity().age() > 72
					|| ResidentsFeature.director().entityOf(r.id()) != null || onDutyAnywhere(r.id())) {
				continue;
			}
			CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(c.x(), it.trapanimafia.world.CityTerrain.standY(c.x(), c.z()), c.z()), 1200);
			if (e != null) {
				e.setTarget(c.x(), c.z(), r.activity, 3);
				// the shirt of the cooperative: one paints the wall, the other gives out the leaflets
				boolean paints = crew.isEmpty();
				CitizenAccessories.part(e, Abito.VOLONTARIO_COOPERATIVA, null, paints ? Accessorio.PENNELLO : Accessorio.OPUSCOLO, null, paints ? Gesto.DIPINGE : Gesto.CHIACCHIERA);
				crew.add(r.id());
			}
		}
	}

	static boolean onDutyAnywhere(UUID resident) {
		for (List<UUID> crew : ON_DUTY.values()) {
			if (crew.contains(resident)) {
				return true;
			}
		}
		return false;
	}

	/** The confiscation where this resident volunteers now, or null. */
	static CivicData.Confiscation dutyOf(MinecraftServer server, UUID resident) {
		for (Map.Entry<Integer, List<UUID>> e : ON_DUTY.entrySet()) {
			if (e.getValue().contains(resident)) {
				for (CivicData.Confiscation c : data(server).confiscations()) {
					if (c.id() == e.getKey()) {
						return c;
					}
				}
			}
		}
		return null;
	}

	/** Residents volunteering now (for the autotest). */
	public static int volunteersOnDuty() {
		int n = 0;
		for (List<UUID> crew : ON_DUTY.values()) {
			n += crew.size();
		}
		return n;
	}
}
