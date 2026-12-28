package com.kmgiefer.workbench.dataset;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import com.kmgiefer.workbench.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

/** The size limit is applied by the web server, so this needs a real one. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class UploadLimitTest {

	@LocalServerPort
	private int port;

	@Test
	void explainsThatAFileIsTooLarge() {
		var form = new LinkedMultiValueMap<String, Object>();
		form.add("file", new ByteArrayResource(new byte[12 * 1024 * 1024]) {
			@Override
			public String getFilename() {
				return "big.csv";
			}
		});

		String response = RestClient.create("http://localhost:" + port)
			.post()
			.uri("/api/datasets")
			.contentType(MediaType.MULTIPART_FORM_DATA)
			.body(form)
			.exchange((request, reply) -> reply.getStatusCode().value() + " "
					+ new String(reply.getBody().readAllBytes(), StandardCharsets.UTF_8));

		assertThat(response).startsWith("413")
			.contains("\"code\":\"FILE_TOO_LARGE\"")
			.contains("The file is too large. The limit is 10 MB.");
	}

}
