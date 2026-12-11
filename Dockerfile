
# Java 17 base image
FROM eclipse-temurin:17-jdk

# Set working directory
WORKDIR /app

# Copy Maven project
COPY . .

# Build Spring Boot application
RUN chmod +x mvnw && ./mvnw clean package -DskipTests

# Expose backend port
EXPOSE 8081

# Run Spring Boot application
CMD ["sh", "-c", "java -jar target/*.jar"]
