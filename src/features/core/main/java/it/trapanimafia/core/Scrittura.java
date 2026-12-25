package it.trapanimafia.core;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * How the mod writes its own files (phase 14 [NC3-342]): beside, whole, then in the place of the old one in one move, so that a computer that goes off in the middle leaves either the old file or the new
 * one, never half of one; the one before is kept as a copy.
 */
public final class Scrittura {
	private Scrittura() {
	}

	public static void testo(Path file, String text) throws IOException {
		dati(file, text.getBytes(StandardCharsets.UTF_8));
	}

	public static void dati(Path file, byte[] bytes) throws IOException {
		Path dir = file.toAbsolutePath().getParent(), part = file.resolveSibling(file.getFileName() + ".nuovo"), before = copia(file);
		Files.createDirectories(dir);
		try (FileChannel out = FileChannel.open(part, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
			java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(bytes);
			while (b.hasRemaining()) {
				out.write(b);
			}
			out.force(true);
		}
		if (Files.exists(file)) {
			Files.copy(file, before, StandardCopyOption.REPLACE_EXISTING);
		}
		try {
			Files.move(part, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	/** Where the copy of the one before is. */
	public static Path copia(Path file) {
		return file.resolveSibling(file.getFileName() + ".prima");
	}
}
