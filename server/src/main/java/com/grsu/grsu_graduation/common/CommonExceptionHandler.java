package com.grsu.grsu_graduation.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// 将控制器未单独处理的异常统一转换成前端约定的响应信封。
@RestControllerAdvice
public class CommonExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(CommonExceptionHandler.class);

    // 约束自己带了 qt.failures 文案时优先用它，个别字段可以给出更具体的说明。
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApisResponse<String>> handleValidationException(MethodArgumentNotValidException ex) {
        String failure = "qt.failures.validation_invalid";
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            String message = error.getDefaultMessage();
            if ("NotBlank".equals(error.getCode()) || "NotNull".equals(error.getCode())) {
                failure = "qt.failures.validation_required";
                break;
            }
            if (message != null && message.startsWith("qt.failures.")) {
                failure = message;
                break;
            }
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApisResponse<>(StatusCode.BAD_REQUEST, failure));
    }

    // 保留原始 HTTP 状态，同时把响应体收敛为前端能够翻译的错误键。
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApisResponse<String>> handleException(Exception ex) {
        HttpStatusCode code = ex instanceof ErrorResponse ? ((ErrorResponse) ex).getStatusCode() : null;
        ResponseEntity<ApisResponse<String>> result;

        if (code != null && code.is4xxClientError()) {
            result = ResponseEntity.status(code).body(new ApisResponse<>(StatusCode.BAD_REQUEST, "qt.failures.request_invalid"));
        } else {
            log.error("未处理的异常", ex);
            result = ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                new ApisResponse<>(StatusCode.INTERNAL_ERROR, "qt.failures.internal_error")
            );
        }

        return result;
    }
}