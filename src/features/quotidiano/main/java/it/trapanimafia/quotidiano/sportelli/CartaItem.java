package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.UUID;

/** The electronic identity card (phase 32 [AD-9]): one looks at it in one's own hand; it says whose it is, and is worth nothing to anybody else. */
public final class CartaItem extends Item {
	/** Whose it is. */
	static DataComponentType<UUID> TITOLARE;

	public CartaItem(Properties properties) {
		super(properties);
	}

	/** Before the thing itself: it carries this datum. */
	public static void prima() {
		TITOLARE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("carta_titolare"), DataComponentType.<UUID>builder().persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC).build());
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer p) {
			MieCarte.mostra(p, player.getItemInHand(hand));
			return InteractionResult.SUCCESS_SERVER;
		}
		return InteractionResult.SUCCESS;
	}
}
