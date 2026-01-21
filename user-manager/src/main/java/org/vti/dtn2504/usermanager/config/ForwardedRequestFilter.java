package org.vti.dtn2504.usermanager.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ForwardedRequestFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;

        String forwardedHost = httpRequest.getHeader("X-Forwarded-Host");
        String forwardedProto = httpRequest.getHeader("X-Forwarded-Proto");
        String forwardedPort = httpRequest.getHeader("X-Forwarded-Port");

        log.debug("Original - Host: {}, ServerName: {}, ServerPort: {}, Scheme: {}",
                httpRequest.getHeader("Host"),
                httpRequest.getServerName(),
                httpRequest.getServerPort(),
                httpRequest.getScheme());

        log.debug("X-Forwarded - Host: {}, Proto: {}, Port: {}",
                forwardedHost, forwardedProto, forwardedPort);

        if (forwardedHost != null) {
            HttpServletRequestWrapper wrapper = new HttpServletRequestWrapper(httpRequest) {
                @Override
                public String getServerName() {
                    String host = forwardedHost.split(":")[0];
                    log.debug("Override getServerName: {}", host);
                    return host;
                }

                @Override
                public int getServerPort() {
                    if (forwardedPort != null) {
                        int port = Integer.parseInt(forwardedPort);
                        log.debug("Override getServerPort from X-Forwarded-Port: {}", port);
                        return port;
                    }
                    if (forwardedHost.contains(":")) {
                        int port = Integer.parseInt(forwardedHost.split(":")[1]);
                        log.debug("Override getServerPort from Host header: {}", port);
                        return port;
                    }
                    int port = "https".equals(forwardedProto) ? 443 : 80;
                    log.debug("Override getServerPort default: {}", port);
                    return port;
                }

                @Override
                public String getScheme() {
                    String scheme = forwardedProto != null ? forwardedProto : super.getScheme();
                    log.debug("Override getScheme: {}", scheme);
                    return scheme;
                }

                @Override
                public boolean isSecure() {
                    return "https".equals(getScheme());
                }

                @Override
                public StringBuffer getRequestURL() {
                    StringBuffer url = new StringBuffer();
                    String scheme = getScheme();
                    int port = getServerPort();

                    url.append(scheme).append("://").append(getServerName());

                    if ((scheme.equals("http") && port != 80) || (scheme.equals("https") && port != 443)) {
                        url.append(":").append(port);
                    }

                    url.append(getRequestURI());

                    log.debug("Override getRequestURL: {}", url);
                    return url;
                }
            };

            chain.doFilter(wrapper, response);
        } else {
            chain.doFilter(request, response);
        }
    }
}
