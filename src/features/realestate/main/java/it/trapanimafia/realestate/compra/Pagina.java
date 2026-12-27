package it.trapanimafia.realestate.compra;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * A page of the phone as the server writes it (phase 21): titles, lines, figures with their name, buttons. So the phone knows only what the player has found out, and the pages of the home,
 * of its bills and of its building are all drawn by the same few lines.
 */
public record Pagina(String id, List<Voce> voci) {
	public enum Tipo {
		TITOLO, TESTO, PICCOLO, BUONO, MALE, AVVISO, DATO, TASTO, RIGA, DISEGNO
	}

	/** One thing on it. For {@code DATO} the text is the name and {@code valore} the figure; for {@code TASTO} {@code azione} is what it asks for. */
	public record Voce(Tipo tipo, Component testo, Component valore, String azione) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Voce> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT.map(k -> Tipo.values()[Math.floorMod(k, Tipo.values().length)], Tipo::ordinal), Voce::tipo,
				ComponentSerialization.STREAM_CODEC, Voce::testo, ComponentSerialization.STREAM_CODEC, Voce::valore, ByteBufCodecs.stringUtf8(64), Voce::azione, Voce::new);
	}

	/** What its buttons and the places of its drawings ask for. */
	public java.util.Set<String> azioni() {
		java.util.Set<String> all = new java.util.HashSet<>();
		for (Voce v : voci) {
			if (v.tipo == Tipo.TASTO) {
				all.add(v.azione);
			} else if (v.tipo == Tipo.DISEGNO) {
				all.addAll(Disegno.azioni(v.testo.getString()));
			}
		}
		return all;
	}

	/** Whether what is asked for is among them; one that ends with a star takes what has been written. Pure. */
	public static boolean offre(java.util.Set<String> all, String asked) {
		return all.contains(asked) || all.stream().anyMatch(a -> a.endsWith("*") && asked.startsWith(a.substring(0, a.length() - 1)));
	}

	public static final int MASSIMO = 96;
	public static final StreamCodec<RegistryFriendlyByteBuf, Pagina> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), Pagina::id, Voce.CODEC.apply(ByteBufCodecs.list(MASSIMO)), Pagina::voci, Pagina::new);
	public static final Pagina VUOTA = new Pagina("", List.of());

	/** Writes a page, from the top down. */
	public static final class Penna {
		private final List<Voce> all = new ArrayList<>();

		private Penna add(Tipo t, Component text, Component value, String action) {
			if (all.size() < MASSIMO) {
				all.add(new Voce(t, text, value, action));
			}
			return this;
		}

		public Penna titolo(Component t) {
			return add(Tipo.TITOLO, t, Component.empty(), "");
		}

		public Penna testo(Component t) {
			return add(Tipo.TESTO, t, Component.empty(), "");
		}

		public Penna piccolo(Component t) {
			return add(Tipo.PICCOLO, t, Component.empty(), "");
		}

		public Penna buono(Component t) {
			return add(Tipo.BUONO, t, Component.empty(), "");
		}

		public Penna male(Component t) {
			return add(Tipo.MALE, t, Component.empty(), "");
		}

		public Penna avviso(Component t) {
			return add(Tipo.AVVISO, t, Component.empty(), "");
		}

		public Penna dato(Component name, Component value) {
			return add(Tipo.DATO, name, value, "");
		}

		/** The same with a square of a colour before the name: the legend of a map. */
		public Penna dato(Component name, Component value, int rgb) {
			return add(Tipo.DATO, name, value, "#" + Integer.toHexString(rgb & 0xFFFFFF));
		}

		public Penna tasto(Component t, String action) {
			return add(Tipo.TASTO, t, Component.empty(), action);
		}

		/** A map, a chart: its places to touch ask for their own actions. */
		public Penna disegno(Disegno d) {
			return add(Tipo.DISEGNO, Component.literal(d.testo()), Component.empty(), "");
		}

		public Penna riga() {
			return add(Tipo.RIGA, Component.empty(), Component.empty(), "");
		}

		public Pagina pagina(String id) {
			return new Pagina(id, List.copyOf(all));
		}
	}
}
