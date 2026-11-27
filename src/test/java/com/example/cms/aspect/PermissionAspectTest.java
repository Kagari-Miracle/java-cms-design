package com.example.cms.aspect;

import com.example.cms.common.ForbiddenException;
import com.example.cms.common.UnauthorizedException;
import com.example.cms.dto.LoginUser;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

class PermissionAspectTest {

    private final PermissionAspect aspect = new PermissionAspect();

    @RequirePermission("user:add")
    public void securedMethod() {
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void shouldRejectWhenNoRequestContext() throws Throwable {
        ProceedingJoinPoint point = Mockito.mock(ProceedingJoinPoint.class);
        assertThrows(UnauthorizedException.class, () -> aspect.around(point, annotation()));
    }

    @Test
    void shouldRejectWhenSessionHasNoUser() throws Throwable {
        bindSession(new MockHttpSession());
        ProceedingJoinPoint point = Mockito.mock(ProceedingJoinPoint.class);
        assertThrows(UnauthorizedException.class, () -> aspect.around(point, annotation()));
    }

    @Test
    void shouldRejectWhenPermissionMissing() throws Throwable {
        LoginUser user = new LoginUser();
        user.setUserId(2L);
        user.setUsername("editor");
        user.setRoleCodes(Collections.singletonList("CONTENT_EDITOR"));
        user.setPermissions(Set.of("user:query"));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(PermissionAspect.SESSION_KEY, user);
        bindSession(session);

        ProceedingJoinPoint point = Mockito.mock(ProceedingJoinPoint.class);
        ForbiddenException ex = assertThrows(ForbiddenException.class, () -> aspect.around(point, annotation()));
        assertEquals(403, ex.getResultCode().getCode());
    }

    @Test
    void shouldPassWhenPermissionGranted() throws Throwable {
        LoginUser user = new LoginUser();
        user.setUserId(1L);
        user.setUsername("admin");
        user.setRoleCodes(Collections.singletonList("SUPER_ADMIN"));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(PermissionAspect.SESSION_KEY, user);
        bindSession(session);

        ProceedingJoinPoint point = Mockito.mock(ProceedingJoinPoint.class);
        when(point.proceed()).thenReturn("ok");
        assertEquals("ok", aspect.around(point, annotation()));
    }

    private RequirePermission annotation() throws NoSuchMethodException {
        return getClass().getMethod("securedMethod").getAnnotation(RequirePermission.class);
    }

    private void bindSession(MockHttpSession session) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
}
