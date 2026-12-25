package it.trapanimafia.events.quartiere;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.events.traslochi.FurgoneEntity;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Ruoli;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Mimma (leftover of the fifth phase): an original character, nobody's portrait. For twelve years she has kept the books of the Famiglia del Cannolo Sovrano; there are two of each, and the second
 * is in a cake tin. One day her child asks her what she does for a living. She does not shoot, she does not threaten, she does not wait to be saved: she counts. Whoever plays can help her leave,
 * or keep out of it, or tell Donna Concetta. One story for each world, in seven steps.
 */
public final class Mimma {
	private static final String K = "trapani_mafia.mimma.";
	/** The steps of the story. */
	enum Passo {
		/** Nobody has heard of her yet. */
		PRIMA,
		/** She waits at the bar. */
		BAR,
		/** One has the tin, and somebody asks about it. */
		TORTIERA,
		/** The tin goes to who can read it. */
		CONSEGNA,
		/** The night she leaves her home. */
		PARTENZA,
		/** She speaks before the judges, or in the newspaper. */
		PAROLA,
		/** One waits for news of her. */
		NOTIZIE,
		FINITA, TRADITA, SOLA
	}

	/** What is kept: how far it is, since when, who helps her, how it goes out ("procura" or "giornale"), whether the question about the tin was answered well. */
	record Storia(Passo passo, long giorno, String chi, String via, int sospetto) {
		static final Storia INIZIO = new Storia(Passo.PRIMA, 0, "", "", 0);
		static final Codec<Storia> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Passo::valueOf, Passo::name).fieldOf("passo").forGetter(Storia::passo),
				Codec.LONG.fieldOf("giorno").forGetter(Storia::giorno), Codec.STRING.fieldOf("chi").forGetter(Storia::chi), Codec.STRING.fieldOf("via").forGetter(Storia::via),
				Codec.INT.fieldOf("sospetto").forGetter(Storia::sospetto)).apply(i, Storia::new));

		Storia a(Passo now, long day) {
			return new Storia(now, day, chi, via, sospetto);
		}

		Storia per(String way) {
			return new Storia(passo, giorno, chi, way, sospetto);
		}

		Storia sospetta(int more) {
			return new Storia(passo, giorno, chi, via, sospetto + more);
		}

		boolean di(ServerPlayer p) {
			return chi.equals(p.getUUID().toString());
		}
	}

	/** From which day of a world she looks for somebody; when she is at the bar; when she leaves; after how many days she speaks, after how many one hears of her. */
	static final int DAL = 4, PARLA = 5, NOTIZIE = 9;
	static final double BAR_DALLE = 17.7, BAR_ALLE = 20.5, NOTTE = 21, VIA = 21.8;

	private static DelMondo<Storia> storia;
	private static FurgoneEntity furgone;
	private static int battuta;
	private static boolean saluto, avvicinato;

	private Mimma() {
	}

	public static void register() {
		storia = new DelMondo<>("mimma", Storia.CODEC, Storia.INIZIO);
		Programme.register(Mimma::duty);
		DialogueOptions.register(new Dialoghi());
		NewsDesk.addSpecial(day -> {
			Storia s = storia.noto();
			return s.passo() == Passo.NOTIZIE && s.giorno() == day - 1 ? "trapani_mafia.news.special.libro_mastro." + s.via() : null;
		});
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (player instanceof ServerPlayer p && p.getItemInHand(hand).is(PersonaggiFeature.item(Accessorio.TORTIERA))) {
				p.sendOverlayMessage(Component.translatable(K + "tortiera." + p.getRandom().nextInt(3)));
				return InteractionResult.SUCCESS_SERVER;
			}
			return InteractionResult.PASS;
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			furgone = null;
			battuta = 0;
			saluto = avvicinato = false;
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 9 && !TrapaniConfig.get().gameplay.schoolMode) {
				tick(level);
			}
		});
	}

	private static Resident lei() {
		Census c = ResidentsFeature.census();
		Resident r = c == null ? null : c.role(Ruoli.MIMMA);
		return r != null && r.alive ? r : null;
	}

	private static Resident figlio() {
		Census c = ResidentsFeature.census();
		Resident r = lei();
		return r == null ? null : Ruoli.figlio(c, r);
	}

	/** Her child, by name; if one is grown up by now, still by name. */
	private static String nome() {
		Resident k = figlio(), r = lei();
		if (k == null && r != null && !r.family().children().isEmpty()) {
			k = ResidentsFeature.resident(r.family().children().getFirst());
		}
		return k == null ? "Nino" : k.identity().firstName();
	}

	private static void salva(MinecraftServer server, Storia s) {
		storia.salva(server, s);
		battuta = 0;
	}

	private static ServerPlayer aiuta(MinecraftServer server, Storia s) {
		try {
			return s.chi().isEmpty() ? null : server.getPlayerList().getPlayer(UUID.fromString(s.chi()));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static void scrive(ServerPlayer p, String key, Object... args) {
		Resident r = lei();
		PhoneService.notify(p, r == null || storia.noto().passo() == Passo.BAR && key.equals("sms.chiama") ? Component.translatable(K + "sconosciuto") : Component.literal(r.fullName()), "mimma", Component.translatable(K + key, args));
	}

	// ------------------------------------------------------------------ where she is

	private static Programme.Duty duty(Resident r, long day, double hour) {
		Storia s = storia.noto();
		Resident m = s.passo() == Passo.PRIMA || s.passo().ordinal() >= Passo.PAROLA.ordinal() ? null : lei();
		if (m == null || !r.id().equals(m.id()) && !m.family().children().contains(r.id())) {
			return null;
		}
		boolean she = r.id().equals(m.id());
		if (she && (s.passo() == Passo.BAR || s.passo() == Passo.TORTIERA && day > s.giorno() || s.passo() == Passo.CONSEGNA) && hour >= BAR_DALLE && hour < BAR_ALLE) {
			return new Programme.Duty(Activity.BAR, m.habits().barX(), m.habits().barZ());
		}
		return s.passo() == Passo.PARTENZA && day == s.giorno() && hour >= 19 ? new Programme.Duty(Activity.VISIT, m.home().doorX(), m.home().doorZ()) : null;
	}

	private static boolean concetta(Resident r) {
		return Faction.CANNOLO_SOVRANO.id().equals(r.faction);
	}

	private static CittadinoEntity entity(Resident r) {
		return r == null || ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(r.id());
	}

	private static ItemStack tortiera(ServerPlayer p) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			if (p.getInventory().getItem(k).is(PersonaggiFeature.item(Accessorio.TORTIERA))) {
				return p.getInventory().getItem(k);
			}
		}
		return ItemStack.EMPTY;
	}

	private static void da(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	// ------------------------------------------------------------------ the days

	private static void tick(ServerLevel city) {
		MinecraftServer server = city.getServer();
		Storia s = storia.di(server);
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Resident m = lei();
		if (m == null && s.passo().ordinal() < Passo.PAROLA.ordinal()) {
			return;
		}
		ServerPlayer p = aiuta(server, s);
		switch (s.passo()) {
			case PRIMA -> {
				if (day >= DAL && hour >= 10 && hour < 16 && !CityCalendar.quiet(day) && figlio() != null) {
					for (ServerPlayer one : city.players()) {
						if (FactionsFeature.profile(one).chosen() && !FactionsFeature.profile(one).family().contains(m.id())) {
							salva(server, new Storia(Passo.BAR, day, one.getUUID().toString(), "", 0));
							scrive(one, "sms.chiama");
							Agenda.segna(one, day, 18, K + "agenda.bar");
							return;
						}
					}
				}
			}
			case BAR -> {
				if (p != null && day > s.giorno() && (day - s.giorno()) % 3 == 0 && hour >= 11 && hour < 11.2 && !saluto) {
					saluto = true;
					scrive(p, "sms.aspetta");
				} else if (hour > 12) {
					saluto = false;
				}
				if (day - s.giorno() > 12) { // she does not wait for ever
					salva(server, s.a(Passo.SOLA, day));
				}
			}
			case TORTIERA -> {
				if (p != null && !avvicinato && day >= s.giorno() && hour >= 10 && !tortiera(p).isEmpty()) {
					curioso(city, p);
				}
				if (p != null && tortiera(p).isEmpty() && s.sospetto() < 90) { // lost: she had thought of that too
					da(p, new ItemStack(PersonaggiFeature.item(Accessorio.TORTIERA)));
					scrive(p, "sms.copia");
					salva(server, s.sospetta(100));
				}
			}
			case PARTENZA -> notte(city, s, m, p, day, hour);
			case PAROLA -> {
				if (day >= s.giorno() + PARLA && hour >= 10) {
					parla(city, s, p, day);
				}
			}
			case NOTIZIE -> {
				if (day >= s.giorno() + NOTIZIE && hour >= 9 && p != null) {
					notizie(city, s, p, day);
				}
			}
			default -> {
			}
		}
	}

	/** Somebody of the organisation comes near and wants to know what is in the tin. */
	private static void curioso(ServerLevel city, ServerPlayer p) {
		CittadinoEntity e = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(14), o -> o.resident() != null && concetta(o.resident()) && !o.speaking()).stream().findFirst().orElse(null);
		if (e != null) {
			avvicinato = true;
			e.face(p, 200);
			e.gesture(Gesto.INDICA);
			Spoken.key(K + "curioso").aloud(e, 140);
		}
	}

	/** The night she goes: the van before the door, the child with the school bag, three minutes to say goodbye. */
	private static void notte(ServerLevel city, Storia s, Resident m, ServerPlayer p, long day, double hour) {
		if (day < s.giorno() || day == s.giorno() && hour < NOTTE - 0.4) {
			return;
		}
		boolean gone = day > s.giorno() || hour >= VIA;
		int x = m.home().doorX(), z = m.home().doorZ();
		if (!gone && (furgone == null || furgone.isRemoved()) && city.getNearestPlayer(x, 64, z, 110, false) != null) {
			CityLocator.StreetHit hit = CityLocator.nearestStreet(CityRepository.get(), x, z, 40);
			double[] at = hit == null ? null : RoadWalk.park(hit.road(), x, z);
			furgone = at == null ? null : EventsFeature.FURGONE.create(city, EntitySpawnReason.EVENT);
			if (furgone != null) {
				furgone.keep(at[0], CityTerrain.standY(at[0], at[1]), at[1], (float) at[2]);
				city.addFreshEntity(furgone);
			}
		}
		if (furgone != null && !furgone.isRemoved()) {
			furgone.keep(furgone.getX(), furgone.getY(), furgone.getZ(), furgone.getYRot());
			furgone.open(!gone);
		}
		boolean here = p != null && p.level() == city && Math.hypot(p.getX() - x, p.getZ() - z) < 16;
		CittadinoEntity e = entity(m);
		if (e != null && !gone) {
			CitizenAccessories.part(e, null, null, Accessorio.SCATOLA_TRASLOCO, null, Gesto.PORTA);
			if (here && !saluto && hour >= NOTTE + 0.1) {
				saluto = true;
				e.face(p, 200);
				Spoken.key(K + "saluto", nome()).aloud(e, 160);
			}
		}
		if (!gone) {
			return;
		}
		if (furgone != null) {
			furgone.discard();
			furgone = null;
		}
		if (p != null) {
			scrive(p, here || saluto ? "sms.partita" : "sms.partita_sola", nome());
			if (here || saluto) {
				m.relation(p.getUUID()).changeAffinity(20);
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, 6));
			}
			Agenda.segna(p, s.giorno() + PARLA, 10, K + "agenda." + s.via());
		}
		saluto = false;
		via(m, true);
		salva(city.getServer(), s.a(Passo.PAROLA, s.giorno()));
	}

	/** She and her child are not in the town any more, or they are again. */
	private static void via(Resident m, boolean away) {
		m.alive = !away;
		for (UUID id : m.family().children()) {
			Resident k = ResidentsFeature.resident(id);
			if (k != null && k.identity().age() < 18) {
				k.alive = !away;
			}
		}
		if (ResidentsFeature.census() != null) {
			ResidentsFeature.census().changed();
		}
		ResidentsFeature.markDirty();
	}

	/** She speaks: by a link before the judges, or on the front page. Whoever is at the Palace of Justice hears her. The organisation counts the damage: she has already done it for them. */
	private static void parla(ServerLevel city, Storia s, ServerPlayer p, long day) {
		if (p != null) {
			CityRepository.Loaded data = CityRepository.get();
			Poi court = data == null ? null : data.data().pois().stream().filter(o -> o.kind() == PoiKind.COURTHOUSE).min(java.util.Comparator.comparingDouble(o -> Math.hypot(o.blockX() - p.getX(), o.blockZ() - p.getZ()))).orElse(null);
			boolean here = s.via().equals("procura") && court != null && p.level() == city && Math.hypot(court.blockX() - p.getX(), court.blockZ() - p.getZ()) < 45;
			for (int k = 0; k < 3; k++) {
				if (here) {
					p.sendSystemMessage(Component.translatable(K + "udienza." + k).withStyle(k == 0 ? ChatFormatting.GRAY : ChatFormatting.GOLD));
				}
			}
			if (!here) {
				scrive(p, "sms.parlato." + s.via());
			}
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 5).withReputation(Profile.JUSTICE, s.via().equals("procura") ? 10 : 4).withReputation(Faction.CANNOLO_SOVRANO.id(), -25));
		}
		for (Faction f : Faction.values()) {
			if (f != Faction.CANNOLO_SOVRANO) {
				FactionsFeature.changeRelation(city.getServer(), Faction.CANNOLO_SOVRANO, f, -12);
			}
		}
		salva(city.getServer(), s.a(Passo.NOTIZIE, day));
	}

	/** Some days later one hears of her: a letter with three recipes from a place that is not said; or she is back, and the books she keeps now are those of an oven. */
	private static void notizie(ServerLevel city, Storia s, ServerPlayer p, long day) {
		Census c = ResidentsFeature.census();
		Resident m = c == null ? null : c.role(Ruoli.MIMMA);
		if (m != null && s.via().equals("giornale")) {
			via(m, false);
			CityRepository.Loaded data = CityRepository.get();
			Poi oven = data == null ? null : data.data().pois().stream().filter(o -> o.kind() == PoiKind.BAKERY).min(java.util.Comparator.comparingDouble(o -> Math.hypot(o.blockX() - m.home().doorX(), o.blockZ() - m.home().doorZ()))).orElse(null);
			if (oven != null) {
				m.setWork(new Resident.Work(Profession.PANETTIERE.name(), oven.blockX(), oven.blockZ(), oven.osmRef(), data.data().string(oven.name()) == null ? "" : data.data().string(oven.name())));
			}
			ResidentsFeature.markDirty();
		}
		scrive(p, "sms.notizie." + s.via(), nome());
		da(p, ricettario(p));
		salva(city.getServer(), s.a(Passo.FINITA, day));
	}

	/** Her recipes, with the accounts in the margin. */
	private static ItemStack ricettario(ServerPlayer p) {
		List<Filterable<Component>> pages = new ArrayList<>();
		for (int k = 0; k < 4; k++) {
			pages.add(Filterable.passThrough(Component.translatable(K + "ricetta." + k)));
		}
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(PhoneService.inLanguageOf(p, Component.translatable(K + "ricetta.titolo"))), "Mimma", 0, pages, true));
		return book;
	}

	// ------------------------------------------------------------------ what one says

	private static final class Dialoghi implements DialogueOptions.Provider {
		private static DialogueOptions.Option scelta(String id, int order) {
			return new DialogueOptions.Option("mimma:" + id, Component.translatable(K + "opzione." + id), order);
		}

		@Override
		public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
			Storia s = storia.noto();
			return s.di(p) && s.passo() == Passo.BAR && lei() == r && battuta > 0;
		}

		@Override
		public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
			Storia s = storia.noto();
			if (!s.di(p)) {
				return;
			}
			boolean she = lei() == r;
			switch (s.passo()) {
				case BAR -> {
					if (she && battuta < 3) {
						out.add(scelta("ascolta." + battuta, 1));
					} else if (she) {
						out.add(scelta("aiuto", 1));
						out.add(scelta("no", 2));
						if (Faction.CANNOLO_SOVRANO.id().equals(FactionsFeature.profile(p).faction())) {
							out.add(scelta("spia", 3));
						}
					}
				}
				case TORTIERA -> {
					if (she) {
						out.add(scelta("fatto", 1));
					} else if (concetta(r) && avvicinato && s.sospetto() == 0) {
						for (int k = 0; k < 3; k++) {
							out.add(scelta("torta." + k, 1 + k));
						}
					}
				}
				case CONSEGNA -> {
					if (!tortiera(p).isEmpty() && (r.profession() == Profession.MAGISTRATO || r.profession() == Profession.GIORNALISTA)) {
						out.add(scelta(r.profession() == Profession.MAGISTRATO ? "procura" : "giornale", 1));
					} else if (she) {
						out.add(scelta("consiglio", 1));
					}
				}
				case FINITA -> {
					if (she) {
						out.add(scelta("forno", 12));
					}
				}
				default -> {
				}
			}
		}

		@Override
		public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
			Storia s = storia.noto();
			if (!id.startsWith("mimma:") || !s.di(p)) {
				return null;
			}
			MinecraftServer server = p.level().getServer();
			long day = CityCalendar.day(p.level().getOverworldClockTime());
			String what = id.substring(6);
			switch (what) {
				case "ascolta.0", "ascolta.1", "ascolta.2" -> {
					battuta = what.charAt(8) - '0' + 1;
					r.relation(p.getUUID()).knowsName = true;
					npc.gesture(battuta == 1 ? Gesto.GUARDA_OROLOGIO : battuta == 2 ? Gesto.LEVA_OCCHIALI : Gesto.MANO_A_CARCIOFO);
					return DialogueOptions.Reply.of(Spoken.key(K + "racconta." + (battuta - 1), nome()));
				}
				case "aiuto" -> {
					da(p, new ItemStack(PersonaggiFeature.item(Accessorio.TORTIERA)));
					r.relation(p.getUUID()).changeAffinity(12);
					r.relation(p.getUUID()).changeTrust(10);
					avvicinato = false;
					salva(server, s.a(Passo.TORTIERA, day));
					npc.gesture(Gesto.PORGE);
					return new DialogueOptions.Reply(Spoken.key(K + "aiuto"), true);
				}
				case "no" -> {
					salva(server, s.a(Passo.SOLA, day));
					return new DialogueOptions.Reply(Spoken.key(K + "no"), true);
				}
				case "spia" -> {
					salva(server, s.a(Passo.TRADITA, day));
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Faction.CANNOLO_SOVRANO.id(), 10).withReputation(Profile.CITY, -10).withReputation(Profile.JUSTICE, -8));
					via(r, true);
					scrive(p, "sms.tradita");
					return new DialogueOptions.Reply(Spoken.key(K + "spia"), true);
				}
				case "torta.0", "torta.1", "torta.2" -> {
					int k = what.charAt(6) - '0';
					storia.salva(server, s.sospetta(k == 1 ? 2 : 1));
					npc.gesture(k == 1 ? Gesto.TAMBURELLA.once() ? Gesto.TAMBURELLA : Gesto.NZU : Gesto.RIDE);
					return new DialogueOptions.Reply(Spoken.key(K + "torta." + k), true);
				}
				case "fatto" -> {
					if (tortiera(p).isEmpty()) {
						return DialogueOptions.Reply.of(Spoken.key(K + "dove"));
					}
					if (day == s.giorno()) {
						return DialogueOptions.Reply.of(Spoken.key(K + "domani"));
					}
					salva(server, s.a(Passo.CONSEGNA, day));
					return DialogueOptions.Reply.of(Spoken.key(K + (s.sospetto() % 100 >= 2 ? "scelta_fretta" : "scelta"), nome()));
				}
				case "consiglio" -> {
					return DialogueOptions.Reply.of(Spoken.key(K + "consiglio"));
				}
				case "procura", "giornale" -> {
					tortiera(p).shrink(1);
					long when = CityCalendar.hour(p.level().getOverworldClockTime()) < 17 ? day : day + 1;
					salva(server, s.per(what).a(Passo.PARTENZA, when));
					saluto = false;
					npc.gesture(Gesto.LEVA_OCCHIALI);
					scrive(p, "sms.stanotte");
					Agenda.segna(p, when, NOTTE, K + "agenda.notte");
					return DialogueOptions.Reply.of(Spoken.key(K + "legge." + what));
				}
				case "forno" -> {
					return DialogueOptions.Reply.of(Spoken.key(K + "forno." + Math.floorMod(day, 3L), nome()));
				}
				default -> {
					return null;
				}
			}
		}
	}

	/** For the tests: every key of the story that is said by its number. */
	static List<String> chiavi() {
		List<String> out = new ArrayList<>(List.of("sconosciuto", "sms.chiama", "sms.aspetta", "sms.copia", "sms.partita", "sms.partita_sola", "sms.parlato.procura", "sms.parlato.giornale", "sms.notizie.procura", "sms.notizie.giornale", "sms.tradita",
				"sms.stanotte", "agenda.bar", "agenda.notte", "agenda.procura", "agenda.giornale", "curioso", "saluto", "aiuto", "no", "spia", "dove", "domani", "scelta", "scelta_fretta", "consiglio", "legge.procura", "legge.giornale", "ricetta.titolo",
				"opzione.aiuto", "opzione.no", "opzione.spia", "opzione.fatto", "opzione.procura", "opzione.giornale", "opzione.consiglio", "opzione.forno"));
		for (int k = 0; k < 3; k++) {
			out.addAll(List.of("tortiera." + k, "udienza." + k, "racconta." + k, "torta." + k, "forno." + k, "opzione.ascolta." + k, "opzione.torta." + k));
		}
		for (int k = 0; k < 4; k++) {
			out.add("ricetta." + k);
		}
		return out.stream().map(s -> K + s).toList();
	}
}
