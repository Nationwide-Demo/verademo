package com.veracode.verademo.utils;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;

/**
 * Reads and writes the remember-me cookie.
 *
 * The cookie holds only the username, signed with {@link SignedCookie}; the rest of the
 * user record is loaded from the database by the caller. Nothing from the request is
 * deserialised, so a forged cookie can neither impersonate a user nor construct objects.
 */
public class UserFactory {
	private static final String COOKIE_NAME = "user";

	private static final Logger logger = LogManager.getLogger("VeraDemo:UserFactory");

	/**
	 * @return the remembered username, or null when there is no valid cookie.
	 */
	public static String rememberedUsername(HttpServletRequest req) {
		Cookie cookie = getCookieFromRequestByName(req, COOKIE_NAME);

		if (cookie == null || cookie.getValue().isEmpty()) {
			logger.info("No user cookie");
			return null;
		}

		String username = SignedCookie.verify(cookie.getValue());
		if (username == null) {
			logger.warn("Discarding a user cookie with an invalid signature");
			return null;
		}
		return username;
	}

	private static Cookie getCookieFromRequestByName(HttpServletRequest req, String name) {
		if (req == null) {
			logger.info("No request");
			return null;
		}

		Cookie[] cookies = req.getCookies();

		if (cookies == null) {
			logger.info("No cookies");
			return null;
		}

		for (int i = 0; i < cookies.length; i++) {
			if (cookies[i].getName().equals(name)) {
				return cookies[i];
			}
		}
		return null;
	}

	public static HttpServletResponse updateInResponse(String username, HttpServletResponse response) {
		String value = username == null ? "" : SignedCookie.sign(username);
		Utils.setCookie(response, COOKIE_NAME, value);

		return response;
	}
}
