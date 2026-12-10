package vn.pam.config.security.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.pam.config.security.AuthUser;
import vn.pam.core.app.user.repo.UserRepo;

import java.io.IOException;
import java.util.List;

/**
 * Đọc JWT từ cookie HttpOnly {@code pam_token} (L-10), nạp user từ DB mỗi request để
 * role/khoá tài khoản có hiệu lực ngay. Token mang version cũ (đã đăng xuất / đổi mật khẩu) bị bỏ qua.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final AuthCookie authCookie;
    private final UserRepo userRepo;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        authCookie.read(request)
                .flatMap(tokenProvider::parse)
                .flatMap(claims -> userRepo.findById(claims.userId())
                        .filter(u -> u.tokenVer() == claims.version()))
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .ifPresent(u -> {
                    AuthUser principal = new AuthUser(u.getId(), u.getRole());
                    var auth = new UsernamePasswordAuthenticationToken(
                            principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole())));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                });
        chain.doFilter(request, response);
    }
}
