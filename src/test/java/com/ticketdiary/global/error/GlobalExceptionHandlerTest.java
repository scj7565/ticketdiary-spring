package com.ticketdiary.global.error;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

// Spring 컨텍스트·Docker 없이 standalone MockMvc로 검증한다.
class GlobalExceptionHandlerTest {

	MockMvc mvc;

	@BeforeEach
	void setUp() {
		mvc = MockMvcBuilders.standaloneSetup(new TestController())
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void BusinessException은_ErrorCode의_상태와_본문으로_응답한다() throws Exception {
		mvc.perform(get("/test/business"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"))
				.andExpect(jsonPath("$.message").value("직접 지정한 메시지"))
				.andExpect(jsonPath("$.errors").isEmpty());
	}

	@Test
	void 검증_실패는_400과_필드별_사유를_돌려준다() throws Exception {
		mvc.perform(post("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
				.andExpect(jsonPath("$.errors[0].field").value("name"))
				.andExpect(jsonPath("$.errors[0].reason").value("이름은 필수입니다."));
	}

	@Test
	void 깨진_JSON은_400이다() throws Exception {
		mvc.perform(post("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{broken"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
	}

	@Test
	void 파라미터_타입이_틀리면_400이다() throws Exception {
		mvc.perform(get("/test/number").param("n", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
	}

	@Test
	void 필수_파라미터가_없으면_400이다() throws Exception {
		mvc.perform(get("/test/number"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
	}

	@Test
	void 없는_경로는_404다() throws Exception {
		mvc.perform(get("/test/none"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void 허용되지_않는_메서드는_405다() throws Exception {
		mvc.perform(post("/test/business"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void 예상하지_못한_예외는_500이고_내부_메시지를_노출하지_않는다() throws Exception {
		mvc.perform(get("/test/boom"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.message").value("서버 내부 오류가 발생했습니다."));
	}

	@RestController
	static class TestController {

		@GetMapping("/test/business")
		void business() {
			throw new BusinessException(ErrorCode.CONFLICT, "직접 지정한 메시지");
		}

		@PostMapping("/test/validate")
		void validate(@Valid @RequestBody Body body) {
		}

		@GetMapping("/test/number")
		void number(@RequestParam int n) {
		}

		@GetMapping("/test/boom")
		void boom() {
			throw new IllegalStateException("db password is hunter2");
		}

	}

	record Body(@NotBlank(message = "이름은 필수입니다.") String name) {
	}

}
