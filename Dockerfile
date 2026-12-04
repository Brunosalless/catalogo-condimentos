# ---------- Etapa 1: build ----------
FROM eclipse-temurin:17-jdk AS build
WORKDIR /build

# Baixa as dependencias antes de copiar o codigo (aproveita o cache do Docker).
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q package -DskipTests

# ---------- Etapa 2: modelo de IA da remocao de fundo (IS-Net, Apache-2.0) ----------
FROM scratch AS modelo
ADD --checksum=sha256:60920e99c45464f2ba57bee2ad08c919a52bbf852739e96947fbb4358c0d964a \
    https://github.com/danielgatis/rembg/releases/download/v0.0.0/isnet-general-use.onnx /modelos/isnet-general-use.onnx

# ---------- Etapa 3: execucao ----------
FROM eclipse-temurin:17-jre
WORKDIR /app

# Nao roda como root.
RUN useradd --system --uid 1001 app && mkdir -p /app/uploads && chown app /app/uploads
USER app

COPY --from=build /build/target/*.jar app.jar
COPY --from=modelo /modelos /app/modelos

ENV SPRING_PROFILES_ACTIVE=prod \
    UPLOAD_DIR=/app/uploads \
    MODELO_REMOCAO_FUNDO=/app/modelos/isnet-general-use.onnx
VOLUME /app/uploads
EXPOSE 8080

# Heap em 60%: o modelo de IA usa memoria nativa (fora do heap) ao processar fotos.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "app.jar"]
