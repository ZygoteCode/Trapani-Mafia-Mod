package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.EconomyFeature.Merce;
import it.trapanimafia.economy.shop.Vestiti;
import it.trapanimafia.residents.entity.CittadinoEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The fitting room (phase 22 [CO-19]): what the shop has to wear, tried on before the mirror; what one likes is paid to the shopkeeper and put on at once. */
public record Prova(int seller, List<Merce> capi) implements CustomPacketPayload {
	public static final Type<Prova> TYPE = new Type<>(TrapaniIds.id("camerino"));
	private static final StreamCodec<RegistryFriendlyByteBuf, Merce> MERCE = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Merce::item, ByteBufCodecs.VAR_LONG, Merce::cents, ByteBufCodecs.VAR_LONG, Merce::intero, ByteBufCodecs.VAR_INT, Merce::resto, Merce::new);
	public static final StreamCodec<RegistryFriendlyByteBuf, Prova> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Prova::seller, MERCE.apply(ByteBufCodecs.list(40)), Prova::capi, Prova::new);

	/** Client -> server: this one, please. */
	public record Prende(int seller, String item) implements CustomPacketPayload {
		public static final Type<Prende> TYPE = new Type<>(TrapaniIds.id("camerino_prende"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Prende> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Prende::seller, ByteBufCodecs.stringUtf8(64), Prende::item, Prende::new);

		@Override
		public Type<Prende> type() {
			return TYPE;
		}
	}

	@Override
	public Type<Prova> type() {
		return TYPE;
	}

	private static final double VOICE = 14;

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Prende.TYPE, Prende.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Prende.TYPE, (q, context) -> prende(context.player(), q));
		Usi.on(Prova::entra, "camerino", "specchio_lungo");
	}

	private static List<Merce> capi(ServerPlayer p, CittadinoEntity who) {
		return EconomyFeature.merce(p, who).stream().filter(m -> m.item().startsWith("trapani_mafia:") && Vestiti.CAPI.containsKey(m.item().substring(14))).toList();
	}

	private static boolean entra(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CittadinoEntity who = Usi.near(level, pos, VOICE, EconomyFeature::sells);
		List<Merce> all = who == null ? List.of() : capi(p, who);
		if (all.isEmpty()) {
			Usi.tell(p, "nobody");
		} else {
			ServerPlayNetworking.send(p, new Prova(who.getId(), all));
		}
		return true;
	}

	private static void prende(ServerPlayer p, Prende q) {
		if (!(p.level().getEntity(q.seller) instanceof CittadinoEntity who) || who.distanceTo(p) > VOICE + 4 || capi(p, who).stream().noneMatch(m -> m.item().equals(q.item))) {
			return;
		}
		it.trapanimafia.dialogue.Spoken answer = EconomyFeature.buy(p, who, q.item, stack -> indossa(p, stack));
		who.say(answer.main(), answer.it(), answer.en(), 80);
		ServerPlayNetworking.send(p, new Prova(who.getId(), capi(p, who)));
	}

	/** Puts it on; what one had on goes into the bag. */
	private static void indossa(ServerPlayer p, ItemStack stack) {
		EquipmentSlot where = Vestiti.CAPI.get(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()).dove();
		ItemStack old = p.getItemBySlot(where);
		p.setItemSlot(where, stack);
		if (!old.isEmpty()) {
			p.getInventory().placeItemBackInInventory(old, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}
}
