package com.veracode.verademo.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import javax.xml.bind.DatatypeConverter;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing.
 *
 * New passwords are hashed with bcrypt. Accounts created before this change hold an
 * unsalted MD5 hash, so {@link #matches} still accepts those and {@link #needsUpgrade}
 * reports them, which lets the login path re-hash a password it has just verified. Once
 * every account has logged in once the MD5 branch is dead code and can be deleted.
 */
public final class PasswordUtils {
	private static final int BCRYPT_COST = 12;
	private static final int MD5_HEX_LENGTH = 32;

	private PasswordUtils() {
	}

	public static String hash(String password) {
		return BCrypt.hashpw(password, BCrypt.gensalt(BCRYPT_COST));
	}

	public static boolean matches(String password, String storedHash) {
		if (password == null || storedHash == null || storedHash.isEmpty()) {
			return false;
		}
		if (isLegacyMd5(storedHash)) {
			return MessageDigest.isEqual(
					md5(password).getBytes(java.nio.charset.StandardCharsets.US_ASCII),
					storedHash.toUpperCase().getBytes(java.nio.charset.StandardCharsets.US_ASCII));
		}
		try {
			return BCrypt.checkpw(password, storedHash);
		} catch (IllegalArgumentException notABcryptHash) {
			return false;
		}
	}

	/**
	 * True when the stored hash is an old MD5 one and should be replaced with bcrypt.
	 */
	public static boolean needsUpgrade(String storedHash) {
		return storedHash != null && isLegacyMd5(storedHash);
	}

	private static boolean isLegacyMd5(String storedHash) {
		if (storedHash.length() != MD5_HEX_LENGTH) {
			return false;
		}
		for (int i = 0; i < storedHash.length(); i++) {
			char character = storedHash.charAt(i);
			boolean hex = (character >= '0' && character <= '9')
					|| (character >= 'a' && character <= 'f')
					|| (character >= 'A' && character <= 'F');
			if (!hex) {
				return false;
			}
		}
		return true;
	}

	private static String md5(String value) {
		try {
			MessageDigest digest = MessageDigest.getInstance("MD5");
			digest.update(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
			return DatatypeConverter.printHexBinary(digest.digest());
		} catch (NoSuchAlgorithmException impossible) {
			throw new IllegalStateException("MD5 is always available", impossible);
		}
	}
}
