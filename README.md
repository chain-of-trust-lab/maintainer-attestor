# maintainer-attestor

maintainer-attestor issues Source committed for the Authorized Maintainer. It is part of the master thesis "Enhancing
Software Supply Chain Security Through Verifiable Identity Chains and Impersonation Prevention" at TU Berlin. This is a
proof of concept, not production.

Source committed names the commit a pipeline run builds and is the run's first credential. The Delivery Pipeline of
[rest-api](https://github.com/chain-of-trust-lab/rest-api) waits for it in Verify Source, for up to 1 hour.
maintainer-attestor offers the credential to the repository agent and waits for its decision: the agent's
[repository-controller](https://github.com/chain-of-trust-lab/repository-controller) decides whether to accept it. The
credentials follow [provenance/v1](https://chain-of-trust-lab.github.io/contexts/provenance/v1).

## What it checks

maintainer-attestor reads the run from GitHub. It refuses to attest the run unless the run builds the commit given with
`--commit` and is still running. It builds the run's `pipelineRun` the same way the pipeline does. The workflow digest
is the sha256 of the workflow file in that commit.

## Usage

It reads the agent's admin API key from stdin and a GitHub token that can read the repository from `GH_TOKEN`, so
neither shows up in a process list, and it never prints either of them.

```shell
GH_TOKEN=$(gh auth token) java -jar maintainer-attestor.jar --agent maintainer --agents-domain <agents domain> \
    --repository chain-of-trust-lab/rest-api --run <run id> --commit <sha> < <file with the admin API key>
```

A failure ends with `ERROR: <what to do>` and exit code 1.

## Build and release

`./gradlew test fatJar` builds `build/libs/maintainer-attestor.jar` with Java 25. The same commit always gives the same
bytes. The build reads [attestor-core](https://github.com/chain-of-trust-lab/attestor-core) and
[acapy-client](https://github.com/chain-of-trust-lab/acapy-client) from GitHub Packages, which needs a token even to
read a public package: set `gpr.user` and `gpr.token` in `~/.gradle/gradle.properties`, or `GITHUB_ACTOR` and
`GITHUB_TOKEN`.

To make a release, push a tag `vX.Y.Z`. The release workflow then tests and builds the jar, and publishes it with its
sha256.

## License

[Apache License 2.0](LICENSE)
