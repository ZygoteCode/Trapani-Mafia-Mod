package it.trapanimafia.usi;

import it.trapanimafia.arredi.ScrittaEntity;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.world.live.Pieces;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.ArrayList;
import java.util.List;

/** The blackboard of a school (phase 15): whoever goes up to it writes on it with the chalk, four lines, and it stays there until somebody rubs it out. */
public final class Lavagna {
	public static final int RIGHE = 4, LUNGA = 26;
	private static final double VICINO = 6;

	/** Server -> client: the board and what is on it, to write; the same back, written. No lines at all: rubbed out. */
	public record Gesso(BlockPos pos, List<String> righe) implements CustomPacketPayload {
		public static final Type<Gesso> TYPE = new Type<>(TrapaniIds.id("lavagna"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Gesso> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Gesso::pos, ByteBufCodecs.stringUtf8(LUNGA * 4).apply(ByteBufCodecs.list(RIGHE)), Gesso::righe,
				Gesso::new);

		@Override
		public Type<Gesso> type() {
			return TYPE;
		}
	}

	private Lavagna() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Gesso.TYPE, Gesso.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Gesso.TYPE, Gesso.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Gesso.TYPE, (g, context) -> scrive(context.player(), g));
		Usi.on(Lavagna::apre, "lavagna_scuola");
	}

	/** The cell that keeps the words: the first of the two. */
	static BlockPos prima(BlockPos pos, BlockState state) {
		IntegerProperty part = state.getBlock().getStateDefinition().getProperty("part") instanceof IntegerProperty q ? q : null;
		return part == null || state.getValue(part) == 0 ? pos : pos.relative(state.getValue(HorizontalDirectionalBlock.FACING).getClockWise(), -state.getValue(part));
	}

	private static boolean apre(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		BlockPos at = prima(pos, state);
		if (!(level.getBlockEntity(at) instanceof ScrittaEntity words)) {
			return false; // a board of a world older than the chalk
		}
		ServerPlayNetworking.send(p, new Gesso(at, words.lines().subList(0, Math.min(RIGHE, words.lines().size()))));
		return true;
	}

	private static void scrive(ServerPlayer p, Gesso g) {
		ServerLevel level = p.level();
		if (!it.trapanimafia.world.Arrivo.ce(level, g.pos) || p.distanceToSqr(g.pos.getX() + 0.5, g.pos.getY() + 0.5, g.pos.getZ() + 0.5) > VICINO * VICINO || !level.getBlockState(g.pos).is(Pieces.block("lavagna_scuola"))
				|| !(level.getBlockEntity(g.pos) instanceof ScrittaEntity words)) {
			return;
		}
		List<String> lines = pulite(g.righe);
		if (lines.equals(words.lines())) {
			return;
		}
		words.write(lines, 0, "");
		Direction way = level.getBlockState(g.pos).getValue(HorizontalDirectionalBlock.FACING);
		level.playSound(null, g.pos, lines.isEmpty() ? SoundEvents.BRUSH_GENERIC : SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.7f, lines.isEmpty() ? 1f : 1.6f);
		level.sendParticles(ParticleTypes.WHITE_ASH, g.pos.getX() + 0.5 + way.getStepX() * 0.2, g.pos.getY() + 0.5, g.pos.getZ() + 0.5 + way.getStepZ() * 0.2, 14, 0.4, 0.2, 0.4, 0.01);
		p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
	}

	/** The lines as they go on the board: without signs of the game's own, as long as they fit, the empty ones at the end left out. Pure. */
	static List<String> pulite(List<String> lines) {
		List<String> out = new ArrayList<>();
		for (String line : lines.subList(0, Math.min(RIGHE, lines.size()))) {
			String clean = PhoneService.clean(line);
			out.add(clean.length() > LUNGA ? clean.substring(0, LUNGA) : clean);
		}
		while (!out.isEmpty() && out.getLast().isBlank()) {
			out.removeLast();
		}
		return List.copyOf(out);
	}
}
