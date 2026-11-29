# ---- Étape WAR/Maven ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
RUN mvn -q -B dependency:go-offline

COPY src ./src
RUN mvn -q -B -DskipTests package

# ---- Étape tomcat11----
FROM tomcat:11.0-jre21-temurin

# Retire les applications livrées par défaut (ROOT, docs, exemples)
RUN rm -rf /usr/local/tomcat/webapps/*

COPY --from=build /build/target/AssurCY2000.war /usr/local/tomcat/webapps/ROOT.war

# Pièces justificatives écrites hors du WAR, dans le volume monté par docker-compose
ENV UPLOADS_DIR=/uploads
VOLUME /uploads

EXPOSE 8080
