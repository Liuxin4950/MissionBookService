package chat.liuxin.missionbook.exception;

import chat.liuxin.missionbook.common.error.ApiErrorCode;
import chat.liuxin.missionbook.common.error.ApiErrorResponse;
import chat.liuxin.missionbook.common.error.ApiException;
import chat.liuxin.missionbook.web.RequestTraceIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 监听ApiException错误类型
 * 将 Controller 或 Service 抛出的异常统一转换为 HTTP 错误响应。
 */
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

    /**
     * Spring 发现 ApiException 时，会调用这个方法处理可预期的业务错误。
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessException(
            ApiException exception, HttpServletRequest request) {
        ApiErrorCode errorCode = exception.errorCode();//获取出错误码
        return createErrorResponse(errorCode, readRequestTraceId(request), Map.of());//构造返回json信息
    }

    /**
     * 将 Bean Validation 产生的字段错误整理成客户端可以直接定位的结构。
     * 就是将校验错误拦截错误，存储到数组，返回统一我们项目统一的错误响应json
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(MethodArgumentNotValidException exception, HttpServletRequest request) {
        // 构造数组存储错误
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        //从错误中获取string校验结果，获取所有错误字段，遍历错误加入我们定义的数组，构造我们的错误类返回给客户端
        exception.getBindingResult().getFieldErrors().forEach(fieldError ->
                fieldErrors.putIfAbsent(//只有错误的字段才会放入数组
                        fieldError.getField(),// 获取名称
                        fieldError.getDefaultMessage() == null
                                ? "参数无效"
                                : fieldError.getDefaultMessage()));

        return createErrorResponse(
                ApiErrorCode.VALIDATION_FAILED,
                readRequestTraceId(request),
                fieldErrors);
    }

    /**
     * 请求体、请求参数或参数类型无法读取时，统一按 400 返回。
     */
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiErrorResponse> handleMalformedRequest(
            Exception exception, HttpServletRequest request) {
        String traceId = readRequestTraceId(request);
        log.debug("请求无法解析; traceId={}", traceId, exception);
        return createErrorResponse(ApiErrorCode.BAD_REQUEST, traceId, Map.of());
    }

    /**
     * 请求方法不符合 Controller 的映射定义时，返回 405。
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedHttpMethod(
            HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
        String traceId = readRequestTraceId(request);
        log.debug("请求方法不支持; traceId={}", traceId, exception);
        return createErrorResponse(ApiErrorCode.METHOD_NOT_ALLOWED, traceId, Map.of());
    }

    /**
     * 客户端发送了接口不接受的 Content-Type 时，返回 415。
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
        String traceId = readRequestTraceId(request);
        log.debug("不支持的 Content-Type; traceId={}", traceId, exception);
        return createErrorResponse(ApiErrorCode.UNSUPPORTED_MEDIA_TYPE, traceId, Map.of());
    }

    /**
     * 没有找到 Controller 或静态资源时，统一返回 404。
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingResource(
            NoResourceFoundException exception, HttpServletRequest request) {
        String traceId = readRequestTraceId(request);
        log.debug("资源未找到; traceId={}", traceId, exception);
        return createErrorResponse(ApiErrorCode.NOT_FOUND, traceId, Map.of());
    }

    /**
     * 未预期异常只记录在服务端，避免把堆栈或内部实现细节暴露给客户端。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedServerFailure(
            Exception exception, HttpServletRequest request) {
        String traceId = readRequestTraceId(request);
        log.error("未知请求错误; traceId={}", traceId, exception);
        return createErrorResponse(ApiErrorCode.INTERNAL_ERROR, traceId, Map.of());
    }

    /**
     * 构造统一的异常错误构造方法
     * 所有异常出口都经过这里，保证状态码和 JSON 结构始终一致。
     */
    private static ResponseEntity<ApiErrorResponse> createErrorResponse(
            ApiErrorCode errorCode, String traceId, Map<String, String> fieldErrors) {
        ApiErrorResponse errorResponse = new ApiErrorResponse(
                errorCode.name(),
                errorCode.message(),
                traceId,
                fieldErrors);

        return ResponseEntity
                .status(errorCode.httpStatus())
                .body(errorResponse);
    }

    /**
     * Filter 已经生成追踪 ID，这里只读取，不重新生成。
     * 通过过滤器注册的属性获取追踪ID
     */
    private static String readRequestTraceId(HttpServletRequest request) {
        return (String) request.getAttribute(RequestTraceIdFilter.ATTRIBUTE_NAME);
    }
}
