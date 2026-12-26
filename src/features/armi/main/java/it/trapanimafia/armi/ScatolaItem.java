package it.trapanimafia.armi;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** A box with a number on it (phase 29 [AR-7]): so many are left. Nothing is made and nothing is filled again at home: when it is empty it is gone, and the next one is bought. */
public final class ScatolaItem extends Item {
	private final String id;

	public ScatolaItem(Properties properties, String id) {
		super(properties);
		this.id = id;
	}

	public Catalogo.Scatola scatola() {
		return Catalogo.scatola(id);
	}

	/** Takes some out of a box; an empty one is thrown away. @return how many there were to take */
	static int prende(ItemStack box, int wanted) {
		int there = Carica.conta(box), took = Math.min(there, wanted);
		if (took >= there) {
			box.shrink(1);
		} else {
			box.set(Carica.CONTA, there - took);
		}
		return took;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return Carica.conta(stack) < scatola().colpi();
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13f * Carica.conta(stack) / scatola().colpi());
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return 0xD8B04E;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("trapani_mafia.armi.dice.scatola", Carica.conta(stack), scatola().colpi()).withStyle(ChatFormatting.GRAY));
	}
}
