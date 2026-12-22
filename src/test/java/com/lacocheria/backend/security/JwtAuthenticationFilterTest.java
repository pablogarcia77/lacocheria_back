package com.lacocheria.backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {
    private final JwtService tokens = new JwtService("0123456789abcdef0123456789abcdef");
    private final UserAccountRepository users = mock(UserAccountRepository.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(tokens, users);

    @Test
    void deniesInvalidTokensWithoutContinuingTheRequest() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer invalid-token");
        var response = new MockHttpServletResponse();
        var proceeded = new AtomicBoolean();

        filter.doFilter(request, response, (ignoredRequest, ignoredResponse) -> proceeded.set(true));

        assertEquals(401, response.getStatus());
        assertFalse(proceeded.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void usesCurrentDatabaseRoleAndDeniesDeletedAccounts() throws Exception {
        String token = tokens.issueToken(new UserAccount("seller", "hash", UserRole.ADMINISTRADOR));
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        var response = new MockHttpServletResponse();
        var observedAuthentication = new AtomicReference<Authentication>();
        when(users.findByUsername("seller"))
                .thenReturn(Optional.of(new UserAccount("seller", "hash", UserRole.VENDEDOR)));

        filter.doFilter(request, response, (ignoredRequest, ignoredResponse) ->
                observedAuthentication.set(SecurityContextHolder.getContext().getAuthentication()));

        assertEquals(200, response.getStatus());
        assertNotNull(observedAuthentication.get());
        assertTrue(observedAuthentication.get().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_VENDEDOR")));
        assertFalse(observedAuthentication.get().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMINISTRADOR")));
        assertNull(SecurityContextHolder.getContext().getAuthentication());

        var revokedRequest = new MockHttpServletRequest();
        revokedRequest.addHeader("Authorization", "Bearer " + token);
        var revokedResponse = new MockHttpServletResponse();
        when(users.findByUsername("seller")).thenReturn(Optional.empty());
        var proceeded = new AtomicBoolean();
        filter.doFilter(revokedRequest, revokedResponse,
                (ignoredRequest, ignoredResponse) -> proceeded.set(true));
        assertEquals(401, revokedResponse.getStatus());
        assertFalse(proceeded.get());
    }

    @Test
    void deniesPreviouslyIssuedTokensWhenAccountIsSuspended() throws Exception {
        UserAccount account = new UserAccount("seller", "hash", UserRole.VENDEDOR);
        String token = tokens.issueToken(account);
        account.setActive(false);
        when(users.findByUsername("seller")).thenReturn(Optional.of(account));
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        var response = new MockHttpServletResponse();
        var proceeded = new AtomicBoolean();

        filter.doFilter(request, response, (ignoredRequest, ignoredResponse) -> proceeded.set(true));

        assertEquals(401, response.getStatus());
        assertFalse(proceeded.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
