package com.csm.paas.infrastructure.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

@Aspect
@Component
public class WebLogAspect {

    private static final Logger logger = LoggerFactory.getLogger(WebLogAspect.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();
    private static final int MAX_LOG_LENGTH = 1000;

    @Pointcut("within(@org.springframework.web.bind.annotation.RestController *) && within(com.csm.paas.interfaces.rest..*)")
    public void webLog() {
    }

    @Around("webLog()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        String className = signature.getDeclaringTypeName();
        String methodName = signature.getName();

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes == null ? null : attributes.getRequest();

        // 构建请求信息
        StringBuilder logBuilder = new StringBuilder();
        if (request != null) {
            logBuilder.append(request.getMethod()).append(" ").append(request.getRequestURI())
                    .append(" from ").append(request.getRemoteAddr());
        } else {
            logBuilder.append(className).append(".").append(methodName);
        }

        // 获取参数名并构建 Map
        String[] parameterNames = parameterNameDiscoverer.getParameterNames(method);
        Object[] args = joinPoint.getArgs();
        Map<String, Object> argsMap = new LinkedHashMap<>();
        if (args.length > 0 && parameterNames != null) {
            for (int i = 0; i < args.length; i++) {
                String name = (i < parameterNames.length) ? parameterNames[i] : "arg" + i;
                argsMap.put(name, args[i]);
            }
        }
        String argsJson = safeSerialize(argsMap);
        logBuilder.append(" | args: ").append(truncate(argsJson));

        try {
            Object result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - startTime;
            String resultJson = safeSerialize(result);
            logBuilder.append(" | result: ").append(truncate(resultJson))
                    .append(" | ").append(duration).append(" ms");
            logger.info(logBuilder.toString());
            return result;
        } catch (Throwable ex) {
            long duration = System.currentTimeMillis() - startTime;
            logBuilder.append(" | failed: ").append(ex.toString())
                    .append(" | ").append(duration).append(" ms");
            logger.warn(logBuilder.toString(), ex);
            throw ex;
        }
    }

    /**
     * 安全序列化对象
     */
    private String safeSerialize(Object obj) {
        if (obj == null) return "null";
        try {
            if (obj instanceof org.springframework.web.multipart.MultipartFile file) {
                return "\"MultipartFile: " + file.getOriginalFilename() + "\"";
            }
            if (obj instanceof HttpServletRequest) {
                return "\"HttpServletRequest\"";
            }
            if (obj instanceof jakarta.servlet.http.HttpServletResponse) {
                return "\"HttpServletResponse\"";
            }
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "\"" + obj.getClass().getSimpleName() + "@" + Integer.toHexString(obj.hashCode()) + "\"";
        }
    }

    /**
     * 截断过长的字符串
     */
    private String truncate(String content) {
        if (content == null) return "null";
        if (content.length() > MAX_LOG_LENGTH) {
            return content.substring(0, MAX_LOG_LENGTH) + "... (truncated, total: " + content.length() + ")";
        }
        return content;
    }
}