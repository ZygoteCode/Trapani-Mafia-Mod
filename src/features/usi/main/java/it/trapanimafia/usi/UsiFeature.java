package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.sounds.SoundEvent;

/** The uses of the furniture: the last of the features, because a counter sells, a desk reports and a blackboard opens a case. */
public final class UsiFeature implements ModInitializer {
	/** The crust of the salt that breaks, the shovelful that is lifted, the mud under the bottom of the basin. */
	static final SoundEvent CROSTA = TrapaniSounds.register("salina_crosta"), PALATA = TrapaniSounds.register("salina_palata"), FANGO = TrapaniSounds.register("salina_fango");

	@Override
	public void onInitialize() {
		Banconi.register();
		Tavolino.register();
		Biliardi.register();
		Cucina.register();
		Mestieri.register();
		it.trapanimafia.usi.corallo.Bottega.register();
		Avvisi.register();
		Palina.register();
		Banchi.register();
		Strada.register();
		Casa.register();
		Mobili.register();
		Vetrine.register();
		Salina.register();
		Usi.register();
		DialogueOptions.register(new Guantiera());
		ServerTickEvents.END_SERVER_TICK.register(Tavolino::tick);
		ServerTickEvents.END_SERVER_TICK.register(Biliardi::tick);
		ServerTickEvents.END_SERVER_TICK.register(Cucina::tick);
		ServerTickEvents.END_SERVER_TICK.register(Banchi::tick);
		ServerTickEvents.END_SERVER_TICK.register(Mobili::tick);
		ServerTickEvents.END_SERVER_TICK.register(Salina::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> Cucina.clear());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Tavolino.clear();
			Biliardi.clear();
			Banchi.clear();
			Strada.clear();
			Casa.clear();
			Mobili.clear();
			Vetrine.clear();
			Salina.clear();
		});
	}
}
