const state = {
	charts: {},
	metrics: [],
	response: null,
	product: null
};

const labels = document.body.dataset;
const locale = document.documentElement.lang || 'en';

document.addEventListener('DOMContentLoaded', () => {
	applyStoredTheme();
	applyTherapyDateDefaults();
	registerChartPlugins();
	document.getElementById('languageSelect').addEventListener('change', changeLanguage);
	document.getElementById('refreshButton').addEventListener('click', loadDashboard);
	document.getElementById('sidebarToggle').addEventListener('click', toggleSidebar);
	document.getElementById('syncHintButton').addEventListener('click', toggleSyncHint);
	document.querySelectorAll('.tab-button').forEach((button) => button.addEventListener('click', activateTab));
	document.querySelectorAll('.side-button[data-side-target]').forEach((button) => button.addEventListener('click', activateSideNav));
	loadDashboard();
});

async function loadDashboard() {
	setRefreshLoading(true);
	if (!state.response) {
		showDashboardSkeleton();
	}
	try {
		await Promise.all([loadProduct(), loadMetrics()]);
		renderProduct();
	}
	finally {
		setRefreshLoading(false);
	}
}

async function loadProduct() {
	try {
		const response = await fetch('/api/product');
		if (!response.ok) {
			if (response.status === 401) {
				window.location.href = '/auth/login';
				return;
			}
			throw new Error(await errorMessage(response));
		}
		state.product = await response.json();
	}
	catch (error) {
		showDashboardError(error.message);
		console.error(error);
	}
}

async function loadMetrics() {
	const since = document.getElementById('sinceInput').value;
	const endDate = document.getElementById('endDateInput').value;
	const query = new URLSearchParams({ since, endDate });

	try {
		const response = await fetch(`/api/metrics?${query.toString()}`);
		if (!response.ok) {
			if (response.status === 401) {
				window.location.href = '/auth/login';
				return;
			}
			throw new Error(await errorMessage(response));
		}
		state.response = await response.json();
		state.metrics = state.response.metrics || [];
		clearDashboardError();
		renderDashboard();
	}
	catch (error) {
		const sourceBadge = document.getElementById('sourceBadge');
		sourceBadge.textContent = `${labels.error} ${error.message}`;
		sourceBadge.title = error.message;
		showDashboardError(error.message);
		showDashboardContent();
		console.error(error);
	}
}

async function errorMessage(response) {
	try {
		const body = await response.json();
		return body.message || `HTTP ${response.status}`;
	}
	catch (error) {
		return `HTTP ${response.status}`;
	}
}

function renderProduct() {
	const product = state.product || {};
	const deviceImage = document.getElementById('deviceImage');
	const deviceFallback = document.getElementById('deviceFallback');
	document.getElementById('deviceModel').textContent = product.modelName || 'ResMed myAir';
	if (product.imageUrl) {
		deviceImage.src = product.imageUrl;
		deviceImage.hidden = false;
		deviceFallback.hidden = true;
	}
	else {
		deviceImage.removeAttribute('src');
		deviceImage.hidden = true;
		deviceFallback.hidden = false;
	}
}

function renderDashboard() {
	showDashboardContent();
	const summary = state.response.summary;
	const score = Math.round(summary.averageSleepScore || averageMetricValue(state.metrics, metricSleepScore));
	document.getElementById('avgAhi').textContent = fixed(summary.averageAhi);
	document.getElementById('avgHours').textContent = `${fixed(summary.averageHours)}h`;
	document.getElementById('avgHoursCard').classList.toggle('is-compliant', Number(summary.averageHours) >= 2);
	document.getElementById('totalHours').textContent = `${fixed(state.metrics.reduce((total, metric) => total + metricHours(metric), 0))}h`;
	document.getElementById('avgLeak').textContent = `${fixed(summary.averageLeak)}`;
	document.getElementById('usageScoreAvg').textContent = fixed(summary.averageUsageScore);
	document.getElementById('maskScoreAvg').textContent = fixed(summary.averageMaskScore);
	document.getElementById('leakScoreAvg').textContent = fixed(summary.averageLeakScore);
	document.getElementById('scoreValue').textContent = score;
	document.getElementById('scoreRing').style.setProperty('--meter', `${score}%`);
	document.getElementById('ahiRing').style.setProperty('--meter', `${Math.max(0, 100 - Math.min(summary.averageAhi * 10, 100))}%`);
	document.getElementById('leakBar').style.width = `${Math.min(summary.averageLeak * 1.6, 100)}%`;

	document.getElementById('sourceBadge').textContent = `${labels.labelSource}: ${labels.sourceApi}`;

	renderTable();
	renderCharts();
	renderProduct();
	resizeCharts();
}

function showDashboardError(message) {
	const error = document.getElementById('dashboardError');
	if (!error) {
		return;
	}
	error.textContent = `${labels.error} ${message}`;
	error.hidden = false;
}

function clearDashboardError() {
	const error = document.getElementById('dashboardError');
	if (!error) {
		return;
	}
	error.textContent = '';
	error.hidden = true;
}

function showDashboardSkeleton() {
	document.getElementById('dashboardSkeleton').hidden = false;
	document.getElementById('dashboardConsole').hidden = true;
}

function showDashboardContent() {
	document.getElementById('dashboardSkeleton').hidden = true;
	document.getElementById('dashboardConsole').hidden = false;
}

function setRefreshLoading(loading) {
	const button = document.getElementById('refreshButton');
	button.classList.toggle('is-loading', loading);
	button.disabled = loading;
}

function renderCharts() {
	if (typeof Chart === 'undefined') {
		throw new Error('Chart.js is not loaded.');
	}
	Object.values(state.charts).forEach((chart) => chart.destroy());
	state.charts = {};

	const metrics = state.metrics;
	const dates = metrics.map((item) => formatDate(metricDate(item)));
	const colors = getChartColors();
	const scores = metrics.map((item) => nightlyScore(item));

	state.charts.hours = new Chart(document.getElementById('hoursChart'), {
		type: 'bar',
		data: {
			labels: dates,
			datasets: [
				{
					label: labels.labelHours,
					data: metrics.map((item) => metricHours(item)),
					backgroundColor: metrics.map((item) => metricHours(item) >= 4 ? colors.blue : colors.gold),
					borderRadius: 4,
					maxBarThickness: 26
				}
			]
		},
		options: chartOptions({ scales: { y: axisOptions(colors, true) } })
	});

	state.charts.trend = new Chart(document.getElementById('trendChart'), {
		type: 'bar',
		data: {
			labels: dates,
			datasets: [
				{
					label: labels.labelAhi,
					data: metrics.map((item) => metricAhi(item)),
					backgroundColor: colors.mint,
					borderRadius: 4,
					maxBarThickness: 22
				},
				{
					label: labels.labelLeak,
					data: metrics.map((item) => metricLeak(item)),
					type: 'line',
					borderColor: colors.coral,
					backgroundColor: colors.coralSoft,
					tension: 0.38,
					pointRadius: 2,
					yAxisID: 'y1'
				}
			]
		},
		options: chartOptions({
			scales: {
				y: axisOptions(colors, true),
				y1: { ...axisOptions(colors, true), position: 'right', grid: { drawOnChartArea: false } }
			}
		})
	});

	state.charts.leak = new Chart(document.getElementById('leakChart'), {
		type: 'line',
		data: {
			labels: dates,
			datasets: [
				{
					label: labels.labelLeak,
					data: metrics.map((item) => metricLeak(item)),
					borderColor: colors.coral,
					backgroundColor: gradient('leakChart', colors.coral),
					fill: true,
					tension: 0.42,
					pointRadius: 2
				}
			]
		},
		options: chartOptions({ scales: { y: axisOptions(colors, true) } })
	});

	state.charts.score = new Chart(document.getElementById('scoreChart'), {
		type: 'line',
		data: {
			labels: dates,
			datasets: [
				{
					label: labels.labelScore,
					data: scores,
					borderColor: colors.mint,
					backgroundColor: gradient('scoreChart', colors.mint),
					fill: true,
					tension: 0.38,
					pointRadius: 2
				}
			]
		},
		options: chartOptions({ scales: { y: { ...axisOptions(colors, true), max: 100 } } })
	});

	state.charts.scoreBreakdown = new Chart(document.getElementById('scoreBreakdownChart'), {
		type: 'line',
		data: {
			labels: dates,
			datasets: [
				{
					label: labels.labelUsageScore,
					data: metrics.map((item) => metricUsageScore(item)),
					borderColor: colors.blue,
					backgroundColor: colors.blue,
					tension: 0.36,
					pointRadius: 2
				},
				{
					label: labels.labelAhiScore,
					data: metrics.map((item) => metricAhiScore(item)),
					borderColor: colors.mint,
					backgroundColor: colors.mint,
					tension: 0.36,
					pointRadius: 2
				},
				{
					label: labels.labelMaskScore,
					data: metrics.map((item) => metricMaskScore(item)),
					borderColor: colors.gold,
					backgroundColor: colors.gold,
					tension: 0.36,
					pointRadius: 2
				},
				{
					label: labels.labelLeakScore,
					data: metrics.map((item) => metricLeakScore(item)),
					borderColor: colors.coral,
					backgroundColor: colors.coral,
					tension: 0.36,
					pointRadius: 2
				}
			]
		},
		options: chartOptions({
			scales: {
				y: { ...axisOptions(colors, true), max: 100 }
			}
		})
	});

	state.charts.maskPair = new Chart(document.getElementById('maskPairChart'), {
		type: 'line',
		data: {
			labels: dates,
			datasets: [
				{
					label: labels.labelMaskPairCount,
					data: metrics.map((item) => metricMaskPairCount(item)),
					borderColor: colors.blue,
					backgroundColor: gradient('maskPairChart', colors.blue),
					fill: true,
					tension: 0.34,
					pointRadius: 3
				}
			]
		},
		options: chartOptions({ scales: { y: axisOptions(colors, true) } })
	});
}

function renderTable() {
	const body = document.getElementById('metricsBody');
	body.replaceChildren();

	if (state.metrics.length === 0) {
		const row = document.createElement('tr');
		const cell = document.createElement('td');
		cell.colSpan = 8;
		cell.textContent = labels.empty;
		row.append(cell);
		body.append(row);
		return;
	}

	for (const metric of state.metrics.slice(-8).reverse()) {
		const row = document.createElement('tr');
		row.append(
			cell(formatDate(metricDate(metric))),
			scoreCell(nightlyScore(metric)),
			unitCell(fixed(metricAhi(metric)), 'events/hr'),
			unitCell(formatHours(metricHours(metric)), 'hrs'),
			scoreCell(metricUsageScore(metric)),
			scoreCell(metricMaskScore(metric)),
			scoreCell(metricLeakScore(metric)),
			unitCell(fixed(metricLeak(metric)), 'L/min')
		);
		body.append(row);
	}
}

function cell(value) {
	const element = document.createElement('td');
	element.textContent = value;
	return element;
}

function scoreCell(value) {
	const element = document.createElement('td');
	const wrapper = document.createElement('span');
	wrapper.className = `score-dot ${scoreTone(value)}`;
	wrapper.textContent = Number.isFinite(Number(value)) ? Math.round(Number(value)) : value;
	element.append(wrapper);
	return element;
}

function unitCell(value, unit) {
	const element = document.createElement('td');
	const wrapper = document.createElement('span');
	wrapper.className = 'unit-value';
	wrapper.innerHTML = `<b></b><small></small>`;
	wrapper.querySelector('b').textContent = value;
	wrapper.querySelector('small').textContent = ` ${unit}`;
	element.append(wrapper);
	return element;
}

function scoreTone(value) {
	const score = Number(value || 0);
	if (score >= 80) {
		return 'is-good';
	}
	if (score >= 60) {
		return 'is-ok';
	}
	return 'is-low';
}

function nightlyScore(metric) {
	const myAirScore = metricSleepScore(metric);
	if (Number.isFinite(myAirScore) && myAirScore > 0) {
		return myAirScore;
	}
	return Math.max(0, Math.min(100, metricUsageScore(metric) + metricAhiScore(metric) + metricMaskScore(metric) + metricLeakScore(metric)));
}

function metricDate(metric) {
	return metric.date ?? metric.Date;
}

function metricAhi(metric) {
	return Number(metric.aveAhi ?? metric.AveAhi ?? 0);
}

function metricLeak(metric) {
	return Number(metric.averageLeak ?? metric.AverageLeak ?? 0);
}

function metricHours(metric) {
	return Number(metric.totalHours ?? metric.TotalHours ?? 0);
}

function metricSleepScore(metric) {
	return Number(metric.sleepScore ?? metric.SleepScore ?? 0);
}

function metricUsageScore(metric) {
	return Number(metric.usageScore ?? metric.UsageScore ?? 0);
}

function metricAhiScore(metric) {
	return Number(metric.ahiScore ?? metric.AhiScore ?? 0);
}

function metricMaskScore(metric) {
	return Number(metric.maskScore ?? metric.MaskScore ?? 0);
}

function metricLeakScore(metric) {
	return Number(metric.leakScore ?? metric.LeakScore ?? 0);
}

function metricMaskPairCount(metric) {
	return Number(metric.maskPairCount ?? metric.MaskPairCount ?? 0);
}

function averageMetricValue(metrics, getter) {
	if (!metrics.length) {
		return 0;
	}
	return metrics.reduce((total, metric) => total + getter(metric), 0) / metrics.length;
}

function chartOptions(overrides = {}) {
	const colors = getChartColors();
	return {
		responsive: true,
		maintainAspectRatio: false,
		plugins: {
			legend: {
				position: 'bottom',
				labels: {
					color: colors.muted,
					usePointStyle: true,
					boxWidth: 8,
					padding: 12
				}
			},
			tooltip: {
				backgroundColor: colors.tooltip,
				titleColor: colors.valueLabelText,
				bodyColor: colors.valueLabelText,
				borderColor: colors.line,
				borderWidth: 1,
				padding: 10
			},
			valueLabels: {
				color: colors.valueLabelText,
				backgroundColor: colors.valueLabelBackground,
				borderColor: colors.line
			}
		},
		scales: {
			x: axisOptions(colors, false)
		},
		...overrides
	};
}

function axisOptions(colors, beginAtZero) {
	return {
		beginAtZero,
		ticks: { color: colors.muted, maxTicksLimit: 6 },
		grid: { color: colors.line, borderDash: [2, 4] }
	};
}

function getChartColors() {
	const styles = getComputedStyle(document.documentElement);
	return {
		blue: styles.getPropertyValue('--blue').trim(),
		mint: styles.getPropertyValue('--mint').trim(),
		coral: styles.getPropertyValue('--coral').trim(),
		gold: styles.getPropertyValue('--gold').trim(),
		text: styles.getPropertyValue('--text').trim(),
		muted: styles.getPropertyValue('--muted').trim(),
		line: styles.getPropertyValue('--line').trim(),
		panel: styles.getPropertyValue('--panel-strong').trim(),
		tooltip: styles.getPropertyValue('--value-label-bg').trim(),
		valueLabelBackground: styles.getPropertyValue('--value-label-bg').trim(),
		valueLabelText: styles.getPropertyValue('--value-label-text').trim(),
		coralSoft: 'rgba(239, 107, 93, 0.18)'
	};
}

function registerChartPlugins() {
	if (typeof Chart === 'undefined' || Chart.myAirValueLabelsRegistered) {
		return;
	}
	Chart.register({
		id: 'valueLabels',
		afterDatasetsDraw(chart, args, options) {
			const { ctx } = chart;
			ctx.save();
			ctx.font = '700 11px Inter, system-ui, sans-serif';
			ctx.textAlign = 'center';
			ctx.textBaseline = 'middle';

			chart.data.datasets.forEach((dataset, datasetIndex) => {
				const type = dataset.type || chart.config.type;
				if (!['bar', 'line'].includes(type)) {
					return;
				}
				const meta = chart.getDatasetMeta(datasetIndex);
				if (meta.hidden) {
					return;
				}
				meta.data.forEach((element, index) => {
					const value = Number(dataset.data[index]);
					if (!Number.isFinite(value)) {
						return;
					}
					const position = element.tooltipPosition();
					const label = compactValue(value);
					const width = ctx.measureText(label).width + 10;
					const height = 18;
					const y = Math.max(10, position.y - (type === 'bar' ? 14 : 18));
					const x = Math.min(Math.max(position.x, width / 2), chart.width - width / 2);
					roundedRect(ctx, x - width / 2, y - height / 2, width, height, 7);
					ctx.fillStyle = options.backgroundColor || 'rgba(0, 0, 0, 0.58)';
					ctx.fill();
					ctx.strokeStyle = options.borderColor || 'rgba(255, 255, 255, 0.14)';
					ctx.stroke();
					ctx.fillStyle = options.color || '#ffffff';
					ctx.fillText(label, x, y + 0.5);
				});
			});
			ctx.restore();
		}
	});
	Chart.myAirValueLabelsRegistered = true;
}

function compactValue(value) {
	return Number.isInteger(value) ? String(value) : value.toFixed(1);
}

function roundedRect(context, x, y, width, height, radius) {
	const safeRadius = Math.min(radius, width / 2, height / 2);
	context.beginPath();
	context.moveTo(x + safeRadius, y);
	context.lineTo(x + width - safeRadius, y);
	context.quadraticCurveTo(x + width, y, x + width, y + safeRadius);
	context.lineTo(x + width, y + height - safeRadius);
	context.quadraticCurveTo(x + width, y + height, x + width - safeRadius, y + height);
	context.lineTo(x + safeRadius, y + height);
	context.quadraticCurveTo(x, y + height, x, y + height - safeRadius);
	context.lineTo(x, y + safeRadius);
	context.quadraticCurveTo(x, y, x + safeRadius, y);
	context.closePath();
}

function gradient(canvasId, color) {
	const canvas = document.getElementById(canvasId);
	const context = canvas.getContext('2d');
	const gradientFill = context.createLinearGradient(0, 0, 0, canvas.offsetHeight || 220);
	gradientFill.addColorStop(0, hexToRgba(color, 0.26));
	gradientFill.addColorStop(1, hexToRgba(color, 0));
	return gradientFill;
}

function hexToRgba(color, alpha) {
	if (!color.startsWith('#')) {
		return color;
	}
	const value = color.replace('#', '');
	const bigint = parseInt(value.length === 3 ? value.split('').map((x) => x + x).join('') : value, 16);
	const red = (bigint >> 16) & 255;
	const green = (bigint >> 8) & 255;
	const blue = bigint & 255;
	return `rgba(${red}, ${green}, ${blue}, ${alpha})`;
}

function applyStoredTheme() {
	document.documentElement.dataset.theme = 'light';
}

function toggleSidebar() {
	const frame = document.querySelector('.dashboard-frame');
	const button = document.getElementById('sidebarToggle');
	const collapsed = frame.classList.toggle('sidebar-collapsed');
	button.setAttribute('aria-expanded', String(!collapsed));
	window.requestAnimationFrame(() => resizeCharts());
}

function changeLanguage(event) {
	const url = new URL(window.location.href);
	url.searchParams.set('lang', event.target.value);
	window.location.href = url.toString();
}

function activateTab(event) {
	const target = event.currentTarget.dataset.tabTarget;
	setDashboardView(target);
}

function activateSideNav(event) {
	const button = event.currentTarget;
	const target = button.dataset.sideTarget;
	setDashboardView(target, button.dataset.scrollTarget);
}

function setDashboardView(target, scrollTarget) {
	document.querySelectorAll('.tab-button').forEach((button) => {
		button.classList.toggle('is-active', button.dataset.tabTarget === target);
	});
	document.querySelectorAll('.side-button[data-side-target]').forEach((button) => {
		const sameTarget = button.dataset.sideTarget === target;
		const sameScroll = scrollTarget ? button.dataset.scrollTarget === scrollTarget : !button.dataset.scrollTarget;
		button.classList.toggle('is-active', sameTarget && sameScroll);
	});
	const dashboard = document.getElementById('dashboardConsole');
	dashboard.className = `dashboard-console view-${target}`;
	document.querySelectorAll('[data-dashboard-section]').forEach((element) => {
		const sections = element.dataset.dashboardSection.split(' ');
		element.classList.toggle('is-hidden', target !== 'all' && !sections.includes(target));
	});
	resizeCharts();
	if (scrollTarget) {
		window.requestAnimationFrame(() => {
			document.getElementById(scrollTarget)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
		});
	}
}

function toggleSyncHint() {
	const message = document.getElementById('syncHintMessage');
	message.hidden = !message.hidden;
}

function resizeCharts() {
	window.requestAnimationFrame(() => {
		Object.values(state.charts).forEach((chart) => chart.resize());
	});
}

function applyTherapyDateDefaults() {
	const endDateInput = document.getElementById('endDateInput');
	const sinceInput = document.getElementById('sinceInput');
	const endDate = currentTherapyDate();
	const since = new Date(endDate.getFullYear(), endDate.getMonth(), 1);
	endDateInput.value = toDateInputValue(endDate);
	sinceInput.value = toDateInputValue(since);
}

function currentTherapyDate() {
	const now = new Date();
	return new Date(now.getFullYear(), now.getMonth(), now.getDate());
}

function parseLocalDate(value) {
	if (!value) {
		return currentTherapyDate();
	}
	const date = value instanceof Date ? new Date(value) : new Date(`${value}T00:00:00`);
	return Number.isNaN(date.getTime()) ? currentTherapyDate() : date;
}

function toDateInputValue(value) {
	if (!(value instanceof Date) || Number.isNaN(value.getTime())) {
		return toDateInputValue(currentTherapyDate());
	}
	const year = value.getFullYear();
	const month = String(value.getMonth() + 1).padStart(2, '0');
	const day = String(value.getDate()).padStart(2, '0');
	return `${year}-${month}-${day}`;
}

function formatDate(value) {
	if (!value) {
		return '-';
	}
	return new Intl.DateTimeFormat(locale, { month: 'short', day: 'numeric' }).format(parseLocalDate(value));
}

function formatLongDate(value) {
	if (!value) {
		return '-';
	}
	return new Intl.DateTimeFormat(locale, { year: 'numeric', month: 'short', day: 'numeric' }).format(parseLocalDate(value));
}

function fixed(value) {
	return Number(value || 0).toFixed(1);
}

function formatHours(value) {
	const hours = Number(value || 0);
	const whole = Math.floor(hours);
	const minutes = Math.round((hours - whole) * 60);
	return `${whole}:${String(minutes).padStart(2, '0')}`;
}
