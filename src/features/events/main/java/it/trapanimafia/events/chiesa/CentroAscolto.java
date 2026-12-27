package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.Antiusura;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.chiesa.Ascolto.Via;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The listening centre (phase 23 [CC-14]): two chairs and a door that shuts. Who is in difficulty chooses with somebody what would help: the parcels for some time, a bill paid, where they look for
 * hands, the fund against usury, or only to talk. The volunteers are invented; what one says is nobody's business and changes nothing else in the game. Server thread.
 */
public final class CentroAscolto {
	private static final DelMondo<Map<String, Ascolto>> PERCORSI = new DelMondo<>("percorsi_ascolto", Codec.unboundedMap(Codec.STRING, Ascolto.CODEC), Map.of());
	/** What has been paid for the bills of each in a year: "player/year" and the cents. */
	private static final DelMondo<Map<String, Long>> AIUTI = new DelMondo<>("aiuti_bollette", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());

	/** Something else one can come for (phase 30 [DD-26]): what one says, and what happens then. */
	public record Anche(Component voce, Consumer<ServerPlayer> poi) {
	}

	public static final List<Anche> ANCHE = new CopyOnWriteArrayList<>();

	private CentroAscolto() {
	}

	static void register() {
		Pagine.register("ascolto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chiesa c = Caritas.chiesa(p, about);
				long day = giorno(p.level().getServer());
				return c == null ? null : PaginaAscolto.di(di(p), Caritas.difficolta(p, day), !Abitare.daPagare(p).isEmpty(), day, ANCHE.stream().map(Anche::voce).toList());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				CentroAscolto.tasto(p, about, action);
			}
		});
	}

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	private static MutableComponent t(String key, Object... args) {
		return PaginaAscolto.t(key, args);
	}

	/** The way somebody is on, or null. */
	static Ascolto di(ServerPlayer p) {
		return PERCORSI.di(p.level().getServer()).get(p.getUUID().toString());
	}

	private static void salva(ServerPlayer p, Ascolto a) {
		Map<String, Ascolto> all = new HashMap<>(PERCORSI.di(p.level().getServer()));
		if (a == null || a.finito()) {
			all.remove(p.getUUID().toString());
		} else {
			all.put(p.getUUID().toString(), a);
		}
		PERCORSI.salva(p.level().getServer(), Map.copyOf(all));
	}

	private static void tasto(ServerPlayer p, String about, String action) {
		Chiesa c = Caritas.chiesa(p, about);
		if (c == null || Math.hypot(p.getX() - c.sagrato()[0], p.getZ() - c.sagrato()[1]) > 80) {
			return;
		}
		MinecraftServer server = p.level().getServer();
		long day = giorno(server);
		if (action.startsWith("anche/") && action.length() == 7) {
			int k = action.charAt(6) - '0';
			if (k >= 0 && k < ANCHE.size()) {
				ANCHE.get(k).poi().accept(p);
			}
			return;
		}
		String[] w = action.split(":");
		Ascolto now = di(p);
		switch (w[0]) {
			case "via" -> {
				if (now != null || w.length < 2 || !Caritas.difficolta(p, day)) {
					return;
				}
				for (Via v : Via.values()) {
					if (v.key().equals(w[1])) {
						Caritas.ascoltato(p, day);
						salva(p, new Ascolto(v, day, 0));
						p.sendSystemMessage(t("msg.via." + v.key()).withStyle(ChatFormatting.GREEN));
					}
				}
			}
			case "passo" -> {
				if (now == null || !now.pronto(day) || !now.via().presente) {
					return;
				}
				if (now.via() == Via.SPESA) {
					if (!Caritas.pacco(server, c.ref(), day)) {
						p.sendSystemMessage(t("msg.vuota").withStyle(ChatFormatting.GRAY)); // it will be there tomorrow: nothing is lost
						return;
					}
					for (String food : List.of("minecraft:bread", "minecraft:bread", "trapani_mafia:busiate", "trapani_mafia:pomodori", "minecraft:apple", "minecraft:apple")) {
						p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(food))), net.minecraft.util.Prediction.SERVER_ONLY);
					}
				}
				p.sendSystemMessage(t("passo." + now.via().key() + "." + now.fatti()).withStyle(ChatFormatting.WHITE));
				salva(p, now.passo(day));
			}
			case "lascia" -> salva(p, null);
			default -> {
			}
		}
	}

	/** What comes by itself, on its day. */
	static void avvisi(MinecraftServer server, ServerPlayer p, long day, double hour) {
		Ascolto now = di(p);
		if (now == null || !now.pronto(day) || hour < 9.5) {
			return;
		}
		switch (now.via()) {
			case BOLLETTE -> {
				String key = p.getUUID() + "/" + Math.floorDiv(day, CityCalendar.CYCLE);
				long given = AIUTI.di(server).getOrDefault(key, 0L), paid = 0;
				for (Abitare.DaPagare b : Abitare.daPagare(p)) {
					if (Ascolto.basta(given, b.cents()) && Abitare.saldata(p, b)) {
						paid = b.cents();
						break; // those behind it have changed place: one at a time
					}
				}
				Map<String, Long> all = new HashMap<>(AIUTI.di(server));
				all.keySet().removeIf(k -> !k.endsWith("/" + Math.floorDiv(day, CityCalendar.CYCLE)));
				all.merge(key, paid, Long::sum);
				AIUTI.salva(server, Map.copyOf(all));
				PhoneService.notify(p, t("mittente"), "caritas", paid > 0 ? t("sms.bollette", Money.format(paid)) : t("sms.bollette_niente"));
			}
			case LAVORO -> PhoneService.notify(p, t("mittente"), "caritas", t("sms.lavoro." + PaginaAscolto.stagione(day)));
			case DEBITI -> {
				PhoneService.notify(p, t("mittente"), "caritas", t("sms.debiti"));
				Antiusura.behind.accept(p, "");
			}
			default -> {
				String told = p.getUUID() + "/" + now.fatti() + "/" + day;
				if (DETTO.add(told)) {
					PhoneService.notify(p, t("mittente"), "caritas", t("sms.pronto." + now.via().key()));
				}
				return;
			}
		}
		salva(p, now.passo(day));
	}

	/** What has been told today, not to repeat it. */
	private static final java.util.Set<String> DETTO = new java.util.HashSet<>();

	static void dimentica() {
		DETTO.clear();
	}
}
