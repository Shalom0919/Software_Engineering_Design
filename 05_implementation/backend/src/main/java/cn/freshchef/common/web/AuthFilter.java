package cn.freshchef.common.web;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.ActorResolver;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.BizException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 认证过滤器：请求带 {@code Authorization: Bearer <令牌>} 时调用 {@link ActorResolver} 构造 Actor。
 * 令牌无效一律 401，不静默降为游客；没带令牌的请求放行，是否允许匿名由 {@link AccessInterceptor} 判断。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AuthFilter extends OncePerRequestFilter {

    /** 退出登录：令牌失效时也要返回成功，本过滤器不解析它的令牌（API-AUTH-04）。 */
    public static final String LOGOUT_PATH = "/api/v1/auth/logout";

    private static final String PREFIX = "Bearer ";

    private final ActorResolver actorResolver;
    private final ObjectMapper objectMapper;

    public AuthFilter(ActorResolver actorResolver, ObjectMapper objectMapper) {
        this.actorResolver = actorResolver;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/") || request.getRequestURI().equals(LOGOUT_PATH);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        try {
            if (header != null && header.startsWith(PREFIX)) {
                Actor actor = actorResolver.requireActor(header.substring(PREFIX.length()).trim());
                ActorContext.set(actor);
            }
            chain.doFilter(request, response);
        } catch (BizException e) {
            writeError(response, e);
        } finally {
            ActorContext.clear();
        }
    }

    private void writeError(HttpServletResponse response, BizException e) throws IOException {
        response.setStatus(e.getErrorCode().getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.fail(e.getErrorCode().getCode(), e.getMessage()));
    }
}
