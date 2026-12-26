package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.forze.Corso.Ramo;
import it.trapanimafia.forze.Corso.Tappa;
import it.trapanimafia.forze.PaginaCorso.Perche;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The two courses with people in them (phase 28 [FA-45, FA-49]): who teaches to fly, by the simulator of the training ground; who teaches to sail, on the quay of the coast guard; the sheet with the eight steps, how each is begun and what
 * comes of it; and, when they are over, a flight or an outing as a shift. Server thread.
 */
final class Corsi implements DialogueOptions.Provider {
	/** From when to when one is taught. */
	static final double DALLE = 8, ALLE = 17;
	/** Where the bosun stands on the quay. */
	static final int[] NOSTROMO = {-942, 344};
	private static final double VEDE = 90, VICINO = 40;
	private static AttachmentType<Corso> corso;

	private Corsi() {
	}

	static boolean acceso() {
		return Sistema.VOLI.acceso() && Sistema.ZONE.acceso() && Sistema.CARRIERA.acceso();
	}

	static Corso di(ServerPlayer p) {
		return corso == null ? Corso.NIENTE : p.getAttachedOrElse(corso, Corso.NIENTE);
	}

	static void register() {
		corso = AttachmentRegistry.create(TrapaniIds.id("forze_corso"), b -> b.persistent(Corso.CODEC).copyOnDeath());
		PayloadTypeRegistry.clientboundPlay().register(Mira.Rotta.TYPE, Mira.Rotta.CODEC);
		Rientro.register();
		AlSimulatore.register();
		DialogueOptions.register(new Corsi());
		SetUps.register((long day) -> acceso() ? List.of(simulatore()) : List.of());
		Usi.on((p, city, pos, state) -> {
			AlSimulatore.entra(p, di(p).fatte(Ramo.VOLO) > 4);
			return true;
		}, "simulatore_volo");
		Onorificenze.merito(p -> di(p).finito(Ramo.VOLO) || di(p).finito(Ramo.MARE) ? "corso" : null);
		Pagine.register("corso", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Ramo r = Ramo.di(about);
				return PaginaCorso.pagina(r, di(p), perche(p, r), Ferme.di(p).restano(giorno(p)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				String[] parts = action.split(":"); // the button says of which course it is, whatever sheet is open
				ordina(p, Ramo.di(parts[0]), parts.length > 1 ? parts[1] : action);
			}
		});
	}

	/** The cabin of the simulator, in the corner of the yard. */
	static SetUps.SetUp simulatore() {
		int x = Terrequiete.zona().x(AlSimulatore.U, AlSimulatore.V), z = Terrequiete.zona().z(AlSimulatore.U, AlSimulatore.V);
		return new SetUps.SetUp("corso/simulatore", x, z, 0, 24, () -> new Pieces().add("simulatore_volo", x, Terrequiete.livello(), z, Terrequiete.zona().way(2)).blocks()).vicino(1);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	static boolean lezione(long day, double hour) {
		return Orario.feriale(day) && !VoliMilitari.silenzio(day) && hour >= DALLE && hour < ALLE;
	}

	private static Perche perche(ServerPlayer p, Ramo r) {
		Corso c = di(p);
		return InCorso.occupato(p) ? Perche.OCCUPATO : !Ferme.serve(p) || Ferme.di(p).servizio().grado() < Corso.GRADO ? Perche.GRADO : !lezione(giorno(p), ora(p)) ? Perche.ORA : !c.finito(r) && !c.puo(giorno(p)) ? Perche.DOMANI : Perche.SI;
	}

	// ------------------------------------------------------------------ who teaches

	static void gente(ServerLevel city, long day, double hour) {
		if (!acceso() || !lezione(day, hour)) {
			return;
		}
		double sx = Terrequiete.x(12.5, 42), sz = Terrequiete.z(12.5, 42);
		if (city.players().stream().anyMatch(p -> Math.hypot(p.getX() - sx, p.getZ() - sz) < VEDE)) {
			InCampo.tiene(city, "istruttore", 12, 42, 2, Abito.MIMETICA, Accessorio.BUSTINA_AVIERE, null, Gesto.BRACCIA_CONSERTE, 32, 52);
		}
		if (city.players().stream().anyMatch(p -> Math.hypot(p.getX() - NOSTROMO[0], p.getZ() - NOSTROMO[1]) < VEDE)) {
			Custodi.tiene(city, "corso/nostromo", 4_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 40 && r.identity().age() <= 62, NOSTROMO[0], CityTerrain.standY(NOSTROMO[0], NOSTROMO[1]), NOSTROMO[1], 0, Abito.MARINAIO, Accessorio.BERRETTO_MARINAIO, null, Gesto.MANI_DIETRO);
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Custodi.chiave(r.id());
		if (key != null && (key.equals("campo/istruttore") || key.equals("corso/nostromo"))) {
			out.add(new DialogueOptions.Option(key.equals("campo/istruttore") ? "corso_volo" : "corso_mare", Component.translatable(PaginaCorso.K + "chiedi"), 0));
			if (key.equals("corso/nostromo")) {
				out.add(new DialogueOptions.Option("corso_parla", Component.translatable(PaginaCampo.K + "chiedi.parla"), 1));
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("corso_volo") || id.equals("corso_mare")) {
			Pagine.mostra(p, "corso:" + id.substring(6));
			return new DialogueOptions.Reply(null, true);
		}
		return id.equals("corso_parla") ? DialogueOptions.Reply.of(Spoken.key(PaginaCorso.K + "dice.nostromo." + Math.floorMod(giorno(p), 3L))) : null;
	}

	// ------------------------------------------------------------------ the sheet

	private static void ordina(ServerPlayer p, Ramo r, String action) {
		if (!(p.level() instanceof ServerLevel)) {
			return;
		}
		if (action.equals("basta")) {
			InCorso.basta(p, true);
			return;
		}
		double x = r == Ramo.VOLO ? Terrequiete.x(AlSimulatore.U, AlSimulatore.V) : NOSTROMO[0], z = r == Ramo.VOLO ? Terrequiete.z(AlSimulatore.U, AlSimulatore.V) : NOSTROMO[1];
		if (!acceso() || perche(p, r) != Perche.SI || Math.hypot(p.getX() - x, p.getZ() - z) > VICINO) {
			return;
		}
		Corso c = di(p);
		if (action.equals("turno") && c.finito(r)) {
			if (r == Ramo.VOLO ? InVolo.libero() : InBarca.libero()) {
				boolean odd = Math.floorMod(giorno(p), 2L) == 1;
				Lavoro what = r == Ramo.VOLO ? new InVolo(p, odd ? "naviga" : "esame") : new InBarca(p, "ritorno");
				if (!Ferme.turno(p, what, vote -> {
				})) {
					what.finisce((ServerLevel) p.level());
				}
				chiude(p);
			} else {
				p.sendSystemMessage(Component.translatable(PaginaCorso.K + "occupata").withStyle(ChatFormatting.YELLOW));
			}
			return;
		}
		Tappa now = c.ora(r);
		if (!action.equals("prova") || now == null) {
			return;
		}
		long seed = p.getUUID().getLeastSignificantBits() ^ giorno(p) * 7919L ^ r.ordinal() * 31L;
		if (now.genere() == Corso.Genere.PORTE && !(r == Ramo.VOLO ? InVolo.libero() : InBarca.libero())) {
			p.sendSystemMessage(Component.translatable(PaginaCorso.K + "occupata").withStyle(ChatFormatting.YELLOW));
			return;
		}
		Lavoro what = switch (now.genere()) {
			case FOGLI -> new Lavoro.Fogli(p, p.getX(), p.getZ(), now.serie(), seed);
			case RITMO -> new Lavoro.Ritmo(p, p.getX(), p.getZ(), new int[] {40, 36, 32, 28, 26, 24, 22, 20}, "sedia");
			case SIMULATORE -> new AlSimulatore(p);
			case NUOTO -> new Nuoto(p);
			case PORTE -> r == Ramo.VOLO ? new InVolo(p, now.percorso()) : new InBarca(p, now.percorso());
		};
		InCorso.comincia(p, what, (q, city, w, vote, points) -> fatto(q, city, r, now, vote));
		if (what.fogli() != null) {
			Pagine.mostra(p, "quesito:");
		} else {
			chiude(p);
		}
	}

	private static void chiude(ServerPlayer p) {
		Pagine.chiudi(p);
		p.closeContainer();
	}

	/** A step has been tried. */
	private static void fatto(ServerPlayer p, ServerLevel city, Ramo r, Tappa what, int vote) {
		Corso after = di(p).provata(r, giorno(p), vote);
		p.setAttached(corso, after);
		Component name = PaginaCorso.t(r.id() + "." + what.id());
		p.sendSystemMessage(PaginaCorso.t(vote > 0 ? "passata" : "non_passata", name).copy().withStyle(vote > 0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		if (vote > 0) {
			city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.1f);
		}
		if (vote > 0 && after.finito(r)) {
			p.sendSystemMessage(PaginaCorso.t(r.id() + ".brevetto").copy().withStyle(ChatFormatting.GOLD));
			ItemStack paper = new ItemStack(r == Ramo.VOLO ? ForzeFeature.BREVETTO_VOLO : ForzeFeature.BREVETTO_MARE);
			if (!p.getInventory().add(paper)) {
				p.drop(paper, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		}
	}
}
