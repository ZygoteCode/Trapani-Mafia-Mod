package it.trapanimafia.provincia.orto;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.attrezzi.Attrezzi;
import it.trapanimafia.provincia.attrezzi.Attrezzo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The garden plots of the towns (phase 25 [IT-1 to IT-8]): the Comune lets them for little; one sows, waters, weeds, picks, and throws the peel in the compost. Two of the four are of pensioners, who come in
 * the morning, look over the fence and know everything. Server thread.
 */
public final class Orti implements DialogueOptions.Provider {
	private static final String K = PaginaOrto.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("orti", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	/** The plots that are let, by "town/plot", as they are now. */
	private static final Map<String, Orto> ORTI = new HashMap<>();
	/** Of which ripe vegetables each has already been told, "plot/vegetable/day". */
	private static final Set<String> DETTI = new HashSet<>();
	/** The plots of the pensioners come first; how much water one can takes from the tank and how many beds it does. */
	private static final int PENSIONATI = 2, SECCHIO = 5, INNAFFIATE = 6;
	private static final double MATTINA = 8, MEZZOGIORNO = 11.5;
	public static final Item ANNAFFIATOIO = TrapaniItems.register("annaffiatoio", Item::new, new Item.Properties().durability(INNAFFIATE + 1));

	private Orti() {
	}

	public static void register() {
		DialogueOptions.register(new Orti());
		SetUps.register(Orti::intorno);
		Programme.register(Orti::duty);
		Paesani.register(Orti::duty);
		Usi.on(Orti::aiuola, "orto_*");
		Usi.on(Orti::cartello, "cartello_orto");
		Usi.on(Orti::cisterna, "cisterna_orto");
		Usi.on(Orti::compostiera, "compostiera");
		Dispensa.register();
		OrtiCasa.register();
		Attrezzi.diChi("orto", (p, key) -> {
			Orto o = ORTI.get(key);
			return o != null && o.capanno && mio(o, p);
		});
		Usi.on(Orti::capanno, "capanno_orto");
		it.trapanimafia.provincia.podere.Campagna.voci(p -> {
			List<it.trapanimafia.provincia.podere.Campagna.Voce> out = new java.util.ArrayList<>();
			ORTI.forEach((k, o) -> {
				if (mio(o, p)) {
					out.add(new it.trapanimafia.provincia.podere.Campagna.Voce(Component.translatable(K + "campagna.lotto", Comuni.of(o.comune).nome()), "orto:" + k));
				}
			});
			if (OrtiCasa.di(p) != null) {
				out.add(new it.trapanimafia.provincia.podere.Campagna.Voce(Component.translatable(K + "casa.titolo"), "orto_casa:"));
			}
			return out;
		});
		Pagine.register("orto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				String[] w = about.split("/");
				if (w.length != 2 || !Comuni.IDS.contains(w[0])) {
					return null;
				}
				Orto o = ORTI.get(about);
				return PaginaOrto.di(o, o != null && mio(o, p), ORTI.values().stream().anyMatch(q -> mio(q, p)), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Orti.tasto(p, about, action.split(":"));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ORTI.clear();
			DATI.di(server).forEach((k, v) -> ORTI.put(k, GSON.fromJson(v, Orto.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ORTI.clear();
			DETTI.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 167 && !ORTI.isEmpty()) {
				vive(server);
			}
		});
	}

	/** The plot of a name, or null when nobody has it. */
	static Orto di(String key) {
		return key == null ? null : ORTI.get(key);
	}

	/** The plot a player has, or null. */
	static Orto del(ServerPlayer p) {
		return ORTI.values().stream().filter(o -> mio(o, p)).findFirst().orElse(null);
	}

	static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	static boolean mio(Orto o, ServerPlayer p) {
		return o.chi.equals(p.getUUID().toString());
	}

	static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		ORTI.forEach((k, o) -> all.put(k, GSON.toJson(o)));
		DATI.salva(server, Map.copyOf(all));
	}

	/** How much water there is in the pipes of a town. */
	static double pressione(String town) {
		return ProvinciaServer.seen == null ? 60 : ProvinciaServer.seen.acqua.pressione.getOrDefault(town, 60.0);
	}

	/** Brings the plots to today; who has not paid gives it back; who has something ripe is told. */
	private static void vive(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		boolean changed = false;
		for (Map.Entry<String, Orto> e : new HashMap<>(ORTI).entrySet()) {
			Orto o = e.getValue();
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(o.chi));
			if (o.giorno < day) {
				o.fino(day, pressione(o.comune));
				changed = true;
			}
			if (day >= o.fino) {
				ORTI.remove(e.getKey());
				changed = true;
				if (p != null) {
					PhoneService.notify(p, Component.translatable(K + "mittente"), "orti", Component.translatable(K + "sms.scaduto"));
				}
				continue;
			}
			for (Orto.Cella c : o.celle) {
				if (p != null && c.stadio() == 4 && DETTI.add(e.getKey() + "/" + c.che + "/" + (day - c.matura))) {
					PhoneService.notify(p, Component.translatable(K + "mittente"), "orti", Component.translatable(K + "sms.maturi", PaginaOrto.nome(c.che)));
					break;
				}
			}
		}
		if (changed) {
			salva(server);
		}
	}

	// ------------------------------------------------------------------ what stands there

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		Comuni.Profilo c = Comuni.at(x0 + side / 2.0, z0 + side / 2.0);
		List<int[]> plots = c == null ? List.of() : Lotti.di(c);
		List<SetUps.SetUp> out = new java.util.ArrayList<>();
		for (int k = 0; k < plots.size(); k++) {
			int[] at = plots.get(k);
			if (at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
				Orto o = ORTI.get(c.id() + "/" + k);
				if (o != null) {
					o.fino(day, pressione(c.id()));
				}
				out.add(Lotti.lotto(c.id(), k, at, celle(c.id(), k, o, day), o == null ? "" : o.pezzoTavola(), o != null, o != null && o.capanno));
			}
		}
		return out;
	}

	/** The beds of a plot as they are: of who has it, of the pensioner, or left to the weeds. */
	static List<Orto.Cella> celle(String town, int plot, Orto o, long day) {
		if (o != null) {
			return o.celle;
		}
		if (plot < PENSIONATI) {
			return Orto.vicino(town, plot, day);
		}
		return Orto.incolto(town, plot);
	}

	/** Which plot a block is of: "town/plot", or null; {@code first} gets where its sign is. */
	static String dove(BlockPos pos, BlockPos[] first) {
		Comuni.Profilo c = Comuni.at(pos.getX(), pos.getZ());
		List<int[]> plots = c == null ? null : Lotti.di(c);
		for (int k = 0; plots != null && k < plots.size(); k++) { // a sign is of its own plot, also when the one beside reaches as far [NC3-321]
			BlockPos sign = SetUps.posto(Lotti.nome(c.id(), k));
			if (sign != null && pos.getX() == sign.getX() && pos.getZ() == sign.getZ()) {
				first[0] = sign;
				return c.id() + "/" + k;
			}
		}
		for (int k = 0; plots != null && k < plots.size(); k++) {
			BlockPos sign = SetUps.posto(Lotti.nome(c.id(), k));
			if (sign != null && pos.getX() >= sign.getX() - 1 && pos.getX() <= sign.getX() + Lotti.LARGO + 1 && pos.getZ() >= sign.getZ() - 1 && pos.getZ() <= sign.getZ() + Lotti.LUNGO) {
				first[0] = sign;
				return c.id() + "/" + k;
			}
		}
		return null;
	}

	/** A bed has changed: the piece that stands there changes with it. */
	private static void cambia(ServerLevel city, BlockPos pos, Orto.Cella c) {
		var block = BuiltInRegistries.BLOCK.getValue(TrapaniIds.id(Orto.pezzo(c)));
		SetUps.cambia(city, pos, SetUps.come(block, city.getBlockState(pos)));
	}

	/** The beds of somebody as they stand in the world: in a plot of the Comune, or in the planters of a courtyard. */
	interface Letti {
		/** The piece of a bed changes with it. */
		void cambia(int k);

		/** The sheet where one chooses what to sow. */
		void semi();
	}

	// ------------------------------------------------------------------ what one does

	public static boolean aiuola(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		BlockPos[] sign = new BlockPos[1];
		String key = dove(pos, sign);
		int k = key == null ? -1 : Lotti.quale(sign[0], pos);
		if (k < 0) {
			return false;
		}
		Orto o = ORTI.get(key);
		if (o == null) {
			p.sendOverlayMessage(Component.translatable(K + (Integer.parseInt(key.substring(key.indexOf('/') + 1)) < PENSIONATI ? "msg.pensionato" : "msg.libero")));
			return true;
		}
		MinecraftServer server = city.getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		o.fino(day, pressione(o.comune));
		lavora(p, city, pos, o, k, mio(o, p), day, new Letti() {
			@Override
			public void cambia(int bed) {
				int[] at = Lotti.cella(bed);
				Orti.cambia(city, sign[0].offset(at[0], 0, at[1]), o.celle.get(bed));
			}

			@Override
			public void semi() {
				Pagine.mostra(p, "orto:" + key);
			}
		});
		salva(server);
		return true;
	}

	/** One gesture on a bed, wherever it is: with the can, with a tool, or with the hands. */
	static void lavora(ServerPlayer p, ServerLevel city, BlockPos pos, Orto o, int k, boolean mine, long day, Letti beds) {
		Orto.Cella c = o.celle.get(k);
		ItemStack hand = p.getMainHandItem();
		Attrezzo tool = Attrezzi.di(hand);
		if (hand.is(ANNAFFIATOIO)) {
			innaffia(p, city, pos, o, k, hand);
		} else if (mine && tool != null && tool.tipo() != Attrezzo.CESTO && tool.tipo() != Attrezzo.CARRIOLA) {
			attrezzo(p, city, pos, o, k, hand, tool, beds);
		} else if (c.erbacce || c.insetti) { // anybody may lend a hand with these
			String done = o.cura(k);
			city.playSound(null, pos, SoundEvents.CROP_BREAK.value(), SoundSource.PLAYERS, 0.8f, 0.9f);
			p.sendOverlayMessage(Component.translatable(K + "msg." + done));
			if (o.celle.get(k).libera()) {
				beds.cambia(k);
			}
		} else if (!mine) {
			p.sendOverlayMessage(Component.translatable(K + "msg.di", o.nome));
		} else if (c.stadio() == 4) {
			raccoglie(p, city, pos, o, k, beds);
		} else if (c.libera()) {
			semina(p, city, pos, o, k, day, beds);
		} else {
			Ortaggio what = Ortaggio.di(c.che);
			p.sendOverlayMessage(Component.translatable(K + "msg.stato", PaginaOrto.nome(c.che), PaginaOrto.giorni(Math.max(1, (int) Math.ceil(what.giorni() - c.fatto))), Component.translatable(K + (c.acqua < what.acqua() ? "msg.asciutta" : "msg.bagnata")), c.salute));
		}
	}

	/** What is ripe comes off: a bed at a time by hand; with a basket the one beside it as well, with the wheelbarrow the whole row. */
	private static void raccoglie(ServerPlayer p, ServerLevel city, BlockPos pos, Orto o, int k, Letti beds) {
		ItemStack barrow = Attrezzi.ha(p, Attrezzo.CARRIOLA), basket = barrow.isEmpty() ? Attrezzi.ha(p, Attrezzo.CESTO) : barrow;
		List<Integer> all = o.insieme(k, !barrow.isEmpty() ? Orto.FILA : !basket.isEmpty() ? 2 : 1);
		String what = o.celle.get(k).che;
		int many = 0, stars = 3;
		for (int one : all) {
			Orto.Cella picked = o.raccoglie(one);
			many += picked.resa();
			stars = Math.min(stars, picked.qualita());
			beds.cambia(one);
		}
		if (all.size() > 1) {
			Attrezzi.usa(p, basket);
		}
		p.sendOverlayMessage(Component.translatable(K + "msg.raccolto", PaginaOrto.nome(what), many, "★".repeat(stars)));
		it.trapanimafia.provincia.vendita.Quaderni.produce(p, Ortaggio.di(what).oggetto(), many);
		for (int left = many; left > 0; left -= 16) {
			p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(Ortaggio.di(what).oggetto())), Math.min(16, left)), Prediction.SERVER_ONLY);
		}
		city.playSound(null, pos, SoundEvents.CROP_BREAK.value(), SoundSource.PLAYERS, 1, 1.1f);
	}

	/** The hoe, the spade, the rake: a good one reaches farther, and lasts longer. */
	private static void attrezzo(ServerPlayer p, ServerLevel city, BlockPos pos, Orto o, int k, ItemStack hand, Attrezzo tool, Letti beds) {
		if (tool.rotto(hand.getDamageValue())) {
			Attrezzi.usa(p, hand); // it says so
			return;
		}
		String done = null;
		Object many = 0;
		switch (tool.tipo()) {
			case ZAPPA -> {
				List<Integer> clean = o.zappa(k, tool.buono ? Orto.FILA : 2);
				clean.stream().filter(b -> o.celle.get(b).libera()).forEach(beds::cambia);
				done = clean.isEmpty() ? null : "zappato";
				many = clean.size();
			}
			case VANGA -> {
				int turned = o.vanga(k, tool.buono ? 2 : 1);
				done = turned == 0 ? null : "vangato";
				many = turned;
			}
			case RASTRELLO -> {
				int days = tool.buono ? 12 : 8;
				done = o.rastrella(k, days) ? "rastrellato" : null;
				many = PaginaOrto.giorni(days);
			}
			default -> {
			}
		}
		if (done == null) {
			p.sendOverlayMessage(Component.translatable(K + "msg.niente." + tool.tipo().key()));
			return;
		}
		Attrezzi.usa(p, hand);
		city.playSound(null, pos, tool.tipo() == Attrezzo.VANGA ? SoundEvents.SHOVEL_FLATTEN : SoundEvents.HOE_TILL, SoundSource.PLAYERS, 0.9f, 1);
		p.sendOverlayMessage(Component.translatable(K + "msg." + done, many));
	}

	private static void semina(ServerPlayer p, ServerLevel city, BlockPos pos, Orto o, int k, long day, Letti beds) {
		Ortaggio what = Ortaggio.di(o.scelta);
		int month = Tempo.mese(day);
		if (what == null || !what.semina().contains(month)) {
			beds.semi();
			return;
		}
		if (!EconomyService.pay(p, what.seme(), "trapani_mafia.ledger.semi", "")) {
			return;
		}
		o.semina(k, what, month);
		city.playSound(null, pos, SoundEvents.CROP_PLANTED.value(), SoundSource.PLAYERS, 1, 1);
		p.sendOverlayMessage(Component.translatable(K + "msg.seminato", PaginaOrto.nome(what.id()), PaginaOrto.giorni(what.giorni())));
		beds.cambia(k);
	}

	private static void innaffia(ServerPlayer p, ServerLevel city, BlockPos pos, Orto o, int k, ItemStack can) {
		int left = INNAFFIATE - can.getDamageValue();
		if (left <= 0) {
			p.sendOverlayMessage(Component.translatable(K + "msg.vuoto"));
		} else if (o.innaffia(k)) {
			can.setDamageValue(can.getDamageValue() + 1);
			city.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.5f, 1.5f);
			city.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.02);
			p.sendOverlayMessage(Component.translatable(K + "msg.innaffiato", left - 1));
		} else {
			p.sendOverlayMessage(Component.translatable(K + "msg.basta_acqua"));
		}
	}

	/** The tap of the tank: it fills the can; without one, there is one hanging there for who has the plot. */
	public static boolean cisterna(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		String key = dove(pos, new BlockPos[1]);
		Orto o = key == null ? OrtiCasa.con(p, pos, c -> c.cisterna) : ORTI.get(key);
		if (o == null || !mio(o, p)) {
			p.sendOverlayMessage(Component.translatable(K + "msg.non_tua"));
			return true;
		}
		ItemStack can = p.getMainHandItem();
		if (!can.is(ANNAFFIATOIO)) {
			if (!p.getInventory().contains(s -> s.is(ANNAFFIATOIO))) {
				can = new ItemStack(ANNAFFIATOIO);
				can.setDamageValue(INNAFFIATE);
				p.getInventory().placeItemBackInInventory(can, Prediction.SERVER_ONLY);
				p.sendOverlayMessage(Component.translatable(K + "msg.annaffiatoio"));
			} else {
				p.sendOverlayMessage(Component.translatable(K + "msg.in_mano"));
			}
			return true;
		}
		int fill = Math.min(can.getDamageValue(), o.cisterna / SECCHIO);
		if (fill <= 0) {
			p.sendOverlayMessage(Component.translatable(K + (can.getDamageValue() == 0 ? "msg.pieno" : "msg.cisterna_vuota")));
			return true;
		}
		o.cisterna -= fill * SECCHIO;
		can.setDamageValue(can.getDamageValue() - fill);
		city.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.8f, 1);
		p.sendOverlayMessage(Component.translatable(K + "msg.riempito", o.cisterna * 100 / Orto.CISTERNA));
		salva(city.getServer());
		OrtiCasa.salva(city.getServer());
		return true;
	}

	/** The box of the compost takes what comes from the ground: peel, stale bread, leaves. */
	public static boolean compostiera(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		String key = dove(pos, new BlockPos[1]);
		Orto o = key == null ? OrtiCasa.con(p, pos, c -> c.compostiera) : ORTI.get(key);
		ItemStack hand = p.getMainHandItem();
		if (o == null || !hand.has(DataComponents.FOOD) && !BuiltInRegistries.ITEM.getKey(hand.getItem()).getPath().contains("leaves")) {
			p.sendOverlayMessage(Component.translatable(K + "msg.composto_cosa"));
			return true;
		}
		int much = Math.min(4, hand.getCount());
		if (!o.butta(much, CityCalendar.day(city.getServer().overworld().getOverworldClockTime()))) {
			p.sendOverlayMessage(Component.translatable(K + "msg.composto_pieno"));
			return true;
		}
		hand.shrink(much);
		city.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1, 1);
		p.sendOverlayMessage(Component.translatable(K + "msg.composto", o.scarti, Orto.COMPOSTO));
		salva(city.getServer());
		OrtiCasa.salva(city.getServer());
		return true;
	}

	/** The shed of a plot, or the one of a courtyard: its door opens for whom it is of. */
	public static boolean capanno(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		String key = dove(pos, new BlockPos[1]);
		if (!Attrezzi.apre(p, key == null ? "casa/" + p.getUUID() : "orto/" + key)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.attrezzi.msg.chiuso"));
		}
		return true;
	}

	public static boolean cartello(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		String key = dove(pos, new BlockPos[1]);
		if (key == null) {
			return false;
		}
		if (!ORTI.containsKey(key) && Integer.parseInt(key.substring(key.indexOf('/') + 1)) < PENSIONATI) {
			p.sendOverlayMessage(Component.translatable(K + "msg.pensionato"));
			return true;
		}
		Pagine.mostra(p, "orto:" + key);
		return true;
	}

	private static void tasto(ServerPlayer p, String key, String[] w) {
		String[] at = key.split("/");
		if (at.length != 2 || !Comuni.IDS.contains(at[0]) || !at[1].matches("[0-9]")) {
			return;
		}
		int plot = Integer.parseInt(at[1]);
		long day = giorno(p);
		Orto o = ORTI.get(key);
		MinecraftServer server = p.level().getServer();
		if (o == null) {
			if (w[0].equals("affitta") && plot >= PENSIONATI && plot < Lotti.QUANTI && ORTI.values().stream().noneMatch(q -> mio(q, p)) && EconomyService.pay(p, Orto.CANONE, "trapani_mafia.ledger.orto", Comuni.of(at[0]).nome())) {
				ORTI.put(key, Orto.nuovo(p.getUUID().toString(), p.getGameProfile().name(), at[0], plot, day));
				p.sendSystemMessage(Component.translatable(K + "msg.affittato").withStyle(ChatFormatting.GREEN));
				ridisegna(p.level(), key);
				salva(server);
			}
			return;
		}
		if (!mio(o, p)) {
			return;
		}
		switch (w[0]) {
			case "semi" -> {
				Ortaggio what = w.length > 1 ? Ortaggio.di(w[1]) : null;
				if (what != null && what.semina().contains(Tempo.mese(day))) {
					o.scelta = what.id();
					p.sendOverlayMessage(Component.translatable(K + "msg.semi", PaginaOrto.nome(what.id())));
				}
			}
			case "terriccio" -> {
				int n = 0;
				for (int k = 0; k < o.celle.size(); k++) {
					n += o.concima(k) ? 1 : 0;
				}
				p.sendOverlayMessage(Component.translatable(K + "msg.terriccio", n));
			}
			case "dispensa" -> {
				Pagine.apri(p, "dispensa:" + key);
				return;
			}
			case "capanno" -> {
				if (!o.capanno && EconomyService.pay(p, Tabella.cents("orto_casa.capanno_orto"), "trapani_mafia.ledger.attrezzi", Comuni.of(at[0]).nome())) {
					o.capanno = true;
					SetUps.again();
				}
			}
			case "rinnova" -> {
				if (o.fino - day <= 7 && EconomyService.pay(p, Orto.CANONE, "trapani_mafia.ledger.orto", Comuni.of(at[0]).nome())) {
					o.fino += Orto.AFFITTO;
				}
			}
			default -> {
				return;
			}
		}
		salva(server);
	}

	/** All the beds of a plot again: it has a new gardener. */
	private static void ridisegna(ServerLevel city, String key) {
		BlockPos sign = SetUps.posto(SetUps.FAR + "orto/" + key);
		Orto o = ORTI.get(key);
		for (int k = 0; sign != null && o != null && k < o.celle.size(); k++) {
			int[] c = Lotti.cella(k);
			cambia(city, sign.offset(c[0], 0, c[1]), o.celle.get(k));
		}
	}

	// ------------------------------------------------------------------ the pensioners

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < MATTINA || hour >= MEZZOGIORNO || r.identity().age() < 66 || r.profession().schedule() != Profession.Schedule.RETIRED || Tempo.di(day).pioggia() >= 10) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() * 3 + 25);
		if (Math.floorMod(h, 100L) >= 12) {
			return null;
		}
		Comuni.Profilo c = Comuni.at(r.home().doorX(), r.home().doorZ());
		List<int[]> plots = c == null ? null : Lotti.di(c);
		if (plots == null || plots.isEmpty()) {
			return null;
		}
		int[] at = plots.get((int) Math.floorMod(h >>> 8, (long) Math.min(PENSIONATI, plots.size())));
		if (Math.hypot(r.home().doorX() - at[0], r.home().doorZ() - at[1]) > 1_300) {
			return null;
		}
		// along the rows, a little here and a little there
		int row = (int) Math.floorMod((h >>> 16) + (long) (hour * 2), 3L), along = (int) Math.floorMod((h >>> 20) + (long) (hour * 3), 5L);
		return new Programme.Duty(Activity.PASSEGGIATA, at[0] + 1 + along, at[1] + 2 + row * 2);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.identity().age() >= 66 && (del(p) != null || OrtiCasa.di(p) != null)) {
			out.add(new DialogueOptions.Option("orto_consiglio", Component.translatable(K + "opzione.consiglio"), 27));
		}
		if (Primizie.puo(p, r)) {
			out.add(new DialogueOptions.Option("orto_primizie", Component.translatable(K + "opzione.primizie"), 28));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("orto_primizie")) {
			return Primizie.scambia(p, npc, r);
		}
		return id.equals("orto_consiglio") ? DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "orto_consiglio", null).orElse(null)) : null;
	}
}
