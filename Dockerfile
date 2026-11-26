FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B clean package

FROM tomcat:10.1-jdk21-temurin
ENV CATALINA_OPTS="-Dfile.encoding=UTF-8 -Duser.timezone=UTC"
RUN apt-get update && apt-get install -y --no-install-recommends curl \
  && rm -rf /var/lib/apt/lists/* /usr/local/tomcat/webapps/*
COPY --from=build /build/target/electrolab-workshop.war /usr/local/tomcat/webapps/ROOT.war
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD ["/bin/sh", "-c", "curl -fsS http://localhost:8080/api/dashboard || exit 1"]