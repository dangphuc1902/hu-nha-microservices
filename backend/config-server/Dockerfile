FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Healthcheck dung wget co san trong busybox cua alpine (khong can cai them curl)
COPY target/*.jar app.jar

# Khong chay bang root
RUN addgroup -S app && adduser -S app -G app
USER app

EXPOSE 8888
ENTRYPOINT ["java", "-jar", "app.jar"]
