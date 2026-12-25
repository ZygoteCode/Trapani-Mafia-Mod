package it.trapanimafia.phone;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;

/** The glass of the telephone (phase 22 [CO-36]): a bad fall may crack it. Everything still works, one only sees the cracks, until who mends telephones changes it. Nothing is ever lost. */
public final class Schermo {
	/** Which cracks there are, 0 none. */
	public static final AttachmentType<Integer> CREPE = AttachmentRegistry.create(TrapaniIds.id("schermo_crepato"),
			b -> b.persistent(Codec.INT).copyOnDeath().syncWith(ByteBufCodecs.fromCodecTrusted(Codec.INT), AttachmentSyncPredicate.targetOnly()));

	private Schermo() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer p && source.is(DamageTypeTags.IS_FALL) && taken >= 7 && !crepato(p) && p.getRandom().nextInt(3) == 0) {
				p.setAttached(CREPE, 1 + p.getRandom().nextInt(1_000));
				p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.12f, 2f);
				p.sendSystemMessage(Component.translatable("trapani_mafia.phone.schermo_crepato").withStyle(ChatFormatting.GOLD));
			}
		});
	}

	public static boolean crepato(Player p) {
		return p.getAttachedOrElse(CREPE, 0) > 0;
	}

	public static void ripara(ServerPlayer p) {
		p.setAttached(CREPE, 0);
	}
}
