package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Where one keeps what one has (phase 29 [AR-18, AR-19]): the narrow cabinet with its key and the safe behind the picture, at home; the boot of one's own car, for the journey. Every morning somebody has noticed what was left about: first they say
 * so, then they say it louder, then it is gone. Server thread, but for the rules.
 */
final class Custodia {
	/** Where a thing is. */
	enum Dove {
		ADDOSSO, ARMADIETTO, BAULE, FUORI;

		boolean bene() {
			return this == ADDOSSO || this == ARMADIETTO;
		}
	}

	/** What a night out does. */
	enum Notte {
		BENE, AVVISO, RICHIAMO, FURTO
	}

	/** A thing as it lies in there. */
	record Riposta(String cosa, Carica carica, int conta) {
		static final Codec<Riposta> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("cosa").forGetter(Riposta::cosa), Carica.CODEC.optionalFieldOf("carica", Carica.NUOVA).forGetter(Riposta::carica),
				Codec.INT.optionalFieldOf("conta", 0).forGetter(Riposta::conta)).apply(i, Riposta::new));

		static Riposta di(ItemStack s) {
			return new Riposta(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath(), Carica.di(s), Carica.conta(s));
		}

		boolean arma() {
			return Catalogo.arma(cosa) != null;
		}

		ItemStack stack() {
			ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id(cosa)));
			if (arma()) {
				Carica.metti(s, carica);
			} else {
				s.set(Carica.CONTA, conta);
			}
			return s;
		}
	}

	/** One of them: whose, what is in it. */
	record Chiuso(String di, List<Riposta> dentro) {
		static final Codec<Chiuso> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("di").forGetter(Chiuso::di), Riposta.CODEC.listOf().optionalFieldOf("dentro", List.of()).forGetter(Chiuso::dentro)).apply(i, Chiuso::new));

		boolean ha(int number) {
			return dentro.stream().anyMatch(r -> r.arma() && r.carica.matricola() == number);
		}

		Chiuso con(Riposta one) {
			List<Riposta> out = new ArrayList<>(dentro);
			out.add(one);
			return new Chiuso(di, List.copyOf(out));
		}

		Chiuso senza(int at) {
			List<Riposta> out = new ArrayList<>(dentro);
			out.remove(at);
			return new Chiuso(di, List.copyOf(out));
		}
	}

	static final String ARMADIETTO = "armadietto_fucili", CASSAFORTE = "cassaforte_muro", BAULE = "baule";
	private static final double VICINO = 8;
	private static DelMondo<Map<String, Chiuso>> chiusi;

	private Custodia() {
	}

	// ------------------------------------------------------------------ the rules

	/** How many things and how many boxes go in one of them. */
	static int[] posti(String where) {
		return where.equals(ARMADIETTO) ? new int[] {3, 8} : where.equals(CASSAFORTE) ? new int[] {1, 4} : new int[] {3, 4};
	}

	/** Whether a thing goes in: there is room, a safe is only as deep as a pistol. Pure. */
	static boolean entra(String where, List<Riposta> in, Riposta what) {
		long same = in.stream().filter(r -> r.arma() == what.arma()).count();
		return same < posti(where)[what.arma() ? 0 : 1] && (!where.equals(CASSAFORTE) || !what.arma() || what.cosa.equals("pistola_tiro"));
	}

	/** What a night does to a thing that is there: nothing on somebody or under a key; else they say so, they say it louder, and from the third night on it may be gone. Pure. */
	static Notte notte(Dove where, int nights, long roll) {
		return where.bene() ? Notte.BENE : nights <= 1 ? Notte.AVVISO : nights == 2 ? Notte.RICHIAMO : Math.floorMod(roll, 2L) == 0 ? Notte.FURTO : Notte.RICHIAMO;
	}

	static boolean haBaule(VehicleType kind) {
		return kind == VehicleType.UTILITARIA || kind == VehicleType.FUORISTRADA;
	}

	// ------------------------------------------------------------------ the pieces and the boot

	static void register() {
		chiusi = new DelMondo<>("armi_chiusi", Codec.unboundedMap(Codec.STRING, Chiuso.CODEC), Map.of());
		Usi.on((p, level, pos, state) -> apre(p, pos, state), ARMADIETTO, CASSAFORTE);
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(player instanceof ServerPlayer p) || !pezzo(state)) {
				return true;
			}
			String key = chiave(pos, state);
			Chiuso c = chiusi.di(p.level().getServer()).get(key);
			if (c != null && !c.dentro.isEmpty()) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.custodia.pieno").withStyle(ChatFormatting.YELLOW));
				return false;
			}
			if (c != null) {
				salva(p.level().getServer(), key, null);
			}
			return true;
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !player.isSecondaryUseActive() || player.isSpectator() || !(entity instanceof VehicleEntity v) || !haBaule(v.kind())) {
				return InteractionResult.PASS;
			}
			ItemStack held = player.getMainHandItem();
			if (!roba(held) && !held.isEmpty()) {
				return InteractionResult.PASS;
			}
			if (!(player instanceof ServerPlayer p)) {
				return roba(held) ? InteractionResult.SUCCESS : InteractionResult.PASS; // only the server knows what is in the boot
			}
			return baule(p, v, held) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
		});
		Pagine.register("custodia", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chiuso c = mio(p, about);
				return c == null ? null : PaginaCustodia.dentro(quale(p, about), c.dentro, porta(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Chiuso c = mio(p, about);
				String where = quale(p, about);
				if (c == null) {
					return;
				}
				if (action.startsWith("prendi/")) {
					int at = Integer.parseInt(action.substring(7));
					if (at >= 0 && at < c.dentro.size()) {
						salva(p.level().getServer(), about, c.senza(at));
						InMano.rende(p, c.dentro.get(at).stack());
						suona(p, ArmiSuoni.SCATTI);
					}
				} else if (action.equals("riponi")) {
					for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
						ItemStack s = p.getInventory().getItem(k);
						if (roba(s) && pronta(s) && entra(where, c.dentro, Riposta.di(s))) {
							c = c.con(Riposta.di(s));
							p.getInventory().setItem(k, ItemStack.EMPTY);
						}
					}
					salva(p.level().getServer(), about, c);
					suona(p, ArmiSuoni.SCATTI);
				}
			}
		});
	}

	private static boolean pezzo(BlockState s) {
		String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		return id.equals(ARMADIETTO) || id.equals(CASSAFORTE);
	}

	/** Where a piece has its foot, whichever part of it one touches. */
	private static String chiave(BlockPos pos, BlockState state) {
		BlockPos foot = state.getBlock() instanceof MultiArredoBlock m ? m.origin(pos, state) : pos;
		return String.valueOf(foot.asLong());
	}

	private static void salva(MinecraftServer server, String key, Chiuso c) {
		Map<String, Chiuso> all = new HashMap<>(chiusi.di(server));
		if (c == null || c.dentro.isEmpty()) {
			all.remove(key);
		} else {
			all.put(key, c);
		}
		chiusi.salva(server, Map.copyOf(all));
	}

	/** What goes under a key: the things of the catalogue, their boxes, the magazines. */
	static boolean roba(ItemStack s) {
		return s.getItem() instanceof ArmaItem || s.getItem() instanceof ScatolaItem || s.getItem() instanceof CaricatoreItem;
	}

	/** In its case, that is unloaded; and not one that is lent for an hour. */
	private static boolean pronta(ItemStack s) {
		return !(s.getItem() instanceof ArmaItem) || Carica.di(s).custodia() && Carica.di(s).matricola() > Linea.DELLA_SEZIONE;
	}

	/** How many things one has with them that would go in. */
	private static int porta(ServerPlayer p) {
		int n = 0;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			n += roba(p.getInventory().getItem(k)) ? 1 : 0;
		}
		return n;
	}

	/** The piece a page is about, when it is there, theirs and near; for the boot the vehicle would be its number. */
	private static String quale(ServerPlayer p, String about) {
		BlockState s = p.level().getBlockState(BlockPos.of(Long.parseLong(about)));
		return pezzo(s) ? BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath() : "";
	}

	private static Chiuso mio(ServerPlayer p, String about) {
		if (about.isEmpty() || !p.blockPosition().closerThan(BlockPos.of(Long.parseLong(about)), VICINO) || quale(p, about).isEmpty()) {
			return null;
		}
		Chiuso c = chiusi.di(p.level().getServer()).get(about);
		return c == null ? new Chiuso(p.getStringUUID(), List.of()) : c.di.equals(p.getStringUUID()) ? c : null;
	}

	private static void suona(ServerPlayer p, SoundEvent what) {
		p.level().playSound(null, p.blockPosition(), what, SoundSource.PLAYERS, 0.6f, 1);
	}

	private static boolean apre(ServerPlayer p, BlockPos pos, BlockState state) {
		if (!Parte.MODULO.acceso()) {
			return false;
		}
		if (!Luoghi.aCasa(p) && !p.isCreative()) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.custodia.a_casa").withStyle(ChatFormatting.GRAY));
			return true;
		}
		String key = chiave(pos, state);
		Chiuso c = mio(p, key);
		if (c == null) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.custodia.chiave").withStyle(ChatFormatting.GRAY));
			return true;
		}
		ItemStack held = p.getMainHandItem();
		if (roba(held)) {
			ripone(p, key, quale(p, key), c, held, SoundEvents.IRON_DOOR_CLOSE);
			return true;
		}
		suona(p, SoundEvents.IRON_DOOR_OPEN);
		Pagine.mostra(p, "custodia:" + key);
		return true;
	}

	/** What is in the hand goes in, or it is said why not. */
	private static boolean ripone(ServerPlayer p, String key, String where, Chiuso c, ItemStack held, SoundEvent lid) {
		if (!pronta(held)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.custodia.prima").withStyle(ChatFormatting.YELLOW));
			return false;
		}
		Riposta what = Riposta.di(held);
		if (!entra(where, c.dentro, what)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.custodia." + (where.equals(CASSAFORTE) && what.arma() && !what.cosa.equals("pistola_tiro") ? "corta" : "posto")).withStyle(ChatFormatting.YELLOW));
			return false;
		}
		salva(p.level().getServer(), key, c.con(what));
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		suona(p, lid);
		p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.custodia.dentro." + (where.equals(BAULE) ? "baule" : "chiave")).withStyle(ChatFormatting.GREEN));
		return true;
	}

	private static boolean baule(ServerPlayer p, VehicleEntity v, ItemStack held) {
		if (!Parte.MODULO.acceso() || !p.getUUID().equals(v.owner())) {
			return false;
		}
		String key = v.getStringUUID();
		Chiuso c = chiusi.di(p.level().getServer()).getOrDefault(key, new Chiuso(p.getStringUUID(), List.of()));
		if (!held.isEmpty()) {
			ripone(p, key, BAULE, c, held, SoundEvents.BARREL_CLOSE);
			return true;
		}
		if (c.dentro.isEmpty()) {
			return false;
		}
		int last = c.dentro.size() - 1;
		salva(p.level().getServer(), key, c.senza(last));
		p.setItemInHand(InteractionHand.MAIN_HAND, c.dentro.get(last).stack());
		suona(p, SoundEvents.BARREL_OPEN);
		return true;
	}

	/** What is in the boot of a car. */
	static List<Riposta> bauleDi(MinecraftServer server, UUID car) {
		Chiuso c = chiusi.di(server).get(car.toString());
		return c == null ? List.of() : c.dentro;
	}

	// ------------------------------------------------------------------ where things are

	static Dove dove(ServerPlayer p, int number) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.getItem() instanceof ArmaItem && Carica.di(s).matricola() == number) {
				return Dove.ADDOSSO;
			}
		}
		for (Map.Entry<String, Chiuso> e : chiusi.di(p.level().getServer()).entrySet()) {
			if (e.getValue().ha(number)) {
				return e.getKey().contains("-") && e.getKey().length() == 36 ? Dove.BAULE : Dove.ARMADIETTO;
			}
		}
		return Dove.FUORI;
	}

	/** Takes a thing away from wherever it is: somebody's pockets, a cabinet, a boot. */
	static void togli(ServerPlayer p, int number) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.getItem() instanceof ArmaItem && Carica.di(s).matricola() == number) {
				p.getInventory().setItem(k, ItemStack.EMPTY);
			}
		}
		MinecraftServer server = p.level().getServer();
		for (Map.Entry<String, Chiuso> e : Map.copyOf(chiusi.di(server)).entrySet()) {
			for (int k = e.getValue().dentro.size() - 1; k >= 0; k--) {
				Riposta r = e.getValue().dentro.get(k);
				if (r.arma() && r.carica.matricola() == number) {
					salva(server, e.getKey(), e.getValue().senza(k));
				}
			}
		}
	}

	/** Whether there are children in the family of who plays. */
	private static Resident casa(ServerPlayer p, boolean minor) {
		for (UUID id : FactionsFeature.profile(p).family()) {
			Resident r = ResidentsFeature.resident(id);
			if (r != null && r.alive && r.identity().age() < 18 == minor) {
				return r;
			}
		}
		return null;
	}

	/** Every five seconds, for each player: in the morning, what was left about during the night; at any hour, what has been stolen and is back in somebody's pockets, and what has been found again. */
	static void tick(ServerPlayer p, long day, double hour) {
		Fascicolo f = Carte.fascicolo(p);
		for (Fascicolo.Rubata r : f.rubate()) {
			if (dove(p, r.matricola()) != Dove.FUORI) { // it was only lying somewhere: it goes back to its place in the story
				togli(p, r.matricola());
			}
			if (day >= r.ritrovata() && hour >= 9) {
				Carte.salva(p, Carte.fascicolo(p).deposita(r.matricola(), r.arma(), day, "ritrovata", true));
				PhoneService.notify(p, Component.translatable("trapani_mafia.armi.carabinieri"), "caserma", Component.translatable("trapani_mafia.armi.custodia.ritrovata", Component.translatable("item.trapani_mafia." + r.arma()), Carica.scritta(r.matricola())));
			}
		}
		if (hour < 7 || f.guardato() == day) {
			return;
		}
		Carte.salva(p, Carte.fascicolo(p).guardato(day));
		if (f.guardato() == 0) {
			return;
		}
		for (Documenti.Detenuta own : Carte.di(p).armi()) {
			Dove where = dove(p, own.matricola());
			Fascicolo now = Carte.fascicolo(p).notte(own.matricola(), !where.bene());
			Carte.salva(p, now);
			int nights = now.notti().getOrDefault(own.matricola(), 0);
			Notte how = notte(where, nights, CityHash.mix(own.matricola() * 31L + day));
			if (how == Notte.BENE) {
				continue;
			}
			Component name = Component.translatable("item.trapani_mafia." + own.arma());
			if (how == Notte.FURTO) {
				togli(p, own.matricola());
				Carte.salva(p, Carte.di(p).lascia(own.matricola()));
				Carte.salva(p, Carte.fascicolo(p).rubata(own.matricola(), own.arma(), day));
				Provvedimenti.denuncia(p, CrimeKind.OMESSA_CUSTODIA, 1, 15_000, day);
				PhoneService.notify(p, Component.translatable("trapani_mafia.armi.carabinieri"), "caserma", Component.translatable("trapani_mafia.armi.custodia.furto." + (where == Dove.BAULE ? "baule" : "casa"), name));
				continue;
			}
			Resident child = casa(p, true), other = casa(p, false);
			Component from = other != null ? Component.literal(other.displayName()) : Component.translatable("trapani_mafia.armi.custodia.vicina");
			String key = "trapani_mafia.armi.custodia." + (how == Notte.AVVISO ? "avviso." : "richiamo.") + (where == Dove.BAULE ? "baule" : child != null ? "minori" : "casa");
			PhoneService.notify(p, from, other != null ? "famiglia" : "vicini", Component.translatable(key, name, child == null ? "" : child.identity().firstName()));
		}
	}
}
