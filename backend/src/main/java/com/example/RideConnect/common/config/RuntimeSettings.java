package com.example.RideConnect.common.config;

import java.util.List;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
class RuntimeSettings {
  // Fail before creating clients or migrating a database. Never log the property value.
  @Bean
  static BeanFactoryPostProcessor requireCredentials(Environment environment) {
    return factory -> {
      for (String key :
          List.of(
              "app.jwt.access-secret",
              "app.jwt.refresh-secret",
              "spring.datasource.password",
              "spring.data.redis.password",
              "spring.mail.password")) {
        requireSetting(environment, key);
      }
      if (!environment.matchesProfiles("local-no-google")) {
        requireSetting(environment, "spring.security.oauth2.client.registration.google.client-id");
        requireSetting(
            environment, "spring.security.oauth2.client.registration.google.client-secret");
      }
    };
  }

  private static void requireSetting(Environment environment, String key) {
    if (!StringUtils.hasText(environment.getProperty(key))) {
      throw new IllegalStateException("Missing required setting " + key);
    }
  }
}
