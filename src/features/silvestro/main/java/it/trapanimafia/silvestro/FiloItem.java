package it.trapanimafia.silvestro;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** What is left of a sparkler when its light is out (phase 31 [CB-30]): a wire that is hotter than it looks. One holds it by its end until it is cold, or puts it in water; into a pocket it does not go. */
public final class FiloItem extends Item {
	FiloItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player who, InteractionHand hand) {
		if (!(who instanceof ServerPlayer p)) {
			return InteractionResult.SUCCESS;
		}
		BlockHitResult at = getPlayerPOVHitResult(level, who, ClipContext.Fluid.ANY);
		return InMano.nellAcqua(p, who.getItemInHand(hand), at.getBlockPos()) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity who, EquipmentSlot slot) {
		if (who instanceof ServerPlayer p) {
			InMano.fredda(p, stack, slot);
		}
	}
}
