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
	/** The cards the shopkeepers have written for their windows, by the reference of the shop (see {@link Vetrine}). */
	static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<java.util.Map<String, String>> DIDASCALIE = net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(
			it.trapanimafia.core.TrapaniIds.id("didascalie"), b -> b.persistent(com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING, com.mojang.serialization.Codec.STRING)));

	@Override
	public void onInitialize() {
		Banconi.register();
		it.trapanimafia.usi.quartiere.Quartiere.register();
		it.trapanimafia.usi.sera.Serate.register();
		it.trapanimafia.usi.calcetto.CalcettoGioco.register();
		it.trapanimafia.usi.quartiere.Banco.register();
		it.trapanimafia.usi.quartiere.GiroFornitore.register();
		it.trapanimafia.usi.quartiere.Centro.register();
		it.trapanimafia.usi.quartiere.Sportelli.register();
		it.trapanimafia.usi.quartiere.Passeggio.register();
		Attorno.register();
		Tavolino.register();
		Biliardi.register();
		Cucina.register();
		Mestieri.register();
		it.trapanimafia.usi.corallo.Bottega.register();
		Avvisi.register();
		Lavagna.register();
		TorneoCircolo.register();
		Prova.register();
		Distributore.register();
		Palina.register();
		Banchi.register();
		Strada.register();
		Casa.register();
		Mobili.register();
		Vetrine.register();
		Salina.register();
		Sogni.register();
		Usi.register();
		DialogueOptions.register(new Guantiera());
		ServerTickEvents.END_SERVER_TICK.register(Tavolino::tick);
		ServerTickEvents.END_SERVER_TICK.register(Vecchi::tick);
		ServerTickEvents.END_SERVER_TICK.register(Biliardi::tick);
		ServerTickEvents.END_SERVER_TICK.register(Cucina::tick);
		ServerTickEvents.END_SERVER_TICK.register(Banchi::tick);
		ServerTickEvents.END_SERVER_TICK.register(Mobili::tick);
		ServerTickEvents.END_SERVER_TICK.register(Salina::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> Cucina.clear());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Tavolino.clear();
			Vecchi.clear();
			Biliardi.clear();
			Banchi.clear();
			AlTavolo.clear();
			Strada.clear();
			Casa.clear();
			Mobili.clear();
			Vetrine.clear();
			Salina.clear();
		});
	}
}
