ARG SOURCE_IMAGE=orb-one-production-orbone-server:17.0.21.1-orbone-hotfix
ARG TEMURIN_BASE=eclipse-temurin:17.0.21_9-jre@sha256:0b6521287f850ec1c4b31c9074c5a1ae1d67c5922c3fefd21065c7c32e244d4a

FROM ${SOURCE_IMAGE} AS source

# Preserve the existing OS layer and replace only Java. The source application's
# filesystem, metadata and configuration do not become layers of this image.
FROM ${TEMURIN_BASE} AS runtime
LABEL org.opencontainers.image.source="https://github.com/orb-one/orb-one-server"
RUN rm -rf /opt/java/openjdk
COPY --from=source /opt/java/openjdk/ /opt/java/openjdk/

RUN set -eu; \
    test "$(uname -m)" = aarch64; \
    grep -Fxq 'JAVA_RUNTIME_VERSION="17.0.21.1-internal+0-orbone-hotfix"' /opt/java/openjdk/release; \
    grep -Fxq 'SOURCE=".:git:10ebaa9a96d1"' /opt/java/openjdk/release; \
    cd /opt/java/openjdk; \
    printf '%s\n' \
      '2986b7588370d012339f485966087ac702ce798882870094b7d266da81cf6c2e  bin/java' \
      'c7bc4c4e6ff3d291b8d54498f53ba06882309d0a6c0c48776e0637e9de857be8  lib/modules' \
      'eb08cc7127cadffe416f375dd3bf9320963fdcd0afda6be1a8d70a022e9eaf9f  lib/server/libjvm.so' \
      '7325bc58ccd85f915475c49f91890daea1ab328efc2c7f4bd206588d63e0fe89  lib/security/cacerts' \
      | sha256sum -c -; \
    java -version 2>&1 | grep -Fq '17.0.21.1-internal+0-orbone-hotfix'
