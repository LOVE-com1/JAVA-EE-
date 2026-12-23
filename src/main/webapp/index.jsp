<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%--
    首页只做一次转发：真正的看板逻辑在 com.grade.servlet.HomeServlet 里，
    这样 JSP 中不出现 Java 代码，也保证直接访问 /index.jsp 和访问 "/" 效果一致。
--%>
<jsp:forward page="/home"/>
