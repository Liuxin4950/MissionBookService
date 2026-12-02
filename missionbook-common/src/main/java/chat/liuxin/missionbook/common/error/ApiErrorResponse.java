package chat.liuxin.missionbook.common.error;

import java.util.Map;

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
