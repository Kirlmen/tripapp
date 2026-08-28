package com.tripapp.backend.auth.config;

import com.tripapp.backend.users.RoleConstants;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;

/**
 * Configuration class for Role Hierarchy in our Domain. Role hierarchy in DB designed like:
 * <p>
 *     ADMIN > PREMIUM > VERIFIED > USER - ONBOARDING - BANNED
 * </p>
 * @see RoleConstants
 * @author Volkan Bayrak
 */
@Configuration
public class RoleHierarchyConfig {

	/**
	 * Onboarding is a sole role that other roles not inherit. Banned is also a sole role.
	 * These roles are representing the status of the user.
	 * @return {@linkplain RoleHierarchyImpl} object with customized hierarchy.
	 */
	@Bean
	public RoleHierarchy roleHierarchy(){
		return RoleHierarchyImpl.withDefaultRolePrefix()
				.role(RoleConstants.ADMIN).implies(RoleConstants.PREMIUM)
				.role(RoleConstants.PREMIUM).implies(RoleConstants.VERIFIED)
				.role(RoleConstants.VERIFIED).implies(RoleConstants.USER)
				.build();
	}

	/**
	 *  This method suggested by <a href="https://docs.spring.io/spring-security/reference/servlet/authorization/architecture.html#authz-hierarchical-roles">Spring docs</a>
	 *  if we are using a Pre-Post method security, which we are using it.
	 * @param roleHierarchy injected by Spring bean.
	 * @return {@linkplain DefaultMethodSecurityExpressionHandler} instance.
	 */
	@Bean
	public MethodSecurityExpressionHandler methodSecurityExpressionHandler(RoleHierarchy roleHierarchy) {
		DefaultMethodSecurityExpressionHandler expressionHandler = new DefaultMethodSecurityExpressionHandler();
		expressionHandler.setRoleHierarchy(roleHierarchy);
		return expressionHandler;
	}
}
