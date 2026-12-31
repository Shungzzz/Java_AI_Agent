FROM maven:3-eclipse-temurin-21-noble AS build
WORKDIR /workspace
COPY pom.xml ./
COPY src/main/ src/main/
# The ordinary Maven jar has no bundled runtime libraries.
RUN mvn --batch-mode --no-transfer-progress compile \
    org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies \
    -DincludeScope=runtime -DoutputDirectory=/workspace/lib
COPY docker/CheckStack.java docker/CheckStack.java
RUN javac --release 21 -cp 'target/classes:lib/*' -d target/classes docker/CheckStack.java

FROM eclipse-temurin:21-jre-noble
WORKDIR /app
COPY --from=build /workspace/target/classes/ ./classes/
COPY --from=build /workspace/lib/ ./lib/
USER 10001:10001
# Override the default class with CheckStack for an offline connectivity test.
ENTRYPOINT ["java", "-cp", "/app/classes:/app/lib/*"]
CMD ["org.start_up.Main"]
