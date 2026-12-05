package com.fashionshop.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Lets event listeners run on their own thread after the publishing transaction has committed
 * ({@code @ApplicationModuleListener}, ADR-0004). Without it they would run on the request thread and the
 * caller would wait for work it does not need, such as deleting a file from object storage.
 */
@Configuration(proxyBeanMethods = false)
@EnableAsync
class AsyncConfig {}
