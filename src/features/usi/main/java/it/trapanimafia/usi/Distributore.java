package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * The vending machine (phase 22 [CO-9]): open at three in the morning, dearer than the shop, no medicines and no alcohol. Sometimes the packet stays hanging: one gives it a push, or tries again.
 */
public record Distributore(BlockPos pos) implements CustomPacketPayload {
	public static final Type<Distributore> TYPE = new Type<>(TrapaniIds.id("distributore"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Distributore> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Distributore::pos, Distributore::new);

	/** One thing behind the glass, and its price in cents. */
	public record Molla(String item, long cents) {
	}

	/** What is behind the glass, three to a row. */
	public static final List<Molla> MOLLE = List.of(new Molla("trapani_mafia:caffe", 80), new Molla("trapani_mafia:calia_simenza", 290), new Molla("trapani_mafia:torrone", 400), new Molla("trapani_mafia:cornetto", 170), new Molla("minecraft:cookie", 90),
			new Molla("minecraft:apple", 90), new Molla("minecraft:bread", 200), new Molla("trapani_mafia:mandorle", 130), new Molla("minecraft:honey_bottle", 780));

	/** Client -> server: this one. */
	public record Preme(BlockPos pos, int molla) implements CustomPacketPayload {
		public static final Type<Preme> TYPE = new Type<>(TrapaniIds.id("distributore_preme"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Preme> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Preme::pos, net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Preme::molla, Preme::new);

		@Override
		public Type<Preme> type() {
			return TYPE;
		}
	}

	@Override
	public Type<Distributore> type() {
		return TYPE;
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Preme.TYPE, Preme.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Preme.TYPE, (q, context) -> preme(context.player(), q));
		Usi.on(Distributore::apre, "distributore_automatico");
	}

	private static boolean apre(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		ServerPlayNetworking.send(p, new Distributore(pos));
		level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4f, 1.6f);
		return true;
	}

	private static void preme(ServerPlayer p, Preme q) {
		if (q.molla < 0 || q.molla >= MOLLE.size() || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(q.pos)) > 36 || !BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(q.pos).getBlock()).getPath().equals("distributore_automatico")) {
			return;
		}
		Molla m = MOLLE.get(q.molla);
		ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(m.item)));
		if (!EconomyService.pay(p, m.cents, "trapani_mafia.ledger.distributore", stack.getHoverName().getString())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(m.cents)));
			return;
		}
		p.level().playSound(null, q.pos, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 0.7f, 0.8f);
		if (p.getRandom().nextInt(14) == 0) { // it hangs there, behind the glass; the next one brings two
			Usi.tell(p, "distributore.incastrato");
			stack.setCount(2);
			p.level().playSound(null, q.pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.8f, 0.6f);
		}
		p.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
	}
}
