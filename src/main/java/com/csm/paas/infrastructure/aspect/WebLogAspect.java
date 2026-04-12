package com.csm.paas.infrastructure.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.stream.Collectors;

@Aspect
@Component
public class WebLogAspect {

    private static final Logger logger = LoggerFactory.getLogger(WebLogAspect.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 最大日志长度，防止返回大对象撑爆日志
    private static final int MAX_LOG_LENGTH = 1000;

    @Pointcut("within(@org.springframework.web.bind.annotation.RestController *) && within(com.csm.paas.interfaces.rest..*)")
    public void webLog() {
    }

    @Around("webLog()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String className = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes == null ? null : attributes.getRequest();

        // 构建请求信息部分
        StringBuilder logBuilder = new StringBuilder();
        if (request != null) {
            logBuilder.append(request.getMethod()).append(" ").append(request.getRequestURI())
                    .append(" from ").append(request.getRemoteAddr());
        } else {
            logBuilder.append(className).append(".").append(methodName);
        }

        // 入参部分
        Object[] args = joinPoint.getArgs();
        String argsStr = args != null && args.length > 0
                ? Arrays.stream(args).map(this::safeSerialize).collect(Collectors.joining(", "))
                : "";
        logBuilder.append(" | args: [").append(truncate(argsStr)).append("]");

        try {
            Object result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - startTime;

            // 结果部分
            String resultStr = safeSerialize(result);
            logBuilder.append(" | ").append(duration).append(" ms | result: ").append(truncate(resultStr));

            logger.info(logBuilder.toString());
            return result;
        } catch (Throwable ex) {
            long duration = System.currentTimeMillis() - startTime;
            logBuilder.append(" | ").append(duration).append(" ms | failed: ").append(ex.toString());
            logger.warn(logBuilder.toString(), ex);
            throw ex;
        }
    }

    /**
     * 安全序列化对象为 JSON 字符串，避免循环引用等异常
     */
    private String safeSerialize(Object obj) {
        if (obj == null) {
            return "null";
        }
        try {
            // 对于 MultipartFile、HttpServletRequest 等特殊类型，直接返回类名
            if (obj instanceof org.springframework.web.multipart.MultipartFile) {
                return "MultipartFile: " + ((org.springframework.web.multipart.MultipartFile) obj).getOriginalFilename();
            }
            if (obj instanceof HttpServletRequest) {
                return "HttpServletRequest";
            }
            if (obj instanceof jakarta.servlet.http.HttpServletResponse) {
                return "HttpServletResponse";
            }
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            // 序列化失败时返回对象的类名和 hash
            return obj.getClass().getSimpleName() + "@" + Integer.toHexString(obj.hashCode());
        }
    }

    /**
     * 截断过长的日志内容，避免撑爆存储
     */
    private String truncate(String content) {
        if (content == null) {
            return "null";
        }
        if (content.length() > MAX_LOG_LENGTH) {
            return content.substring(0, MAX_LOG_LENGTH) + "... (truncated, total length: " + content.length() + ")";
        }
        return content;
    }
}