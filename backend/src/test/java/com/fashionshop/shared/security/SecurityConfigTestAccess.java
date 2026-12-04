package com.fashionshop.shared.security;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

/** Lets web slice tests in other packages run behind the real, package-private {@link SecurityConfig}. */
@TestConfiguration(proxyBeanMethods = false)
@Import(SecurityConfig.class)
public class SecurityConfigTestAccess {}
