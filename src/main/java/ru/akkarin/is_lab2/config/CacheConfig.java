package ru.akkarin.is_lab2.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cache.annotation.EnableCaching;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public org.springframework.cache.jcache.JCacheManagerFactoryBean jCacheManagerFactoryBean()
            throws java.io.IOException {
        org.springframework.cache.jcache.JCacheManagerFactoryBean factoryBean = new org.springframework.cache.jcache.JCacheManagerFactoryBean();
        factoryBean.setCacheManagerUri(new org.springframework.core.io.ClassPathResource("ehcache.xml").getURI());
        return factoryBean;
    }

    @Bean
    public org.springframework.cache.CacheManager cacheManager(javax.cache.CacheManager jCacheManager) {
        return new org.springframework.cache.jcache.JCacheCacheManager(jCacheManager);
    }
}
