package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.phone.Agenda;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * A paper printed on card (phase 29 [AR-4]): what it says is only what was true when it was printed. Nobody looks at it to know whether one may: they look in their own registers, so that it is worth nothing to copy it, to lend it or to keep one that
 * has been taken back.
 */
public final class CartaItem extends Item {
	/** What is printed: whose, its number, until which day. */
	public record Stampa(String nome, int numero, long al) {
		static final Codec<Stampa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("nome").forGetter(Stampa::nome), Codec.INT.fieldOf("numero").forGetter(Stampa::numero), Codec.LONG.fieldOf("al").forGetter(Stampa::al)).apply(i, Stampa::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Stampa> STREAM = StreamCodec.composite(ByteBufCodecs.stringUtf8(40), Stampa::nome, ByteBufCodecs.VAR_INT, Stampa::numero, ByteBufCodecs.VAR_LONG, Stampa::al, Stampa::new);
	}

	/** Which it is, by which its icon is chosen; and what is printed on it. */
	static DataComponentType<String> TIPO;
	static DataComponentType<Stampa> STAMPA;

	public CartaItem(Properties properties) {
		super(properties);
	}

	static void register() {
		TIPO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("carta_tipo"), DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.stringUtf8(32)).build());
		STAMPA = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("carta_stampa"), DataComponentType.<Stampa>builder().persistent(Stampa.CODEC).networkSynchronized(Stampa.STREAM).build());
	}

	static ItemStack di(Documento what, Documenti.Carta c, String name) {
		ItemStack out = new ItemStack(ArmiFeature.CARTA);
		out.set(TIPO, what.id());
		out.set(STAMPA, new Stampa(name.length() > 40 ? name.substring(0, 40) : name, c.numero(), c.al()));
		return out;
	}

	/** The receipt of a declaration [AR-17]: whose, which number, on which day. */
	static ItemStack ricevuta(String name, int number, long day) {
		ItemStack out = new ItemStack(ArmiFeature.CARTA);
		out.set(TIPO, RICEVUTA);
		out.set(STAMPA, new Stampa(name.length() > 40 ? name.substring(0, 40) : name, number, day));
		return out;
	}

	static final String RICEVUTA = "denuncia";

	@Override
	public Component getName(ItemStack stack) {
		String kind = stack.get(TIPO);
		return kind == null ? super.getName(stack) : Component.translatable("trapani_mafia.armi.documento." + kind);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		Stampa s = stack.get(STAMPA);
		if (s != null && RICEVUTA.equals(stack.get(TIPO))) {
			lines.accept(Component.literal(s.nome).withStyle(ChatFormatting.GRAY));
			lines.accept(Component.literal(Carica.scritta(s.numero)).withStyle(ChatFormatting.DARK_GRAY));
			lines.accept(Component.translatable("trapani_mafia.armi.dice.presentata", Agenda.data(s.al)).withStyle(ChatFormatting.DARK_GRAY));
		} else if (s != null) {
			lines.accept(Component.literal(s.nome).withStyle(ChatFormatting.GRAY));
			lines.accept(Component.translatable("trapani_mafia.armi.dice.numero", s.numero).withStyle(ChatFormatting.DARK_GRAY));
			lines.accept((s.al == Long.MAX_VALUE ? Component.translatable(PaginaDocumenti.K + "sempre") : Component.translatable("trapani_mafia.armi.dice.fino", Agenda.data(s.al - 1))).copy().withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
