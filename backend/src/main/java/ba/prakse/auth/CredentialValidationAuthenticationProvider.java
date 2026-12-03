package ba.prakse.auth;

import java.nio.charset.StandardCharsets;

import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

// Ovdje provjeravam format pristupnih podataka prije nego što Spring Security provjeri nalog.
public class CredentialValidationAuthenticationProvider implements AuthenticationProvider {

    private final DaoAuthenticationProvider delegate;
    private final Validator validator;

    public CredentialValidationAuthenticationProvider(DaoAuthenticationProvider delegate, Validator validator) {
        this.delegate = delegate;
        this.validator = validator;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String username = authentication.getName();
        Object credentials = authentication.getCredentials();
        String password = credentials instanceof String value ? value : null;
        LoginCredentials loginCredentials = new LoginCredentials(username, password);

        if (!validator.validate(loginCredentials).isEmpty()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Authentication failed");
        }

        return delegate.authenticate(authentication);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }

    private record LoginCredentials(
            @NotBlank @Size(max = 100) String username,
            @NotBlank String password
    ) {
    }
}
