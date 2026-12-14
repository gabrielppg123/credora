package br.com.credora.infra.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
public class Seguranca {
 @Bean PasswordEncoder encoder(){return new BCryptPasswordEncoder();}
 @Bean UserDetailsService usuarios(PasswordEncoder encoder,@Value("${credora.admin-password}") String admin,@Value("${credora.consulta-password}") String consulta){return new InMemoryUserDetailsManager(User.withUsername("admin").password(encoder.encode(admin)).roles("ADMIN","CONSULTA").build(),User.withUsername("consulta").password(encoder.encode(consulta)).roles("CONSULTA").build());}
 @Bean SecurityFilterChain cadeia(HttpSecurity http) throws Exception {
  return http.csrf(csrf->csrf.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/actuator/health","/actuator/health/**").permitAll().requestMatchers(HttpMethod.GET,"/api/**").hasAnyRole("ADMIN","CONSULTA").requestMatchers("/api/**").hasRole("ADMIN").anyRequest().denyAll())
   .httpBasic(Customizer.withDefaults()).build();
 }
}
