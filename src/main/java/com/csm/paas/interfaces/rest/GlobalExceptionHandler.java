package com.csm.paas.interfaces.rest;


import com.csm.paas.application.service.ApplicationNotFoundException;
import com.csm.paas.application.service.NamespaceNotFoundException;
import com.csm.paas.application.service.PodNotFoundException;
import com.csm.paas.domain.configmap.ConfigMapNotFoundException;
import com.csm.paas.domain.deployment.DeploymentNotFoundException;
import com.csm.paas.domain.network.IngressNotFoundException;
import com.csm.paas.domain.network.ServiceNotFoundException;
import com.csm.paas.domain.secret.SecretNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApplicationNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public Result<Void> handleApplicationNotFoundException(ApplicationNotFoundException ex) {
        logger.warn("Application not found: {}", ex.getMessage());
        return Result.error(404, ex.getMessage());
    }

    @ExceptionHandler(NamespaceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public Result<Void> handleNamespaceNotFoundException(NamespaceNotFoundException ex) {
        logger.warn("Namespace not found: {}", ex.getMessage());
        return Result.error(404, ex.getMessage());
    }

    @ExceptionHandler(PodNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public Result<Void> handlePodNotFoundException(PodNotFoundException ex) {
        logger.warn("Pod not found: {}", ex.getMessage());
        return Result.error(404, ex.getMessage());
    }

    @ExceptionHandler(ServiceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public Result<Void> handleServiceNotFoundException(ServiceNotFoundException ex) {
        logger.warn("Service not found: {}", ex.getMessage());
        return Result.error(404, ex.getMessage());
    }

    @ExceptionHandler(IngressNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public Result<Void> handleIngressNotFoundException(IngressNotFoundException ex) {
        logger.warn("Ingress not found: {}", ex.getMessage());
        return Result.error(404, ex.getMessage());
    }

    @ExceptionHandler(DeploymentNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public Result<Void> handleDeploymentNotFoundException(DeploymentNotFoundException ex) {
        logger.warn("Deployment not found: {}", ex.getMessage());
        return Result.error(404, ex.getMessage());
    }

    @ExceptionHandler(ConfigMapNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public Result<Void> handleConfigMapNotFoundException(ConfigMapNotFoundException ex) {
        logger.warn("ConfigMap not found: {}", ex.getMessage());
        return Result.error(404, ex.getMessage());
    }

    @ExceptionHandler(SecretNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public Result<Void> handleSecretNotFoundException(SecretNotFoundException ex) {
        logger.warn("Secret not found: {}", ex.getMessage());
        return Result.error(404, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    public Result<Void> handleIllegalArgumentException(IllegalArgumentException ex) {
        logger.warn("Illegal argument: {}", ex.getMessage());
        return Result.error(400, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    public Result<Void> handleValidationException(MethodArgumentNotValidException ex) {
        logger.warn("Validation error: {}", ex.getMessage());
        return Result.error(400, "Validation error: " + ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ResponseBody
    public Result<Void> handleGeneralException(Exception ex) {
        logger.error("Internal Server Error occurred", ex);
        return Result.error(500, "服务器内部错误");
    }
}
