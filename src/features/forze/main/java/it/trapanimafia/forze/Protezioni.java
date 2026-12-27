package it.trapanimafia.forze;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.vehicles.VehicleEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.LongPredicate;

/**
 * What one wears to get hurt less (phase 29 [AR-36]): the vest and the helmet of who serves, the muffs of the range, each with a small number, added up to ten at the most. It counts where it is of use and nowhere else: a fall on the track or
 * on the training ground, a knock, the exercise with paint, the noise. Against a shot there is nothing, for in this game a shot hurts nobody. The figures are of the game: no level, no standard, no measure of anything real.
 */
public final class Protezioni {
	/** Where it counts. */
	public enum Caso {
		CADUTA, URTO, VERNICE, RUMORE
	}

	/** One thing one wears: how much it is worth, and where. */
	public record Capo(String id, int valore, Set<Caso> conta) {
	}

	/** The table: the most it can add up to, how many hundredths less it hurts for each point. */
	record Tabella(int tetto, int meno, List<Capo> capi, boolean verificato) {
	}

	/** The days on which there is no exercise of this kind: the module of weapons says which. */
	public static LongPredicate sospese = day -> false;

	static final String GIUBBOTTO = "giubbotto_operativo", ELMETTO = "elmetto_esercitazione";
	private static final String K = "trapani_mafia.forze.protezioni.";
	private static Tabella tabella;
	/** While something that has been made lighter is being given: that is not looked at again. */
	private static boolean dentro;

	private Protezioni() {
	}

	static synchronized Tabella tabella() {
		if (tabella == null) {
			try (InputStream in = Protezioni.class.getResourceAsStream("/data/trapani_mafia/forze/protezioni.json")) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				List<Capo> all = new ArrayList<>();
				for (JsonElement e : o.getAsJsonArray("capi")) {
					JsonObject c = e.getAsJsonObject();
					Set<Caso> where = EnumSet.noneOf(Caso.class);
					c.getAsJsonArray("conta").forEach(w -> where.add(Caso.valueOf(w.getAsString().toUpperCase(Locale.ROOT))));
					all.add(new Capo(c.get("id").getAsString(), c.get("valore").getAsInt(), Set.copyOf(where)));
				}
				tabella = new Tabella(o.get("tetto").getAsInt(), o.get("meno_per_punto").getAsInt(), List.copyOf(all), o.get("verificato").getAsBoolean());
			} catch (IOException | NullPointerException e) {
				throw new IllegalStateException("protezioni.json", e);
			}
		}
		return tabella;
	}

	// ------------------------------------------------------------------ the sums

	/** What some things are worth together in a case: never more than the most there is. Pure. */
	public static int valore(Collection<String> worn, Caso what) {
		int sum = 0;
		for (Capo c : tabella().capi) {
			if (c.conta.contains(what) && worn.contains(c.id)) {
				sum += c.valore;
			}
		}
		return Math.clamp(sum, 0, tabella().tetto);
	}

	/** How much of a hurt is left. Pure. */
	public static float resta(float amount, int worth) {
		return amount * (1 - Math.clamp(worth, 0, tabella().tetto) * tabella().meno / 100f);
	}

	/** Whether they are there at all: a part of the module of weapons. */
	public static boolean acceso() {
		return TrapaniConfig.armi() && TrapaniConfig.get().weapons.protections;
	}

	/** Whether what is done at the training ground with them is there today. */
	static boolean esercizi(long day) {
		return acceso() && LineaDiTiro.acceso() && !sospese.test(day);
	}

	/** What somebody has on. */
	public static List<String> addosso(Player p) {
		List<String> out = new ArrayList<>();
		for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			ItemStack on = p.getItemBySlot(s);
			if (!on.isEmpty()) {
				out.add(BuiltInRegistries.ITEM.getKey(on.getItem()).getPath());
			}
		}
		return out;
	}

	/** What somebody has on is worth, in a case. The noise is always kept out; the rest only with its part of the module on. */
	public static int di(Player p, Caso what) {
		return what != Caso.RUMORE && !acceso() ? 0 : valore(addosso(p), what);
	}

	// ------------------------------------------------------------------ in the game

	static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((who, source, amount) -> {
			if (dentro || !(who instanceof ServerPlayer p)) {
				return true;
			}
			Caso what = caso(p, source);
			int worth = what == null ? 0 : di(p, what);
			if (worth <= 0) {
				return true;
			}
			dentro = true;
			try {
				p.hurtServer(p.level(), source, resta(amount, worth));
			} finally {
				dentro = false;
			}
			return false;
		});
		Usi.on((p, city, pos, state) -> {
			boolean may = Ferme.serve(p) && acceso();
			int given = 0;
			for (String thing : new String[] {ELMETTO, GIUBBOTTO}) {
				if (may && !ha(p, thing)) {
					Civili.dai(p, thing);
					given++;
				}
			}
			if (given > 0) {
				city.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 1);
			}
			p.sendOverlayMessage(Component.translatable(K + (!may ? "rastrelliera.no" : given > 0 ? "rastrelliera.presi" : "rastrelliera.hai")).withStyle(may ? ChatFormatting.WHITE : ChatFormatting.GRAY));
			return true;
		}, "rastrelliera_elmetti");
	}

	/** Which of the cases a hurt is, or null for all the others. */
	private static Caso caso(ServerPlayer p, DamageSource source) {
		if (source.is(DamageTypeTags.IS_FALL)) {
			return InCorso.occupato(p) || Terrequiete.dentro(Terrequiete.u(p.getX(), p.getZ()), Terrequiete.v(p.getX(), p.getZ())) ? Caso.CADUTA : null;
		}
		return source.is(DamageTypes.FLY_INTO_WALL) || source.is(DamageTypes.CRAMMING) || source.getDirectEntity() instanceof VehicleEntity ? Caso.URTO : null;
	}

	/** Whether somebody has a thing on or in their pockets. */
	static boolean ha(Player p, String thing) {
		Item what = BuiltInRegistries.ITEM.getValue(TrapaniIds.id(thing));
		return addosso(p).contains(thing) || p.getInventory().hasAnyMatching(s -> s.is(what));
	}

	/** The vest of who has been caught looks it, until it is washed. */
	static void macchia(Player p, boolean stained) {
		Item vest = BuiltInRegistries.ITEM.getValue(TrapaniIds.id(GIUBBOTTO));
		for (int k = -1; k < p.getInventory().getContainerSize(); k++) {
			ItemStack one = k < 0 ? p.getItemBySlot(EquipmentSlot.CHEST) : p.getInventory().getItem(k);
			if (!one.is(vest) || stained && k >= 0) {
				continue;
			}
			if (stained) {
				one.set(DataComponents.EQUIPPABLE, vestito(GIUBBOTTO + "_macchiato"));
			} else {
				one.set(DataComponents.EQUIPPABLE, vestito(GIUBBOTTO));
			}
		}
	}

	private static Equippable vestito(String look) {
		return Equippable.builder(EquipmentSlot.CHEST).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, TrapaniIds.id(look))).setDamageOnHurt(false).build();
	}
}
