package com.manhduc205.azaubarber.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }

    public static ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu.");
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }

    public static ApiException limited() {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Đã đạt giới hạn yêu cầu. Vui lòng thử lại sau.");
    }
}
