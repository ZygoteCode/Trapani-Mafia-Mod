package it.trapanimafia.usi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.arredi.ArredoBlock;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.interior.Trade;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.util.EventResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The furniture of one's own house (I-55…I-58, NC-58): the wardrobes, the sideboards, the larder and the refrigerator keep things; on the bed one sleeps at night, and in the hour of the
 * <i>controra</i> takes a nap. What is inside is kept with the world, by where the piece stands, and falls out when it is broken.
 */
public final class Mobili {
	private static final int ROWS = 3;
	/** How many books there are to open at random on the shelves of a library. */
	static final int BOOKS = 10;
	/** What a night at a hotel costs. */
	private static final long NIGHT = 4500;
	private static final double CONTRORA = 13.5, AFTERNOON = 16, EVENING = 20, MORNING = 6;

	/**
	 * What is in the furniture.
	 *
	 * @param inside  by the place of the piece
	 * @param opened  the larders and the refrigerators that have already given what was in them: one of a kind for each house
	 */
	record Dentro(Map<String, List<ItemStack>> inside, Set<String> opened) {
		static final Dentro EMPTY = new Dentro(Map.of(), Set.of());
		static final Codec<Dentro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, ItemStack.OPTIONAL_CODEC.listOf()).fieldOf("inside").forGetter(Dentro::inside),
				Codec.STRING.listOf().<Set<String>>xmap(HashSet::new, ArrayList::new).fieldOf("opened").forGetter(Dentro::opened)).apply(i, Dentro::new));
	}

	private static final class Saved {
		static final AttachmentType<Dentro> DATA = AttachmentRegistry.create(TrapaniIds.id("mobili"), b -> b.persistent(Dentro.CODEC));
	}

	/** Who lies on a bed of ours, and where they stood before. */
	private static final Map<UUID, Vec3> LYING = new HashMap<>();
	/** Who takes a nap: until when, in ticks of the game. */
	private static final Map<UUID, Long> NAPS = new HashMap<>();

	private Mobili() {
	}

	static void register() {
		Saved.DATA.identifier();
		Usi.on(Mobili::open, "armadio_*", "credenza_*", "como_*", "dispensa", "frigorifero", "libreria_*", "cassa_legno", "scatoloni");
		Usi.on(Mobili::lie, "letto_*", "branda_cella");
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
			if (level instanceof ServerLevel server) {
				broken(server, pos, state);
			}
		});
		// our beds are no beds for the game: these say where one lies, and that one may
		EntitySleepEvents.ALLOW_BED.register((who, pos, state, vanilla) -> bed(state) ? EventResult.ALLOW : EventResult.PASS);
		EntitySleepEvents.MODIFY_SLEEPING_DIRECTION.register((who, pos, vanilla) -> {
			BlockState state = who.level().getBlockState(pos);
			return bed(state) ? state.getValue(ArredoBlock.FACING).getOpposite() : vanilla;
		});
		// a nap does not bring the morning
		EntitySleepEvents.ALLOW_RESETTING_TIME.register(player -> !NAPS.containsKey(player.getUUID()));
		EntitySleepEvents.STOP_SLEEPING.register((who, pos) -> {
			Vec3 stood = LYING.remove(who.getUUID());
			NAPS.remove(who.getUUID());
			if (stood != null && who instanceof ServerPlayer p) {
				TrapaniScheduler.later(1, server -> {
					if (!p.hasDisconnected() && !p.isSleeping() && p.distanceToSqr(stood) < 64) {
						p.teleportTo(stood.x, stood.y, stood.z);
					}
				});
			}
		});
	}

	static void clear() {
		LYING.clear();
		NAPS.clear();
	}

	private static String name(BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		return id.getNamespace().equals(TrapaniIds.id("x").getNamespace()) ? id.getPath() : "";
	}

	private static boolean bed(BlockState state) {
		String name = name(state);
		return name.startsWith("letto_") || name.equals("branda_cella");
	}

	// ------------------------------------------------------------------ what keeps things

	private static Dentro data(ServerLevel level) {
		Dentro d = level.getAttached(Saved.DATA);
		return d == null ? Dentro.EMPTY : d;
	}

	private static String key(BlockPos pos) {
		return pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}

	private static BlockPos origin(BlockPos pos, BlockState state) {
		return state.getBlock() instanceof MultiArredoBlock large ? large.origin(pos, state) : pos;
	}

	/** The piece whose things are kept at a place. */
	/** Who wants to know when a refrigerator is opened, and what is in it (phase 27 [OS-29]). */
	@FunctionalInterface
	public interface Frigo {
		void apre(ServerLevel level, BlockPos at, net.minecraft.world.Container inside);
	}

	public static volatile Frigo frigo = (level, at, inside) -> {
	};

	private static final class Cassetti extends SimpleContainer {
		private final ServerLevel level;
		private final BlockPos at;

		Cassetti(ServerLevel level, BlockPos at, List<ItemStack> inside) {
			super(ROWS * 9);
			this.level = level;
			this.at = at;
			for (int k = 0; k < Math.min(inside.size(), getContainerSize()); k++) {
				getItems().set(k, inside.get(k).copy());
			}
		}

		@Override
		public void setChanged() {
			super.setChanged();
			Dentro d = data(level);
			Map<String, List<ItemStack>> inside = new HashMap<>(d.inside);
			if (isEmpty()) {
				inside.remove(key(at));
			} else {
				inside.put(key(at), getItems().stream().map(ItemStack::copy).toList());
			}
			level.setAttached(Saved.DATA, new Dentro(inside, d.opened));
		}

		@Override
		public boolean stillValid(Player player) {
			return player.distanceToSqr(Vec3.atCenterOf(at)) < 64 && !level.getBlockState(at).isAir();
		}
	}

	private static boolean open(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		String piece = name(state);
		if (Permesso.of(p, pos) != Permesso.Casa.MIA) {
			Trade trade = Luogo.trade(pos);
			if (piece.startsWith("libreria_") && (trade == Trade.BIBLIOTECA || trade == Trade.BOOKS || trade == Trade.SCHOOL || trade == Trade.DOPOSCUOLA)) {
				level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.8f, 1);
				Usi.tell(p, "book." + (1 + p.getRandom().nextInt(BOOKS)));
				return true;
			}
			if (piece.startsWith("libreria_") || piece.equals("cassa_legno") || piece.equals("scatoloni")) {
				return false; // a bookcase in an office, a crate in a shop: only a block
			}
			CittadinoEntity who = Usi.near(level, pos, 8, e -> e.resident() != null && e.occasion() == null && e.resident().identity().age() >= 16);
			if (who == null || Dialogue.say(who, who.resident(), p, "armadio_altrui", null).isEmpty()) {
				Usi.tell(p, "wardrobe.others");
			} else {
				who.face(p, 60);
				who.gesture(Gesto.MANO_A_CARCIOFO);
			}
			return true;
		}
		BlockPos at = origin(pos, state);
		Dentro d = data(level);
		List<ItemStack> inside = d.inside.getOrDefault(key(at), List.of());
		Cassetti drawers = new Cassetti(level, at, inside);
		String house = house(at) + ":" + piece;
		if ((piece.equals("dispensa") || piece.equals("frigorifero")) && !house.startsWith("-") && !d.opened.contains(house)) {
			Set<String> opened = new HashSet<>(d.opened);
			opened.add(house);
			level.setAttached(Saved.DATA, new Dentro(d.inside, opened));
			left(piece).forEach(drawers::addItem);
		}
		boolean cold = piece.equals("frigorifero");
		if (cold) {
			frigo.apre(level, at, drawers);
		}
		level.playSound(null, at, cold ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.4f, cold ? 1.6f : 1.1f);
		p.openMenu(new SimpleMenuProvider((id, bag, who) -> ChestMenu.threeRows(id, bag, drawers), state.getBlock().getName()));
		return true;
	}

	/** The lot a place is in, "-" out of the houses; those of the towns by the number the building has on the map, that is one in the whole province. */
	private static String house(BlockPos at) {
		CityRepository.Loaded city = CityRepository.ready(at.getX(), at.getZ());
		int b = city == null ? -1 : CityLocator.buildingAt(city, at.getX(), at.getZ());
		return b < 0 ? "-" : (city.data().city() ? String.valueOf(b) : "p" + city.data().buildings().get(b).osmRef()) + ":" + (city.data().buildings().get(b).lots().isEmpty() ? 0 : city.data().buildings().get(b).lotAt(at.getX(), at.getZ()));
	}

	/** What whoever lived there before has left in the larder and in the refrigerator. */
	private static List<ItemStack> left(String piece) {
		String[][] things = piece.equals("dispensa") ? new String[][] {{"trapani_mafia:semola", "2"}, {"trapani_mafia:busiate", "2"}, {"trapani_mafia:caffe_macinato", "1"}, {"trapani_mafia:mandorle", "3"}, {"trapani_mafia:aglio_nubia", "1"}}
				: new String[][] {{"trapani_mafia:pomodori", "4"}, {"trapani_mafia:pecorino", "1"}, {"trapani_mafia:olive_condite", "1"}, {"trapani_mafia:basilico", "1"}};
		List<ItemStack> out = new ArrayList<>();
		for (String[] t : things) {
			out.add(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(t[0])), Integer.parseInt(t[1])));
		}
		return out;
	}

	private static void broken(ServerLevel level, BlockPos pos, BlockState state) {
		Dentro d = level.getAttached(Saved.DATA);
		if (d == null || d.inside.isEmpty()) {
			return;
		}
		List<ItemStack> inside = d.inside.get(key(origin(pos, state)));
		if (inside == null) {
			return;
		}
		Map<String, List<ItemStack>> rest = new HashMap<>(d.inside);
		rest.remove(key(origin(pos, state)));
		level.setAttached(Saved.DATA, new Dentro(rest, d.opened));
		for (ItemStack stack : inside) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
		}
	}

	// ------------------------------------------------------------------ the bed

	private static boolean lie(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		if (p.isSleeping()) {
			return true;
		}
		double hour = CityCalendar.hour(level.getOverworldClockTime());
		boolean night = hour >= EVENING || hour < MORNING, nap = hour >= CONTRORA && hour < AFTERNOON, hotel = false;
		if (Permesso.of(p, pos) == Permesso.Casa.ALTRUI) {
			hotel = Luogo.trade(pos) == Trade.HOTEL;
			if (!hotel) {
				Usi.tell(p, name(state).equals("branda_cella") ? "bed.cell" : "bed.others");
				return true;
			}
		}
		if (!night && !nap) {
			Usi.tell(p, "bed.awake", String.format("%d:%02d", (int) hour, (int) (hour % 1 * 60)));
			return true;
		}
		if (night && hotel && !EconomyService.pay(p, NIGHT, "trapani_mafia.ledger.albergo", "")) {
			Usi.tell(p, "bed.price");
			return true;
		}
		// the head is on the pillow, at the wall; of a double bed, on the side one has clicked
		Direction towards = state.getValue(ArredoBlock.FACING), right = towards.getClockWise();
		BlockPos head = origin(pos, state);
		int along = (pos.getX() - head.getX()) * right.getStepX() + (pos.getZ() - head.getZ()) * right.getStepZ();
		if (along == 1 && bed(level.getBlockState(head.relative(right)))) {
			head = head.relative(right);
		}
		BlockPos foot = head.relative(towards);
		BlockState mattress = level.getBlockState(foot);
		double top = bed(mattress) ? mattress.getShape(level, foot).max(Direction.Axis.Y) : 0.56;
		LYING.put(p.getUUID(), p.position());
		if (nap) {
			NAPS.put(p.getUUID(), level.getGameTime() + 100);
		}
		p.stopRiding();
		p.setPos(head.getX() + 0.5, head.getY() + Math.min(top, 0.8) + 0.125, head.getZ() + 0.5);
		p.setPose(Pose.SLEEPING);
		p.setSleepingPos(head);
		p.setDeltaMovement(Vec3.ZERO);
		p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		level.updateSleepingPlayerList();
		Usi.tell(p, nap ? "bed.nap" : "bed.night");
		return true;
	}

	/** When everybody who is in town has had their nap the afternoon has come: the clock goes on to four. */
	static void tick(net.minecraft.server.MinecraftServer server) {
		if (NAPS.isEmpty()) {
			return;
		}
		for (Map.Entry<UUID, Long> e : List.copyOf(NAPS.entrySet())) {
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			if (p == null || !p.isSleeping()) {
				NAPS.remove(e.getKey());
				continue;
			}
			ServerLevel level = p.level();
			if (level.getGameTime() < e.getValue()) {
				continue;
			}
			boolean all = level.players().stream().allMatch(o -> o.isSpectator() || o.isSleeping());
			double hour = CityCalendar.hour(level.getOverworldClockTime());
			if (all && hour >= CONTRORA - 1 && hour < AFTERNOON) {
				TrapaniOrologio.forward(server, (long) ((AFTERNOON - hour) * 1000));
			}
			p.stopSleepInBed(true, true);
			p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 8, 0));
			Usi.tell(p, all ? "bed.rested" : "bed.rested_others");
		}
	}

	/** How the clock of the town is moved on: as the command that sets the time does. */
	private static final class TrapaniOrologio {
		static void forward(net.minecraft.server.MinecraftServer server, long ticks) {
			Level level = server.overworld();
			var clock = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK).getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
			server.clockManager().addTicks(clock, (int) ticks);
		}
	}
}
