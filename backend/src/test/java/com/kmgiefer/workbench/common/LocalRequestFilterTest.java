package com.kmgiefer.workbench.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.kmgiefer.workbench.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class LocalRequestFilterTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private Environment environment;

	@ParameterizedTest
	@ValueSource(strings = { "localhost", "LOCALHOST:3000", "127.0.0.1:8080" })
	void answersToLocalNames(String host) {
		assertThat(mvc.get().uri("/api/tags").header("Host", host)).hasStatusOk();
	}

	/** After DNS rebinding, a page on another site can read responses, but it still sends its own name. */
	@ParameterizedTest
	@ValueSource(strings = { "evil.example", "localhost.evil.example:3000", "192.168.1.20:8080" })
	void refusesOtherNames(String host) {
		assertRefused(mvc.get().uri("/api/tags").header("Host", host).exchange());
	}

	/** "same-site" includes other programs on this computer, such as a page on another port. */
	@ParameterizedTest
	@ValueSource(strings = { "cross-site", "same-site" })
	void refusesChangesSentByOtherSites(String site) {
		assertRefused(createTag(site));
	}

	@ParameterizedTest
	@ValueSource(strings = { "same-origin", "none" })
	void acceptsChangesFromTheAppItself(String site) {
		assertThat(createTag(site)).hasStatus(HttpStatus.CREATED);
	}

	/** Safari before 16.4 sends Origin but not Sec-Fetch-Site. "null" comes from sandboxed pages. */
	@ParameterizedTest
	@CsvSource({ "http://localhost:3000, 201", "https://evil.example, 403", "http://localhost:4000, 403",
			"'null', 403" })
	void checksTheOriginInOlderBrowsers(String origin, int status) {
		assertThat(mvc.post()
			.uri("/api/tags")
			.header("Host", "localhost:3000")
			.header("Origin", origin)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"name\":\"filter-test\",\"color\":\"BLUE\"}")).hasStatus(status);
	}

	@Test
	void acceptsChangesFromToolsThatAreNotBrowsers() {
		assertThat(createTag(null)).hasStatus(HttpStatus.CREATED);
	}

	@Test
	void allowsLinksFromOtherSites() {
		assertThat(mvc.get().uri("/api/tags").header("Sec-Fetch-Site", "cross-site")).hasStatusOk();
	}

	@Test
	void listensOnThisComputerOnly() {
		assertThat(environment.getProperty("server.address")).isEqualTo("127.0.0.1");
	}

	private MvcTestResult createTag(String site) {
		var request = mvc.post()
			.uri("/api/tags")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"name\":\"filter-test\",\"color\":\"BLUE\"}");
		return (site == null ? request : request.header("Sec-Fetch-Site", site)).exchange();
	}

	private static void assertRefused(MvcTestResult result) {
		assertThat(result).hasStatus(HttpStatus.FORBIDDEN).hasContentTypeCompatibleWith("application/problem+json");
		assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("FORBIDDEN");
	}

}
