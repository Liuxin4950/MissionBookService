package chat.liuxin.missionbook.common.error;

import java.util.Map;
/**
 * 错误返回的json体，记录类默认全构造
 * author 刘鑫
 * time 2026-12-02
 * */

public record ApiErrorResponse(
        String code,
        String message,
        String traceId,
        Map<String, String> fieldErrors
) {
    public ApiErrorResponse {
        fieldErrors = Map.copyOf(fieldErrors);
    }
}
