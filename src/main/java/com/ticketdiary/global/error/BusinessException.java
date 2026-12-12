package com.ticketdiary.global.error;

import lombok.Getter;

// RuntimeException이어야 @Transactional이 기본 설정으로 롤백한다. (checked 예외는 롤백되지 않음)
@Getter
public class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;

	public BusinessException(ErrorCode errorCode) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
	}

	public BusinessException(ErrorCode errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}

}
