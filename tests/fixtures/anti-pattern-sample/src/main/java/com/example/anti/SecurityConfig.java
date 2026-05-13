// Anti-pattern sample. DO NOT use as a template.
//
// Violations:
// - extends WebSecurityConfigurerAdapter (class removed in Spring Security 6)
// - antMatchers (removed)
// - chain-call style instead of lambda DSL
// - new RestTemplate() in a field initializer
package com.example.anti;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.web.client.RestTemplate;

public class SecurityConfig extends WebSecurityConfigurerAdapter {

    private final RestTemplate auditClient = new RestTemplate();

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.authorizeRequests()
            .antMatchers("/public/**").permitAll()
            .antMatchers("/admin/**").hasRole("ADMIN")
            .anyRequest().authenticated()
            .and().formLogin();
    }
}
