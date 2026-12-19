package it.trapanimafia.personaggi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** What a character is saying, above the head: the line in yellow and, when it has one, its translation underneath, in grey. */
public final class Fumetto {
	private static final double SEEN = 24;
	/** How much fits on a line, in characters. */
	private static final int WIDE = 46;

	private Component[] lines;
	private Component sub;

	/** Takes a text by its key, or nothing when the key is null. */
	void take(String key) {
		lines = null;
		sub = null;
		if (key == null) {
			return;
		}
		String said = Component.translatable(key).getString();
		java.util.List<Component> out = new java.util.ArrayList<>();
		StringBuilder row = new StringBuilder();
		for (String word : said.split(" ")) {
			if (row.length() + word.length() > WIDE && !row.isEmpty()) {
				out.add(Component.literal(row.toString()).withStyle(ChatFormatting.YELLOW));
				row.setLength(0);
			}
			row.append(row.isEmpty() ? "" : " ").append(word);
		}
		out.add(Component.literal(row.toString()).withStyle(ChatFormatting.YELLOW));
		lines = out.toArray(Component[]::new);
		String translated = Component.translatable(key + ".sub").getString();
		sub = translated.isBlank() || translated.equals(key + ".sub") ? null : Component.literal(translated).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
	}

	void submit(double high, int light, double distanceSq, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (lines == null || distanceSq > SEEN * SEEN) {
			return;
		}
		Vec3 anchor = new Vec3(0, high + 0.5, 0);
		int up = sub == null ? 0 : 10;
		for (int k = lines.length - 1; k >= 0; k--) {
			collector.submitNameTag(pose, anchor, -up, lines[k], false, light, camera);
			up += 10;
		}
		if (sub != null) {
			collector.submitNameTag(pose, anchor, 0, sub, false, light, camera);
		}
	}
}
