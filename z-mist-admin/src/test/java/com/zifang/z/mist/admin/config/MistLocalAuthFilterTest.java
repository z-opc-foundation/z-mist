package com.zifang.z.mist.admin.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MistLocalAuthFilterTest {

    @Test
    void validTokenSetsAuthenticatedPrincipalAndClearsAfterRequest() throws Exception {
        MistLoginTokenStore store = new MistLoginTokenStore();
        String token = store.issue("alice");
        MistLocalAuthFilter filter = new MistLocalAuthFilter(store);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        Authentication[] seen = new Authentication[1];
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            seen[0] = SecurityContextHolder.getContext().getAuthentication();
        });

        assertNotNull(seen[0]);
        assertEquals("alice", seen[0].getName());
        assertTrue(seen[0].getAuthorities().stream()
                .anyMatch(a -> "mist:secret:read".equals(a.getAuthority())));
        assertTrue(seen[0].getAuthorities().stream()
                .anyMatch(a -> "mist:secret:write".equals(a.getAuthority())));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void missingOrUnknownTokenLeavesRequestUnauthenticated() throws Exception {
        MistLoginTokenStore store = new MistLoginTokenStore();
        MistLocalAuthFilter filter = new MistLocalAuthFilter(store);

        for (String header : new String[]{null, "Bearer unknown-token"}) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            if (header != null) {
                request.addHeader("Authorization", header);
            }
            boolean[] invoked = new boolean[1];
            filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
                invoked[0] = true;
                assertFalse(SecurityContextHolder.getContext().getAuthentication() != null
                        && SecurityContextHolder.getContext().getAuthentication().isAuthenticated());
            });
            assertTrue(invoked[0]);
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        }
    }

    @Test
    void revokedTokenNoLongerAuthenticates() throws Exception {
        MistLoginTokenStore store = new MistLoginTokenStore();
        String token = store.issue("bob");
        store.revoke(token);
        MistLocalAuthFilter filter = new MistLocalAuthFilter(store);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        Authentication[] seen = new Authentication[1];
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) ->
                seen[0] = SecurityContextHolder.getContext().getAuthentication());

        assertNull(seen[0]);
    }
}
