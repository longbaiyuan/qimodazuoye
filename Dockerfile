# JavaEE8 基线：必须基于 Tomcat 9（javax.servlet.*），不可使用 tomcat:10 / tomcat:11
FROM tomcat:9-jdk8

LABEL maintainer="longbaiyuan" \
      course="JAVA EE 及高级开发 实验五~八" \
      baseline="JavaEE8 / javax.* / Tomcat 9 / MySQL 8"

ENV LANG=C.UTF-8 \
    TZ=Asia/Shanghai \
    TAX_DB_URL="jdbc:mysql://mysql:3306/taxdb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true" \
    TAX_DB_USER="root" \
    TAX_DB_PASSWORD="taxdemo"

# 去掉 Tomcat 自带 ROOT 欢迎页，避免占用根上下文
RUN rm -rf /usr/local/tomcat/webapps/ROOT

# 上下文路径由 WAR 文件名决定：/qimo
COPY target/qimo.war /usr/local/tomcat/webapps/qimo.war

EXPOSE 8080
CMD ["catalina.sh", "run"]
