package io.github.joaorelvas.dms.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;

/**
 * Guarda ficheiros enviados pelos utilizadores no disco.
 *
 * - O nome em disco é gerado pelo servidor (UUID); o nome original só é
 *   guardado na base de dados para exibição — elimina path traversal.
 * - Só são aceites extensões da lista de cada categoria.
 * - Os ficheiros nunca são servidos diretamente: o download passa sempre por
 *   um endpoint que verifica permissões.
 */
@Service
public class StorageService {
	private static final Logger logger = LoggerFactory.getLogger(StorageService.class);

	public enum Category {
		SUBMISSION("submissions", Set.of("pdf", "zip", "rar", "7z", "tar", "gz", "doc", "docx", "txt", "md")),
		CORRECTION("corrections", Set.of("pdf")),
		RESOURCE("resources", Set.of("pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "txt", "md", "zip", "png", "jpg", "jpeg"));

		final String folder;
		final Set<String> extensions;

		Category(String folder, Set<String> extensions) {
			this.folder = folder;
			this.extensions = extensions;
		}
	}

	public record StoredFile(String storageKey, String originalName, long size) {}

	private final Path root;

	public StorageService(@Value("${app.storage.dir:uploads}") String dir) throws IOException {
		this.root = Path.of(dir).toAbsolutePath().normalize();
		for (Category c : Category.values()) {
			Files.createDirectories(root.resolve(c.folder));
		}
	}

	public StoredFile store(MultipartFile file, Category category) {
		if (file == null || file.isEmpty()) {
			throw new AppException(ErrorMessage.INVALID_FILE, "o ficheiro está vazio");
		}
		String original = sanitizeName(file.getOriginalFilename());
		String ext = extension(original);
		if (!category.extensions.contains(ext)) {
			throw new AppException(ErrorMessage.INVALID_FILE,
					"extensão ." + ext + " não permitida (permitidas: " + String.join(", ", category.extensions) + ")");
		}
		String key = category.folder + "/" + UUID.randomUUID() + "." + ext;
		Path target = resolve(key);
		try (InputStream in = file.getInputStream()) {
			Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			throw new IllegalStateException("Falha ao guardar ficheiro", e);
		}
		return new StoredFile(key, original, file.getSize());
	}

	public void delete(String storageKey) {
		if (storageKey == null || storageKey.isBlank()) return;
		try {
			Files.deleteIfExists(resolve(storageKey));
		} catch (IOException | AppException e) {
			logger.warn("Não foi possível apagar o ficheiro {}: {}", storageKey, e.getMessage());
		}
	}

	/** Resposta HTTP de download (attachment) para um ficheiro guardado. */
	public ResponseEntity<Resource> download(String storageKey, String downloadName) {
		if (storageKey == null) throw new AppException(ErrorMessage.NO_SUCH_FILE);
		Path path = resolve(storageKey);
		if (!Files.isRegularFile(path)) throw new AppException(ErrorMessage.NO_SUCH_FILE);
		String name = sanitizeName(downloadName);
		MediaType type = MediaTypeFactory.getMediaType(name).orElse(MediaType.APPLICATION_OCTET_STREAM);
		return ResponseEntity.ok()
				.contentType(type)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
				.header("X-Content-Type-Options", "nosniff")
				.body(new FileSystemResource(path));
	}

	private Path resolve(String storageKey) {
		Path p = root.resolve(storageKey).normalize();
		if (!p.startsWith(root)) {
			throw new AppException(ErrorMessage.NO_SUCH_FILE);
		}
		return p;
	}

	static String sanitizeName(String name) {
		if (name == null || name.isBlank()) return "ficheiro";
		String base = name.replace('\\', '/');
		base = base.substring(base.lastIndexOf('/') + 1);
		base = base.replaceAll("[\\p{Cntrl}\"<>|:*?]", "_").trim();
		if (base.isEmpty() || base.equals(".") || base.equals("..")) return "ficheiro";
		return base.length() > 150 ? base.substring(base.length() - 150) : base;
	}

	static String extension(String name) {
		int dot = name.lastIndexOf('.');
		return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
	}
}
