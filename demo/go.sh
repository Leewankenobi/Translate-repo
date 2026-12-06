# Runs the Go original on a Ruby file, to compare with the Java translation.
# From the repository root: docker run --rm -v "${PWD}:/work" -v translate-home:/root translate-env sh /work/demo/go.sh /work/demo/account.rb
export GO111MODULE=off GOPATH=/tmp/gp GOFLAGS=-vet=off
mkdir -p /tmp/gp/src/github.com/goruby && ln -sfn /work/original/goruby-master /tmp/gp/src/github.com/goruby/goruby
(cd /tmp/gp/src/github.com/goruby/goruby && go build -o /tmp/goruby .) || exit 1
/tmp/goruby "$@"
