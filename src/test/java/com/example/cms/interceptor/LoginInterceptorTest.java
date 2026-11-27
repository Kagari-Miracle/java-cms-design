package com.example.cms.interceptor;

import com.example.cms.aspect.PermissionAspect;
import com.example.cms.dto.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginInterceptorTest {

    private final LoginInterceptor interceptor = new LoginInterceptor(new ObjectMapper());

    @Test
    void apiRequestWithoutLoginShouldReturn401Json() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/cms/api/users");
        request.setContextPath("/cms");
        request.setRequestURI("/cms/api/users");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("\"code\":401"));
    }

    @Test
    void pageRequestWithoutLoginShouldRedirectToLogin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/cms/system/users");
        request.setContextPath("/cms");
        request.setRequestURI("/cms/system/users");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals("/cms/login", response.getRedirectedUrl());
    }

    @Test
    void loggedInRequestShouldPass() throws Exception {
        LoginUser user = new LoginUser();
        user.setUserId(1L);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(PermissionAspect.SESSION_KEY, user);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/cms/api/users");
        request.setContextPath("/cms");
        request.setRequestURI("/cms/api/users");
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }
}
