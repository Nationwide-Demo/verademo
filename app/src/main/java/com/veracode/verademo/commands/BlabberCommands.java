package com.veracode.verademo.commands;

import java.sql.Connection;

/**
 * Maps the {@code command} request parameter to a command implementation.
 *
 * The blabbers page used to build a class name from the parameter and reflect on it, so any
 * class with a matching constructor could be instantiated (CWE-470). Only the commands
 * listed here are reachable now.
 */
public final class BlabberCommands {
	private BlabberCommands() {
	}

	/**
	 * @return the command, or null when the name is not one the page offers.
	 */
	public static BlabberCommand create(String command, Connection connect, String username) {
		if (command == null) {
			return null;
		}
		switch (command) {
			case "listen":
				return new ListenCommand(connect, username);
			case "ignore":
				return new IgnoreCommand(connect, username);
			case "removeAccount":
				return new RemoveAccountCommand(connect, username);
			default:
				return null;
		}
	}
}
