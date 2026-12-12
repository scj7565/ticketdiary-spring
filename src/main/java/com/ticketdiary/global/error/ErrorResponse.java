package com.ticketdiary.global.error;

import java.util.List;

// errors는 검증 실패일 때만 채워지고, 그 외에는 항상 빈 배열이다.
public record ErrorResponse(String code, String message, List<FieldError> errors) {

	public record FieldError(String field, String reason) {
	}

	public static ErrorResponse of(ErrorCode errorCode, String message) {
		return new ErrorResponse(errorCode.name(), message, List.of());
	}

	public static ErrorResponse of(ErrorCode errorCode, String message, List<FieldError> errors) {
		return new ErrorResponse(errorCode.name(), message, errors);
	}

}
