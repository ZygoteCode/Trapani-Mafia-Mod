package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * What one of the things of the catalogue carries with it (phase 29 [AR-2, AR-7, AR-19]): its number, by which it is written in the registers; how many are in it; whether it is in its case.
 *
 * @param matricola  0 when nobody has written it anywhere yet
 * @param vuoti      how many empty shells are still in the barrels, until one opens them
 * @param caricatore whether there is a magazine in it
 */
public record Carica(int matricola, int colpi, int vuoti, boolean custodia, boolean caricatore) {
	/** How it looks: in the hand ready, in its case, open with nothing, one or two in it, without its magazine. The models choose by it (tools/gen_armi.py). */
	public static final int PRONTA = 0, IN_CUSTODIA = 1, APERTA = 2, SENZA_CARICATORE = 5;

	public static final Carica NUOVA = new Carica(0, 0, 0, true, false);
	static final Codec<Carica> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("matricola", 0).forGetter(Carica::matricola), Codec.INT.optionalFieldOf("colpi", 0).forGetter(Carica::colpi),
			Codec.INT.optionalFieldOf("vuoti", 0).forGetter(Carica::vuoti), Codec.BOOL.optionalFieldOf("custodia", true).forGetter(Carica::custodia), Codec.BOOL.optionalFieldOf("caricatore", false).forGetter(Carica::caricatore)).apply(i, Carica::new));
	static final StreamCodec<RegistryFriendlyByteBuf, Carica> STREAM = StreamCodec.composite(ByteBufCodecs.VAR_INT, Carica::matricola, ByteBufCodecs.VAR_INT, Carica::colpi, ByteBufCodecs.VAR_INT, Carica::vuoti, ByteBufCodecs.BOOL, Carica::custodia, ByteBufCodecs.BOOL, Carica::caricatore, Carica::new);

	/** The three data of the things of the module; the second is also that of the boxes and of the magazines, their count. */
	static DataComponentType<Carica> DATO;
	static DataComponentType<Integer> CONTA, ASPETTO;

	static void register() {
		DATO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("arma_carica"), DataComponentType.<Carica>builder().persistent(CODEC).networkSynchronized(STREAM).ignoreSwapAnimation().build());
		CONTA = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("arma_colpi"), DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).ignoreSwapAnimation().build());
		ASPETTO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("arma_aspetto"), DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).ignoreSwapAnimation().build());
	}

	public Carica colpi(int n) {
		return new Carica(matricola, n, vuoti, custodia, caricatore);
	}

	/** One has gone. */
	public Carica parte() {
		return new Carica(matricola, Math.max(0, colpi - 1), vuoti + 1, custodia, caricatore);
	}

	/** Into its case, with nothing in it, or out of it. */
	public Carica custodia(boolean in) {
		return new Carica(matricola, 0, 0, in, false);
	}

	public Carica matricola(int n) {
		return new Carica(n, colpi, vuoti, custodia, caricatore);
	}

	/** A magazine in it, with so many; or none. */
	public Carica caricatore(boolean in, int n) {
		return new Carica(matricola, n, 0, custodia, in);
	}

	public Carica senzaVuoti() {
		return new Carica(matricola, colpi, 0, custodia, caricatore);
	}

	/** As it is stamped on it. */
	public String scritta() {
		return scritta(matricola);
	}

	public static String scritta(int number) {
		return number == 0 ? "—" : String.format(java.util.Locale.ROOT, "TP %04d-%02d", number / 100, number % 100);
	}

	// ------------------------------------------------------------------ on the things

	public static Carica di(ItemStack stack) {
		return stack.getOrDefault(DATO, NUOVA);
	}

	/** Writes it on the thing, with how it looks when nobody is loading it. */
	static void metti(ItemStack stack, Carica c) {
		stack.set(DATO, c);
		stack.set(ASPETTO, c.custodia ? IN_CUSTODIA : !c.caricatore && stack.getItem() instanceof ArmaItem gun && gun.arma().caricatore() ? SENZA_CARICATORE : PRONTA);
	}

	public static int aspetto(ItemStack stack) {
		return stack.getOrDefault(ASPETTO, IN_CUSTODIA);
	}

	/** How many are in a box or in a magazine. */
	public static int conta(ItemStack stack) {
		return stack.getOrDefault(CONTA, stack.getItem() instanceof ScatolaItem s ? s.scatola().colpi() : 0);
	}
}
