package it.trapanimafia.armi;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The dog of who goes hunting (phase 29 [AR-25]): a cirneco, that looks for rabbits without a word. {@link Cane} says where it is and what it does. A hand on its head, and it sits. */
public final class CaneEntity extends SelvaticoEntity {
	public CaneEntity(EntityType<? extends CaneEntity> type, Level level) {
		super(type, level);
	}

	@Override
	public String id() {
		return "cirneco";
	}

	@Override
	public boolean uccello() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		return !(player instanceof ServerPlayer p) ? InteractionResult.SUCCESS : Cane.tocca(p, this) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
	}
}
