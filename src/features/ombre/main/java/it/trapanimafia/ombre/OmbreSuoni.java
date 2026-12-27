package it.trapanimafia.ombre;

import it.trapanimafia.core.TrapaniSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** The sounds of the module (phase 30 [DD-4, DD-6, DD-20]), made from nothing by tools/gen_suoni.py: cloth and a dull thud, never a tool; a hum for each of the three, the low wind of the fall; a line that rings, a voice without words. */
public final class OmbreSuoni {
	/** The shot, short and long; a telephone that shakes on the ground. */
	public static SoundEvent STACCO, STACCO_LUNGO, A_TERRA;
	/** What it sounds like meanwhile, one after the other as in {@link Catalogo.Famiglia}, and then the fall. */
	public static SoundEvent CALMA, SVEGLIA, VISIONE, CROLLO;
	static SoundEvent LINEA, VOCE;
	/** The wheel of the van: it clicks, slower and slower. */
	static SoundEvent RUOTA;

	private OmbreSuoni() {
	}

	static void register() {
		STACCO = TrapaniSounds.register("stacco_nero");
		STACCO_LUNGO = TrapaniSounds.register("stacco_nero_lungo");
		A_TERRA = TrapaniSounds.register("telefono_a_terra");
		CALMA = TrapaniSounds.register("velo_calma");
		SVEGLIA = TrapaniSounds.register("velo_sveglia");
		VISIONE = TrapaniSounds.register("velo_visione");
		CROLLO = TrapaniSounds.register("velo_crollo");
		LINEA = TrapaniSounds.register("linea_squilla");
		VOCE = TrapaniSounds.register("linea_voce");
		RUOTA = TrapaniSounds.register("ruota_domande");
	}

	/** For one player only. */
	static void suona(ServerPlayer p, SoundEvent what, float volume) {
		p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(what), SoundSource.PLAYERS, p.getX(), p.getEyeY(), p.getZ(), volume, 1f, p.getRandom().nextLong()));
	}
}
