package it.trapanimafia.quotidiano.mare;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.quotidiano.Vita;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/** A fish one has caught oneself (phase 32 [NC3-118]): what it is, how heavy, how long, whose. Nobody buys it. Before the water one can let it go. */
public final class PesceItem extends Item {
	public record Pesce(String specie, int grammi, int cm, String di, long giorno) {
		static final Codec<Pesce> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("specie").forGetter(Pesce::specie), Codec.INT.fieldOf("grammi").forGetter(Pesce::grammi), Codec.INT.fieldOf("cm").forGetter(Pesce::cm),
				Codec.STRING.optionalFieldOf("di", "").forGetter(Pesce::di), Codec.LONG.optionalFieldOf("giorno", 0L).forGetter(Pesce::giorno)).apply(i, Pesce::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Pesce> STREAM = StreamCodec.composite(ByteBufCodecs.stringUtf8(40), Pesce::specie, ByteBufCodecs.VAR_INT, Pesce::grammi, ByteBufCodecs.VAR_INT, Pesce::cm, ByteBufCodecs.stringUtf8(40), Pesce::di,
				ByteBufCodecs.VAR_LONG, Pesce::giorno, Pesce::new);
	}

	private static DataComponentType<Pesce> DATO;

	public PesceItem(Properties properties) {
		super(properties);
	}

	/** Before the thing itself: it carries this datum. */
	public static void prima() {
		DATO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("pesce"), DataComponentType.<Pesce>builder().persistent(Pesce.CODEC).networkSynchronized(Pesce.STREAM).build());
	}

	static void scrive(ItemStack stack, Pesce fish) {
		stack.set(DATO, fish);
		stack.set(DataComponents.ITEM_MODEL, TrapaniIds.id("pesce_" + fish.specie));
		stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("trapani_mafia.pesca.di", fish.di).withStyle(ChatFormatting.GRAY), Component.translatable("trapani_mafia.pesca.non_si_vende").withStyle(ChatFormatting.DARK_AQUA))));
	}

	public static Pesce di(ItemStack stack) {
		return stack.get(DATO);
	}

	@Override
	public Component getName(ItemStack stack) {
		Pesce f = stack.get(DATO);
		return f == null ? super.getName(stack) : Component.translatable("trapani_mafia.pesca.nome", Component.translatable("trapani_mafia.pesca.specie." + f.specie), Pescatore.chili(f.grammi), f.cm);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		BlockHitResult hit = level.clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(5)), ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
		if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer p) {
			p.getItemInHand(hand).shrink(1);
			level.playSound(null, hit.getBlockPos(), SoundEvents.FISH_SWIM, SoundSource.PLAYERS, 1f, 1f);
			Vita.sotto(p, ChatFormatting.AQUA, "pesca.libero");
			return InteractionResult.SUCCESS_SERVER;
		}
		return InteractionResult.SUCCESS;
	}
}
