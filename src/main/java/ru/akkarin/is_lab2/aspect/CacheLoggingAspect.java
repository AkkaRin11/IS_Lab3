package ru.akkarin.is_lab2.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(1)
@Slf4j
public class CacheLoggingAspect {

    private final CacheManager cacheManager;
    private boolean loggingEnabled = true;

    public CacheLoggingAspect(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    public void setLoggingEnabled(boolean loggingEnabled) {
        this.loggingEnabled = loggingEnabled;
    }

    @Around("@annotation(org.springframework.cache.annotation.Cacheable)")
    public Object logCache(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!loggingEnabled) {
            return joinPoint.proceed();
        }

        String cacheName = extractCacheName(joinPoint);
        Cache cache = cacheManager.getCache(cacheName);

        Object[] args = joinPoint.getArgs();
        Object key;

        if (args.length == 0) {
            key = org.springframework.cache.interceptor.SimpleKey.EMPTY;
        } else if (args.length == 1) {
            key = args[0];
        } else {
            key = new org.springframework.cache.interceptor.SimpleKey(args);
        }

        if (cache != null && cache.get(key) != null) {
            log.info("L2 Cache HIT for key: {} in cache: {}", key, cacheName);
        } else {
            log.info("L2 Cache MISS for key: {} in cache: {}", key, cacheName);
        }

        return joinPoint.proceed();
    }

    private String extractCacheName(ProceedingJoinPoint joinPoint) {
        // Warning: This is a simplified extraction. In real scenarios, read the
        // annotation properly.
        // Assuming the annotation is directly on the method.
        String methodName = joinPoint.getSignature().getName();
        if (methodName.equals("findCoordinatesById")) {
            return "coordinatesCache";
        }
        if (methodName.equals("findLocationById")) {
            return "locationCache";
        }
        if (methodName.equals("findPersons")) {
            return "personListCache";
        }
        return "personCache"; // Default/Fallback
    }
}
