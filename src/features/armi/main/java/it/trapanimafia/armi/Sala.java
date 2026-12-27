package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.civic.CivicFeature;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.Restituiti;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The room of the young (phase 29 [AR-46]): a confiscated ground floor with straw targets, a yellow line, a rack of small bows. At first it is full of what somebody has left behind; then it is swept, and on weekday afternoons one takes a bow from
 * the rack, stands behind the line and has three arrows. Where the targets are is read from the plan of the rooms. Server thread; what is read from the plan is pure.
 */
final class Sala {
	static final String T = "trapani_mafia.armi.sala.";
	/** What the town calls it: the use of the property. */
	static final String USO = "laboratorio_arco";
	private static final List<String> ROBA = List.of("busto_gesso", "poltrona_leopardo", "scatolone_ritratti", "tigre_ceramica", "scatolone_ritratti");
	/** How each of them is turned, from looking at whoever comes in. */
	private static final int[] GIRATA = {0, 1, 0, 0, 3};

	/** A target and the yellow line in front of it: the cell of the straw, the way it looks, how many steps to the line. */
	record Corsia(int x, int y, int z, int way, int linea) {
		Direction verso() {
			return Pieces.way(way);
		}

		/** The cell so many steps in front of the target, and so many to the right of who looks out from it. */
		BlockPos passo(int steps, int aside) {
			Direction d = verso(), right = d.getClockWise();
			return new BlockPos(x + d.getStepX() * steps + right.getStepX() * aside, y, z + d.getStepZ() * steps + right.getStepZ() * aside);
		}

		/** Where somebody is, seen from the target: how far in front of it, how far aside. */
		double[] da(double px, double pz) {
			double dx = px - x - 0.5, dz = pz - z - 0.5;
			Direction d = verso(), right = d.getClockWise();
			return new double[] {dx * d.getStepX() + dz * d.getStepZ(), dx * right.getStepX() + dz * right.getStepZ()};
		}
	}

	/** The lanes of a room, and who has a place in it. */
	record Stanza(List<Corsia> corsie, Premises.Place gente) {
		/** The lane somebody stands at, behind its line; null when they do not. */
		Corsia dietro(double x, double y, double z) {
			for (Corsia c : corsie) {
				double[] at = c.da(x, z);
				if (Math.abs(y - c.y) < 2 && at[0] > c.linea - 0.45 && at[0] < c.linea + 3.6 && Math.abs(at[1]) < 0.9) {
					return c;
				}
			}
			return null;
		}

		boolean vicino(double x, double z, double reach) {
			return corsie.stream().anyMatch(c -> Math.hypot(c.x + 0.5 - x, c.z + 0.5 - z) < reach);
		}
	}

	/** What is known of it for good: whether the things were ever there, whether they are gone, whether the cup is there, since when. */
	record Stato(boolean piena, boolean pulita, long coppa) {
		static final Stato NIENTE = new Stato(false, false, -1);
		static final Codec<Stato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.BOOL.optionalFieldOf("piena", false).forGetter(Stato::piena), Codec.BOOL.optionalFieldOf("pulita", false).forGetter(Stato::pulita),
				Codec.LONG.optionalFieldOf("coppa", -1L).forGetter(Stato::coppa)).apply(i, Stato::new));
	}

	/** Somebody's turn: the arrows left, what the others were worth. */
	private static final class Giro {
		int frecce = Arco.FRECCE;
		final List<Integer> punti = new ArrayList<>();
		long fine = Long.MAX_VALUE;
	}

	private static DelMondo<Stato> stato;
	private static final Map<UUID, Giro> GIRI = new HashMap<>();
	private static CompletableFuture<Stanza> stanza;
	private static Restituiti.Bene di;

	private Sala() {
	}

	static void clear() {
		GIRI.clear();
		stanza = null;
		di = null;
	}

	/** What is known without a server at hand: for the paper. */
	static Stato noto() {
		return stato == null ? Stato.NIENTE : stato.noto();
	}

	static Stato stato(MinecraftServer server) {
		return stato == null ? Stato.NIENTE : stato.di(server);
	}

	static void register() {
		stato = new DelMondo<>("armi_sala", Stato.CODEC, Stato.NIENTE);
		Usi.on((p, city, pos, state) -> prende(p, city), "rastrelliera_archi");
		Usi.on(Sala::porta, "busto_gesso", "poltrona_leopardo", "scatolone_ritratti", "tigre_ceramica");
	}

	// ------------------------------------------------------------------ what the plan says

	/** The lanes in the rooms of a plan: each target with the line in front of it. Pure. */
	static Stanza legge(Restituiti.Piano plan) {
		Map<Long, Integer> lines = new HashMap<>();
		List<int[]> straw = new ArrayList<>();
		for (Restituiti.Cella c : plan.cells()) {
			if (c.after() == null) {
				continue;
			}
			int way = verso(c.after());
			if (c.after().startsWith("trapani_mafia:linea_gialla[")) {
				lines.put(BlockPos.asLong(c.x(), c.y(), c.z()), way);
			} else if (c.after().startsWith("trapani_mafia:bersaglio_paglia[") && c.after().contains("part=0")) {
				straw.add(new int[] {c.x(), c.y(), c.z(), way});
			}
		}
		List<Corsia> out = new ArrayList<>();
		for (int[] s : straw) {
			Direction d = Pieces.way(s[3]);
			for (int k = 2; k < 12; k++) {
				Integer way = lines.get(BlockPos.asLong(s[0] + d.getStepX() * k, s[1], s[2] + d.getStepZ() * k));
				if (way != null && way == s[3]) {
					out.add(new Corsia(s[0], s[1], s[2], s[3], k));
					break;
				}
			}
		}
		out.sort(Comparator.comparingInt(Corsia::x).thenComparingInt(Corsia::z));
		return new Stanza(List.copyOf(out), plan.people());
	}

	private static int verso(String state) {
		return state.contains("facing=north") ? 0 : state.contains("facing=east") ? 1 : state.contains("facing=south") ? 2 : 3;
	}

	/** How good a room is for it: many lanes, and long ones; one where somebody has to stand before the straw only when there is nothing else. Pure. */
	static int vale(Restituiti.Piano plan) {
		Stanza s = legge(plan);
		int line = s.corsie.stream().mapToInt(Corsia::linea).min().orElse(0);
		return s.corsie.isEmpty() ? 0 : (buona(plan) ? 100 : 0) + 6 * s.corsie.size() + 3 * line;
	}

	/** Whether a room is good for it: two targets at least, somewhere to stand, and nobody's place between a line and its straw. Pure. */
	static boolean buona(Restituiti.Piano plan) {
		Stanza s = legge(plan);
		return s.corsie.size() >= 2 && !s.gente.empty() && java.util.stream.Stream.concat(s.gente.posts().stream(), s.gente.guests().stream()).noneMatch(g -> s.corsie.stream().anyMatch(c -> {
			double[] at = c.da(g.x() + 0.5, g.z() + 0.5);
			return Math.abs(at[1]) < 0.5 && at[0] > 0 && at[0] < c.linea;
		}));
	}

	/** The room, as soon as there is one and its plan has been read; null before. */
	static Stanza qui() {
		Restituiti.Bene now = Restituiti.all().stream().filter(b -> b.trade() == Trade.RAGAZZI).findFirst().orElse(null);
		CityRepository.Loaded city = CityRepository.get();
		if (now == null || city == null) {
			return null;
		}
		if (!now.equals(di)) {
			di = now;
			stanza = CompletableFuture.supplyAsync(() -> legge(Restituiti.plan(city.data(), city.index(), now)), Util.backgroundExecutor()).exceptionally(error -> {
				TrapaniMafiaMod.LOGGER.error("La sala dei ragazzi {} non si legge", now, error);
				return new Stanza(List.of(), Premises.NOWHERE);
			});
		}
		return stanza.isDone() ? stanza.join() : null;
	}

	/** Its door on the street, or null. */
	static int[] porta() {
		return Restituiti.all().stream().filter(b -> b.trade() == Trade.RAGAZZI).findFirst().map(b -> new int[] {b.doorX(), b.doorZ()}).orElse(null);
	}

	/** Whether the rooms are furnished by now: they are when somebody has come near. */
	private static boolean arredata(ServerLevel city, Stanza s) {
		if (s == null || s.corsie.isEmpty()) {
			return false;
		}
		Corsia c = s.corsie.getFirst();
		return city.getChunkSource().getChunkNow(c.x >> 4, c.z >> 4) != null && city.getBlockState(new BlockPos(c.x, c.y, c.z)).is(ArrediInterni.all().get("bersaglio_paglia"));
	}

	static boolean aperta(long day, double hour) {
		return CityCalendar.weekday(day) <= 4 && !CityCalendar.holiday(day) && hour >= 15.8 && hour < 18.8;
	}

	// ------------------------------------------------------------------ what was left behind

	/** Where the things stand: on the lanes, between the straw and the line, never two side by side. */
	static List<BlockPos> posti(Stanza s) {
		List<BlockPos> out = new ArrayList<>();
		for (int step = 1; step < 8 && out.size() < ROBA.size(); step += 2) {
			for (int k = 0; k < s.corsie.size() && out.size() < ROBA.size(); k++) {
				Corsia c = s.corsie.get(k);
				int at = step + k % 2;
				if (at < c.linea) {
					out.add(c.passo(at, 0));
				}
			}
		}
		return out;
	}

	/** Puts them there, once. */
	private static void riempie(ServerLevel city, Stanza s) {
		List<BlockPos> at = posti(s);
		for (int k = 0; k < at.size(); k++) {
			int way = (s.corsie.getFirst().way + GIRATA[k]) % 4;
			BlockPos p = at.get(k);
			new Pieces().add(ROBA.get(k), p.getX(), p.getY(), p.getZ(), way).blocks().forEach((b, state) -> {
				if (city.getBlockState(b).canBeReplaced()) {
					city.setBlock(b, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			});
		}
		stato.salva(city.getServer(), new Stato(true, false, stato(city.getServer()).coppa));
	}

	/** How many of them are still there. */
	static int restano(ServerLevel city, Stanza s) {
		return (int) posti(s).stream().filter(p -> roba(city.getBlockState(p))).count();
	}

	private static boolean roba(BlockState state) {
		return ROBA.stream().anyMatch(id -> state.is(ArrediInterni.all().get(id)));
	}

	/** Somebody carries one of them out. */
	private static boolean porta(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Stanza s = qui();
		Stato now = stato(city.getServer());
		if (s == null || !now.piena || now.pulita || !s.vicino(pos.getX() + 0.5, pos.getZ() + 0.5, 12)) {
			return false;
		}
		BlockPos foot = state.getBlock() instanceof MultiArredoBlock big ? big.origin(pos, state) : pos;
		if (posti(s).stream().noneMatch(foot::equals)) {
			return false;
		}
		String what = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		for (int up = 1; up >= 0; up--) {
			if (city.getBlockState(foot.above(up)).is(state.getBlock())) {
				city.setBlock(foot.above(up), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
		city.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), foot.getX() + 0.5, foot.getY() + 0.5, foot.getZ() + 0.5, 14, 0.3, 0.3, 0.3, 0.02);
		city.playSound(null, foot, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.8f, 0.7f);
		p.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		int left = restano(city, s);
		p.sendSystemMessage(Component.translatable(T + "via." + what).withStyle(ChatFormatting.GRAY));
		p.sendOverlayMessage(Component.translatable(T + (left == 0 ? "vuota" : "restano"), left).withStyle(left == 0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		return true;
	}

	// ------------------------------------------------------------------ the bow

	/** From the rack: a bow and three arrows, for whoever has none in their hands. */
	private static boolean prende(ServerPlayer p, ServerLevel city) {
		Stanza s = qui();
		if (s == null || !s.vicino(p.getX(), p.getZ(), 16)) {
			return false;
		}
		if (!aperta(Carte.giorno(p), Carte.ora(p)) && !p.isCreative()) {
			p.sendOverlayMessage(Component.translatable(T + "chiusa"));
			return true;
		}
		if (!stato(city.getServer()).pulita && stato(city.getServer()).piena) {
			p.sendOverlayMessage(Component.translatable(T + "prima"));
			return true;
		}
		Giro g = GIRI.get(p.getUUID());
		if (g != null && g.fine == Long.MAX_VALUE && in(p)) {
			p.sendOverlayMessage(Component.translatable(T + "uno"));
			return true;
		}
		if (!p.getMainHandItem().isEmpty()) {
			p.sendOverlayMessage(Component.translatable(T + "mani"));
			return true;
		}
		GIRI.put(p.getUUID(), new Giro());
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ArmiFeature.ARCO_LABORATORIO));
		city.playSound(null, p.blockPosition(), SoundEvents.BARREL_OPEN, SoundSource.PLAYERS, 0.5f, 1.5f);
		p.sendSystemMessage(Component.translatable(T + "come").withStyle(ChatFormatting.AQUA));
		return true;
	}

	private static boolean in(ServerPlayer p) {
		return p.getMainHandItem().is(ArmiFeature.ARCO_LABORATORIO) || p.getOffhandItem().is(ArmiFeature.ARCO_LABORATORIO);
	}

	/** Whether somebody may keep a bow in their hands: in the room, during their turn. */
	static boolean tira(ServerPlayer p) {
		Giro g = GIRI.get(p.getUUID());
		Stanza s = qui();
		return g != null && s != null && s.vicino(p.getX(), p.getZ(), 18) && p.level().getGameTime() < g.fine;
	}

	/** Whether the string may be drawn; otherwise it is said why not. */
	static boolean pronto(ServerPlayer p) {
		Giro g = GIRI.get(p.getUUID());
		Stanza s = qui();
		if (g == null || s == null || g.frecce == 0) {
			return false;
		}
		Corsia lane = s.dietro(p.getX(), p.getY(), p.getZ());
		if (lane == null) {
			p.sendOverlayMessage(Component.translatable(T + "linea").withStyle(ChatFormatting.YELLOW));
			return false;
		}
		if (davanti(p, lane)) {
			p.sendOverlayMessage(Component.translatable(T + "qualcuno").withStyle(ChatFormatting.RED));
			return false;
		}
		return true;
	}

	/** The second rule: nobody between the line and the straw. */
	private static boolean davanti(ServerPlayer p, Corsia c) {
		return !p.level().getEntitiesOfClass(LivingEntity.class, AABB.encapsulatingFullBlocks(c.passo(0, -1), c.passo(c.linea - 1, 1).above(2)), e -> e != p && c.da(e.getX(), e.getZ())[0] < c.linea - 0.6 && Math.abs(c.da(e.getX(), e.getZ())[1]) < 1.1).isEmpty();
	}

	/** The string is let go. */
	static void scocca(ServerPlayer p, int held) {
		double speed = Arco.spinta(held);
		if (speed == 0 || !pronto(p)) {
			return;
		}
		Giro g = GIRI.get(p.getUUID());
		g.frecce--;
		double off = Arco.trema(held);
		Vec3 look = Vec3.directionFromRotation(p.getXRot() + (float) (p.getRandom().nextGaussian() * off), p.getYRot() + (float) (p.getRandom().nextGaussian() * off));
		p.level().addFreshEntity(new Freccia(p.level(), p.getX() + look.x * 0.4, p.getEyeY() - 0.06, p.getZ() + look.z * 0.4, p, look.scale(speed)));
		p.level().playSound(null, p.getX(), p.getEyeY(), p.getZ(), ArmiSuoni.CORDA, SoundSource.PLAYERS, 0.8f, (float) (0.86 + speed * 0.16));
	}

	/** What the straw says of an arrow: its points, or -1 when it has not met it from the front. */
	static int paglia(ServerLevel city, BlockHitResult hit) {
		BlockState state = city.getBlockState(hit.getBlockPos());
		if (!state.is(ArrediInterni.all().get("bersaglio_paglia")) || !(state.getBlock() instanceof MultiArredoBlock big) || state.getValue(HorizontalDirectionalBlock.FACING) != hit.getDirection()) {
			return -1;
		}
		BlockPos foot = big.origin(hit.getBlockPos(), state);
		Direction right = hit.getDirection().getClockWise();
		Vec3 at = hit.getLocation();
		double aside = (at.x - foot.getX() - 0.5) * right.getStepX() + (at.z - foot.getZ() - 0.5) * right.getStepZ();
		return Arco.punti(aside, at.y - foot.getY() - Arco.CENTRO);
	}

	/** An arrow is where it is. */
	static void arriva(ServerPlayer p, int points) {
		Giro g = GIRI.get(p.getUUID());
		if (g == null || g.punti.size() >= Arco.FRECCE) {
			return;
		}
		g.punti.add(Math.max(0, points));
		int total = g.punti.stream().mapToInt(k -> k).sum();
		if (g.punti.size() < Arco.FRECCE) {
			p.sendOverlayMessage(Component.translatable(T + (points > 0 ? "colpo" : points == 0 ? "bordo" : "fuori"), points, Arco.FRECCE - g.punti.size()).withStyle(points >= 8 ? ChatFormatting.GREEN : ChatFormatting.WHITE));
			return;
		}
		g.fine = p.level().getGameTime() + 50;
		p.sendSystemMessage(Component.translatable(T + "totale", total, Component.translatable(T + "giudizio." + (total >= 24 ? 3 : total >= 14 ? 2 : total > 0 ? 1 : 0))).withStyle(ChatFormatting.GREEN));
		Elio.tirato(p, total);
	}

	// ------------------------------------------------------------------ the cup

	static Stato pulita(MinecraftServer server) {
		Stato now = stato(server);
		stato.salva(server, new Stato(now.piena, true, now.coppa));
		return stato(server);
	}

	/** The cup goes where there is room for it, with its back to a wall, once; it stays there. */
	static void coppa(ServerLevel city, long day) {
		Stato now = stato(city.getServer());
		Stanza s = qui();
		if (now.coppa >= 0 || !arredata(city, s)) {
			return;
		}
		int[] at = libero(city, s, true);
		if (at != null) {
			new Pieces().add("coppa_ragazzi", at[0], at[1], at[2], at[3]).blocks().forEach((b, state) -> city.setBlock(b, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		}
		stato.salva(city.getServer(), new Stato(now.piena, now.pulita, day));
	}

	/** A free cell of the room off the lanes and off everybody's place: x, y, z, the way to look there; {@code wall} with its back to a wall. Null when there is none. */
	static int[] libero(ServerLevel city, Stanza s, boolean wall) {
		Corsia first = s.corsie.getFirst();
		int[] best = null;
		double least = Double.MAX_VALUE;
		for (int steps = 0; steps <= first.linea + 4; steps++) {
			for (int aside = -6; aside <= 6; aside++) {
				BlockPos at = first.passo(steps, aside);
				if (!vuoto(city, at) || s.corsie.stream().anyMatch(c -> Math.abs(c.da(at.getX() + 0.5, at.getZ() + 0.5)[1]) < 0.6) || java.util.stream.Stream.concat(s.gente.posts().stream(), s.gente.guests().stream()).anyMatch(g -> g.x() == at.getX() && g.z() == at.getZ())) {
					continue;
				}
				int back = -1;
				for (int d = 0; d < 4; d++) {
					BlockPos behind = at.relative(Pieces.way(d).getOpposite());
					if (city.getBlockState(behind).isFaceSturdy(city, behind, Pieces.way(d)) && city.getBlockState(behind.above()).isFaceSturdy(city, behind.above(), Pieces.way(d))) {
						back = d;
					}
				}
				if (wall && back < 0) {
					continue;
				}
				double worth = Math.abs(steps - (wall ? 1 : first.linea)) + Math.abs(aside) * 0.7;
				if (worth < least) {
					least = worth;
					best = new int[] {at.getX(), at.getY(), at.getZ(), wall ? back : first.way + 2 & 3};
				}
			}
		}
		return best;
	}

	private static boolean vuoto(ServerLevel city, BlockPos at) {
		return city.getBlockState(at).isAir() && city.getBlockState(at.above()).isAir() && city.getBlockState(at.below()).isFaceSturdy(city, at.below(), Direction.UP);
	}

	/** Every second. {@code wanted} whether somebody's story is at the point where the room is to be emptied. */
	static void tick(ServerLevel city, boolean wanted) {
		if (CivicFeature.bene(city.getServer(), USO) == null) {
			return;
		}
		Stanza s = qui();
		if (!arredata(city, s)) {
			return;
		}
		Stato now = stato(city.getServer());
		if (wanted && !now.piena && !now.pulita) {
			riempie(city, s);
		} else if (now.piena && !now.pulita && restano(city, s) == 0) {
			pulita(city.getServer());
		}
		GIRI.entrySet().removeIf(g -> g.getValue().fine < city.getGameTime() - 20 || city.getServer().getPlayerList().getPlayer(g.getKey()) == null);
	}
}
