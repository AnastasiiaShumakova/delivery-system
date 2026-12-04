FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY service-support/pom.xml service-support/
COPY auth-service-v3/pom.xml auth-service-v3/
COPY catalog-service/pom.xml catalog-service/
COPY order-service/pom.xml order-service/
COPY delivery-service/pom.xml delivery-service/
COPY payment-service/pom.xml payment-service/
COPY service-support/src service-support/src
COPY auth-service-v3/src auth-service-v3/src
COPY catalog-service/src catalog-service/src
COPY order-service/src order-service/src
COPY delivery-service/src delivery-service/src
COPY payment-service/src payment-service/src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S app && adduser -S -G app app && mkdir -p /app/keys && chown -R app:app /app
WORKDIR /app
USER app
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

FROM runtime AS auth
COPY --from=build /workspace/auth-service-v3/target/*-SNAPSHOT.jar /app/app.jar
EXPOSE 8082

FROM runtime AS catalog
COPY --from=build /workspace/catalog-service/target/*-SNAPSHOT.jar /app/app.jar
EXPOSE 8081

FROM runtime AS order
COPY --from=build /workspace/order-service/target/*-SNAPSHOT.jar /app/app.jar
EXPOSE 8083

FROM runtime AS delivery
COPY --from=build /workspace/delivery-service/target/*-SNAPSHOT.jar /app/app.jar
EXPOSE 8084

FROM runtime AS payment
COPY --from=build /workspace/payment-service/target/*-SNAPSHOT.jar /app/app.jar
EXPOSE 8085
