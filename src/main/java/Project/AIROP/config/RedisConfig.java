package Project.AIROP.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import java.time.Duration;
import java.util.Map;

@Slf4j
@Configuration
public class RedisConfig implements CachingConfigurer{

    @Bean
    public RedisCacheManager redisCacheManager(RedisConnectionFactory connectionFactory){

        var typeValidator = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType("Project.AIROP.")
                .allowIfSubType("java.util.")
                .allowIfSubType("java.time.")
                .build();

        RedisSerializer<Object> valueSerializer =
                GenericJacksonJsonRedisSerializer.builder()
                        .enableDefaultTyping(typeValidator)
                        .build();


        RedisCacheConfiguration defaultConfig =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofMinutes(10))
                        .disableCachingNullValues()
                        .serializeKeysWith(
                                SerializationPair.fromSerializer(
                                        new StringRedisSerializer()
                                )
                        )
                        .serializeValuesWith(
                                SerializationPair.fromSerializer(
                                        valueSerializer
                                )
                        );

        // Different expiration policies for different caches
        Map<String, RedisCacheConfiguration> cacheConfigurations =
                Map.of(
                        "alerts",
                        defaultConfig.entryTtl(Duration.ofMinutes(2)),

                        "alert-list",
                        defaultConfig.entryTtl(Duration.ofMinutes(1)),

                        "incidents",
                        defaultConfig.entryTtl(Duration.ofMinutes(5)),

                        "incident-list",
                        defaultConfig.entryTtl(Duration.ofMinutes(2))
                );

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigurations)
                .build();

    }

    @Override
    @Bean
    public CacheErrorHandler errorHandler() {

        return new SimpleCacheErrorHandler() {

            @Override
            public void handleCacheGetError(
                    RuntimeException exception,
                    Cache cache,
                    Object key
            ) {
                log.error(
                        "Redis cache GET failed. Cache: {}, Key: {}. Continuing without cache.",
                        cache.getName(),
                        key,
                        exception
                );
            }

            @Override
            public void handleCachePutError(
                    RuntimeException exception,
                    Cache cache,
                    Object key,
                    Object value
            ) {
                log.error(
                        "Redis cache PUT failed. Cache: {}, Key: {}.",
                        cache.getName(),
                        key,
                        exception
                );
            }

            @Override
            public void handleCacheEvictError(
                    RuntimeException exception,
                    Cache cache,
                    Object key
            ) {
                log.error(
                        "Redis cache EVICT failed. Cache: {}, Key: {}.",
                        cache.getName(),
                        key,
                        exception
                );
            }

            @Override
            public void handleCacheClearError(
                    RuntimeException exception,
                    Cache cache
            ) {
                log.error(
                        "Redis cache CLEAR failed. Cache: {}.",
                        cache.getName(),
                        exception
                );
            }
        };
    }






}
