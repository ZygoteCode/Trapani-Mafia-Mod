package it.trapanimafia.quotidiano.studi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The libraries of the town (phase 32 [AD-32]): a card that costs nothing, a book for a week, somebody behind the counter who has read them all and says so with a look. Whoever is late gets no fine: no books for as many days, and a sigh. The eight books
 * are ours. Who studies may read a lesson again in the reading room. Server thread, but for the page.
 */
final class Biblioteca implements DialogueOptions.Provider {
	/** What one has of the library: which book (−1 none), by when it goes back, until when one may take none, what one has read. */
	record Tessera(int libro, long entro, long sospeso, List<Integer> letti, boolean avvisato) {
		static final Codec<Tessera> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("libro", -1).forGetter(Tessera::libro), Codec.LONG.optionalFieldOf("entro", 0L).forGetter(Tessera::entro), Codec.LONG.optionalFieldOf("sospeso", -1L).forGetter(Tessera::sospeso),
				Codec.INT.listOf().optionalFieldOf("letti", List.of()).forGetter(Tessera::letti), Codec.BOOL.optionalFieldOf("avvisato", false).forGetter(Tessera::avvisato)).apply(i, Tessera::new));

		static final Tessera NUOVA = new Tessera(-1, 0, -1, List.of(), false);

		Tessera prende(int book, long day) {
			return new Tessera(book, day + GIORNI, sospeso, letti, false);
		}

		/** The book is back: whoever is late waits as many days as they have made others wait. */
		Tessera rende(long day) {
			List<Integer> read = new ArrayList<>(letti);
			if (!read.contains(libro)) {
				read.add(libro);
			}
			return new Tessera(-1, 0, day > entro ? day + (day - entro) : -1, List.copyOf(read), false);
		}
	}

	static final int LIBRI = 8, PAGINE = 4, GIORNI = 7;
	static final String FOGLIO = "biblioteca", K = "trapani_mafia.biblioteca.";
	/** How the book of a loan is told from the others: its first page has this key. */
	private static final AttachmentType<Tessera> DATO = AttachmentRegistry.create(TrapaniIds.id("tessera_biblioteca"), b -> b.persistent(Tessera.CODEC).copyOnDeath());
	private static Set<Long> sedi;
	private static final Map<UUID, Long> ZITTI = new HashMap<>();

	private Biblioteca() {
	}

	static void clear() {
		sedi = null;
		ZITTI.clear();
	}

	static void register() {
		DATO.identifier();
		DialogueOptions.register(new Biblioteca());
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Tessera c = p.getAttached(DATO);
				return c == null ? null : scaffale(c, Vita.giorno(p), ripasso(Polo.di(p)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Tessera c = p.getAttached(DATO);
				long day = Vita.giorno(p);
				if (c == null) {
					return;
				}
				if (action.startsWith("ripassa/")) {
					String subject = action.substring(8);
					int next = Esame.MATERIE.contains(subject) ? Polo.di(p).prossima(subject) : -1;
					if (next >= 0 && Polo.di(p).studia()) {
						Pagine.mostra(p, Polo.LEZIONE + ":" + subject + "/" + next);
					}
				} else if (action.matches("[0-9]") && c.libro < 0 && day > c.sospeso && Integer.parseInt(action) < LIBRI) {
					int book = Integer.parseInt(action);
					p.setAttached(DATO, c.prende(book, day));
					p.getInventory().placeItemBackInInventory(libro(p, book), net.minecraft.util.Prediction.SERVER_ONLY);
					Agenda.segna(p, day + GIORNI, 18, K + "agenda");
					Pagine.chiudi(p);
					Vita.scrive(p, ChatFormatting.GREEN, "biblioteca.preso", Component.translatable(K + "titolo." + book), Agenda.data(day + GIORNI));
				}
			}
		});
	}

	/** Which subject whoever studies can go over in the reading room, or none: the first one still to be heard. Pure. */
	static String ripasso(Studente s) {
		return !s.studia() ? "" : Esame.MATERIE.stream().filter(m -> s.prossima(m) >= 0).findFirst().orElse("");
	}

	/** What there is on the shelf, and what the librarian thinks of it. Pure. */
	static Pagina scaffale(Tessera c, long day, String review) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "nome")).piccolo(Component.translatable(K + "regole", GIORNI));
		if (c.libro >= 0) {
			w.riga().dato(Component.translatable(K + "titolo." + c.libro), Agenda.data(c.entro)).piccolo(Component.translatable(K + (day > c.entro ? "in_ritardo" : "in_prestito")));
		} else if (day <= c.sospeso) {
			w.riga().male(Component.translatable(K + "sospeso", Agenda.data(c.sospeso + 1)));
		}
		if (!review.isEmpty()) {
			w.riga().testo(Component.translatable(K + "sala")).tasto(Component.translatable(K + "ripassa", Component.translatable("trapani_mafia.studi." + review)), FOGLIO + ":ripassa/" + review);
		}
		for (int b = 0; b < LIBRI; b++) {
			w.riga().testo(Component.translatable(K + "titolo." + b)).piccolo(Component.translatable(K + "autore." + b));
			if (c.letti.contains(b)) {
				w.buono(Component.translatable(K + "letto"));
			} else {
				w.piccolo(Component.translatable(K + "consiglio." + b));
			}
			if (c.libro < 0 && day > c.sospeso) {
				w.tasto(Component.translatable(K + "tasto.prendo"), FOGLIO + ":" + b);
			}
		}
		return w.pagina(FOGLIO);
	}

	/** One of the eight, as one has it in the hand. */
	static ItemStack libro(ServerPlayer p, int book) {
		List<Filterable<Component>> pages = new ArrayList<>();
		for (int k = 0; k < PAGINE; k++) {
			pages.add(Filterable.passThrough(Component.translatable(K + "pagina." + book + "." + k)));
		}
		ItemStack out = new ItemStack(Items.WRITTEN_BOOK);
		out.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(PhoneService.inLanguageOf(p, Component.translatable(K + "breve." + book))), "Biblioteca", 0, pages, true));
		out.set(DataComponents.ITEM_NAME, Component.translatable(K + "titolo." + book));
		return out;
	}

	/** Which of the eight a thing is, or −1. */
	static int quale(ItemStack stack) {
		WrittenBookContent c = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
		if (c == null || c.pages().isEmpty() || !(c.pages().getFirst().raw().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t) || !t.getKey().startsWith(K + "pagina.")) {
			return -1;
		}
		return Integer.parseInt(t.getKey().substring((K + "pagina.").length()).split("\\.")[0]);
	}

	/** Whether somebody works in a library. */
	private static boolean qui(Resident r) {
		if (r.work() == null) {
			return false;
		}
		if (sedi == null) {
			CityRepository.Loaded l = CityRepository.get();
			if (l == null) {
				return false;
			}
			Set<Long> all = new HashSet<>();
			l.data().pois().stream().filter(p -> p.kind() == PoiKind.LIBRARY).forEach(p -> all.add(p.osmRef()));
			sedi = Set.copyOf(all);
		}
		return sedi.contains(r.work().poiRef());
	}

	static boolean aperta(long day, double hour) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && (hour >= 8.5 && hour < 13.5 || hour >= 15 && hour < 18.5);
	}

	/** Once in a while: a book that is due tomorrow, one that is late; and whoever runs between the shelves. */
	static void secondo(ServerLevel city, long day, double hour) {
		boolean open = aperta(day, hour);
		for (ServerPlayer p : city.players()) {
			Tessera c = p.getAttached(DATO);
			if (c == null) {
				continue;
			}
			if (c.libro >= 0 && !c.avvisato && day >= c.entro - 1 && hour > 10) {
				p.setAttached(DATO, new Tessera(c.libro, c.entro, c.sospeso, c.letti, true));
				PhoneService.notify(p, Component.translatable(K + "nome"), "biblioteca", Component.translatable(K + (day > c.entro ? "avviso_tardi" : "avviso"), Component.translatable(K + "titolo." + c.libro)));
			}
			if (open && (p.isSprinting() || !p.onGround()) && ZITTI.getOrDefault(p.getUUID(), 0L) < city.getGameTime()) {
				CittadinoEntity e = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(9, 2, 9), n -> n.resident() != null && qui(n.resident()) && n.activity() == it.trapanimafia.residents.model.Activity.WORK).stream().findFirst().orElse(null);
				if (e != null && !city.canSeeSky(p.blockPosition())) {
					ZITTI.put(p.getUUID(), city.getGameTime() + 20 * 25);
					e.face(p, 60);
					Vita.dice(e, "biblioteca.silenzio." + p.getRandom().nextInt(3));
				}
			}
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!qui(r) || !aperta(Vita.giorno(p), Vita.ora(p))) {
			return;
		}
		Tessera c = p.getAttached(DATO);
		if (c == null) {
			out.add(new DialogueOptions.Option("biblio/tessera", Component.translatable(K + "chiedi.tessera"), 2));
			return;
		}
		if (c.libro >= 0) {
			boolean has = java.util.stream.IntStream.range(0, p.getInventory().getContainerSize()).anyMatch(k -> quale(p.getInventory().getItem(k)) == c.libro);
			out.add(has ? new DialogueOptions.Option("biblio/rendo", Component.translatable(K + "chiedi.rendo"), 2) : new DialogueOptions.Option("biblio/perso", Component.translatable(K + "chiedi.perso", it.trapanimafia.economy.Money.format(perso())), 2));
		}
		out.add(new DialogueOptions.Option("biblio/scaffale", Component.translatable(K + "chiedi.scaffale"), 3));
	}

	private static long perso() {
		return (long) Dati.numero("studi", "libro_perso");
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("biblio/")) {
			return null;
		}
		long day = Vita.giorno(p);
		Tessera c = p.getAttachedOrElse(DATO, Tessera.NUOVA);
		switch (id.substring(7)) {
			case "tessera" -> {
				p.setAttached(DATO, c);
				return DialogueOptions.Reply.of(Spoken.key(K + "dice.tessera"));
			}
			case "scaffale" -> {
				Pagine.mostra(p, FOGLIO + ":");
				return new DialogueOptions.Reply(null, true);
			}
			case "rendo" -> {
				var bag = p.getInventory();
				for (int k = 0; k < bag.getContainerSize(); k++) {
					if (c.libro >= 0 && quale(bag.getItem(k)) == c.libro) {
						bag.setItem(k, ItemStack.EMPTY);
						boolean late = day > c.entro;
						p.setAttached(DATO, c.rende(day));
						Vita.affetto(p, r, late ? 0 : 2);
						if (c.rende(day).letti.size() == LIBRI && !c.letti.contains(c.libro)) {
							Vita.scrive(p, ChatFormatting.GOLD, "biblioteca.tutti");
						}
						return DialogueOptions.Reply.of(Spoken.key(K + (late ? "dice.tardi." + p.getRandom().nextInt(2) : "dice.reso." + c.libro)));
					}
				}
				return null;
			}
			case "perso" -> {
				if (c.libro < 0 || !EconomyService.pay(p, perso(), "trapani_mafia.ledger.biblioteca", "Biblioteca")) {
					return DialogueOptions.Reply.of(Spoken.key("trapani_mafia.anagrafe.msg.soldi"));
				}
				p.setAttached(DATO, new Tessera(-1, 0, c.sospeso, c.letti, false));
				return DialogueOptions.Reply.of(Spoken.key(K + "dice.perso"));
			}
			default -> {
				return null;
			}
		}
	}
}
