FROM eclipse-temurin:17-jdk-alpine AS compilacion
WORKDIR /build
COPY src ./src
RUN mkdir -p clases \
    && javac -encoding UTF-8 -d clases $(find src/main/java -name "*.java") \
    && jar --create --file servidor.jar --main-class ar.edu.et32.batallanaval.servidor.MainServidor -C clases .

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=compilacion /build/servidor.jar ./servidor.jar
RUN mkdir -p /app/datos
ENV PUERTO=5000 \
    BATALLA_DATOS=/app/datos \
    LANG=C.UTF-8 \
    JAVA_OPTS="-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Duser.timezone=America/Argentina/Buenos_Aires"
EXPOSE 5000
CMD ["sh", "-c", "exec java $JAVA_OPTS -jar servidor.jar"]
