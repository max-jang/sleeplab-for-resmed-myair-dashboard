package com.maxjang.myair.myair;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Component;

@Component
public class MyAirClient {

	private static final String HISTORY_QUERY = """
			query GetHistory($startMonth: AWSDate!, $endMonth: AWSDate!, $lastEvaluatedSleepRecordKey: AWSJSON) {
			  getPatientWrapper {
			    __typename
			    sleepRecords(startMonth: $startMonth, endMonth: $endMonth, lastEvaluatedKey: $lastEvaluatedSleepRecordKey) {
			      __typename
			      items {
			        __typename
			        startDate
			        totalUsage
			        leakPercentile
			        ahi
			        maskPairCount
			        sleepScore
			        usageScore
			        ahiScore
			        maskScore
			        leakScore
			      }
			      lastEvaluatedKey
			    }
			  }
			}""";

	private final HttpClient httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.build();

	private final ObjectMapper objectMapper;
	private final MyAirProperties properties;

	public MyAirClient(ObjectMapper objectMapper, MyAirProperties properties) {
		this.objectMapper = objectMapper;
		this.properties = properties;
	}

	public boolean canFetch(MyAirSession session) {
		return hasCredentials(session) && MyAirProperties.hasText(properties.getApiKey());
	}

	public boolean hasCredentials(MyAirSession session) {
		return session != null && session.hasCredentials();
	}

	public String missingMetricSettings(MyAirSession session) {
		List<String> missing = new ArrayList<>();
		if (!hasCredentials(session)) {
			missing.add("accessToken");
		}
		if (!MyAirProperties.hasText(properties.getApiKey())) {
			missing.add("apiKey");
		}
		return String.join(", ", missing);
	}

	public List<SleepMetric> fetchMetrics(LocalDate since, LocalDate endDate, MyAirSession session) {
		if (!canFetch(session)) {
			throw new IllegalStateException("myAir API settings are incomplete: " + missingMetricSettings(session));
		}

		LocalDate startMonth = since.withDayOfMonth(1);
		LocalDate endMonth = endDate.withDayOfMonth(1);
		List<SleepMetric> metrics = new ArrayList<>();
		JsonNode lastEvaluatedKey = null;

		do {
			JsonNode response = postGraphql(session, historyBody(startMonth, endMonth, lastEvaluatedKey));
			JsonNode sleepRecords = response.path("data").path("getPatientWrapper").path("sleepRecords");
			for (JsonNode item : sleepRecords.path("items")) {
				SleepMetric metric = metric(item);
				if (metric.getDate() != null && !metric.getDate().isBefore(since) && !metric.getDate().isAfter(endDate)) {
					metrics.add(metric);
				}
			}
			lastEvaluatedKey = sleepRecords.path("lastEvaluatedKey");
		}
		while (lastEvaluatedKey != null && !lastEvaluatedKey.isNull() && !lastEvaluatedKey.isMissingNode());

		return metrics;
	}

	JsonNode postGraphql(MyAirSession session, String body) {
		requireConfigured(properties.getGraphqlUrl(), "MYAIR_GRAPHQL_URL");

		HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getGraphqlUrl()))
				.timeout(Duration.ofSeconds(25))
				.header("accept", "multipart/mixed;deferSpec=20220824,application/graphql-response+json,application/json")
				.header("authorization", "Bearer " + session.getAccessToken())
				.header("content-type", "application/json")
				.header("x-api-key", properties.getApiKey())
				.header("RMDProduct", valueOrDefault(properties.getProduct(), "myAir APAC"))
				.header("RMDCountry", valueOrDefault(properties.getCountry(), "KR"))
				.header("RMDLanguage", valueOrDefault(properties.getLanguage(), "ko"))
				.header("RMDTimeZone", valueOrDefault(properties.getTimeZone(), "Asia/Seoul"))
				.header("RMDAppVersion", valueOrDefault(properties.getAppVersion(), "5.0.1"))
				.header("RMDHandsetPlatform", valueOrDefault(properties.getHandsetPlatform(), "iOS"))
				.header("RMDHandsetOSVersion", valueOrDefault(properties.getHandsetOsVersion(), "iOS 27.0.0"))
				.header("RMDHandsetModel", valueOrDefault(properties.getHandsetModel(), "iPhone"))
				.header("RMDHandsetId", valueOrDefault(properties.getHandsetId(), "00000000-0000-0000-0000-000000000000"))
				.header("accept-language", valueOrDefault(properties.getAcceptLanguage(), "ko-KR,ko;q=0.9"))
				.header("user-agent", valueOrDefault(properties.getUserAgent(), "myAir/6464.33.354 CFNetwork/3886.100.1 Darwin/27.0.0"))
				.POST(HttpRequest.BodyPublishers.ofString(body))
				.build();

		try {
			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				throw new IllegalStateException("myAir GraphQL returned HTTP " + response.statusCode());
			}
			JsonNode json = objectMapper.readTree(response.body());
			JsonNode errors = json.path("errors");
			if (errors.isArray() && !errors.isEmpty()) {
				throw new IllegalStateException("myAir GraphQL returned errors: " + errors);
			}
			return json;
		}
		catch (IOException ex) {
			throw new IllegalStateException("myAir GraphQL response could not be parsed.", ex);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("myAir GraphQL request was interrupted.", ex);
		}
	}

	private String historyBody(LocalDate startMonth, LocalDate endMonth, JsonNode lastEvaluatedKey) {
		String variables = lastEvaluatedKey == null || lastEvaluatedKey.isMissingNode() || lastEvaluatedKey.isNull()
				? "\"variables\":{\"startMonth\":\"%s\",\"endMonth\":\"%s\"}".formatted(startMonth, endMonth)
				: "\"variables\":{\"startMonth\":\"%s\",\"endMonth\":\"%s\",\"lastEvaluatedSleepRecordKey\":%s}".formatted(
						startMonth,
						endMonth,
						lastEvaluatedKey);
		return """
				{"extensions":{"clientLibrary":{"name":"apollo-ios","version":"2.1.0"}},"operationName":"GetHistory","query":%s,%s}""".formatted(
				quote(HISTORY_QUERY),
				variables);
	}

	private SleepMetric metric(JsonNode item) {
		LocalDate date = parseDate(text(item, "startDate"));
		double totalMinutes = number(item, "totalUsage", 0);
		double leak = number(item, "leakPercentile", 0);
		double ahi = number(item, "ahi", 0);
		double maskPairCount = number(item, "maskPairCount", 0);
		int sleepScore = (int) Math.round(number(item, "sleepScore", 0));
		int usageScore = (int) Math.round(number(item, "usageScore", 0));
		int ahiScore = (int) Math.round(number(item, "ahiScore", 0));
		int maskScore = (int) Math.round(number(item, "maskScore", 0));
		int leakScore = (int) Math.round(number(item, "leakScore", 0));

		SleepMetric metric = new SleepMetric();
		metric.setDate(date);
		metric.setAverageLeak(round1(leak));
		metric.setAveAhi(round1(ahi));
		metric.setTotalHours(round1(totalMinutes / 60.0));
		metric.setMaskPairCount(maskPairCount);
		metric.setHighLeak(leak >= 24.0);
		metric.setLowUsage(totalMinutes < 240.0);
		metric.setSleepScore(sleepScore);
		metric.setUsageScore(usageScore);
		metric.setAhiScore(ahiScore);
		metric.setMaskScore(maskScore);
		metric.setLeakScore(leakScore);
		return metric;
	}

	private static LocalDate parseDate(String value) {
		return MyAirProperties.hasText(value) ? LocalDate.parse(value) : null;
	}

	private static String text(JsonNode node, String field) {
		JsonNode value = node == null ? null : node.path(field);
		return value == null || value.isMissingNode() || value.isNull() ? null : value.asText();
	}

	private static double number(JsonNode node, String field, double fallback) {
		JsonNode value = node == null ? null : node.path(field);
		return value == null || !value.isNumber() ? fallback : value.asDouble();
	}

	private static double round1(double value) {
		return Math.round(value * 10.0) / 10.0;
	}

	private static String quote(String value) {
		return "\"" + value
				.replace("\\", "\\\\")
				.replace("\"", "\\\"")
				.replace("\n", "\\n")
				.replace("\r", "\\r") + "\"";
	}

	private static String valueOrDefault(String value, String fallback) {
		return MyAirProperties.hasText(value) ? value : fallback;
	}

	private static void requireConfigured(String value, String name) {
		if (!MyAirProperties.hasText(value)) {
			throw new IllegalStateException(name + " is not configured.");
		}
	}
}
