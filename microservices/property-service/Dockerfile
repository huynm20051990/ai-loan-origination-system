FROM eclipse-temurin:21-jre AS builder
WORKDIR extracted
ADD ./microservices/property-service/build/libs/*.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --launcher --destination . --force

FROM eclipse-temurin:21-jre
WORKDIR application
COPY --from=builder extracted/dependencies/ ./
COPY --from=builder extracted/spring-boot-loader/ ./
COPY --from=builder extracted/snapshot-dependencies/ ./
COPY --from=builder extracted/application/ ./
COPY config-repo/property-service.yml ./config/property-service.yml
COPY agentic/ ./agentic/

EXPOSE 7004

ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
