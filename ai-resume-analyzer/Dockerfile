# Render par Java deploy karne ke liye Docker use hota hai
FROM maven:3.9-eclipse-temurin-8 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:8-jre
WORKDIR /app
COPY --from=build /app/target/ai-resume-analyzer.jar app.jar
# PORT Render khud set karta hai, DB_URL / DB_USER / DB_PASS / GEMINI_API_KEY dashboard me daalna
CMD ["java", "-jar", "app.jar"]
