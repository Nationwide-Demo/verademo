package com.veracode.verademo.utils;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Tamper-evident cookie payloads.
 *
 * The remember-me cookie used to be a Base64-encoded Java object graph, which
 * {@code ObjectInputStream} would happily instantiate for any class on the classpath
 * (CWE-502). Cookies now carry plain text with an HMAC-SHA256 tag over it, so the server
 * only ever parses a value it signed itself.
 *
 * The key comes from {@code VERADEMO_COOKIE_KEY}. Without it a random key is generated per
 * process, which is safe but means remember-me cookies stop working after a restart.
 */
public final class SignedCookie {
	private static final String ALGORITHM = "HmacSHA256";
	private static final char SEPARATOR = '|';
	private static final byte[] KEY = resolveKey();

	private SignedCookie() {
	}

	public static String sign(String payload) {
		return base64(payload.getBytes(StandardCharsets.UTF_8)) + SEPARATOR + base64(tag(payload));
	}

	/**
	 * @return the payload when the value carries a valid signature, otherwise null.
	 */
	public static String verify(String signedValue) {
		if (signedValue == null) {
			return null;
		}
		int separator = signedValue.lastIndexOf(SEPARATOR);
		if (separator < 0) {
			return null;
		}
		byte[] payloadBytes;
		byte[] presentedTag;
		try {
			payloadBytes = Base64.getUrlDecoder().decode(signedValue.substring(0, separator));
			presentedTag = Base64.getUrlDecoder().decode(signedValue.substring(separator + 1));
		} catch (IllegalArgumentException notBase64) {
			return null;
		}
		String payload = new String(payloadBytes, StandardCharsets.UTF_8);
		// Constant-time comparison: a byte-by-byte one leaks the tag through timing.
		return MessageDigest.isEqual(tag(payload), presentedTag) ? payload : null;
	}

	private static byte[] tag(String payload) {
		try {
			Mac mac = Mac.getInstance(ALGORITHM);
			mac.init(new SecretKeySpec(KEY, ALGORITHM));
			return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
		} catch (NoSuchAlgorithmException | InvalidKeyException impossible) {
			throw new IllegalStateException("HmacSHA256 is always available", impossible);
		}
	}

	private static byte[] resolveKey() {
		String configured = System.getenv("VERADEMO_COOKIE_KEY");
		if (configured != null && !configured.isEmpty()) {
			return configured.getBytes(StandardCharsets.UTF_8);
		}
		byte[] random = new byte[32];
		new SecureRandom().nextBytes(random);
		return random;
	}

	private static String base64(byte[] value) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
	}
}
