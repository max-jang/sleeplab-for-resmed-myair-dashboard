package com.maxjang.myair.myair;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;

@Service
public class MyAirLoginService {

	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private final HttpClient httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(12))
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();

	private final ObjectMapper objectMapper;
	private final MyAirProperties properties;

	public MyAirLoginService(ObjectMapper objectMapper, MyAirProperties properties) {
		this.objectMapper = objectMapper;
		this.properties = properties;
	}

	/**
	 * myAir 모바일 앱과 같은 Okta PKCE 흐름으로 로그인한다.
	 *
	 * @param email 이메일
	 * @param password 비밀번호
	 * @return myAir 세션
	 */
	public MyAirSession login(String email, String password) {
		requireConfigured(properties.getAuthnUrl(), "MYAIR_AUTHN_URL");
		requireConfigured(properties.getAuthorizeUrl(), "MYAIR_AUTHORIZE_URL");
		requireConfigured(properties.getTokenUrl(), "MYAIR_TOKEN_URL");
		requireConfigured(properties.getClientId(), "MYAIR_CLIENT_ID");
		requireConfigured(properties.getRedirectUri(), "MYAIR_REDIRECT_URI");

		try {
			String sessionToken = authn(email, password);
			String codeVerifier = randomToken(48);
			String authorizationCode = authorizationCode(sessionToken, codeVerifier);
			JsonNode token = token(authorizationCode, codeVerifier);

			String accessToken = text(token, "access_token");
			if (!MyAirSession.hasText(accessToken)) {
				throw new LoginException("myAir token response did not include an access token.");
			}
			long expiresIn = number(token, "expires_in", 3600);
			return new MyAirSession(
					email,
					accessToken,
					text(token, "refresh_token"),
					text(token, "id_token"),
					Instant.now().plusSeconds(Math.max(60, expiresIn - 60)),
					Instant.now());
		}
		catch (IOException ex) {
			throw new LoginException("Could not reach myAir login.", ex);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new LoginException("myAir login was interrupted.", ex);
		}
	}

	private String authn(String email, String password) throws IOException, InterruptedException {
		String body = """
				{"context":{"deviceToken":"%s"},"options":{"multiOptionalFactorEnroll":false,"warnBeforePasswordExpired":false},"password":"%s","username":"%s"}""".formatted(
				jsonEscape(deviceToken()),
				jsonEscape(password),
				jsonEscape(email));

		HttpResponse<String> response = httpClient.send(
				HttpRequest.newBuilder(URI.create(properties.getAuthnUrl()))
						.timeout(Duration.ofSeconds(25))
							.header("accept", "application/json; charset=UTF-8")
							.header("content-type", "application/json; charset=UTF-8")
							.header("user-agent", userAgent())
							.header("accept-language", acceptLanguage())
							.POST(HttpRequest.BodyPublishers.ofString(body))
							.build(),
				HttpResponse.BodyHandlers.ofString());

		if (response.statusCode() < 200 || response.statusCode() >= 300) {
			throw new LoginException("myAir authn returned HTTP " + response.statusCode() + ": " + oktaError(response.body()));
		}
		JsonNode json = objectMapper.readTree(response.body());
		String status = text(json, "status");
		if (!"SUCCESS".equalsIgnoreCase(status)) {
			throw new LoginException("myAir login did not succeed. Status: " + valueOrDefault(status, "unknown"));
		}
		String sessionToken = text(json, "sessionToken");
		if (!MyAirSession.hasText(sessionToken)) {
			throw new LoginException("myAir authn response did not include a session token.");
		}
		return sessionToken;
	}

	private String authorizationCode(String sessionToken, String codeVerifier) throws IOException, InterruptedException {
		String state = randomToken(32);
		String nonce = randomToken(32);
		String url = properties.getAuthorizeUrl()
				+ "?code_challenge=" + encode(codeChallenge(codeVerifier))
				+ "&sessionToken=" + encode(sessionToken)
				+ "&scope=" + encode(valueOrDefault(properties.getScope(), "openid offline_access"))
				+ "&client_id=" + encode(properties.getClientId())
				+ "&code_challenge_method=S256"
				+ "&state=" + encode(state)
				+ "&nonce=" + encode(nonce)
				+ "&response_type=code"
				+ "&redirect_uri=" + encode(properties.getRedirectUri());

		HttpResponse<String> response = httpClient.send(
				HttpRequest.newBuilder(URI.create(url))
						.timeout(Duration.ofSeconds(25))
						.header("accept", "application/json; charset=UTF-8")
						.header("user-agent", userAgent())
						.header("accept-language", acceptLanguage())
						.GET()
						.build(),
				HttpResponse.BodyHandlers.ofString());

		if (response.statusCode() != 302 && response.statusCode() != 303) {
			throw new LoginException("myAir authorization returned HTTP " + response.statusCode());
		}
		String location = response.headers().firstValue("location")
				.orElseThrow(() -> new LoginException("myAir authorization response did not include a redirect."));
		String code = queryParam(location, "code");
		if (!MyAirSession.hasText(code)) {
			throw new LoginException("myAir authorization redirect did not include a code.");
		}
		return code;
	}

	private JsonNode token(String code, String codeVerifier) throws IOException, InterruptedException {
		String body = "client_id=" + encode(properties.getClientId())
				+ "&code=" + encode(code)
				+ "&redirect_uri=" + encode(properties.getRedirectUri())
				+ "&grant_type=authorization_code"
				+ "&code_verifier=" + encode(codeVerifier);

		HttpResponse<String> response = httpClient.send(
				HttpRequest.newBuilder(URI.create(properties.getTokenUrl()))
						.timeout(Duration.ofSeconds(25))
						.header("accept", "application/json; charset=UTF-8")
						.header("content-type", "application/x-www-form-urlencoded")
						.header("user-agent", userAgent())
						.header("accept-language", acceptLanguage())
						.POST(HttpRequest.BodyPublishers.ofString(body))
						.build(),
				HttpResponse.BodyHandlers.ofString());

		if (response.statusCode() < 200 || response.statusCode() >= 300) {
			throw new LoginException("myAir token endpoint returned HTTP " + response.statusCode());
		}
		return objectMapper.readTree(response.body());
	}

	private String userAgent() {
		return valueOrDefault(properties.getUserAgent(), "myAir/6464.33.354 CFNetwork/3886.100.1 Darwin/27.0.0");
	}

	private String acceptLanguage() {
		return valueOrDefault(properties.getAcceptLanguage(), "ko-KR,ko;q=0.9");
	}

	private String deviceToken() {
		String configured = properties.getDeviceToken();
		if (MyAirSession.hasText(configured)) {
			String normalized = configured.replace("-", "").trim();
			if (normalized.length() <= 32) {
				return normalized;
			}
		}
		return hexToken(16);
	}

	private static String codeChallenge(String codeVerifier) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
			return base64Url(digest);
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is not available.", ex);
		}
	}

	private static String randomToken(int bytes) {
		byte[] value = new byte[bytes];
		SECURE_RANDOM.nextBytes(value);
		return base64Url(value);
	}

	private static String hexToken(int bytes) {
		byte[] value = new byte[bytes];
		SECURE_RANDOM.nextBytes(value);
		StringBuilder builder = new StringBuilder(bytes * 2);
		for (byte item : value) {
			builder.append("%02X".formatted(item));
		}
		return builder.toString();
	}

	private static String base64Url(byte[] value) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
	}

	private static String text(JsonNode node, String field) {
		JsonNode value = node == null ? null : node.path(field);
		return value == null || value.isMissingNode() || value.isNull() ? null : value.asText();
	}

	private static long number(JsonNode node, String field, long fallback) {
		JsonNode value = node == null ? null : node.path(field);
		return value == null || !value.isNumber() ? fallback : value.asLong();
	}

	private static String queryParam(String uri, String name) {
		int queryStart = uri.indexOf('?');
		if (queryStart < 0 || queryStart == uri.length() - 1) {
			return null;
		}
		for (String pair : uri.substring(queryStart + 1).split("&")) {
			int equals = pair.indexOf('=');
			String key = equals < 0 ? pair : pair.substring(0, equals);
			if (name.equals(key)) {
				return equals < 0 ? "" : java.net.URLDecoder.decode(pair.substring(equals + 1), StandardCharsets.UTF_8);
			}
		}
		return null;
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	private static String jsonEscape(String value) {
		return value == null ? "" : value
				.replace("\\", "\\\\")
				.replace("\"", "\\\"")
				.replace("\n", "\\n")
				.replace("\r", "\\r");
	}

	private static String valueOrDefault(String value, String fallback) {
		return MyAirSession.hasText(value) ? value : fallback;
	}

	private String oktaError(String body) {
		try {
			JsonNode json = objectMapper.readTree(body);
			JsonNode causes = json.path("errorCauses");
			if (causes.isArray() && !causes.isEmpty()) {
				String cause = text(causes.get(0), "errorSummary");
				if (MyAirSession.hasText(cause)) {
					return cause;
				}
			}
			String summary = text(json, "errorSummary");
			return MyAirSession.hasText(summary) ? summary : "unknown error";
		}
		catch (RuntimeException ignored) {
			return "unparseable error response";
		}
	}

	private static void requireConfigured(String value, String name) {
		if (!MyAirSession.hasText(value)) {
			throw new LoginException(name + " is not configured.");
		}
	}
}
