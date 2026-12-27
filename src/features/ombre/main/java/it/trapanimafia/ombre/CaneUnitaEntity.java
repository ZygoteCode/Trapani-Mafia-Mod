package it.trapanimafia.ombre;

import it.trapanimafia.armi.SelvaticoEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Bruma (phase 30 [DD-14]): a shepherd in a harness, who works with her nose and never barks at anybody. {@link Cinofili} says where she is and what she does. */
public final class CaneUnitaEntity extends SelvaticoEntity {
	public CaneUnitaEntity(EntityType<? extends CaneUnitaEntity> type, Level level) {
		super(type, level);
	}

	@Override
	public String id() {
		return "pastore";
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
		return !(player instanceof ServerPlayer p) ? InteractionResult.SUCCESS : Cinofili.tocca(p) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
	}
}
