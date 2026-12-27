package it.trapanimafia.armi;

import it.trapanimafia.armi.Porta.Caso;
import it.trapanimafia.armi.Porta.Esito;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Houses;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who stands at the door of a bank or of a jeweller's (phase 29 [AR-41]): somebody of the agency in the mornings, or who plays, with the Prefect's decree among their papers. People walk up, stop, are spoken to; one opens, one watches, one writes.
 * The holster is a part of the uniform, shut and empty. Server thread.
 */
final class Giurata implements DialogueOptions.Provider {
	/** How near the door one has to stay, how far one may go before the shift is lost; how far off whoever comes begins to walk. */
	private static final double POSTO = 6, LONTANO = 26, VICINO = 70;
	private static final int DA_LONTANO = 11;

	/** A door: {x, z} of the leaf, of the pavement before it; which way it looks. */
	record Uscio(long ref, int x, int z, int outX, int outZ, int verso) {
		/** The pavement beside it, where the guard stands: on one side or on the other, against the wall or a step out, wherever the ground is as high as before the leaf; where it is nowhere so, the least of the steps. */
		int[] fianco(java.util.function.ToDoubleBiFunction<Integer, Integer> ground) {
			int dx = outX - x, dz = outZ - z;
			double level = ground.applyAsDouble(outX, outZ), least = Double.MAX_VALUE;
			int[] best = null;
			for (int[] c : new int[][] {{outX + dz, outZ - dx}, {outX - dz, outZ + dx}, {outX + dz + dx, outZ - dx + dz}, {outX - dz + dx, outZ + dx + dz}}) {
				double step = Math.abs(ground.applyAsDouble(c[0], c[1]) - level);
				if (step < least - 0.3) {
					least = step;
					best = c;
				}
			}
			return best;
		}

		/** One step out: where whoever comes stops. */
		int[] davanti() {
			return new int[] {outX + (outX - x), outZ + (outZ - z)};
		}
	}

	private static final class Turno {
		final Uscio uscio;
		final long giorno, seme;
		final List<Caso> casi;
		int n, cortesia, controllo, risposta = -1;
		/** Who is coming or stands there; since when they are there, since when the door is free, when somebody is next. */
		Resident chi;
		long arrivato = -1, prossimo;
		boolean rapporto, avvisato;

		Turno(Uscio door, long day, long seed, List<Caso> people) {
			uscio = door;
			giorno = day;
			seme = seed;
			casi = people;
		}

		Caso ora() {
			return n < casi.size() ? casi.get(n) : null;
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();

	private Giurata() {
	}

	static void clear() {
		TURNI.clear();
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(Porta.K + key, args);
	}

	private static String chiave(ServerPlayer p) {
		return "giurata/cliente/" + p.getStringUUID().substring(0, 8);
	}

	static void register() {
		DialogueOptions.register(new Giurata());
		Pagine.register("giurata", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return foglio(p);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (Parte.MODULO.acceso()) {
					fai(p, action);
				}
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSecondaryUseActive() || !(entity instanceof CittadinoEntity c) || c.resident() == null) {
				return InteractionResult.PASS;
			}
			String key = Custodi.chiave(c.resident().id());
			Turno t = TURNI.get(p.getUUID());
			if (key == null || !key.startsWith("giurata/")) {
				return InteractionResult.PASS;
			}
			c.face(p, 60);
			if (t != null && key.equals(chiave(p)) && t.arrivato >= 0) {
				Pagine.mostra(p, "giurata:");
				return InteractionResult.SUCCESS_SERVER;
			}
			if (key.startsWith("giurata/porta/")) {
				Spoken.key(Porta.K + "dice." + Math.floorMod(c.resident().id().getLeastSignificantBits() + Carte.giorno(p), 3L)).aloud(c, 80);
				return InteractionResult.SUCCESS_SERVER;
			}
			return InteractionResult.PASS;
		});
	}

	private static Pagina foglio(ServerPlayer p) {
		Turno t = TURNI.get(p.getUUID());
		if (t != null && t.rapporto) {
			return PaginaGiurata.rapporto(t.cortesia, t.controllo);
		}
		if (t != null && t.risposta >= 0 && t.ora() != null) {
			return PaginaGiurata.dopo(t.ora(), t.risposta);
		}
		if (t != null && t.arrivato >= 0 && t.ora() != null) {
			return PaginaGiurata.porta(t.ora(), t.seme);
		}
		long day = Carte.giorno(p);
		return PaginaGiurata.prima(Carte.giurato(p), Carte.di(p), day, !pulito(p), vicina(p, POSTO) != null, Porta.aperta(day, Carte.ora(p)), t == null ? -1 : t.n);
	}

	/** Whether nothing on the record is in the way: no conviction, no charge, no company one should not keep. */
	private static boolean pulito(ServerPlayer p) {
		var record = JusticeFeature.data(p);
		return record.convictions() == 0 && record.record().stream().noneMatch(it.trapanimafia.justice.Offence::pending) && "".equals(FactionsFeature.profile(p).faction());
	}

	// ------------------------------------------------------------------ the doors

	private static boolean fa(PoiKind k) {
		return k == PoiKind.BANK || k == PoiKind.JEWELRY;
	}

	/** The door of a place of the map: null where the map has only a point, or no pavement before it. */
	static Uscio uscio(CityRepository.Loaded city, Poi p) {
		if (p.building() < 0) {
			return null;
		}
		Building b = city.data().buildings().get(p.building());
		Lot l = Houses.nearestDoor(b, p.blockX(), p.blockZ());
		int[] out = l == null ? null : CityTerrain.doorSide(city.data(), city.index(), l.doorX(), l.doorZ());
		return out == null ? null : new Uscio(p.osmRef(), l.doorX(), l.doorZ(), out[0], out[1], Largo.verso(out[0] - l.doorX(), out[1] - l.doorZ()));
	}

	/** The nearest door of a bank or of a jeweller's within so many blocks, or null. */
	private static Uscio vicina(ServerPlayer p, double within) {
		CityRepository.Loaded l = CityRepository.ready(p.getBlockX(), p.getBlockZ());
		if (l == null) {
			return null;
		}
		for (Poi one : it.trapanimafia.world.guide.Luoghi.vicini(l, p.getX(), p.getZ(), within + 30, Giurata::fa)) {
			Uscio u = uscio(l, one);
			if (u != null && Math.hypot(u.outX + 0.5 - p.getX(), u.outZ + 0.5 - p.getZ()) <= within) {
				return u;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ what one presses

	private static void fai(ServerPlayer p, String action) {
		long day = Carte.giorno(p);
		Giurato g = Carte.giurato(p);
		Turno t = TURNI.get(p.getUUID());
		if (action.equals("chiedi") && g.domanda() < 0 && !Carte.ha(p, Documento.DECRETO_GUARDIA) && pulito(p)) {
			Carte.salva(p, g.chiede(day));
			p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.7f, 1);
			Pagine.rinfresca(p, "giurata");
		} else if (action.equals("portami")) {
			Uscio u = vicina(p, 6_000);
			if (u == null) {
				p.sendOverlayMessage(t("occupato").copy().withStyle(ChatFormatting.GRAY));
			} else {
				Pagine.portami(p, t("porta"), u.outX, u.outZ);
			}
		} else if (action.equals("turno") && t == null) {
			comincia(p, g, day);
		} else if (t != null && action.startsWith("fai/") && action.length() == 5 && t.arrivato >= 0 && t.risposta < 0 && t.ora() != null) {
			int k = action.charAt(4) - '0';
			if (k >= 0 && k < 3) {
				int[] v = t.ora().voti()[k];
				t.cortesia += v[0];
				t.controllo += v[1];
				t.risposta = k;
				CittadinoEntity e = t.chi == null ? null : ResidentsFeature.director().entityOf(t.chi.id());
				if (e != null) {
					e.gesture(v[0] == 2 ? Gesto.SALUTA : v[0] == 0 ? Gesto.MANO_A_CARCIOFO : Gesto.NZU);
				}
				Pagine.rinfresca(p, "giurata");
			}
		} else if (t != null && action.equals("avanti") && t.risposta >= 0) {
			passa(p, t);
		} else if (t != null && t.rapporto && action.startsWith("scrivi/") && action.length() == 8) {
			chiude(p, t, Math.clamp(action.charAt(7) - '0', 0, 2));
		}
	}

	private static void comincia(ServerPlayer p, Giurato g, long day) {
		if (it.trapanimafia.core.Lucidita.ferma(p)) {
			return;
		}
		Uscio u = vicina(p, POSTO);
		if (u == null || g.ultimo() == day || !Porta.aperta(day, Carte.ora(p)) || !Carte.ha(p, Documento.DECRETO_GUARDIA) || TURNI.values().stream().anyMatch(o -> o.uscio.ref == u.ref)) {
			p.sendOverlayMessage(t("occupato").copy().withStyle(ChatFormatting.GRAY));
			return;
		}
		long seed = CityHash.mix(p.getUUID().getLeastSignificantBits() ^ day * 7919L ^ u.ref);
		Turno t = new Turno(u, day, seed, Porta.mattina(seed));
		t.prossimo = p.level().getGameTime() + 80;
		TURNI.put(p.getUUID(), t);
		Carte.salva(p, g.comincia(day));
		Custodi.lascia("giurata/porta/" + u.ref); // the other one goes for a coffee
		if (!p.getInventory().contains(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals("giacca_guardia"))) {
			for (String thing : List.of("giacca_guardia", "berretto_guardia")) {
				InMano.rende(p, new ItemStack(BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id(thing))));
			}
		}
		Pagine.chiudi(p);
		p.closeContainer();
		p.sendSystemMessage(t("comincia").copy().withStyle(ChatFormatting.AQUA));
	}

	/** The one at the door goes in, or away: the next. */
	private static void passa(ServerPlayer p, Turno t) {
		Custodi.lascia(chiave(p));
		t.chi = null;
		t.arrivato = -1;
		t.risposta = -1;
		t.n++;
		t.avvisato = false;
		t.prossimo = p.level().getGameTime() + 90;
		if (t.ora() == null) {
			t.rapporto = true;
			Pagine.mostra(p, "giurata:");
		} else {
			Pagine.chiudi(p);
			p.closeContainer();
		}
	}

	private static void chiude(ServerPlayer p, Turno t, int report) {
		TURNI.remove(p.getUUID());
		Esito how = Porta.esito(t.cortesia, t.controllo, report);
		Giurato g = Carte.giurato(p);
		EconomyService.earn(p, Porta.paga(g.turni(), how), false, "trapani_mafia.ledger.guardia_giurata", Porta.istituto());
		Carte.salva(p, g.finisce(t.cortesia, t.controllo, how == Esito.MALE));
		if (how == Esito.BENE || how == Esito.MALE) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, how == Esito.BENE ? 2 : -1));
		}
		Pagine.chiudi(p);
		p.closeContainer();
		p.level().playSound(null, p.blockPosition(), ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.7f, 1);
		p.sendSystemMessage(t("esito." + how.name().toLowerCase(java.util.Locale.ROOT)).copy().withStyle(how == Esito.BENE ? ChatFormatting.GREEN : how == Esito.COSI ? ChatFormatting.WHITE : ChatFormatting.YELLOW));
	}

	// ------------------------------------------------------------------ every second

	static void tick(ServerLevel city, long day, double hour) {
		for (UUID id : List.copyOf(TURNI.keySet())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
			Turno t = TURNI.get(id);
			if (p == null || p.level() != city || t.giorno != day) {
				TURNI.remove(id);
				continue;
			}
			turno(city, p, t);
		}
		if (!Porta.aperta(day, hour)) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			Uscio u = vicina(p, VICINO);
			if (u != null && TURNI.values().stream().noneMatch(t -> t.uscio.ref == u.ref)) {
				int[] at = u.fianco((x, z) -> CityTerrain.standY(x, z));
				Custodi.tiene(city, "giurata/porta/" + u.ref, 5_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 27 && r.identity().age() <= 58, at[0], CityTerrain.standY(at[0], at[1]), at[1], u.verso, Abito.GUARDIA_GIURATA, Accessorio.BERRETTO_GUARDIA, null, Gesto.MANI_DIETRO);
			}
		}
	}

	private static void turno(ServerLevel city, ServerPlayer p, Turno t) {
		double far = Math.hypot(p.getX() - t.uscio.outX - 0.5, p.getZ() - t.uscio.outZ - 0.5);
		if (far > LONTANO) {
			TURNI.remove(p.getUUID());
			Custodi.lascia(chiave(p));
			p.sendSystemMessage(t("perso").copy().withStyle(ChatFormatting.YELLOW));
			return;
		}
		if (far > POSTO + 3) {
			p.sendOverlayMessage(t("lontano").copy().withStyle(ChatFormatting.YELLOW));
		}
		if (t.rapporto) {
			return;
		}
		long now = city.getGameTime();
		Caso c = t.ora();
		int[] stop = t.uscio.davanti();
		if (t.chi == null) {
			if (now < t.prossimo) {
				return;
			}
			t.chi = Custodi.scegli(chiave(p) + "/" + t.giorno + "/" + t.n, stop[0], stop[1], 5_000, r -> r.identity().age() >= c.da() && r.identity().age() <= c.a() && (c.sesso().isEmpty() || c.sesso().equals("f") == r.identity().female()));
			if (t.chi == null) { // nobody of that kind lives about here: the next
				t.n++;
				t.rapporto = t.ora() == null;
				return;
			}
			int[] from = lontano(t.uscio, t.seme + t.n);
			tieni(city, p, t, c, from[0], from[1]);
			t.arrivato = -1;
			t.prossimo = now + 20;
			return;
		}
		CittadinoEntity e = tieni(city, p, t, c, stop[0], stop[1]);
		if (e == null) {
			if (now > t.prossimo + 200) {
				passa(p, t);
			}
			return;
		}
		if (t.arrivato < 0) {
			if (e.distanceToSqr(stop[0] + 0.5, e.getY(), stop[1] + 0.5) < 2.4 || now > t.prossimo + 260) {
				t.arrivato = now;
			}
			return;
		}
		e.face(p, 40);
		if (!t.avvisato) {
			t.avvisato = true;
			p.sendOverlayMessage(t("arriva").copy().withStyle(ChatFormatting.AQUA));
		}
		if (t.risposta < 0 && now - t.arrivato > 20L * Porta.n("aspetta")) { // nobody has said a word to them
			t.cortesia += 1;
			p.sendSystemMessage(t("passato").copy().withStyle(ChatFormatting.YELLOW));
			passa(p, t);
		}
	}

	private static CittadinoEntity tieni(ServerLevel city, ServerPlayer p, Turno t, Caso c, int x, int z) {
		return Custodi.tieni(city, chiave(p), t.chi, x, CityTerrain.standY(x, z), z, t.uscio.verso + 2 & 3, c.abito(), c.testa(), c.mano(), t.arrivato >= 0 ? c.gesto() : null);
	}

	/** Some steps along the pavement, on one side or on the other: whoever comes is not there all at once. */
	private static int[] lontano(Uscio u, long seed) {
		int dx = u.outX - u.x, dz = u.outZ - u.z, side = CityHash.mix(seed) % 2 == 0 ? 1 : -1;
		CityRepository.Loaded l = CityRepository.ready(u.outX, u.outZ);
		for (int far = DA_LONTANO; far > 2; far--) {
			for (int s : new int[] {side, -side}) {
				int x = u.outX + dz * far * s, z = u.outZ + dx * far * s;
				if (l != null && !CityTerrain.built(l.data(), l.index(), x, z) && Math.abs(CityTerrain.standY(x, z) - CityTerrain.standY(u.outX, u.outZ)) <= 1.5) {
					return new int[] {x, z};
				}
			}
		}
		return u.davanti();
	}

	/** Every five seconds, for each player: the Prefect has signed; or takes it back from who has been charged. */
	static void tick(ServerPlayer p, long day, double hour) {
		Giurato g = Carte.giurato(p);
		boolean has = Carte.di(p).ha(Documento.DECRETO_GUARDIA, day);
		if (g.domanda() < 0 && !has || hour < 9) {
			return;
		}
		if (!pulito(p)) {
			Carte.salva(p, g.senzaDomanda());
			if (has) {
				Carte.salva(p, Carte.di(p).senza(Documento.DECRETO_GUARDIA));
				PhoneService.notify(p, Component.translatable("trapani_mafia.armi.prefettura"), "documenti", t("sms.revocato"));
			}
		} else if (g.domanda() >= 0 && day >= g.domanda() + Porta.n("attesa")) {
			Carte.salva(p, g.senzaDomanda());
			Carte.salva(p, Carte.di(p).rilascia(Documento.DECRETO_GUARDIA, day));
			PhoneService.notify(p, Component.translatable("trapani_mafia.armi.prefettura"), "documenti", t("sms.firmato"));
		}
	}

	// ------------------------------------------------------------------ who works there tells one where to ask

	/** Whether somebody is at work in a bank or at a jeweller's. */
	private static boolean lavora(CittadinoEntity npc, Resident r) {
		if (npc.activity() != Activity.WORK || r.work().poiRef() == 0) {
			return false;
		}
		Poi at = it.trapanimafia.world.guide.Luoghi.di(r.work().poiRef(), r.work().x(), r.work().z());
		return at != null && fa(at.kind());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Parte.MODULO.acceso() && lavora(npc, r)) {
			out.add(new DialogueOptions.Option("giurata", t("opzione"), 30));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("giurata")) {
			return null;
		}
		Pagine.mostra(p, "giurata:");
		return new DialogueOptions.Reply(Spoken.key(Porta.K + "opzione.dice"), true);
	}
}
