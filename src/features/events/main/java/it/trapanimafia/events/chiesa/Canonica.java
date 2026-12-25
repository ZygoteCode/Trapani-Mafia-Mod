package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.ChurchBells;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.guide.Messe;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.guide.Orari;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What one has to do with the priest and with the parish besides the larder (phase 23 [CC-3, CC-4, CC-6, CC-12, CC-13, CC-48]): to be the sexton for a day, to have a mass said for one's own dead, to talk
 * with somebody when things are hard, the sheet of the parish on the phone on Sunday morning. Nothing one says changes anything in the game: neither with justice nor with the organisations. Server thread.
 */
public final class Canonica implements DialogueOptions.Provider {
	private static final String K = PaginaParrocchia.K;
	private static final DelMondo<Map<String, Sacrestia>> TURNI = new DelMondo<>("sacrestia", Codec.unboundedMap(Codec.STRING, Sacrestia.CODEC), Map.of());
	/** The masses for the dead of a player: when, at which church ("day/hour/church"). The parish each player goes to, and the Sunday of the last sheet. */
	private static final DelMondo<Map<String, String>> SUFFRAGI = new DelMondo<>("messe_suffragio", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final DelMondo<Map<String, String>> FEDELI = new DelMondo<>("parrocchiani", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final DelMondo<Map<String, Long>> FESTE = new DelMondo<>("feste_rione", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	/** What one leaves for a mass: an offering, not a price. */
	private static final long OFFERTA = 1_000;

	private Canonica() {
	}

	public static void register() {
		DialogueOptions.register(new Canonica());
		Segreteria.register();
		CentroAscolto.register();
		Discreto.register();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			CentroAscolto.dimentica();
			Discreto.dimentica();
		});
		SetUps.register(Banco::foglie);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> Rione.offerti(FESTE.di(s)));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 43) {
				long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
				double hour = CityCalendar.hour(clock);
				Discreto.oggi = day;
				for (ServerPlayer p : server.getPlayerList().getPlayers()) {
					avvisi(server, p, day, hour);
					Segreteria.avvisi(server, p, day, hour);
					CentroAscolto.avvisi(server, p, day, hour);
				}
			}
		});
	}

	private static boolean offri(ServerPlayer p, Chiesa c, long cents) {
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime()), on = Rione.prossima(c, day);
		if (on < 0 || on == day || !EconomyService.pay(p, cents, "trapani_mafia.ledger.festa_rione", c.nome())) {
			return false;
		}
		Map<String, Long> all = new HashMap<>(FESTE.di(server));
		all.keySet().removeIf(k -> Long.parseLong(k.substring(k.indexOf('/') + 1)) < day);
		all.merge(Rione.chiave(c, on), cents, Long::sum);
		FESTE.salva(server, Map.copyOf(all));
		Rione.offerti(all);
		Solidale.con(server, c.ref(), Rete.Filo.FESTA, 3, day);
		p.sendOverlayMessage(Component.translatable(K + "msg.festa", Money.format(cents)).withStyle(ChatFormatting.YELLOW));
		return true;
	}

	private static <T> void salva(DelMondo<Map<String, T>> where, MinecraftServer server, String key, T value) {
		Map<String, T> all = new HashMap<>(where.di(server));
		if (value == null) {
			all.remove(key);
		} else {
			all.put(key, value);
		}
		where.salva(server, Map.copyOf(all));
	}

	private static String chi(ServerPlayer p) {
		return p.getUUID().toString();
	}

	// ------------------------------------------------------------------ the sexton

	/** What a player is doing as a sexton today, in any church; null for nothing. */
	static Sacrestia turno(ServerPlayer p, long day) {
		Sacrestia s = TURNI.di(p.level().getServer()).get(chi(p));
		return s == null || s.giorno() != day ? null : s;
	}

	/** Pays what is owed for a day that is over, and forgets it. */
	private static void chiudi(MinecraftServer server, ServerPlayer p, Sacrestia s) {
		salva(TURNI, server, chi(p), null);
		if (s.compenso() > 0) {
			EconomyService.earn(p, s.compenso(), false, "trapani_mafia.ledger.sacrestano", "");
			p.sendSystemMessage(Component.translatable(K + "msg.sacrestano", s.fatti().size(), Money.format(s.compenso())).withStyle(ChatFormatting.GREEN));
			Chiesa c = chiesa(s.parrocchia(), p);
			Resident priest = c == null ? null : Clero.parroco(c);
			if (priest != null) {
				priest.relation(p.getUUID()).changeTrust(s.fatti().size());
				priest.relation(p.getUUID()).changeAffinity(s.fatti().size());
				ResidentsFeature.markDirty();
			}
		}
	}

	private static Chiesa chiesa(long ref, ServerPlayer p) {
		return Parrocchie.vicine(p.getX(), p.getZ(), 200).stream().filter(c -> c.ref() == ref).findFirst().orElse(null);
	}

	/** A button of the board. @return whether it was one of these */
	static boolean tasto(ServerPlayer p, Chiesa c, String[] w, long day, double hour) {
		MinecraftServer server = p.level().getServer();
		ServerLevel city = p.level();
		if (w[0].equals("festa")) {
			return offri(p, c, 1_000);
		}
		if (w[0].equals("sacrestia")) {
			if (turno(p, day) == null && hour >= 6 && hour < 18) {
				salva(TURNI, server, chi(p), Sacrestia.nuova(c.ref(), day));
				p.sendSystemMessage(Component.translatable(K + "msg.sacrestia").withStyle(ChatFormatting.GREEN));
			}
			return true;
		}
		Sacrestia s = w[0].equals("compito") && w.length > 1 ? turno(p, day) : null;
		if (s == null || s.parrocchia() != c.ref()) {
			return false;
		}
		Sacrestia.Compito what;
		try {
			what = Sacrestia.Compito.valueOf(w[1].toUpperCase(java.util.Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return false;
		}
		if (!s.ora(what, hour) || what == Sacrestia.Compito.SPAZZARE) {
			return true;
		}
		BlockPos door = new BlockPos(c.sagrato()[0], CityTerrain.streetY(c.sagrato()[0], c.sagrato()[1]) + 1, c.sagrato()[1]);
		switch (what) {
			case FIORI -> {
				ItemStack flower = null;
				for (int i = 0; i < p.getInventory().getContainerSize() && flower == null; i++) {
					ItemStack q = p.getInventory().getItem(i);
					flower = !q.isEmpty() && fiore(q) ? q : null;
				}
				if (flower == null) {
					p.sendSystemMessage(Component.translatable(K + "msg.senza_fiori").withStyle(ChatFormatting.GRAY));
					return true;
				}
				flower.shrink(1);
				city.playSound(null, door, SoundEvents.CROP_PLANTED.value(), SoundSource.PLAYERS, 0.8f, 1);
			}
			case CAMPANE -> ChurchBells.suona(city, new BlockPos(c.x(), CityTerrain.groundY(c.x(), c.z()) + 18, c.z()), 10);
			case APRIRE -> city.playSound(null, door, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1, 0.6f);
			case CHIUDERE -> city.playSound(null, door, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 1, 0.6f);
			default -> {
			}
		}
		s = s.con(what);
		if (what == Sacrestia.Compito.CHIUDERE) {
			chiudi(server, p, s);
		} else {
			salva(TURNI, server, chi(p), s);
		}
		return true;
	}

	private static boolean fiore(ItemStack s) {
		return s.getItem() instanceof net.minecraft.world.item.BlockItem b && b.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.FLOWERS) || BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().contains("fiori");
	}

	/** A heap of leaves in the churchyard, swept away: it counts for who is the sexton, and it is clean for everybody. */
	public static boolean spazza(ServerPlayer p, ServerLevel city, BlockPos pos) {
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		city.removeBlock(pos, false);
		city.playSound(null, pos, SoundEvents.CROP_BREAK.value(), SoundSource.PLAYERS, 1, 0.7f);
		Sacrestia s = turno(p, day);
		Chiesa c = s == null ? null : chiesa(s.parrocchia(), p);
		if (c != null && !s.fatto(Sacrestia.Compito.SPAZZARE) && Math.hypot(c.sagrato()[0] - pos.getX(), c.sagrato()[1] - pos.getZ()) < 30) {
			s = s.spazza();
			salva(TURNI, city.getServer(), chi(p), s);
			p.sendOverlayMessage(s.fatto(Sacrestia.Compito.SPAZZARE) ? Component.translatable(K + "msg.pulito") : Component.translatable(K + "msg.spazza", s.foglie(), Sacrestia.MUCCHI));
		} else {
			p.sendOverlayMessage(Component.translatable(K + "msg.grazie_scopa"));
		}
		return true;
	}

	// ------------------------------------------------------------------ what comes by phone

	/** A player who has stayed for a mass is of that parish, until they go to another. */
	static void presente(ServerPlayer p, Chiesa c) {
		String old = FEDELI.di(p.level().getServer()).get(chi(p)), sunday = old == null ? "-1" : old.substring(old.lastIndexOf('/') + 1);
		if (c.comunita() == Comunita.PARROCCHIA) {
			salva(FEDELI, p.level().getServer(), chi(p), c.x() + "/" + c.z() + "/" + sunday);
		}
	}

	private static void avvisi(MinecraftServer server, ServerPlayer p, long day, double hour) {
		Sacrestia s = TURNI.di(server).get(chi(p));
		if (s != null && s.giorno() < day) {
			chiudi(server, p, s);
		}
		String mass = SUFFRAGI.di(server).get(chi(p));
		if (mass != null) {
			String[] w = mass.split("/", 3);
			if (day * 24 + hour >= Long.parseLong(w[0]) * 24 + Double.parseDouble(w[1]) - 1.2) {
				salva(SUFFRAGI, server, chi(p), null);
				PhoneService.notify(p, Component.translatable(K + "mittente"), "parrocchia", Component.translatable(K + "sms.suffragio", Orari.clock(Double.parseDouble(w[1])), w[2]));
			}
		}
		String of = FEDELI.di(server).get(chi(p));
		if (of == null || CityCalendar.weekday(day) != 6 || hour < 7.5) {
			return;
		}
		String[] w = of.split("/");
		if (Long.parseLong(w[2]) == day) {
			return;
		}
		Chiesa c = Parrocchie.di(Integer.parseInt(w[0]), Integer.parseInt(w[1]));
		if (c.comunita() != Comunita.PARROCCHIA) {
			return; // its map is not loaded now: it will be told when it is
		}
		salva(FEDELI, server, chi(p), w[0] + "/" + w[1] + "/" + day);
		long feast = Rione.prossima(c, day);
		var text = Component.translatable(K + "sms.foglio", c.nome().isEmpty() ? Component.translatable("trapani_mafia.messa.chiesa") : Component.literal(c.nome()), PaginaParrocchia.ore(Messe.ore(c.comunita(), c.ref(), day)));
		if (feast >= 0) {
			text.append(" ").append(feast == day ? Component.translatable(K + "sms.festa_oggi") : Component.translatable(K + "sms.festa", PaginaParrocchia.giorno(feast)));
		}
		if (Caritas.dispensa(server, c.ref(), day).stato(c.ref(), day) < 2) {
			text.append(" ").append(Component.translatable(K + "sms.dispensa"));
		}
		List<Component> sheet = FoglioSettimana.di(c, day);
		text.append(" ").append(sheet.getFirst()); // the first thing on it: a mourning, when there is one
		PhoneService.notify(p, Component.translatable(K + "mittente"), "parrocchia", text);
	}

	// ------------------------------------------------------------------ talking with the priest

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() != Profession.PRETE || Clero.chiese(r).isEmpty()) {
			return;
		}
		long clock = p.level().getServer().overworld().getOverworldClockTime();
		Clero.Impegno now = Clero.impegno(r, CityCalendar.day(clock), CityCalendar.hour(clock));
		if (now != null && (now.cosa() == Clero.Cosa.MESSA || now.cosa() == Clero.Cosa.CERIMONIA || now.cosa() == Clero.Cosa.CONFESSIONI)) {
			return; // one does not interrupt
		}
		out.add(new DialogueOptions.Option("parroco_parrocchia", Component.translatable(K + "opzione.parrocchia"), 20));
		if (!SUFFRAGI.di(p.level().getServer()).containsKey(chi(p))) {
			out.add(new DialogueOptions.Option("parroco_suffragio", Component.translatable(K + "opzione.suffragio", Money.format(OFFERTA)), 21));
		}
		long day = CityCalendar.day(clock);
		if (Clero.ufficio(day, CityCalendar.hour(clock)) && Ricorrenze.archivioLibero(p, day)) {
			out.add(new DialogueOptions.Option("parroco_archivio", Component.translatable(K + "opzione.archivio"), 23));
		}
		out.add(new DialogueOptions.Option("parroco_conforto", Component.translatable(K + "opzione.conforto"), 22));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("parroco_") || r.profession() != Profession.PRETE || Clero.chiese(r).isEmpty()) {
			return null;
		}
		Chiesa own = Clero.chiese(r).getFirst();
		MinecraftServer server = p.level().getServer();
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		switch (id) {
			case "parroco_parrocchia" -> {
				Caritas.apri(p, own);
				return new DialogueOptions.Reply(null, true);
			}
			case "parroco_archivio" -> {
				Ricorrenze.apriArchivio(p, own, day);
				return new DialogueOptions.Reply(null, true);
			}
			case "parroco_suffragio" -> {
				double hour = -1;
				long when = day;
				for (long d = day + 1; d < day + 6 && hour < 0; d++) {
					double[] hours = Messe.ore(own.comunita(), own.ref(), d);
					if (hours.length > 0 && !Messe.festivo(d)) {
						hour = hours[hours.length - 1];
						when = d;
					}
				}
				if (hour < 0 || !EconomyService.pay(p, OFFERTA, "trapani_mafia.ledger.offerta", own.nome())) {
					return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "parroco_offerta", null).orElse(null)); // it is an offering: nobody is told no
				}
				salva(SUFFRAGI, server, chi(p), when + "/" + hour + "/" + own.nome());
				p.sendSystemMessage(Component.translatable(K + "msg.suffragio", PaginaParrocchia.giorno(when), Orari.clock(hour)).withStyle(ChatFormatting.GRAY));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "parroco_suffragio", null).orElse(null));
			}
			case "parroco_conforto" -> {
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "parroco_conforto", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}
}
