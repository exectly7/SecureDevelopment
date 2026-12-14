FROM golang:1.25-alpine AS base
ENV CGO_ENABLED=0 GOMAXPROCS=2

FROM base AS server
RUN --mount=type=cache,target=/go/pkg/mod --mount=type=cache,target=/root/.cache/go-build \
    go install -trimpath -ldflags="-s -w" github.com/minio/minio@RELEASE.2025-10-15T17-29-55Z

FROM base AS client
RUN --mount=type=cache,target=/go/pkg/mod --mount=type=cache,target=/root/.cache/go-build \
    go install -trimpath -ldflags="-s -w" github.com/minio/mc@RELEASE.2025-08-13T08-35-41Z

FROM alpine:3.22
COPY --from=server /go/bin/minio /usr/local/bin/
COPY --from=client /go/bin/mc /usr/local/bin/
RUN mkdir /data && chown 10001:10001 /data
USER 10001:10001
ENV HOME=/tmp
ENTRYPOINT ["minio"]
COPY init.sh /init.sh
