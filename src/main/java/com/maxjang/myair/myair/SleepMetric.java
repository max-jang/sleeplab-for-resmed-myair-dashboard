package com.maxjang.myair.myair;

import java.time.Instant;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonAlias;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SleepMetric {

	@JsonAlias("Date")
	private LocalDate date;

	@JsonAlias("StartTime")
	private Instant startTime;

	@JsonAlias("EndTime")
	private Instant endTime;

	@JsonAlias("AverageLeak")
	private double averageLeak;

	@JsonAlias("MaskPairCount")
	private double maskPairCount;

	@JsonAlias("AveAhi")
	private double aveAhi;

	@JsonAlias("TotalHours")
	private double totalHours;

	private int sleepScore;
	private int usageScore;
	private int ahiScore;
	private int maskScore;
	private int leakScore;

	@JsonAlias("IsHighLeak")
	private boolean highLeak;

	@JsonAlias("IsLowCompliedTime")
	private boolean lowUsage;
}
