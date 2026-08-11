package com.veracode.verademo.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InputValidationTest {
	@Test
	void acceptsHostnamesAndAddresses() {
		assertTrue(InputValidation.isValidHost("localhost"));
		assertTrue(InputValidation.isValidHost("nationwide.com"));
		assertTrue(InputValidation.isValidHost("build-01.internal.example.org"));
		assertTrue(InputValidation.isValidHost("127.0.0.1"));
	}

	@Test
	void rejectsShellMetacharactersInPingTargets() {
		assertFalse(InputValidation.isValidHost("localhost; cat /etc/passwd"));
		assertFalse(InputValidation.isValidHost("localhost && id"));
		assertFalse(InputValidation.isValidHost("localhost|id"));
		assertFalse(InputValidation.isValidHost("$(id)"));
		assertFalse(InputValidation.isValidHost("`id`"));
		assertFalse(InputValidation.isValidHost("localhost\nid"));
		assertFalse(InputValidation.isValidHost(""));
		assertFalse(InputValidation.isValidHost(null));
	}

	@Test
	void onlyKnownFortuneDatabasesAreRunnable() {
		assertTrue(InputValidation.isKnownFortuneFile("literature"));
		assertFalse(InputValidation.isKnownFortuneFile("literature; id"));
		assertFalse(InputValidation.isKnownFortuneFile("/etc/passwd"));
		assertFalse(InputValidation.isKnownFortuneFile(null));
	}

	@Test
	void unknownSortsFallBackToTheDefault() {
		assertEquals("created_at DESC", InputValidation.blabberSortOrDefault("created_at DESC"));
		assertEquals("blab_name ASC", InputValidation.blabberSortOrDefault(null));
		assertEquals("blab_name ASC",
				InputValidation.blabberSortOrDefault("blab_name ASC; DROP TABLE users; --"));
		assertEquals("blab_name ASC",
				InputValidation.blabberSortOrDefault("(select 1 from users where 1=1)"));
	}

	@Test
	void resolvesNamesInsideTheDirectoryOnly(@TempDir File directory) throws IOException {
		Files.createFile(new File(directory, "admin.png").toPath());

		File resolved = InputValidation.resolveWithin(directory, "admin.png");
		assertNotNull(resolved);
		assertEquals(new File(directory, "admin.png").getCanonicalFile(), resolved);

		assertNull(InputValidation.resolveWithin(directory, "../secret.png"));
		assertNull(InputValidation.resolveWithin(directory, "../../etc/passwd"));
		assertNull(InputValidation.resolveWithin(directory, "/etc/passwd"));
		assertNull(InputValidation.resolveWithin(directory, "nested/admin.png"));
		assertNull(InputValidation.resolveWithin(directory, ""));
		assertNull(InputValidation.resolveWithin(directory, null));
	}

	@Test
	void onlyImageExtensionsSurviveUploadValidation() {
		assertEquals(".png", InputValidation.imageExtensionOf("photo.PNG"));
		assertEquals(".jpg", InputValidation.imageExtensionOf("C:\\\\Users\\\\dana\\\\photo.jpg"));
		assertNull(InputValidation.imageExtensionOf("shell.jsp"));
		assertNull(InputValidation.imageExtensionOf("photo.png.jsp"));
		assertNull(InputValidation.imageExtensionOf("noextension"));
		assertNull(InputValidation.imageExtensionOf(null));
	}
}
