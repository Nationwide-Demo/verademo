package com.veracode.verademo.utils;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validation for request parameters that reach a shell, a file path or a SQL fragment.
 *
 * Everything here rejects rather than sanitises: the accepted shapes are narrow enough to
 * enumerate, and silently rewriting an attacker-controlled value tends to leave a bypass.
 */
public final class InputValidation {
	/** Hostname (RFC 1123) or IPv4 literal. No shell metacharacters can survive this. */
	private static final Pattern HOST = Pattern
			.compile("^(?=.{1,253}$)[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?" + "(\\.[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$");

	/** The fortune databases installed in the image. */
	private static final Set<String> FORTUNE_FILES = Collections.unmodifiableSet(new LinkedHashSet<String>(
			Arrays.asList("literature", "riddles", "science", "wisdom", "computers")));

	/** Sort options the blabbers page offers, mapped to the SQL they are allowed to emit. */
	private static final Set<String> BLABBER_SORTS = Collections.unmodifiableSet(new LinkedHashSet<String>(
			Arrays.asList(
					"blab_name ASC",
					"blab_name DESC",
					"username ASC",
					"username DESC",
					"created_at ASC",
					"created_at DESC",
					"listeners ASC",
					"listeners DESC",
					"listening ASC",
					"listening DESC")));

	private static final List<String> IMAGE_EXTENSIONS = Collections
			.unmodifiableList(Arrays.asList(".png", ".jpg", ".jpeg", ".gif"));

	private InputValidation() {
	}

	public static boolean isValidHost(String host) {
		return host != null && HOST.matcher(host).matches();
	}

	public static boolean isKnownFortuneFile(String fortuneFile) {
		return FORTUNE_FILES.contains(fortuneFile);
	}

	/**
	 * @return the requested sort if the UI offers it, otherwise the default. The result is
	 *         interpolated into an ORDER BY clause, which a bind parameter cannot express.
	 */
	public static String blabberSortOrDefault(String sort) {
		return BLABBER_SORTS.contains(sort) ? sort : "blab_name ASC";
	}

	public static boolean isAllowedImageExtension(String extension) {
		return extension != null && IMAGE_EXTENSIONS.contains(extension.toLowerCase());
	}

	/**
	 * Resolves {@code name} inside {@code directory}, rejecting anything that escapes it
	 * (`../`, an absolute path, or a symlink pointing outside).
	 *
	 * @return the resolved file, or null when the name is not confined to the directory.
	 */
	public static File resolveWithin(File directory, String name) {
		if (name == null || name.isEmpty() || name.indexOf('\0') >= 0) {
			return null;
		}
		try {
			File base = directory.getCanonicalFile();
			File resolved = new File(base, name).getCanonicalFile();
			File parent = resolved.getParentFile();
			return parent != null && parent.equals(base) ? resolved : null;
		} catch (IOException cannotResolve) {
			return null;
		}
	}

	/**
	 * @return the lowercase extension of an uploaded filename, including the dot, or null
	 *         when the name has no extension or is not a plain filename.
	 */
	public static String imageExtensionOf(String originalFilename) {
		if (originalFilename == null) {
			return null;
		}
		String name = new File(originalFilename.replace('\\', '/')).getName();
		int dot = name.lastIndexOf('.');
		if (dot < 1 || dot == name.length() - 1) {
			return null;
		}
		String extension = name.substring(dot).toLowerCase();
		return isAllowedImageExtension(extension) ? extension : null;
	}
}
