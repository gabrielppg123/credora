package br.com.credora.infra.config;
import java.time.Duration;
import org.springframework.cache.CacheManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.data.redis.cache.*;
import org.springframework.data.redis.connection.RedisConnectionFactory;
@Configuration
public class CacheRedis {
 @Bean CacheManager cacheManager(RedisConnectionFactory factory,@Value("${spring.profiles.active:default}") String perfil){
  return RedisCacheManager.builder(factory).cacheDefaults(RedisCacheConfiguration.defaultCacheConfig().entryTtl(Duration.ofSeconds(60)).disableCachingNullValues().prefixCacheNameWith("credora:v1:"+perfil+":")).transactionAware().build();
 }
}
