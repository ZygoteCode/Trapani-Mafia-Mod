package it.trapanimafia.usi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Lucidita;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The trades of Trapani learned at the bench (phase 16 [NC-40-43]): from the catalogue in data (mestieri/catalogo.json), a master at work takes a player
 * on; a shift is two hours of the game spent at the shop while the master is there; every shift is paid by the grade, and after so many shifts the master
 * hands over the next numbered tool and the next grade. One trade at a time, one shift a day.
 */
final class Mestieri implements DialogueOptions.Provider {
	static final String FILE = "/data/trapani_mafia/mestieri/catalogo.json";
	static final double SHIFT_HOURS = 2;
	static final int STAY = 14, LEAVE = 30;

	/** A trade of the catalogue; {@code master} is null when it is taught at a place that is of no profession ({@link Maestri}). */
	record Mestiere(String id, Profession master, List<String> grades, int[] shifts, long[] pay, String tool, List<String> gestures) {
		/** The grade after so many shifts. */
		int grade(int done) {
			int g = 0;
			for (int s : shifts) {
				g += done >= s ? 1 : 0;
			}
			return Math.min(g, grades.size() - 1);
		}
	}

	/** A shift under way: at which workplace, since when (game ticks of presence), which day. */
	static final class Turno {
		final String trade;
		final int x, z;
		final long day;
		/** The shop of the master, and the hour the shift began. */
		long ref;
		double from;
		int ticks;

		Turno(String trade, int x, int z, long day) {
			this.trade = trade;
			this.x = x;
			this.z = z;
			this.day = day;
		}
	}

	/** The bread a night shift at the oven puts on the counter of the bakery, and the share more it is paid (phase 16 [NC-46]). */
	static final int NIGHT_BREAD = 12;
	static final double NIGHT_FROM = 6, NIGHT_PAY = 1.5;

	/** Whether a shift is the night one at the oven: the baker's, begun before six. */
	static boolean night(String trade, double from) {
		return trade.equals("panettiere") && from < NIGHT_FROM;
	}

	static final List<Mestiere> CATALOGUE = load();
	private static final Map<UUID, Turno> SHIFTS = new ConcurrentHashMap<>();
	private static final it.trapanimafia.core.Oggi WORKED = new it.trapanimafia.core.Oggi("mestiere");

	/** How much of a shift a gesture of the trade is worth: six minutes of the game. */
	static final int GESTURE_TICKS = 100;
	private static final Map<UUID, Long> LAST_GESTURE = new ConcurrentHashMap<>();

	static void register() {
		DialogueOptions.register(new Mestieri());
		// the physical work, gesture by gesture (phase 16): using the furniture of the trade at the shop during the shift moves the shift on
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			Turno t = player instanceof ServerPlayer sp ? SHIFTS.get(sp.getUUID()) : null;
			Mestiere m = t == null ? null : byId(t.trade);
			if (m == null || level.isClientSide() || Math.hypot(player.getX() - t.x, player.getZ() - t.z) > STAY) {
				return net.minecraft.world.InteractionResult.PASS;
			}
			String piece = BuiltInRegistries.BLOCK.getKey(level.getBlockState(hit.getBlockPos()).getBlock()).getPath();
			long now = level.getGameTime();
			if (m.gestures().stream().anyMatch(piece::startsWith) && now - LAST_GESTURE.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2) >= 40) {
				LAST_GESTURE.put(player.getUUID(), now);
				t.ticks += GESTURE_TICKS;
				((ServerPlayer) player).sendOverlayMessage(Component.translatable("trapani_mafia.mestieri.gesto").withStyle(ChatFormatting.AQUA));
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 11 && !SHIFTS.isEmpty()) {
				tick(server);
			}
		});
	}

	static List<Mestiere> load() {
		List<Mestiere> out = new ArrayList<>();
		try (Reader r = new InputStreamReader(Mestieri.class.getResourceAsStream(FILE), StandardCharsets.UTF_8)) {
			for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("mestieri")) {
				JsonObject o = e.getAsJsonObject();
				List<String> grades = new ArrayList<>();
				o.getAsJsonArray("gradi").forEach(g -> grades.add(g.getAsString()));
				int[] shifts = o.getAsJsonArray("turni").asList().stream().mapToInt(JsonElement::getAsInt).toArray();
				long[] pay = o.getAsJsonArray("paga").asList().stream().mapToLong(JsonElement::getAsLong).toArray();
				List<String> gestures = new ArrayList<>();
				if (o.has("gesti")) {
					o.getAsJsonArray("gesti").forEach(g -> gestures.add(g.getAsString()));
				}
				out.add(new Mestiere(o.get("id").getAsString(), o.has("mastro") ? Profession.valueOf(o.get("mastro").getAsString()) : null, List.copyOf(grades), shifts, pay,
						o.get("attrezzo").getAsString(), List.copyOf(gestures)));
			}
		} catch (Exception e) {
			it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Catalogo dei mestieri non leggibile", e);
		}
		return List.copyOf(out);
	}

	static Mestiere of(Profession master) {
		return CATALOGUE.stream().filter(m -> m.master() == master && !m.id().equals("mastro_dascia") && !m.id().equals("retaio")).findFirst().orElse(null);
	}

	/** The trade somebody can teach at this hour: that of their shop; or, on the quay, that of who mends the nets and that of the shipwright at his yard. */
	static Mestiere di(Resident r, long clock) {
		Maestri.Bottega other = Maestri.di(r);
		if (other != null) {
			return byId(other.mestiere());
		}
		long day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (it.trapanimafia.personaggi.vita.Scalo.lavora(r, day, hour)) {
			return byId("mastro_dascia");
		}
		if (r.profession() == Profession.PESCATORE) {
			return it.trapanimafia.personaggi.vita.Reti.rammenda(r, day, hour) ? byId("retaio") : null;
		}
		return r.work().poiRef() == 0 ? null : of(r.profession());
	}

	/** The trade somebody is at work in now, or null. */
	static String inTurno(ServerPlayer p) {
		Turno t = SHIFTS.get(p.getUUID());
		return t == null || Math.hypot(p.getX() - t.x, p.getZ() - t.z) > STAY ? null : t.trade;
	}

	static void avanza(ServerPlayer p, int ticks) {
		Turno t = SHIFTS.get(p.getUUID());
		if (t != null) {
			t.ticks += ticks;
		}
	}

	static Mestiere byId(String id) {
		return CATALOGUE.stream().filter(m -> m.id().equals(id)).findFirst().orElse(null);
	}

	/** The trade a player learns and the shifts done, from the profile: {@code mestiere:<id>:<shifts>}. */
	static String[] learning(Profile p) {
		for (String f : p.flags()) {
			if (f.startsWith("mestiere:")) {
				String[] parts = f.split(":");
				if (parts.length == 3) {
					return new String[] {parts[1], parts[2], f};
				}
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Mestiere m = di(r, p.level().getOverworldClockTime());
		if (m == null || npc.activity() != Activity.WORK && Maestri.di(r) == null) {
			return;
		}
		String[] l = learning(FactionsFeature.profile(p));
		if (l == null && !Lucidita.chi.prende(p)) {
			return; // somebody has had to let them go: first one goes and talks to him
		}
		if (l == null) {
			out.add(new DialogueOptions.Option("mestiere_impara", Component.translatable("trapani_mafia.mestieri.impara", Component.translatable("trapani_mafia.mestieri." + m.id())), 40));
		} else if (l[0].equals(m.id()) && !SHIFTS.containsKey(p.getUUID())
				&& WORKED.getOrDefault(p.getUUID(), Long.MIN_VALUE) != CityCalendar.day(p.level().getOverworldClockTime())) {
			out.add(new DialogueOptions.Option("mestiere_turno", Component.translatable("trapani_mafia.mestieri.turno"), 40));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Mestiere m = di(r, p.level().getOverworldClockTime());
		if (m == null) {
			return null;
		}
		switch (id) {
			case "mestiere_impara" -> {
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withFlag("mestiere:" + m.id() + ":0"));
				give(p, m, 0);
				p.sendSystemMessage(Component.translatable("trapani_mafia.mestieri.preso", r.fullName(), Component.translatable("trapani_mafia.mestieri." + m.id()))
						.withStyle(ChatFormatting.GOLD));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "mestiere_si", null).orElse(null));
			}
			case "mestiere_turno" -> {
				Lucidita.Esito seen = Lucidita.chi.comincia(p, m.id());
				if (seen == Lucidita.Esito.SOSPESO || seen == Lucidita.Esito.VIA || seen == Lucidita.Esito.RIPOSO) {
					return new DialogueOptions.Reply(it.trapanimafia.dialogue.Spoken.key("trapani_mafia.mestieri.dice." + seen.name().toLowerCase(java.util.Locale.ROOT)), true);
				}
				boolean quay = m.id().equals("mastro_dascia") || m.id().equals("retaio"); // where he works is where he is
				Maestri.Bottega other = Maestri.di(r);
				Turno shift = new Turno(m.id(), other != null ? other.x() : quay ? npc.blockPosition().getX() : r.work().x(), other != null ? other.z() : quay ? npc.blockPosition().getZ() : r.work().z(), CityCalendar.day(p.level().getOverworldClockTime()));
				shift.ref = other != null ? other.ref() : r.work().poiRef();
				shift.from = CityCalendar.hour(p.level().getOverworldClockTime());
				SHIFTS.put(p.getUUID(), shift);
				p.sendSystemMessage(Component.translatable("trapani_mafia.mestieri.inizio", (int) SHIFT_HOURS).withStyle(ChatFormatting.AQUA));
				return seen == Lucidita.Esito.RICHIAMO ? DialogueOptions.Reply.of(it.trapanimafia.dialogue.Spoken.key("trapani_mafia.mestieri.dice.richiamo")) : DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "mestiere_turno", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}

	/** The loaves of a night shift go to the stock of the master's bakery for the day. */
	private static void bake(ServerPlayer p, Turno t) {
		MinecraftServer server = p.level().getServer();
		it.trapanimafia.economy.shop.ShopStock.Shop shop = it.trapanimafia.economy.EconomyFeature.shops(server).open(t.ref,
				it.trapanimafia.economy.shop.ShopCatalog.offers(it.trapanimafia.world.city.CityEnums.PoiKind.BAKERY, t.ref, t.day), t.day);
		shop.stock.merge("minecraft:bread", NIGHT_BREAD, Integer::sum);
		it.trapanimafia.economy.EconomyFeature.markShopsDirty(server);
		p.sendSystemMessage(Component.translatable("trapani_mafia.mestieri.infornata", NIGHT_BREAD).withStyle(ChatFormatting.GOLD));
	}

	/** The numbered tool of a grade, from the master's hands. */
	static void give(ServerPlayer p, Mestiere m, int grade) {
		ItemStack tool = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(m.tool())));
		tool.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.mestieri.attrezzo", Component.translatable("trapani_mafia.mestieri." + m.id()), grade + 1)
				.withStyle(ChatFormatting.WHITE));
		if (!p.getInventory().add(tool)) {
			p.drop(tool, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	private static void tick(MinecraftServer server) {
		SHIFTS.forEach((player, t) -> {
			ServerPlayer p = server.getPlayerList().getPlayer(player);
			if (p == null) {
				SHIFTS.remove(player);
				return;
			}
			long day = CityCalendar.day(p.level().getOverworldClockTime());
			double d = Math.hypot(p.getX() - t.x, p.getZ() - t.z);
			if (day != t.day || d > LEAVE) {
				SHIFTS.remove(player);
				p.sendSystemMessage(Component.translatable("trapani_mafia.mestieri.abbandonato").withStyle(ChatFormatting.GRAY));
				return;
			}
			if (d <= STAY) {
				t.ticks += 20;
			}
			if (t.ticks >= SHIFT_HOURS * 1000) {
				SHIFTS.remove(player);
				WORKED.put(player, day);
				finish(p, t.trade, t);
			}
		});
	}

	private static void finish(ServerPlayer p, String trade, Turno t) {
		Mestiere m = byId(trade);
		Profile profile = FactionsFeature.profile(p);
		String[] l = learning(profile);
		if (m == null || l == null || !l[0].equals(trade)) {
			return;
		}
		int before = Integer.parseInt(l[1]), done = before + 1;
		int grade = m.grade(before), next = m.grade(done);
		FactionsFeature.setProfile(p, profile.withoutFlag(l[2]).withFlag("mestiere:" + trade + ":" + done));
		long pay = m.pay()[Math.min(grade, m.pay().length - 1)];
		if (night(trade, t.from)) {
			// the night at the oven: paid half again, and the bread one made is on the counter in the morning
			pay = Math.round(pay * NIGHT_PAY);
			bake(p, t);
		}
		pay = Math.round(pay * Lucidita.chi.paga(p));
		EconomyService.earn(p, pay, false, "trapani_mafia.ledger.turno", "trapani_mafia.mestieri." + trade);
		p.sendSystemMessage(Component.translatable("trapani_mafia.mestieri.pagato", Money.format(pay), done).withStyle(ChatFormatting.GREEN));
		if (next > grade) {
			give(p, m, next);
			p.sendSystemMessage(Component.translatable("trapani_mafia.mestieri.grado", Component.translatable("trapani_mafia.mestieri.grado." + m.grades().get(next)))
					.withStyle(ChatFormatting.GOLD));
		}
	}
}
