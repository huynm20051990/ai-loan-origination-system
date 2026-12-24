FROM eclipse-temurin:21-jre AS builder
WORKDIR extracted
ADD ./microservices/assessment-service/build/libs/*.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --launcher --destination . --force

FROM eclipse-temurin:21-jre
WORKDIR application
COPY --from=builder extracted/dependencies/ ./
COPY --from=builder extracted/spring-boot-loader/ ./
COPY --from=builder extracted/snapshot-dependencies/ ./
COPY --from=builder extracted/application/ ./
COPY config-repo/assessment-service.yml ./config/assessment-service.yml
COPY agentic/ ./agentic/

EXPOSE 7006

ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
