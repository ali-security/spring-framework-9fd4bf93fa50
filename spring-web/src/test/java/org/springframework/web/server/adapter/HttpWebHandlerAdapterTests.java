/*
 * Copyright 2002-2024 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.web.server.adapter;

import java.io.IOException;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import org.springframework.web.server.WebHandler;
import org.springframework.web.testfixture.http.server.reactive.MockServerHttpRequest;
import org.springframework.web.testfixture.http.server.reactive.MockServerHttpResponse;

/**
 * Unit tests for {@link HttpWebHandlerAdapter}.
 */
class HttpWebHandlerAdapterTests {

	@Test
	void disconnectedClientErrorAfterCommit() {
		testDisconnectedClientError("Broken pipe");
		testDisconnectedClientError("Connection reset by peer");
	}

	@Test
	void disconnectedClientErrorAfterCommitWithTurkishDefaultLocale() {
		Locale defaultLocale = Locale.getDefault();
		try {
			// "I".toLowerCase() yields a dotless "ı" in the Turkish locale
			Locale.setDefault(Locale.forLanguageTag("tr-TR"));

			testDisconnectedClientError("BROKEN PIPE");
		}
		finally {
			Locale.setDefault(defaultLocale);
		}
	}

	@Test
	void otherErrorAfterCommitIsPropagated() {
		WebHandler handler = exchange -> exchange.getResponse().setComplete()
				.then(Mono.error(new IOException("Unexpected failure")));
		HttpWebHandlerAdapter adapter = new HttpWebHandlerAdapter(handler);

		MockServerHttpRequest request = MockServerHttpRequest.get("/").build();
		MockServerHttpResponse response = new MockServerHttpResponse();

		StepVerifier.create(adapter.handle(request, response))
				.expectError(IOException.class)
				.verify();
	}

	private void testDisconnectedClientError(String message) {
		WebHandler handler = exchange -> exchange.getResponse().setComplete()
				.then(Mono.error(new IOException(message)));
		HttpWebHandlerAdapter adapter = new HttpWebHandlerAdapter(handler);

		MockServerHttpRequest request = MockServerHttpRequest.get("/").build();
		MockServerHttpResponse response = new MockServerHttpResponse();

		// A disconnected client after commit is recognized and not propagated
		StepVerifier.create(adapter.handle(request, response)).verifyComplete();
	}

}
