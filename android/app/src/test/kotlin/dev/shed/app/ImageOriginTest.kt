package dev.shed.app

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageOriginTest {
	@Test fun imageCredentialsUseTheCompleteOrigin() {
		val server = "https://shed.example:443".toHttpUrl()
		assertTrue(Api.sameOrigin("https://shed.example/avatars/me".toHttpUrl(), server))
		assertFalse(Api.sameOrigin("http://shed.example/avatars/me".toHttpUrl(), server))
		assertFalse(Api.sameOrigin("https://shed.example:8443/avatars/me".toHttpUrl(), server))
		assertFalse(Api.sameOrigin("https://other.example/avatars/me".toHttpUrl(), server))
	}

	@Test fun redirectedImageDoesNotForwardAuthorizationToAnotherPort() {
		MockWebServer().use { shed ->
			MockWebServer().use { images ->
				shed.start()
				images.start()
				Api.current = Account(shed.url("/").toString(), "reviewer", "fixture")
				try {
					shed.enqueue(MockResponse.Builder().code(302).addHeader("Location", images.url("/avatar")).build())
					images.enqueue(MockResponse.Builder().body("image").build())
					Api.images.newCall(Request.Builder().url(shed.url("/avatar")).build()).execute().use { response ->
						assertTrue(response.isSuccessful)
					}
					assertEquals("token fixture", shed.takeRequest().headers["authorization"])
					assertNull(images.takeRequest().headers["authorization"])
				} finally {
					Api.current = null
				}
			}
		}
	}
}
