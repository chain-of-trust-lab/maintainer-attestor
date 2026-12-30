# maintainer-attestor

maintainer-attestor issues Source committed or Source rejected for the Authorized Maintainer. It is part of the master thesis "Enhancing
Software Supply Chain Security Through Verifiable Identity Chains and Impersonation Prevention" at TU Berlin. This is a
proof of concept, not production.

Source committed names the commit a pipeline run builds and is the run's first credential. The Delivery Pipeline of
[app-verified](https://github.com/chain-of-trust-lab/app-verified) and
[app-peer](https://github.com/chain-of-trust-lab/app-peer) waits for it in Attest commit by maintainer, for up to 5 minutes.
maintainer-attestor offers the credential to the repository agent and waits for its decision: the agent's
[repository-controller](https://github.com/chain-of-trust-lab/repository-controller) decides whether to accept it. The
credentials follow [provenance/v1](https://chain-of-trust-lab.github.io/contexts/provenance/v1).

## Rejecting a commit

Add `--reject "<reason>"` to issue Source rejected instead. The run's Attest commit by maintainer job then fails, and so
does every later run of the commit. A commit that was already attested cannot be rejected.

## What it checks

maintainer-attestor reads the run from GitHub. It refuses to attest the run unless the run builds the commit given with
`--commit` and is still running. It builds the run's `pipeline` the same way the pipeline does. The workflow digest
is the sha256 of the workflow file in that commit.

## Usage

It reads the agent's admin API key from stdin and a GitHub token that can read the repository from `GH_TOKEN`, so
neither shows up in a process list, and it never prints either of them.

```shell
GH_TOKEN=$(gh auth token) java -jar maintainer-attestor.jar --agent maintainer.verified --agents-domain goyes.info \
    --repository chain-of-trust-lab/app-verified --run <run id> --commit <sha> < <file with the admin API key>
```

`--agent` is the agent's name, its DNS name without the agents domain: each target app with agents has its own
Maintainer agent, `maintainer.verified` for app-verified and `maintainer.peer` for app-peer. The tool calls the agent's
admin API at `http://<agent>.<agents domain>`, so `--agent maintainer.verified --agents-domain goyes.info` reaches
`http://maintainer.verified.goyes.info`. `--agent` and `--repository` are separate on purpose: the evaluation points one
target app's Maintainer at another target app's repository as an attack.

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
