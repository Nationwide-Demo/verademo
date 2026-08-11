package com.veracode.verademo.commands;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BlabberCommandsTest {
	@Test
	void resolvesTheCommandsTheUiOffers() {
		assertTrue(BlabberCommands.create("listen", null, "admin") instanceof ListenCommand);
		assertTrue(BlabberCommands.create("ignore", null, "admin") instanceof IgnoreCommand);
		assertTrue(BlabberCommands.create("removeAccount", null, "admin") instanceof RemoveAccountCommand);
	}

	@Test
	void refusesAnythingElse() {
		assertNull(BlabberCommands.create(null, null, "admin"));
		assertNull(BlabberCommands.create("", null, "admin"));
		assertNull(BlabberCommands.create("Listen", null, "admin"));
		// The old reflective dispatch would have loaded this from the request.
		assertNull(BlabberCommands.create("../../java/lang/Runtime", null, "admin"));
	}
}
