package com.maxjang.myair.myair;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigurationProperties(prefix = "myair.api")
public class MyAirProperties {

	private String authnUrl;
	private String authorizeUrl;
	private String tokenUrl;
	private String graphqlUrl;
	private String clientId;
	private String redirectUri;
	private String scope;
	private String country;
	private String language;
	private String product;
	private String appVersion;
	private String deviceToken;
	private String handsetId;
	private String handsetModel;
	private String handsetPlatform;
	private String handsetOsVersion;
	private String acceptLanguage;
	private String timeZone;
	private String apiKey;
	private String userAgent;

	/**
	 * 문자열 존재 여부 확인
	 *
	 * @param value 대상 문자열
	 * @return 존재 여부
	 */
	public static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
