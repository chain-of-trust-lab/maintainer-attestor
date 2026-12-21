package com.github.chainoftrustlab.attestor.maintainer;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.chainoftrustlab.acapy.testing.Data;
import com.github.chainoftrustlab.acapy.testing.StubAcaPy.Reply;
import com.github.chainoftrustlab.attestor.core.config.Command;
import com.github.chainoftrustlab.attestor.core.support.Sha256;
import com.github.chainoftrustlab.attestor.core.testing.Examples;
import com.github.chainoftrustlab.attestor.core.testing.Stub;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.chainoftrustlab.acapy.support.Json.obj;
import static org.assertj.core.api.BDDAssertions.then;

@DisplayName("UT. MainTest.")
class MainTest {
    private static final String RUN_PATH = "/repos/%s/actions/runs/%s".formatted(Stub.REPOSITORY, Stub.RUN);
    private static final String WORKFLOW_PATH = "/repos/%s/contents/.github/workflows/pipeline.yml".formatted(Stub.REPOSITORY);
    private static final byte[] WORKFLOW = "name: Delivery Pipeline\n".getBytes(StandardCharsets.UTF_8);
    private static final String SEND_OFFER = "/issue-credential-2.0/send-offer";

    private final Stub stub = new Stub();

    @AfterEach
    void close() {
        stub.close();
    }

    @DisplayName("T1. GIVEN a running pipeline, WHEN source-committed, THEN the maintainer's agent offers Source committed for the run")
    @Test
    void test1() {
        // given
        github();
        agent("maintainer", Examples.MAINTAINER.id());
        issues("maintainer", Examples.sourceCommitted());

        // when
        var actual = Main.run(stub.context(Command.SOURCE_COMMITTED, "maintainer.verified").config(), stub.time());

        // then
        then(actual.credential()).isEqualTo(Examples.sourceCommitted());
        var offered = Data.parse(stub.call("maintainer", "POST", SEND_OFFER).body());
        then(offered.at("/filter/ld_proof/credential/credentialSubject/pipelineRun/workflowDigest").asText()).isEqualTo(Sha256.digest(WORKFLOW));
        then(stub.calls("maintainer", "POST", "/present-proof-2.0/send-request")).isEmpty();
    }

    private void github() {
        stub.on(Stub.GITHUB, "GET", RUN_PATH, Reply.ok("""
                {"id": %s, "run_attempt": 1, "head_sha": "%s", "path": ".github/workflows/pipeline.yml", "status": "in_progress"}"""
                .formatted(Stub.RUN, Stub.COMMIT)));
        stub.on(Stub.GITHUB, "GET", WORKFLOW_PATH, Reply.bytes(WORKFLOW));
    }

    private void agent(String agent, String did) {
        stub.on(agent, "GET", "/wallet/did/public", Reply.ok("{\"result\": {\"did\": \"%s\"}}".formatted(did)));
        stub.on(agent, "GET", "/connections", Reply.ok("""
                {"results": [{"connection_id": "c1", "state": "completed", "their_public_did": "%s", "created_at": "2026-12-07"}]}"""
                .formatted(Examples.REPOSITORY_AGENT.id())));
    }

    private void issues(String agent, ObjectNode signed) {
        stub.on(agent, "POST", SEND_OFFER, Reply.ok("{\"cred_ex_id\": \"x1\"}"));
        var record = obj("cred_ex_record", obj(
                "state", "done",
                "by_format", obj("cred_issue", obj("ld_proof", signed))
        ));
        stub.on(agent, "GET", "/issue-credential-2.0/records/x1", Reply.ok(record.toString()));
    }

    private static ObjectNode ofThisRun(ObjectNode credential) {
        var pipelineRun = (ObjectNode) credential.at("/credentialSubject/pipelineRun");
        pipelineRun.put("workflowDigest", Sha256.digest(WORKFLOW));
        return credential;
    }
}
