FROM eclipse-temurin:21-jre AS builder
WORKDIR extracted
ADD ./spring-cloud/api-gateway/build/libs/*.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --launcher --destination . --force

FROM eclipse-temurin:21-jre
WORKDIR application
COPY --from=builder extracted/dependencies/ ./
COPY --from=builder extracted/spring-boot-loader/ ./
COPY --from=builder extracted/snapshot-dependencies/ ./
COPY --from=builder extracted/application/ ./
COPY config-repo/api-gateway.yml ./config/api-gateway.yml

EXPOSE 8081

ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
