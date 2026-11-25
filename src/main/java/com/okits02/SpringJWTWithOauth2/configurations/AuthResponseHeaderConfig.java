package com.okits02.SpringJWTWithOauth2.configurations;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Gan {@code Cache-Control: no-store} cho moi response duoi {@code /auth/**}.
 *
 * <p>RFC 6749 muc 5.1 bat buoc header nay cho response co chua token. Xem
 * {@code docs/cache-control-no-store.md} de biet tai sao.
 */
@Configuration
public class AuthResponseHeaderConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new NoStoreInterceptor()).addPathPatterns("/auth/**");
    }

    private static class NoStoreInterceptor implements HandlerInterceptor {

        /**
         * Dat o preHandle chu khong phai postHandle: header phai co truoc khi
         * Spring bat dau ghi body, vi ghi body la luc response duoc commit va
         * sau do moi setHeader deu bi bo qua im lang.
         */
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            // Cho proxy HTTP/1.0 cu khong hieu Cache-Control.
            response.setHeader(HttpHeaders.PRAGMA, "no-cache");
            return true;
        }
    }
}
