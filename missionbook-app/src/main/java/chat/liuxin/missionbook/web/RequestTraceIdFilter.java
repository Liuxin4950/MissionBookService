package chat.liuxin.missionbook.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
/**
* 用于给每一个请求定义追踪的id,方便追踪网路请求
* author 刘鑫
* time 2026-12-02
* */
@Component
public class RequestTraceIdFilter extends OncePerRequestFilter {
    public static final String HEADER_NAME = "X-Trace-Id";
    public static final String ATTRIBUTE_NAME = RequestTraceIdFilter.class.getName() + ".traceId";
    private static final String MDC_KEY = "traceId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String traceId = UUID.randomUUID().toString();
        request.setAttribute(ATTRIBUTE_NAME, traceId);//注入属性，让controller和服务层可以拿到追踪id
        response.setHeader(HEADER_NAME, traceId);//让客户端可以拿到id,方便调试拿到id,到日志查到日志
        MDC.put(MDC_KEY, traceId);//注册到全局log
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
