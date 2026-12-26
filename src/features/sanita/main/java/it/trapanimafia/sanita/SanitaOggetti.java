package it.trapanimafia.sanita;

import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.realestate.Pagine;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.List;

/** What one carries of the health service (phase 27 [OS-10, OS-11]): the card, and the box of the chemist's, on which only is written to do as the prescription says. */
public final class SanitaOggetti {
	private static final String CURA = "cura";
	public static final Item TESSERA = TrapaniItems.register("tessera_sanitaria", Tessera::new, new Item.Properties().stacksTo(1));
	public static final Item SCATOLA = TrapaniItems.register("scatola_farmacia", Scatola::new, new Item.Properties().stacksTo(1));

	private SanitaOggetti() {
	}

	static void register() {
		// the names above are registered as the class is read
	}

	/** The card of a player. */
	static ItemStack tessera(ServerPlayer p) {
		ItemStack out = new ItemStack(TESSERA);
		out.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(p.getGameProfile().name()).withStyle(ChatFormatting.GRAY), Component.literal(numero(p)).withStyle(ChatFormatting.DARK_GRAY))));
		return out;
	}

	/** The number on it: like no real one. */
	static String numero(ServerPlayer p) {
		return "TS-GIOCO-" + p.getUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
	}

	/** A box for a kind of trouble: neither a name nor how much. */
	static ItemStack scatola(String kind) {
		ItemStack out = new ItemStack(SCATOLA);
		CompoundTag tag = new CompoundTag();
		tag.putString(CURA, kind);
		out.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		out.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("trapani_mafia.ospedale.cura." + kind).withStyle(ChatFormatting.GRAY), Component.translatable("trapani_mafia.ospedale.come_da_ricetta").withStyle(ChatFormatting.DARK_GRAY))));
		return out;
	}

	private static final class Tessera extends Item {
		Tessera(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (player instanceof ServerPlayer p) {
				Pagine.mostra(p, PaginaSalute.LETTERA + ":tessera");
			}
			return InteractionResult.SUCCESS;
		}
	}

	private static final class Scatola extends Item {
		Scatola(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (!(player instanceof ServerPlayer p)) {
				return InteractionResult.SUCCESS;
			}
			Salute s = SaluteServer.di(p);
			if (s.condizione().isEmpty() || s.curato() && s.cosa() == null) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.ospedale.scatola.sano"));
				return InteractionResult.FAIL;
			}
			SaluteServer.metti(p, s.curata(SaluteServer.ora(p) - 2)); // some hours less to wait
			SaluteServer.dici(p);
			level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.6f, 1.4f);
			p.sendOverlayMessage(Component.translatable("trapani_mafia.ospedale.scatola.presa").withStyle(ChatFormatting.GREEN));
			player.getItemInHand(hand).consume(1, p);
			return InteractionResult.SUCCESS_SERVER;
		}
	}
}
