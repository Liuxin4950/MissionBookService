package chat.liuxin.missionbook.common.error;

/**
 * 定义我们的异常类，方便统一返回我们的自己定义的错误类
 * author 刘鑫
 * time 2026-12-02
 * */
public final class ApiException extends RuntimeException {
    private final ApiErrorCode errorCode;

    public ApiException(ApiErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
    }

    public ApiErrorCode errorCode() {
        return errorCode;
    }
}
