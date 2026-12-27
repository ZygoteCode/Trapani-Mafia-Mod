package it.trapanimafia.forze;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The piece of green wood of the pit, in the air and where it has fallen (phase 29 [AR-38]). It does nothing: neither to the ground, nor to who is in its way. It lies there for some seconds and somebody puts it back in the crate.
 */
public final class Simulacro extends ThrowableItemProjectile {
	private static final int RESTA = 70;
	private int fermo;

	public Simulacro(EntityType<? extends Simulacro> type, Level level) {
		super(type, level);
	}

	Simulacro(ServerLevel city, double x, double y, double z, Entity who) {
		super(ForzeFeature.SIMULACRO, x, y, z, city, new ItemStack(ForzeFeature.SIMULACRO_LEGNO));
		setOwner(who);
	}

	/** Whether it lies on the ground. */
	public boolean posato() {
		return isNoGravity();
	}

	@Override
	protected Item getDefaultItem() {
		return ForzeFeature.SIMULACRO_LEGNO;
	}

	@Override
	protected double getDefaultGravity() {
		return Buca.CADE;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public void tick() {
		if (posato()) {
			baseTick();
			if (!level().isClientSide() && ++fermo > RESTA) {
				discard();
			}
			return;
		}
		super.tick();
		if (!level().isClientSide() && tickCount > 300) {
			discard();
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		setDeltaMovement(getDeltaMovement().multiply(-0.1, 0.3, -0.1)); // it is a piece of wood: it falls at their feet
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (!(hit instanceof BlockHitResult block) || !(level() instanceof ServerLevel city) || posato()) {
			return;
		}
		Vec3 v = getDeltaMovement();
		if (block.getDirection().getAxis().isHorizontal() && tickCount < 280) { // against the side of the hole: down it goes
			setDeltaMovement(-v.x * 0.15, Math.min(0, v.y) * 0.6 - 0.05, -v.z * 0.15);
			return;
		}
		Vec3 at = block.getLocation();
		setPos(at.x, at.y + 0.02, at.z);
		setDeltaMovement(Vec3.ZERO);
		setNoGravity(true);
		city.playSound(null, at.x, at.y, at.z, ForzeSuoni.TONFO, SoundSource.BLOCKS, 1.6f, 0.94f + city.getRandom().nextFloat() * 0.12f);
		city.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, city.getBlockState(block.getBlockPos())), at.x, at.y + 0.1, at.z, 12, 0.2, 0.05, 0.2, 0.02);
		if (getOwner() instanceof ServerPlayer p && InCorso.di(p) instanceof AlLancio turn) {
			turn.caduto(city, at, block.getBlockPos());
		}
	}

	/** The same in the hand: it is given at the pit and stays there. Nobody sells it, nobody makes it. */
	static final class Legno extends Item {
		Legno(Properties properties) {
			super(properties);
		}

		@Override
		public ItemUseAnimation getUseAnimation(ItemStack stack) {
			return ItemUseAnimation.TRIDENT;
		}

		@Override
		public int getUseDuration(ItemStack stack, LivingEntity who) {
			return 1_200;
		}

		@Override
		public InteractionResult use(Level level, Player who, InteractionHand hand) {
			who.startUsingItem(hand);
			return InteractionResult.CONSUME;
		}

		@Override
		public boolean releaseUsing(ItemStack stack, Level level, LivingEntity who, int left) {
			if (who instanceof ServerPlayer p) {
				if (InCorso.di(p) instanceof AlLancio turn) {
					turn.lascia(getUseDuration(stack, who) - left);
				} else {
					p.sendOverlayMessage(Component.translatable(AlLancio.B + "non_qui").withStyle(ChatFormatting.GRAY));
				}
			}
			return true;
		}

		@Override
		public void inventoryTick(ItemStack stack, ServerLevel level, Entity who, EquipmentSlot slot) {
			if (who instanceof ServerPlayer p && p.tickCount % 10 == 0 && !(InCorso.di(p) instanceof AlLancio) && !p.isCreative()) {
				stack.setCount(0);
			}
		}
	}
}
