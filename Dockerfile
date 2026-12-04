# ---------- Etapa 1: build ----------
FROM eclipse-temurin:17-jdk AS build
WORKDIR /build

# Baixa as dependencias antes de copiar o codigo (aproveita o cache do Docker).
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q package -DskipTests

# ---------- Etapa 2: execucao ----------
FROM eclipse-temurin:17-jre
WORKDIR /app

# Nao roda como root.
RUN useradd --system --uid 1001 app && mkdir -p /app/uploads && chown app /app/uploads
USER app

COPY --from=build /build/target/*.jar app.jar

# O modelo de IA da remocao de fundo nao vai na imagem (precisa de muita memoria).
# Num servidor com 2 GB ou mais, monte a pasta "modelos" em /app/modelos para ativar.
ENV SPRING_PROFILES_ACTIVE=prod \
    UPLOAD_DIR=/app/uploads \
    MODELO_REMOCAO_FUNDO=/app/modelos/isnet-general-use.onnx
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "app.jar"]
