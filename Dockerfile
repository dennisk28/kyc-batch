FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/kyc-batch-0.0.1-SNAPSHOT.jar /app/app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
