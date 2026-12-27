package it.trapanimafia.silvestro;

import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The bottle one opens at midnight (phase 31 [CB-24]): a pop, some foam, whoever is near lifts a glass. It is a gesture, and that is all it is: nobody drinks anything of it. The cork goes towards the sky, never towards anybody. */
public final class BollicineItem extends Item {
	BollicineItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player who, InteractionHand hand) {
		if (!(who instanceof ServerPlayer p) || !(level instanceof ServerLevel city)) {
			return InteractionResult.SUCCESS;
		}
		if (p.getXRot() > -35) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.silvestro.bollicine.verso").withStyle(ChatFormatting.YELLOW));
			return InteractionResult.FAIL;
		}
		if (!city.canSeeSky(p.blockPosition().above())) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.silvestro.bollicine.chiuso").withStyle(ChatFormatting.YELLOW));
			return InteractionResult.FAIL;
		}
		ItemStack bottle = p.getItemInHand(hand);
		bottle.consume(1, p);
		Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(0.7));
		city.playSound(null, p.blockPosition(), SilvestroSuoni.TAPPO, SoundSource.PLAYERS, 1.2f, 0.95f + city.getRandom().nextFloat() * 0.1f);
		city.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 30, 0.12, 0.2, 0.12, 0.2);
		city.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 5, 0.08, 0.1, 0.08, 0.02);
		for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(6), e -> e.resident() != null && e.resident().identity().age() >= 18 && !e.isOfficer())) {
			CitizenAccessories.part(e, null, null, Accessorio.CALICE, null, null);
			e.face(p, 60);
			e.gesture(Gesto.BRINDA);
		}
		it.trapanimafia.core.TrapaniScheduler.later(26, server -> city.playSound(null, p.blockPosition(), SilvestroSuoni.CALICI, SoundSource.PLAYERS, 0.9f, 1));
		p.sendOverlayMessage(Component.translatable("trapani_mafia.silvestro.bollicine.fatto").withStyle(ChatFormatting.GOLD));
		return InteractionResult.SUCCESS_SERVER;
	}
}
