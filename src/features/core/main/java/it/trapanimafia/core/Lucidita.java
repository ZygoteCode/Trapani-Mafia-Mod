package it.trapanimafia.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Whether somebody is themselves now (phase 30 [DD-9, DD-16]): asked by whoever lets them work or drive, answered by the last of the features, that knows. Until it says so, everybody is. */
public final class Lucidita {
	/** What a master says of who comes to work. */
	public enum Esito {
		BENE, RICHIAMO, SOSPESO, VIA, RIPOSO
	}

	public interface Sa {
		default boolean storto(ServerPlayer p) {
			return false;
		}

		/** Somebody begins a shift at a trade: what the master makes of it. */
		default Esito comincia(ServerPlayer p, String trade) {
			return Esito.BENE;
		}

		/** Which part of the pay of the shift that ends is given. */
		default double paga(ServerPlayer p) {
			return 1;
		}

		/** Whether a master takes them on. */
		default boolean prende(ServerPlayer p) {
			return true;
		}
	}

	public static volatile Sa chi = new Sa() {
	};

	private Lucidita() {
	}

	/** Before a job on which somebody else depends: whoever is not themselves is sent home. @return whether they are */
	public static boolean ferma(ServerPlayer p) {
		if (!chi.storto(p)) {
			return false;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.lucidita.ferma").withStyle(ChatFormatting.GRAY));
		return true;
	}
}
