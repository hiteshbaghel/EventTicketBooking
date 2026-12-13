#!/bin/sh
set -eu

# Convert Render-style postgresql:// or postgres:// URLs into JDBC variables for Spring Boot.
RAW_URL="${DB_URL:-${DATABASE_URL:-}}"
case "$RAW_URL" in
  postgresql://*|postgres://*)
    WITHOUT_SCHEME="${RAW_URL#*://}"
    case "$WITHOUT_SCHEME" in
      *@*)
        CREDENTIALS="${WITHOUT_SCHEME%%@*}"
        HOST_AND_PATH="${WITHOUT_SCHEME#*@}"
        export DB_USER="${DB_USER:-${CREDENTIALS%%:*}}"
        export DB_PASSWORD="${DB_PASSWORD:-${CREDENTIALS#*:}}"
        ;;
      *)
        HOST_AND_PATH="$WITHOUT_SCHEME"
        ;;
    esac
    HOST_PORT="${HOST_AND_PATH%%/*}"
    PATH_AND_QUERY="${HOST_AND_PATH#*/}"
    case "$HOST_PORT" in
      *.render.com*|*.rds.amazonaws.com*)
        case "$PATH_AND_QUERY" in
          *sslmode=*) ;;
          *\?*) PATH_AND_QUERY="${PATH_AND_QUERY}&sslmode=require" ;;
          *) PATH_AND_QUERY="${PATH_AND_QUERY}?sslmode=require" ;;
        esac
        ;;
    esac
    case "$HOST_PORT" in
      *:*) ;;
      *) HOST_PORT="${HOST_PORT}:5432" ;;
    esac
    export DB_URL="jdbc:postgresql://${HOST_PORT}/${PATH_AND_QUERY}"
    ;;
esac

exec java ${JAVA_OPTS:-} -Dserver.port="${PORT:-8080}" -jar /app/app.jar
