#!/bin/sh

set -euf
[ "${MVNW_VERBOSE-}" != true ] || set -x

MAVEN_HOME="${MAVEN_HOME:-${HOME}/.m2/wrapper/dists/apache-maven-3.9.6}"

if [ ! -f "${MAVEN_HOME}/bin/mvn" ]; then
    mkdir -p "${MAVEN_HOME}"
    MAVEN_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.6/apache-maven-3.9.6-bin.tar.gz"
    echo "Downloading Maven from ${MAVEN_URL}..."
    curl -fsSL "${MAVEN_URL}" | tar -xz -C "${MAVEN_HOME}" --strip-components=1
fi

exec "${MAVEN_HOME}/bin/mvn" "$@"
