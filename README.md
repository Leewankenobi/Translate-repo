# Translate-repo

Agent pipeline that translates goruby (Go) into Java.

## Setup

1. `docker build -t translate-env .`
2. Create `.env` in the repo root (gitignored, never commit it):
   - `CLAUDE_CODE_OAUTH_TOKEN`: your own token, from `docker run --rm -it translate-env claude setup-token`
   - `DEEPSEEK_API_KEY`: needed later, for the test back-translation

## Run

```
docker run --rm -it --env-file .env -v "${PWD}:/work" translate-env python3 agent/run.py analyse
docker run --rm -it -v "${PWD}:/work" translate-env python3 agent/run.py plan
docker run --rm -it --env-file .env -v "${PWD}:/work" -v translate-home:/root translate-env python3 agent/run.py skeleton
```

`analyse` writes `agent/graph_reviewed.json` (`--no-agent`: static graph only, no token needed). `plan` prints the translation order. `skeleton` first lets an agent set up the build tool (`translated/build.json`), then writes Java stubs of every package to `translated/` (`--package token`: one package only). Run `skeleton` and later phases in the container; `-v translate-home:/root` keeps the build tool's downloads between runs (a Docker volume, nothing on your computer).
