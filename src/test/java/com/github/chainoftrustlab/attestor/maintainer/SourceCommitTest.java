package com.github.chainoftrustlab.attestor.maintainer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.chainoftrustlab.acapy.support.Json;
import com.github.chainoftrustlab.acapy.testing.Data;
import com.github.chainoftrustlab.acapy.testing.StubAcaPy.Reply;
import com.github.chainoftrustlab.attestor.core.attest.Context;
import com.github.chainoftrustlab.attestor.core.attest.Progress;
import com.github.chainoftrustlab.attestor.core.config.Command;
import com.github.chainoftrustlab.attestor.core.config.Config;
import com.github.chainoftrustlab.attestor.core.testing.Examples;
import com.github.chainoftrustlab.attestor.core.testing.Stub;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.chainoftrustlab.acapy.support.Json.obj;
import static org.assertj.core.api.BDDAssertions.then;

@DisplayName("UT. SourceCommitTest.")
class SourceCommitTest {
    private final Stub stub = new Stub();
    private final SourceCommit target = SourceCommit.INSTANCE;

    @AfterEach
    void close() {
        stub.close();
    }

    @DisplayName("T1. GIVEN the run of the commit, WHEN run, THEN offers the repository agent a Source committed credential like the example")
    @Test
    void test1() {
        // given
        var signed = Examples.sourceCommitted();
        stub.on("maintainer", "POST", "/issue-credential-2.0/send-offer", Reply.ok("{\"cred_ex_id\": \"x1\"}"));
        stub.on("maintainer", "GET", "/issue-credential-2.0/records/x1", Reply.ok(obj("cred_ex_record", obj(
                "cred_ex_id", "x1",
                "state", "done",
                "by_format", obj("cred_issue", obj("ld_proof", signed))
        )).toString()));
        var started = stub.started(Command.SOURCE_COMMITTED, "maintainer", Examples.MAINTAINER, Examples.REPOSITORY_AGENT);

        // when
        var actual = target.run(new Progress.RunFound(started, Examples.RUN));

        // then
        then(actual.credential()).isEqualTo(signed);
        var offer = Data.parse(stub.call("maintainer", "POST", "/issue-credential-2.0/send-offer").body());
        then(offer.path("connection_id").asText()).isEqualTo("c1");
        then(offer.path("auto_issue").asBoolean()).isTrue();
        then(offer.at("/filter/ld_proof/options/proofType").asText()).isEqualTo("Ed25519Signature2018");
        var credential = offer.at("/filter/ld_proof/credential");
        then(credential.path("id").asText()).startsWith("urn:uuid:");
        then(credential.path("issuanceDate").asText()).matches("\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d:\\d\\dZ");
        then(Json.texts(credential.path("type"))).containsExactly("VerifiableCredential", "ProvenanceCredential", "SourceCommitted");
        then(unsigned(credential)).isEqualTo(unsigned(signed));
    }

    @DisplayName("T2. GIVEN a reason, WHEN run, THEN offers a Source rejected credential with that reason")
    @Test
    void test2() {
        // given
        var signed = Examples.sourceCommitted();
        stub.on("maintainer", "POST", "/issue-credential-2.0/send-offer", Reply.ok("{\"cred_ex_id\": \"x1\"}"));
        stub.on("maintainer", "GET", "/issue-credential-2.0/records/x1", Reply.ok(obj("cred_ex_record", obj(
                "cred_ex_id", "x1",
                "state", "done",
                "by_format", obj("cred_issue", obj("ld_proof", signed))
        )).toString()));
        var started = stub.started(Command.SOURCE_COMMITTED, "maintainer", Examples.MAINTAINER, Examples.REPOSITORY_AGENT);
        var config = started.context().config();
        var rejecting = new Config(
                config.command(),
                config.agent(),
                config.agentsDomain(),
                config.repository(),
                config.runId(),
                config.commit(),
                config.organization(),
                "not my commit",
                config.adminKey(),
                config.githubToken(),
                config.githubApi()
        );
        var context = new Context(rejecting, started.context().agent(), started.context().github(), started.context().exchange());

        // when
        target.run(new Progress.RunFound(new Progress.Started(context, started.self(), started.custodian()), Examples.RUN));

        // then
        var offer = Data.parse(stub.call("maintainer", "POST", "/issue-credential-2.0/send-offer").body());
        var credential = offer.at("/filter/ld_proof/credential");
        then(Json.texts(credential.path("type"))).containsExactly("VerifiableCredential", "ProvenanceCredential", "SourceRejected");
        then(credential.at("/credentialSubject/artifact/reason").asText()).isEqualTo("not my commit");
    }

    private static ObjectNode unsigned(JsonNode credential) {
        var copy = (ObjectNode) credential.deepCopy();
        copy.remove(List.of("id", "issuanceDate", "proof"));
        return copy;
    }
}
