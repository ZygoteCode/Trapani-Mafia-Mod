package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.city.Ospedali;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.util.List;

/**
 * What is written on the walls of a hospital, for who stops to read it (phase 27 [OS-7, OS-13, OS-15]): the board with the wards, floor by floor, that shows the way; the one with the numbers; the marble
 * that says who the hospital of Marsala is named after. The pages are pure.
 */
final class Cartelli {
	static final String REPARTI = "ospedale_reparti", CODA = "ospedale_coda", NOME = "ospedale_nome";
	private static final String K = "trapani_mafia.ospedale.";

	private Cartelli() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static void register() {
		Pagine.register(REPARTI, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Presidio here = Presidio.di(about);
				return here == null ? Pagina.VUOTA : reparti(here);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Presidio here = Presidio.di(about);
				Sala there = here == null ? null : action.startsWith("reparto/") ? Reparti.reparto(here, action.substring(8)).stream().findFirst().orElse(null) : stanza(here, action);
				if (there != null) {
					Pagine.portami(p, action.startsWith("reparto/") ? Component.translatable(here.chiave(action.substring(8))) : t("luogo." + action), there.x(), there.z());
				}
			}
		});
		Pagine.register(CODA, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Presidio here = Presidio.di(about);
				long clock = p.level().getServer().overworld().getOverworldClockTime();
				return here == null ? Pagina.VUOTA : coda(here, CityCalendar.day(clock), CityCalendar.hour(clock), InPiazza.ottenuto(p.level().getServer(), CityCalendar.day(clock)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
			}
		});
		Pagine.register(NOME, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return nome();
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || player.isSecondaryUseActive()) {
				return InteractionResult.PASS;
			}
			BlockPos at = hit.getBlockPos();
			String page = pagina(BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock()), at.getX(), at.getZ());
			if (page == null) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer p) {
				Pagine.mostra(p, page);
			}
			return InteractionResult.SUCCESS;
		});
	}

	private static Sala stanza(Presidio p, String name) {
		for (Stanza s : Stanza.values()) {
			if (s.name().equalsIgnoreCase(name)) {
				return Reparti.prima(p, s);
			}
		}
		return null;
	}

	/** Which page a block of the walls opens at a place; null for the others. */
	static String pagina(Identifier block, int x, int z) {
		if (!block.getNamespace().equals("trapani_mafia")) {
			return null;
		}
		String id = block.getPath();
		if (id.equals("targa_borsellino")) {
			return NOME + ":";
		}
		boolean queue = id.equals("tabellone_attesa") || id.equals("eliminacode");
		if (!queue && !id.equals("totem_ospedale") && !id.startsWith("tabella_")) {
			return null;
		}
		Presidio here = id.startsWith("tabella_") ? Presidio.di(id.substring(8)) : Presidio.presso(x, z, 60);
		return here == null ? null : (queue ? CODA : REPARTI) + ":" + here.id();
	}

	// ------------------------------------------------------------------ the pages, pure

	/** Floor by floor, from the ground up; a touch shows the way. */
	static Pagina reparti(Presidio p) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(p.nome()));
		Ospedali.Corpo body = Ospedali.del(p.id());
		w.dato(t("piano.terra"), t("piano.terra.cosa")).tasto(Component.translatable(p.chiave("pronto")), REPARTI + ":reparto/pronto");
		if (body != null) {
			body.reparti(0).forEach(q -> w.tasto(nome(p, body, q), REPARTI + ":reparto/" + q));
		}
		for (String s : List.of("cup", "prelievi", "radiologia", "bar", "cappella")) {
			w.tasto(t("tabella." + s), REPARTI + ":" + s);
		}
		for (int k = 1; body != null && k < body.piani().size(); k++) {
			List<String> wards = body.reparti(k);
			if (!wards.isEmpty()) {
				w.riga().dato(t("piano", k), Component.literal(""));
				wards.forEach(q -> w.tasto(nome(p, body, q), REPARTI + ":reparto/" + q));
			}
		}
		List<double[]> h = Degenza.orari();
		return w.piccolo(t("visite", Degenza.orologio(h.get(0)[0]), Degenza.orologio(h.get(0)[1]), Degenza.orologio(h.get(1)[0]), Degenza.orologio(h.get(1)[1]))).piccolo(t("reparti.fonte", Presidio.visto())).pagina(REPARTI);
	}

	/** A ward on the board; one where nobody sleeps says that it only has surgeries. */
	private static Component nome(Presidio p, Ospedali.Corpo body, String ward) {
		Component name = Component.translatable(p.chiave(ward));
		return body.diurni().contains(ward) ? t("diurno", name) : name;
	}

	/** The board of the calls: how long who comes in now would wait, by colour. */
	static Pagina coda(Presidio p, long day, double hour) {
		return coda(p, day, hour, 0);
	}

	/** @param more what the town has obtained for who works there, in points of a hundred */
	static Pagina coda(Presidio p, long day, double hour, int more) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("coda.titolo")).dato(Component.literal(p.nome()), Component.literal(Degenza.orologio(hour)));
		w.dato(t("coda.presenti"), Component.literal(Integer.toString(TriageSala.presenti(p.id(), day, hour))));
		for (int code = 1; code <= 5; code++) {
			TriageSala.Attesa wait = TriageSala.attesa(p.id(), day, hour, code);
			int minutes = InPiazza.minuti(p.id(), day, hour, code, wait.minuti());
			w.dato(t("coda.codice", code, t("colore." + TriageSala.NOMI[code])), code == 1 || minutes <= 0 ? t("coda.subito") : t("coda.minuti", minutes), TriageSala.COLORI[code]);
		}
		Voce.Organico staff = Voce.organico(p.id(), day, more);
		w.riga().dato(t("coda.organico"), Component.literal(staff.percento() + "%"));
		if (InPiazza.attiva(p.id(), day, hour) != null) {
			w.avviso(t("coda.maxi"));
		} else if (staff.livello() == 2) {
			w.avviso(t("coda.pochi"));
		}
		return w.piccolo(t("coda.regola")).piccolo(t("coda.nota")).pagina(CODA);
	}

	/** Who the hospital of Marsala is named after: the words of the plate, and where the sources are. */
	static Pagina nome() {
		return new Pagina.Penna().titolo(Component.literal("Paolo Borsellino")).testo(t("nome.testo")).piccolo(t("nome.fonti")).pagina(NOME);
	}
}
