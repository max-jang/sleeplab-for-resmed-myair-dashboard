package com.maxjang.myair.dashboard;

import java.time.LocalDate;

import com.maxjang.myair.config.SecurityTokens;
import com.maxjang.myair.myair.LoginException;
import com.maxjang.myair.myair.MetricsResponse;
import com.maxjang.myair.myair.ProductInfo;
import com.maxjang.myair.myair.MyAirClient;
import com.maxjang.myair.myair.MyAirLoginService;
import com.maxjang.myair.myair.SleepMetricService;
import com.maxjang.myair.myair.MyAirProductClient;
import com.maxjang.myair.myair.MyAirSession;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class DashboardController {

	private final SleepMetricService sleepMetricService;
	private final MyAirClient myAirClient;
	private final MyAirLoginService loginService;
	private final MyAirProductClient productClient;

	/**
	 * 대시보드 컨트롤러 의존성 주입
	 *
	 * @param sleepMetricService 수면 지표 서비스
	 * @param myAirClient myAir 지표 클라이언트
	 * @param loginService myAir 로그인 서비스
	 * @param productClient myAir 제품 클라이언트
	 */
	public DashboardController(
			SleepMetricService sleepMetricService,
			MyAirClient myAirClient,
			MyAirLoginService loginService,
			MyAirProductClient productClient) {
		this.sleepMetricService = sleepMetricService;
		this.myAirClient = myAirClient;
		this.loginService = loginService;
		this.productClient = productClient;
	}

	/**
	 * 화면 CSRF 토큰 제공
	 *
	 * @param session HTTP 세션
	 * @return CSRF 토큰
	 */
	@ModelAttribute("csrfToken")
	public String csrfToken(HttpSession session) {
		return SecurityTokens.csrfToken(session);
	}

	/**
	 * 대시보드 화면 진입 처리
	 *
	 * @param model 화면 모델
	 * @param session HTTP 세션
	 * @return 뷰 이름
	 */
	@GetMapping("/")
	public String dashboard(Model model, HttpSession session) {
		MyAirSession myAirSession = myAirSession(session);
		if (!myAirClient.hasCredentials(myAirSession)) {
			return "redirect:/auth/login";
		}
		LocalDate today = LocalDate.now();
		model.addAttribute("defaultSince", today.withDayOfMonth(1));
		model.addAttribute("defaultEndDate", today);
		model.addAttribute("loginEmail", myAirSession == null ? "" : myAirSession.displayEmail());
		return "dashboard";
	}

	/**
	 * 로그인 화면 진입 처리
	 *
	 * @param model 화면 모델
	 * @return 뷰 이름
	 */
	@GetMapping("/auth/login")
	public String login(Model model) {
		if (!model.containsAttribute("loginForm")) {
			model.addAttribute("loginForm", new LoginForm("", ""));
		}
		return "login";
	}

	/**
	 * myAir 로그인 요청 처리
	 *
	 * @param loginForm 로그인 폼
	 * @param request HTTP 요청
	 * @param redirectAttributes 리다이렉트 속성
	 * @return 리다이렉트 경로
	 */
	@PostMapping("/auth/login")
	public String login(
			@ModelAttribute LoginForm loginForm,
			HttpServletRequest request,
			RedirectAttributes redirectAttributes) {
		try {
			MyAirSession myAirSession = loginService.login(loginForm.getEmail(), loginForm.getPassword());
			HttpSession previousSession = request.getSession(false);
			if (previousSession != null) {
				previousSession.invalidate();
			}
			HttpSession session = request.getSession(true);
			SecurityTokens.rotateCsrfToken(session);
			session.setAttribute(MyAirSession.SESSION_ATTRIBUTE, myAirSession);
			return "redirect:/";
		}
		catch (LoginException ex) {
			redirectAttributes.addFlashAttribute("loginError", ex.getMessage());
			redirectAttributes.addFlashAttribute("loginForm", new LoginForm(loginForm.getEmail(), ""));
			return "redirect:/auth/login";
		}
	}

	/**
	 * myAir 세션 로그아웃 처리
	 *
	 * @param session HTTP 세션
	 * @return 리다이렉트 경로
	 */
	@PostMapping("/auth/logout")
	public String logout(HttpSession session) {
		session.invalidate();
		return "redirect:/auth/login";
	}

	/**
	 * 일별 치료 지표 조회 처리
	 *
	 * @param since 시작일
	 * @param endDate 종료일
	 * @param session HTTP 세션
	 * @return 지표 응답
	 */
	@ResponseBody
	@GetMapping("/api/metrics")
	public MetricsResponse metrics(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate since,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
			HttpSession session) {
		MyAirSession myAirSession = myAirSession(session);
		if (!myAirClient.hasCredentials(myAirSession)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "myAir login is required.");
		}
		if (!myAirClient.canFetch(myAirSession)) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"myAir metric settings are incomplete: " + myAirClient.missingMetricSettings(myAirSession));
		}
		LocalDate effectiveEndDate = endDate == null ? LocalDate.now() : endDate;
		LocalDate effectiveSince = since == null ? effectiveEndDate.withDayOfMonth(1) : since;
		return sleepMetricService.getMetrics(effectiveSince, effectiveEndDate, myAirSession);
	}

	/**
	 * myAir 제품 정보 조회 처리
	 *
	 * @param session HTTP 세션
	 * @return 제품 정보
	 */
	@ResponseBody
	@GetMapping("/api/product")
	public ProductInfo product(HttpSession session) {
		MyAirSession myAirSession = myAirSession(session);
		if (!myAirClient.hasCredentials(myAirSession)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "myAir login is required.");
		}
		if (!myAirClient.canFetch(myAirSession)) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"myAir API settings are incomplete: " + myAirClient.missingMetricSettings(myAirSession));
		}
		return productClient.fetchProduct(myAirSession);
	}

	/**
	 * 인증 상태 조회 처리
	 *
	 * @param session HTTP 세션
	 * @return 인증 상태
	 */
	@ResponseBody
	@GetMapping("/api/auth/status")
	public AuthStatus authStatus(HttpSession session) {
		MyAirSession myAirSession = myAirSession(session);
		return new AuthStatus(
				myAirClient.hasCredentials(myAirSession),
				myAirClient.canFetch(myAirSession),
				myAirSession == null ? "" : myAirSession.displayEmail());
	}

	/**
	 * API 상태 예외 응답 생성
	 *
	 * @param ex 상태 예외
	 * @return API 오류 응답
	 */
	@ResponseBody
	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<ApiError> apiError(ResponseStatusException ex) {
		return ResponseEntity
				.status(ex.getStatusCode())
				.body(new ApiError(ex.getStatusCode().value(), ex.getReason()));
	}

	/**
	 * myAir API 호출 예외 응답 생성
	 *
	 * @param ex myAir API 예외
	 * @return API 오류 응답
	 */
	@ResponseBody
	@ExceptionHandler(IllegalStateException.class)
	public ResponseEntity<ApiError> apiError(IllegalStateException ex) {
		return ResponseEntity
				.status(HttpStatus.BAD_GATEWAY)
				.body(new ApiError(HttpStatus.BAD_GATEWAY.value(), ex.getMessage()));
	}

	/**
	 * HTTP 세션의 myAir 세션 추출
	 *
	 * @param session HTTP 세션
	 * @return myAir 세션
	 */
	private MyAirSession myAirSession(HttpSession session) {
		Object value = session.getAttribute(MyAirSession.SESSION_ATTRIBUTE);
		return value instanceof MyAirSession myAirSession ? myAirSession : null;
	}
}
