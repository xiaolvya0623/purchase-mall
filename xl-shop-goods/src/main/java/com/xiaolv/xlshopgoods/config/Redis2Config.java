package com.xiaolv.xlshopgoods.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class Redis2Config {

    @Bean(name = "redis2ConnectionFactory")
    public LettuceConnectionFactory redis2ConnectionFactory(Environment env) {
        String host = env.getProperty("seckill.redis2.host", "");
        int port = Integer.parseInt(env.getProperty("seckill.redis2.port", "6380"));
        String pwd = env.getProperty("seckill.redis2.password");
        int db = Integer.parseInt(env.getProperty("seckill.redis2.database", "0"));
        if (host.isEmpty()) {
            throw new IllegalStateException("seckill.redis2.host is empty in Nacos mall-common.yaml");
        }
        RedisStandaloneConfiguration server = new RedisStandaloneConfiguration();
        server.setHostName(host);
        server.setPort(port);
        if (pwd != null && !pwd.isEmpty()) {
            server.setPassword(pwd);
        }
        server.setDatabase(db);
        LettuceConnectionFactory factory = new LettuceConnectionFactory(server);
        factory.setValidateConnection(false);
        factory.setShareNativeConnection(true);
        return factory;
    }

    @Bean(name = "redis2StringRedisTemplate")
    public StringRedisTemplate redis2StringRedisTemplate(
            @Qualifier("redis2ConnectionFactory") RedisConnectionFactory redis2ConnectionFactory) {
        return new StringRedisTemplate(redis2ConnectionFactory);
    }
}
