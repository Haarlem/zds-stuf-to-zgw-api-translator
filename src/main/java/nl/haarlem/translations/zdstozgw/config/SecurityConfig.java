package nl.haarlem.translations.zdstozgw.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Value("${api.username:ozb}")
    private String username;

    @Value("${api.password:ozb}")
    private String password;

    private final ZGWProperties zgwProperties;

    public SecurityConfig(ZGWProperties zgwProperties) {
        this.zgwProperties = zgwProperties;
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            .csrf().disable()
            .authorizeRequests()
            .antMatchers("/api/**")
            .hasRole("API_ROLE")
            .antMatchers(zgwProperties.getLadybug().getEndpoint() + "/**")
            .hasRole("LADYBUG_ROLE")
            .and()
            .httpBasic();
    }

    @Bean
    public InMemoryUserDetailsManager userDetailsService() {
        UserDetails user = User
            .withUsername(username)
            .password(passwordEncoder().encode(password))
            .roles("API_ROLE")
            .build();

        UserDetails ladybug = User
            .withUsername(zgwProperties.getLadybug().getUsername())
            .password(passwordEncoder().encode(zgwProperties.getLadybug().getPassword()))
            .roles("LADYBUG_ROLE")
            .build();
        return new InMemoryUserDetailsManager(user, ladybug);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(8);
    }
}
