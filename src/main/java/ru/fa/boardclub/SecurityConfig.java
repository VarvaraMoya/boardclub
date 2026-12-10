package ru.fa.boardclub;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.context.annotation.*;
import org.springframework.dao.DataAccessException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder encoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService userDetails(ClubUsers users) {
        return login -> users.findByLogin(Accounts.normalize(login))
            .map(u -> User.withUsername(u.getLogin()).password(u.getPasswordHash())
                    .roles(u.getRole().name()).build())
            .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, ClubUsers users) throws Exception {
        return http.authorizeHttpRequests(rules -> rules
                    .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                    .requestMatchers("/login", "/signup", "/style.css", "/error").permitAll()
                    .requestMatchers("/admin/**").hasRole("ADMIN")
                    .requestMatchers("/manage/**").hasAnyRole("STAFF", "ADMIN")
                    .requestMatchers("/meetings/*/join").hasRole("MEMBER")
                    .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/games", true).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll())
                .addFilterBefore(new CurrentRoleFilter(users), AuthorizationFilter.class)
                .build();
    }

    // A role changed by an administrator takes effect on the next request.
    static class CurrentRoleFilter extends OncePerRequestFilter {
        private final ClubUsers users;
        CurrentRoleFilter(ClubUsers users) { this.users = users; }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                        FilterChain chain) throws ServletException, IOException {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof UserDetails) {
                boolean current;
                try {
                    current = users.findByLogin(auth.getName())
                        .map(u -> auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_" + u.getRole())))
                        .orElse(false);
                } catch (DataAccessException unavailable) {
                    response.sendError(503);
                    return;
                }
                if (!current) {
                    HttpSession session = request.getSession(false);
                    if (session != null) session.invalidate();
                    SecurityContextHolder.clearContext();
                    response.sendRedirect(request.getContextPath() + "/login?role");
                    return;
                }
            }
            chain.doFilter(request, response);
        }
    }
}
