ARG ORBONE_RUNTIME_IMAGE=eclipse-temurin:17.0.21_9-jre@sha256:0b6521287f850ec1c4b31c9074c5a1ae1d67c5922c3fefd21065c7c32e244d4a
FROM ${ORBONE_RUNTIME_IMAGE}

ARG ORBONE_JAVA_RUNTIME_VERSION=Temurin-17.0.21+9

# CVE-2026-91403: verify both the default and explicitly supplied runtimes.
# Fail the build instead of silently mutating the trust store if an
# affected alias reappears in the pinned multi-platform image.
RUN set -eu; \
    java -version 2>&1 | grep -Fq "$ORBONE_JAVA_RUNTIME_VERSION"; \
    for alias in \
      "emsigneccrootcag3 [jdk]" \
      "cn_emsign_ecc_root_ca__g3,o_emudhra_technologies_limited,ou_emsign_pki,c_in [jdk]" \
      "comodoaaaca [jdk]" \
      "cn_aaa_certificate_services,o_comodo_ca_limited,l_salford,st_greater_manchester,c_gb [jdk]"; do \
      if keytool -list -cacerts -storepass changeit -alias "$alias" >/dev/null 2>&1; then \
        echo "Affected trust anchor remains in the Java truststore: $alias" >&2; \
        exit 1; \
      fi; \
    done

WORKDIR /app

ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar

EXPOSE 8083 8084

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
