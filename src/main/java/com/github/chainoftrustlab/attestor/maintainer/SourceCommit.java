package com.github.chainoftrustlab.attestor.maintainer;

import com.github.chainoftrustlab.attestor.core.attest.CredentialOffer;
import com.github.chainoftrustlab.attestor.core.attest.Progress;
import com.github.chainoftrustlab.attestor.core.attest.ProvenanceCredentials;
import com.github.chainoftrustlab.attestor.core.domain.CredentialType;
import java.time.Instant;

public enum SourceCommit {
    INSTANCE;

    public Progress.Issued run(Progress.RunFound found) {
        var started = found.started();
        var commit = started.context().config().commit();
        var reason = started.context().config().reason();
        var credentials = ProvenanceCredentials.INSTANCE;
        var type = reason.isEmpty() ? CredentialType.SOURCE_COMMITTED : CredentialType.SOURCE_REJECTED;
        var credential = reason.isEmpty()
                ? credentials.sourceCommitted(started.self(), found.run(), commit, Instant.now())
                : credentials.sourceRejected(started.self(), found.run(), commit, reason, Instant.now());

        return CredentialOffer.INSTANCE.run(started, type, found.run(), credential);
    }
}
