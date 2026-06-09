package com.maxjang.myair.myair;

import tools.jackson.databind.JsonNode;

import org.springframework.stereotype.Component;

@Component
public class MyAirProductClient {

	private static final String PATIENT_INFO_QUERY = """
			query GetPatientInfo {
			  getPatientWrapper {
			    __typename
			    patient {
			      __typename
			      firstName
			      startTherapyGroup
			    }
			    fgDevices {
			      __typename
			      deviceSeries
			      deviceFamily
			      lastSleepDataReportTime
			      manufacturer
			      imageUrl
			      localizedName
			    }
			  }
			}""";

	private final MyAirClient client;

	public MyAirProductClient(MyAirClient client) {
		this.client = client;
	}

	public ProductInfo fetchProduct(MyAirSession session) {
		if (session == null || !session.hasCredentials()) {
			throw new IllegalStateException("myAir login is required.");
		}

		JsonNode response = client.postGraphql(session, """
				{"extensions":{"clientLibrary":{"name":"apollo-ios","version":"2.1.0"}},"operationName":"GetPatientInfo","query":%s}""".formatted(quote(PATIENT_INFO_QUERY)));
		JsonNode device = first(response.path("data").path("getPatientWrapper").path("fgDevices"));
		String localizedName = text(device, "localizedName");
		String imageUrl = text(device, "imageUrl");
		String modelName = MyAirProperties.hasText(localizedName) ? localizedName : "ResMed myAir";
		return new ProductInfo(modelName, imageUrl);
	}

	private static JsonNode first(JsonNode array) {
		return array != null && array.isArray() && !array.isEmpty() ? array.get(0) : null;
	}

	private static String text(JsonNode node, String field) {
		JsonNode value = node == null ? null : node.path(field);
		return value == null || value.isMissingNode() || value.isNull() ? null : value.asText();
	}

	private static String quote(String value) {
		return "\"" + value
				.replace("\\", "\\\\")
				.replace("\"", "\\\"")
				.replace("\n", "\\n")
				.replace("\r", "\\r") + "\"";
	}
}
