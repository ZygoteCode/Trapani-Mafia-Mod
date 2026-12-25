package it.trapanimafia.events.vita;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.missions.PizzinoItem;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * The photographs of the pizzini (leftover of the fourth phase): a note is read and destroyed, says the one who writes them; one who has read it has the picture in the telephone, and can read it
 * again. But whoever is arrested has the telephone taken: every picture is one more piece of evidence, and there is nothing left of them.
 */
final class Cassetto implements Pagine.Libro {
	private static final String K = "trapani_mafia.pizzini.";
	/** How many pictures one keeps, how many weigh at a trial. */
	static final int FOTO = 24, PESANO = 3;

	/** One of them: the words, the Italian under them, the day it was read. */
	record Foto(String testo, String sotto, long giorno) {
		static final Codec<Foto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("testo").forGetter(Foto::testo), Codec.STRING.optionalFieldOf("sotto", "").forGetter(Foto::sotto),
				Codec.LONG.fieldOf("giorno").forGetter(Foto::giorno)).apply(i, Foto::new));
	}

	/** What is saved with the player; apart, because it can be registered only inside the game. */
	private static final class Salvate {
		static final AttachmentType<List<Foto>> FOTOGRAFIE = AttachmentRegistry.create(TrapaniIds.id("pizzini_foto"), b -> b.persistent(Foto.CODEC.listOf()).copyOnDeath());
	}

	static void register() {
		Pagine.app("pizzini", new Cassetto());
		it.trapanimafia.TrapaniMafiaMod.LOGGER.debug("Foto salvate in {}", Salvate.FOTOGRAFIE.identifier());
		PizzinoItem.onRead((p, text, sub) -> {
			List<Foto> all = new ArrayList<>(p.getAttachedOrElse(Salvate.FOTOGRAFIE, List.of()));
			if (all.stream().noneMatch(f -> f.testo().equals(text))) {
				all.add(new Foto(text, sub, CityCalendar.day(p.level().getOverworldClockTime())));
				while (all.size() > FOTO) {
					all.removeFirst();
				}
				p.setAttached(Salvate.FOTOGRAFIE, List.copyOf(all));
				p.sendOverlayMessage(Component.translatable(K + "foto"));
			}
		});
		TrapaniEvents.PLAYER_ARRESTED.register(p -> {
			int n = p.getAttachedOrElse(Salvate.FOTOGRAFIE, List.of()).size();
			if (n > 0) {
				JusticeService.prove(p, Math.min(PESANO, n));
				p.removeAttached(Salvate.FOTOGRAFIE);
				PhoneService.notify(p, Component.translatable("trapani_mafia.processo.tribunale"), "tribunale", Component.translatable(K + "sequestro", n));
			}
		});
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		return foto(p.getAttachedOrElse(Salvate.FOTOGRAFIE, List.of()));
	}

	/** Pure. */
	static Pagina foto(List<Foto> all) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo"));
		if (all.isEmpty()) {
			return w.piccolo(Component.translatable(K + "nessuno")).pagina("pizzini");
		}
		w.avviso(Component.translatable(K + "rischio"));
		for (int k = all.size() - 1; k >= 0; k--) {
			Foto f = all.get(k);
			w.riga().dato(Agenda.data(f.giorno()), Component.empty()).testo(Component.literal("«" + f.testo() + "»"));
			if (!f.sotto().isEmpty() && !f.sotto().equals(f.testo())) {
				w.piccolo(Component.literal(f.sotto()));
			}
		}
		return w.riga().tasto(Component.translatable(K + "cancella"), "pizzini:cancella").pagina("pizzini");
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		if (action.equals("cancella")) {
			p.removeAttached(Salvate.FOTOGRAFIE);
			p.sendOverlayMessage(Component.translatable(K + "cancellati"));
		}
	}
}
