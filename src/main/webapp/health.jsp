<%@ page contentType="text/plain; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.example.qimo.config.Database, java.sql.Connection, java.sql.ResultSet, java.sql.Statement" %>
<%-- 健康检查页：部署后验证脚本与 Docker healthcheck 直接读取本页，JavaEE8 JSP 2.3 --%>
<%
    response.setHeader("Cache-Control", "no-store");
    response.setCharacterEncoding("UTF-8");
    try (Connection conn = Database.getConnection();
         Statement st = conn.createStatement();
         ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM sys_user")) {
        int users = rs.next() ? rs.getInt(1) : 0;
        out.print("OK | JavaEE8 Tomcat9 | MySQL connected | sys_user=" + users
                + " | " + new java.util.Date());
    } catch (Exception e) {
        response.setStatus(500);
        out.print("FAIL | " + e.getClass().getSimpleName() + " | " + e.getMessage());
    }
%>
