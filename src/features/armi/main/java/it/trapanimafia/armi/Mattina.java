package it.trapanimafia.armi;

import it.trapanimafia.armi.Uscita.Fase;
import it.trapanimafia.armi.Uscite.Meta;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The morning (phase 29 [AR-25]): the evening before, the friends of the section write; at half past four they are below; a coffee in the bar of a village before it is light, a dog called Saitta, everybody to their own place, and at noon one
 * comes back with what the bag allows, or with nothing. Somebody at home is waiting with the pasta. Server thread.
 */
final class Mattina {
	private static final String T = "trapani_mafia.armi.uscite.";
	static final String SAITTA = "Saitta";
	/** The names one may give to a puppy of hers. */
	static final List<String> NOMI = List.of("Lampu", "Furia", "Nuci", "Zagara", "Ventu", "Brina");
	/** How many come along; what a round of coffee costs. */
	private static final int SOCI = 3;
	static final long GIRO = 480;

	private static final Oggi CHIAMATO = new Oggi("armi_mattina"), PRANZO = new Oggi("armi_pranzo"), CASA = new Oggi("armi_casa");
	/** Where one left from, to be taken back; who has paid the round; where the friends stand, by day. */
	private static final Map<UUID, double[]> DA = new HashMap<>();
	private static final Map<UUID, Long> GIRI = new HashMap<>();
	private static final Set<UUID> INSIEME = new java.util.HashSet<>();
	private static List<int[]> alBar, inCampagna;
	private static long postiDi = Long.MIN_VALUE;

	private Mattina() {
	}

	static void clear() {
		DA.clear();
		GIRI.clear();
		INSIEME.clear();
		alBar = inCampagna = null;
		postiDi = Long.MIN_VALUE;
	}

	// ------------------------------------------------------------------ things

	/** The flask: four cups of coffee, that keep one awake as the one of the bar does. */
	private static final class Termos extends Item {
		Termos(Properties p) {
			super(p);
		}

		@Override
		public InteractionResult use(Level level, Player who, InteractionHand hand) {
			ItemStack s = who.getItemInHand(hand);
			if (s.getDamageValue() >= s.getMaxDamage()) {
				if (who instanceof ServerPlayer p) {
					p.sendOverlayMessage(Component.translatable(T + "termos_vuoto"));
				}
				return InteractionResult.FAIL;
			}
			if (who instanceof ServerPlayer p) {
				s.setDamageValue(s.getDamageValue() + 1);
				p.getFoodData().eat(1, 0.1f);
				p.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 60, 0));
				p.getCooldowns().addCooldown(s, 40);
				p.level().playSound(null, p.blockPosition(), ArmiSuoni.VERSA, SoundSource.PLAYERS, 0.7f, 1);
			}
			return InteractionResult.SUCCESS;
		}
	}

	private static final class Fischietto extends Item {
		Fischietto(Properties p) {
			super(p);
		}

		@Override
		public InteractionResult use(Level level, Player who, InteractionHand hand) {
			if (who instanceof ServerPlayer p) {
				p.level().playSound(null, p.blockPosition(), ArmiSuoni.FISCHIO, SoundSource.PLAYERS, 1.6f, 1);
				p.getCooldowns().addCooldown(p.getItemInHand(hand), 30);
				if (Parte.CACCIA.acceso()) {
					Cane.fischia(p, p.isSecondaryUseActive());
				}
			}
			return InteractionResult.SUCCESS;
		}
	}

	private static Item cosa(String id) {
		return BuiltInRegistries.ITEM.getValue(TrapaniIds.id(id));
	}

	/** One of a thing, for who has none. */
	static void daSeManca(ServerPlayer p, String id) {
		if (!p.getInventory().contains(s -> s.is(cosa(id)))) {
			InMano.rende(p, new ItemStack(cosa(id)));
		}
	}

	static void register() {
		TrapaniItems.register("termos_caffe", Termos::new, new Item.Properties().durability(4).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.termos_caffe.lore")))));
		TrapaniItems.register("fischietto_cane", Fischietto::new, new Item.Properties().stacksTo(1).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.fischietto_cane.lore")))));
		for (String who : List.of("uscita", "campagna", "battuta")) {
			Custodi.veduta(who, 86, 40);
		}
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSecondaryUseActive() || !(entity instanceof CittadinoEntity c) || c.resident() == null || !Parte.CACCIA.acceso()) {
				return InteractionResult.PASS;
			}
			String key = Custodi.chiave(c.resident().id());
			if (key == null) {
				return InteractionResult.PASS;
			}
			c.face(p, 40);
			if (key.startsWith("uscita/")) {
				parla(p, c);
				return InteractionResult.SUCCESS_SERVER;
			}
			if (key.startsWith("campagna/")) {
				if (Volontari.ferma(p, c)) {
					return InteractionResult.SUCCESS_SERVER;
				}
				dice(p, c, "campagna." + Math.floorMod(c.resident().id().hashCode() + Carte.giorno(p), 6));
				return InteractionResult.SUCCESS_SERVER;
			}
			if (key.startsWith("guardia/")) {
				Vigilanza.parla(p, c);
				return InteractionResult.SUCCESS_SERVER;
			}
			if (key.startsWith("perquisizione/") && c.resident().profession().lawEnforcement()) {
				Perquisizione.parla(p);
				return InteractionResult.SUCCESS_SERVER;
			}
			if (key.startsWith("battuta/")) {
				Squadra.parla(p, c, key.substring(8));
				return InteractionResult.SUCCESS_SERVER;
			}
			return InteractionResult.PASS;
		});
		Agenda.register((p, from, to, out) -> {
			Uscita u = Carte.uscita(p);
			if (!Parte.CACCIA.acceso()) {
				return;
			}
			if (u.fase() == Fase.VIENE && u.giorno() >= from && u.giorno() <= to && Uscite.mattina(u.giorno()) != null) {
				out.accept(new Agenda.Impegno(u.giorno(), 5, Agenda.Tipo.IMPEGNO, Component.translatable(T + "agenda", Uscite.mattina(u.giorno()).nome())));
			}
			if (u.iscritto() >= from && u.iscritto() <= to && Uscite.battuta(u.iscritto()) != null) {
				out.accept(new Agenda.Impegno(u.iscritto(), Battuta.RITROVO, Agenda.Tipo.IMPEGNO, Component.translatable(T + "agenda.battuta", Uscite.battuta(u.iscritto()).nome())));
			}
		});
	}

	/** Says something, with the name of who one knows. */
	static void dice(ServerPlayer p, CittadinoEntity c, String key, Object... args) {
		Resident r = c.resident();
		Resident.Relation rel = r.relationOrNull(p.getUUID());
		p.sendSystemMessage(Component.translatable(T + "dice", rel != null && rel.knowsName ? r.displayName() : Component.translatable(T + "cacciatore"), Component.translatable(T + key, args)));
	}

	// ------------------------------------------------------------------ the papers

	/** What is missing for a morning: the end of a key, or nothing. */
	static String manca(ServerPlayer p, long day) {
		Documenti d = Carte.di(p);
		return !d.ha(Documento.PORTO_CACCIA, day) ? "licenza" : !d.ha(Documento.TESSERINO, day) ? "tesserino" : !d.ha(Documento.ASSICURAZIONE, day) ? "assicurazione" : "";
	}

	// ------------------------------------------------------------------ by the clock

	private static double lontano(ServerPlayer p, double x, double z) {
		return p.level().dimension() == TrapaniWorld.LEVEL ? Math.hypot(p.getX() - x, p.getZ() - z) : Double.MAX_VALUE;
	}

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p, long day, double hour) {
		if (!Parte.CACCIA.acceso()) {
			return;
		}
		Uscita u = Carte.uscita(p);
		Fase next = u.passa(day, hour);
		if (next == Fase.FINITA && u.fase() == Fase.CAMPAGNA) {
			finisce(p, u, day);
			return;
		}
		if (next != u.fase()) {
			if (u.fase() == Fase.VIENE) {
				PhoneService.notify(p, Component.translatable(T + "amici"), "caccia", Component.translatable(T + "sms.non_venuto"));
			}
			Carte.salva(p, u = u.fase(u.giorno(), next));
		}
		Meta tomorrow = Uscite.mattina(day + 1);
		if (tomorrow != null && hour >= 17 && hour < 21.5 && u.giorno() != day + 1 && manca(p, day + 1).isEmpty() && Carte.tesserino(p).puo(day + 1)) {
			Carte.salva(p, u = u.fase(day + 1, Fase.INVITO));
			PhoneService.notify(p, Component.translatable(T + "amici"), "caccia", Component.translatable(T + "sms.invito", tomorrow.nome()));
		}
		Meta today = Uscite.mattina(day);
		if (today != null && u.giorno() == day && u.fase() == Fase.VIENE) {
			if (lontano(p, today.barX(), today.barZ()) < 16) {
				Carte.salva(p, u = u.fase(day, Fase.BAR));
				p.sendSystemMessage(Component.translatable(T + "al_bar", today.nome()).withStyle(ChatFormatting.GRAY));
			} else if (hour >= Uscita.SOTTO_CASA && CHIAMATO.getOrDefault(p.getUUID(), -1L) != day) {
				CHIAMATO.put(p.getUUID(), day);
				PhoneService.notify(p, Component.translatable(T + "amici"), "caccia", Component.translatable(T + "sms.sotto_casa"));
			}
		}
		pranzo(p, u, day, hour);
	}

	/** Every second: they are at the bar, and then in the country, whether one goes with them or not. */
	static void gente(ServerLevel city, long day, double hour) {
		Meta m = Parte.CACCIA.acceso() ? Uscite.mattina(day) : null;
		if (m == null || hour < 4.4 || hour >= Uscita.RITORNO) {
			return;
		}
		if (postiDi != day) {
			postiDi = day;
			alBar = inCampagna = null;
			INSIEME.clear();
		}
		boolean bar = hour < Uscita.PARTENZA;
		if (city.players().stream().noneMatch(p -> lontano(p, bar ? m.barX() : m.postaX(), bar ? m.barZ() : m.postaZ()) < 190)) {
			return;
		}
		if (bar && (alBar == null || alBar.size() < SOCI)) {
			alBar = Largo.di(m.barX(), m.barZ(), SOCI + 1, 26, Largo.mondo(city));
		} else if (!bar && inCampagna == null) {
			inCampagna = intorno(m);
		}
		List<int[]> where = bar ? alBar : inCampagna;
		for (int k = 0; k < Math.min(SOCI, where.size()); k++) {
			int[] at = where.get(k);
			CittadinoEntity c = Custodi.tiene(city, "uscita/" + k, 9_000, Altri.anni(k == 0 ? 52 : 28, k == 0 ? 74 : 66), at[0], at[1], at[2], at[3], Abito.CACCIATORE, k == 1 ? Accessorio.BERRETTO_LANA : Accessorio.COPPOLA,
					bar ? Accessorio.TAZZINA : Accessorio.DOPPIETTA_APERTA, bar && k == 2 ? Gesto.CHIACCHIERA : null);
			if (c != null) {
				INSIEME.add(c.resident().id());
			}
		}
	}

	/** Where each of them waits in the country: sixty blocks at least from who plays and from each other, where one may. Pure, but for the map. */
	static List<int[]> intorno(Meta m) {
		List<int[]> out = new java.util.ArrayList<>();
		for (int r : new int[] {74, 96, 120}) {
			for (int k = 0; k < 8 && out.size() < SOCI; k++) {
				double a = k * Math.PI * 0.75 + r;
				int x = m.postaX() + (int) Math.round(r * Math.cos(a)), z = m.postaZ() + (int) Math.round(r * Math.sin(a));
				if (out.stream().allMatch(o -> Math.hypot(o[0] - x, o[2] - z) >= 60) && Habitat.di(x, z) != null && Zone.di(x, z).libera()) {
					out.add(new int[] {x, CityTerrain.standY(x, z), z, Largo.verso(x - m.postaX(), z - m.postaZ())});
				}
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ with them

	private static void parla(ServerPlayer p, CittadinoEntity c) {
		long day = Carte.giorno(p);
		Uscita u = Carte.uscita(p);
		if (u.giorno() == day && (u.fase() == Fase.VIENE || u.fase() == Fase.BAR)) {
			if (u.fase() == Fase.VIENE) {
				Carte.salva(p, u.fase(day, Fase.BAR));
			}
			Pagine.mostra(p, "caccia:caffe");
		} else {
			dice(p, c, u.giorno() == day && u.fase() == Fase.CAMPAGNA ? "posta." + Math.floorMod(c.resident().id().hashCode(), 4) : "passante." + Math.floorMod(day + c.resident().id().hashCode(), 3));
		}
	}

	static boolean giroOfferto(ServerPlayer p, long day) {
		return GIRI.getOrDefault(p.getUUID(), -1L) == day;
	}

	/** They grow fond of one, or they do not. */
	private static void amicizia(ServerPlayer p, int how) {
		for (UUID id : INSIEME) {
			Resident r = ResidentsFeature.resident(id);
			if (r != null) {
				Resident.Relation rel = r.relation(p.getUUID());
				rel.changeAffinity(how);
				rel.knowsName |= how > 0;
			}
		}
		ResidentsFeature.markDirty();
	}

	static void tasto(ServerPlayer p, String action) {
		long day = Carte.giorno(p);
		double hour = Carte.ora(p);
		Uscita u = Carte.uscita(p);
		ServerLevel city = p.level().getServer().getLevel(TrapaniWorld.LEVEL);
		switch (action) {
			case "si", "no" -> {
				if (u.fase() == Fase.INVITO && u.giorno() == day + 1) {
					Carte.salva(p, u.fase(u.giorno(), action.equals("si") ? Fase.VIENE : Fase.NO));
				}
			}
			case "sali" -> {
				Meta m = Uscite.mattina(day);
				if (m != null && u.giorno() == day && u.fase() == Fase.VIENE && hour >= Uscita.SOTTO_CASA && hour < Uscita.PARTENZA && city != null) {
					DA.put(p.getUUID(), new double[] {p.getX(), p.getY(), p.getZ(), p.getYRot(), p.level() == city ? 1 : 0});
					List<int[]> room = Largo.di(m.barX(), m.barZ(), SOCI + 1, 26, (x, y, z) -> true);
					int[] at = room.isEmpty() ? new int[] {m.barX(), CityTerrain.standY(m.barX(), m.barZ()), m.barZ(), 0} : room.getLast();
					sposta(p, city, at[0] + 0.5, at[2] + 0.5, at[3] * 90f - 180f);
					Carte.salva(p, u.fase(day, Fase.BAR));
					p.sendSystemMessage(Component.translatable(T + "al_bar", m.nome()).withStyle(ChatFormatting.GRAY));
				}
			}
			case "offri" -> {
				if (u.fase() == Fase.BAR && !giroOfferto(p, day)) {
					if (EconomyService.pay(p, GIRO, "trapani_mafia.ledger.giro_caffe", "")) {
						GIRI.put(p.getUUID(), day);
						amicizia(p, 3);
						InMano.rende(p, new ItemStack(cosa("caffe")));
					} else {
						p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.licenze.soldi"));
					}
				}
			}
			case "andiamo" -> {
				Meta m = Uscite.mattina(day);
				if (m != null && u.fase() == Fase.BAR && u.giorno() == day) {
					Carte.salva(p, u.fase(day, Fase.CAMPAGNA));
					daSeManca(p, "termos_caffe");
					for (int k = 0; k < p.getInventory().getContainerSize(); k++) { // the one from last time is filled again
						if (p.getInventory().getItem(k).is(cosa("termos_caffe"))) {
							p.getInventory().getItem(k).setDamageValue(0);
						}
					}
					daSeManca(p, "fischietto_cane");
					if (!Cane.conMe(p)) {
						Cane.viene(p, u.cane().isEmpty() ? SAITTA : u.cane(), !u.cane().isEmpty());
					}
					Pagine.portami(p, Component.translatable(T + "la_tua_posta"), m.postaX(), m.postaZ());
					Pagine.chiudi(p);
					p.sendSystemMessage(Component.translatable(T + "si_va", Cane.nome(p)).withStyle(ChatFormatting.GOLD));
				}
			}
			case "posta" -> {
				Meta m = Uscite.mattina(day);
				if (m != null && u.giorno() == day && u.fase() == Fase.CAMPAGNA) {
					Pagine.portami(p, Component.translatable(T + "la_tua_posta"), m.postaX(), m.postaZ());
				}
			}
			case "basta" -> {
				if (u.fase() == Fase.CAMPAGNA && u.giorno() == day) {
					finisce(p, u, day);
				}
			}
			case "riporta" -> riporta(p, u, day, city);
			case "siediti" -> siede(p, day);
			default -> {
				if (action.startsWith("cucciolo/") && u.mattine() >= Uscita.CUCCIOLO && u.cane().isEmpty() && NOMI.contains(action.substring(9))) {
					Carte.salva(p, u.cane(action.substring(9)));
					daSeManca(p, "fischietto_cane");
					p.sendSystemMessage(Component.translatable(T + "cucciolo.tuo", action.substring(9)).withStyle(ChatFormatting.GOLD));
				}
			}
		}
	}

	/** In a friend's car, in the dark: one sees nothing of the road. */
	static void sposta(ServerPlayer p, ServerLevel city, double x, double z, float yaw) {
		if (p.getVehicle() != null) {
			p.stopRiding();
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				city.getChunk(((int) Math.floor(x) >> 4) + dx, ((int) Math.floor(z) >> 4) + dz);
			}
		}
		p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, true, false));
		p.resetFallDistance();
		p.teleportTo(city, x, CityTerrain.surfaceY(city, x, z), z, Set.of(), yaw, 0, true);
		city.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.6f, 0.7f);
	}

	private static void finisce(ServerPlayer p, Uscita u, long day) {
		Carte.salva(p, u.finita());
		if (Cane.prestato(p)) {
			Cane.via(p.getUUID());
		}
		amicizia(p, 3);
		int taken = Carte.tesserino(p).per(u.giorno()).di(u.giorno()) == null ? 0 : Carte.tesserino(p).per(u.giorno()).di(u.giorno()).tutti();
		PhoneService.notify(p, Component.translatable(T + "amici"), "caccia", Component.translatable(T + "sms.fine." + (taken == 0 ? "niente" : "bene"), taken));
		if (u.cane().isEmpty() && u.mattine() + 1 == Uscita.CUCCIOLO) {
			PhoneService.notify(p, Component.translatable(T + "amici"), "caccia", Component.translatable(T + "sms.cucciolo", SAITTA));
		}
	}

	private static void riporta(ServerPlayer p, Uscita u, long day, ServerLevel city) {
		if (city == null || u.giorno() != day || u.fase() != Fase.FINITA || Carte.ora(p) >= 14) {
			return;
		}
		double[] from = DA.remove(p.getUUID());
		int[] home = RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
		if (home != null) {
			sposta(p, city, home[0] + 0.5, home[1] + 0.5, p.getYRot());
		} else if (from != null && from[4] > 0) {
			sposta(p, city, from[0], from[2], (float) from[3]);
		} else {
			p.sendOverlayMessage(Component.translatable(T + "nessuna_casa"));
			return;
		}
		p.sendSystemMessage(Component.translatable(T + "a_casa").withStyle(ChatFormatting.GRAY));
	}

	// ------------------------------------------------------------------ lunch

	/** Who waits at home: the mother one has in the game, when one has. */
	private static Resident mamma(ServerPlayer p) {
		List<UUID> family = FactionsFeature.profile(p).family();
		Resident r = family.isEmpty() ? null : ResidentsFeature.resident(family.getFirst());
		return r != null && r.alive ? r : null;
	}

	private static void pranzo(ServerPlayer p, Uscita u, long day, double hour) {
		if (u.giorno() != day || u.fase() != Fase.FINITA && u.fase() != Fase.CAMPAGNA || hour < 11.3 || hour >= 14.4) {
			return;
		}
		Resident who = mamma(p);
		if (who == null) {
			return;
		}
		if (CASA.getOrDefault(p.getUUID(), -1L) != day) {
			CASA.put(p.getUUID(), day);
			PhoneService.notify(p, Component.translatable("trapani_mafia.family.mother", who.identity().firstName()), "famiglia", Component.translatable(T + "sms.mamma"));
		}
		int[] mine = RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
		boolean here = lontano(p, who.home().doorX(), who.home().doorZ()) < 9 || mine != null && lontano(p, mine[0], mine[1]) < 9;
		if (here && hour >= 12.2 && PRANZO.getOrDefault(p.getUUID(), -1L) != day) {
			PRANZO.put(p.getUUID(), day);
			Pagine.mostra(p, "caccia:pranzo");
		}
	}

	private static void siede(ServerPlayer p, long day) {
		Resident who = mamma(p);
		if (who == null || PRANZO.getOrDefault(p.getUUID(), -1L) != day || who.relation(p.getUUID()).memories.contains("pranzo_caccia:" + day)) {
			return;
		}
		who.relation(p.getUUID()).remember("pranzo_caccia:" + day);
		who.relation(p.getUUID()).changeAffinity(6);
		ResidentsFeature.markDirty();
		p.getFoodData().eat(16, 0.9f);
		p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.6f, 1);
		p.sendSystemMessage(Component.translatable(T + "pranzo.finito." + Math.floorMod(day, 3)).withStyle(ChatFormatting.GRAY));
		Pagine.chiudi(p);
	}

	static Component aTavola(ServerPlayer p) {
		Resident who = mamma(p);
		return who == null ? Component.empty() : Component.literal(who.identity().firstName());
	}
}
