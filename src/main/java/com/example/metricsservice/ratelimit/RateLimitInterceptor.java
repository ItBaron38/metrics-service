package com.example.metricsservice.ratelimit;

import com.example.metricsservice.exception.RateLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    public static final String ANONYMOUS_USER = "anonymousUser";
    private final RateLimiterService rateLimiterService;

    @Override
    public boolean preHandle(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Object handler
    ) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated()
                && !ANONYMOUS_USER.equals(authentication.getPrincipal())) {

            String clientId = (String) authentication.getPrincipal();
            String method = request.getMethod();

            if (!rateLimiterService.tryConsume(clientId, method)) {
                throw new RateLimitExceededException("Rate limit exceeded. Maximum 10 rps per client, or 1000 rps globally for writes.");
            }
        }

        return true;
    }
}
