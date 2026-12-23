package com.grade.filter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import java.io.IOException;

/**
 * 统一字符编码过滤器：请求与响应都按 UTF-8 处理。
 * 项目自带实现，不依赖 Tomcat 的 org.apache.catalina 内部类，
 * 换到 Jetty / 其他 Servlet 容器也能正常使用。
 */
public class EncodingFilter implements Filter {

    private String encoding = "UTF-8";

    @Override
    public void init(FilterConfig filterConfig) {
        String value = filterConfig.getInitParameter("encoding");
        if (value != null && !value.trim().isEmpty()) {
            this.encoding = value.trim();
        }
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // 只统一请求编码；响应编码由各 JSP 的 page 指令 / 导出接口自己声明，
        // 这样二进制响应（Excel）的 Content-Type 不会被追加 charset
        request.setCharacterEncoding(encoding);
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // 无需释放资源
    }
}
