package com.veracode.verademo.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.servlet.ServletContext;

import com.veracode.verademo.utils.InputValidation;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@Scope("request")
public class ToolsController {
	private static final Logger logger = LogManager.getLogger("VeraDemo:ToolsController");

	private static final long TIMEOUT_SECONDS = 5;

	@Autowired
	ServletContext context;

	@RequestMapping(value = "/tools", method = RequestMethod.GET)
	public String tools() {
		return "tools";
	}

	@RequestMapping(value = "/tools", method = RequestMethod.POST)
	public String tools(@RequestParam(value = "host", required = false) String host, @RequestParam(value = "fortunefile", required = false) String fortuneFile, Model model) {
		model.addAttribute("ping", host != null ? ping(host) : "");

		if (fortuneFile == null) {
			fortuneFile = "literature";
		}
		model.addAttribute("fortunes", fortune(fortuneFile));

		return "tools";
	}

	private String ping(String host) {
		if (!InputValidation.isValidHost(host)) {
			logger.warn("Rejected a ping target that is not a hostname or IPv4 address");
			return "Please enter a valid hostname or IP address.";
		}

		logger.info("Pinging: " + host);
		// ping is executed directly with an argument vector: there is no shell to
		// interpret ";", "&&" or backticks even if the validation above ever loosens.
		return run(Arrays.asList("ping", "-c1", host));
	}

	private String fortune(String fortuneFile) {
		if (!InputValidation.isKnownFortuneFile(fortuneFile)) {
			logger.warn("Rejected an unknown fortune database");
			return "";
		}

		return run(Arrays.asList("/bin/fortune", fortuneFile));
	}

	private String run(List<String> command) {
		StringBuilder output = new StringBuilder();
		try {
			ProcessBuilder builder = new ProcessBuilder(command);
			builder.redirectErrorStream(true);
			Process proc = builder.start();

			proc.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
			BufferedReader reader = new BufferedReader(
					new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8));

			String line;
			while ((line = reader.readLine()) != null) {
				output.append(line).append("\n");
			}
			reader.close();
			proc.destroy();
		} catch (IOException ex) {
			logger.error(ex);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			logger.error(ex);
		}

		return output.toString();
	}
}
