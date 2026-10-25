FROM eclipse-temurin:17-jre

# CVE-2026-91403: distrust the affected eMudhra/Sectigo roots until the
# Temurin ARM64 runtime ships a vendor-confirmed fix.  Keep both Oracle and
# Temurin aliases so this remains safe across base-image variants.
RUN set -eu; \
    for alias in \
      "emsigneccrootcag3 [jdk]" \
      "cn_emsign_ecc_root_ca__g3,o_emudhra_technologies_limited,ou_emsign_pki,c_in [jdk]" \
      "comodoaaaca [jdk]" \
      "cn_aaa_certificate_services,o_comodo_ca_limited,l_salford,st_greater_manchester,c_gb [jdk]"; do \
      if keytool -list -cacerts -storepass changeit -alias "$alias" >/dev/null 2>&1; then \
        keytool -delete -cacerts -storepass changeit -alias "$alias"; \
      fi; \
    done; \
    if keytool -list -v -cacerts -storepass changeit \
        | grep -Fq "Owner: CN=emSign ECC Root CA - G3"; then \
      echo "Affected emSign root remains in the Java truststore" >&2; \
      exit 1; \
    fi; \
    if keytool -list -v -cacerts -storepass changeit \
        | grep -Fq "Owner: CN=AAA Certificate Services"; then \
      echo "Affected AAA Certificate Services root remains in the Java truststore" >&2; \
      exit 1; \
    fi

WORKDIR /app

ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar

EXPOSE 8083 8084

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
