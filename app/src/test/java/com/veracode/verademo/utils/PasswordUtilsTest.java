package com.veracode.verademo.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordUtilsTest {
	/** md5("admin"), the hash shape every pre-migration account still holds. */
	private static final String LEGACY_ADMIN_MD5 = "21232F297A57A5A743894A0E4A801FC3";

	@Test
	void hashesAreBcryptAndSalted() {
		String first = PasswordUtils.hash("admin");
		String second = PasswordUtils.hash("admin");

		assertTrue(first.startsWith("$2a$12$"), first);
		assertNotEquals(first, second, "each hash must use a fresh salt");
		assertTrue(PasswordUtils.matches("admin", first));
		assertTrue(PasswordUtils.matches("admin", second));
	}

	@Test
	void rejectsTheWrongPassword() {
		assertFalse(PasswordUtils.matches("nimda", PasswordUtils.hash("admin")));
	}

	@Test
	void acceptsLegacyMd5HashesUntilTheyAreUpgraded() {
		assertTrue(PasswordUtils.matches("admin", LEGACY_ADMIN_MD5));
		assertTrue(PasswordUtils.matches("admin", LEGACY_ADMIN_MD5.toLowerCase()));
		assertFalse(PasswordUtils.matches("nimda", LEGACY_ADMIN_MD5));
	}

	@Test
	void reportsOnlyLegacyHashesAsNeedingUpgrade() {
		assertTrue(PasswordUtils.needsUpgrade(LEGACY_ADMIN_MD5));
		assertFalse(PasswordUtils.needsUpgrade(PasswordUtils.hash("admin")));
		assertFalse(PasswordUtils.needsUpgrade(null));
	}

	@Test
	void treatsMissingAndMalformedHashesAsNoMatch() {
		assertFalse(PasswordUtils.matches("admin", null));
		assertFalse(PasswordUtils.matches("admin", ""));
		assertFalse(PasswordUtils.matches("admin", "not-a-hash"));
		assertFalse(PasswordUtils.matches(null, PasswordUtils.hash("admin")));
	}

	@Test
	void legacyHashDetectionIgnoresNonHexOfTheSameLength() {
		String thirtyTwoNonHexCharacters = "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz";

		assertEquals(32, thirtyTwoNonHexCharacters.length());
		assertFalse(PasswordUtils.needsUpgrade(thirtyTwoNonHexCharacters));
	}
}
