package com.veracode.verademo.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;

class SignedCookieTest {
	@Test
	void roundTripsThePayload() {
		String signed = SignedCookie.sign("admin");

		assertNotEquals("admin", signed);
		assertEquals("admin", SignedCookie.verify(signed));
	}

	@Test
	void rejectsAPayloadSwap() {
		String signed = SignedCookie.sign("admin");
		String tag = signed.substring(signed.lastIndexOf('|'));
		String forged = Base64.getUrlEncoder().withoutPadding()
				.encodeToString("attacker".getBytes(StandardCharsets.UTF_8)) + tag;

		assertNull(SignedCookie.verify(forged));
	}

	@Test
	void rejectsATamperedTag() {
		String signed = SignedCookie.sign("admin");
		String tampered = signed.substring(0, signed.length() - 1)
				+ (signed.endsWith("A") ? "B" : "A");

		assertNull(SignedCookie.verify(tampered));
	}

	@Test
	void rejectsValuesThatWereNeverSigned() {
		assertNull(SignedCookie.verify(null));
		assertNull(SignedCookie.verify(""));
		assertNull(SignedCookie.verify("admin"));
		// A serialised java.util.HashMap: what the old cookie format accepted.
		assertNull(SignedCookie.verify("rO0ABXNyABFqYXZhLnV0aWwuSGFzaE1hcAAAAAAAAAABAgAA"));
	}
}
