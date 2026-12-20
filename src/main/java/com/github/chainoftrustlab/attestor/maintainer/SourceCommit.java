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
        var credential = ProvenanceCredentials.INSTANCE.sourceCommitted(started.self(), found.run(), commit, Instant.now());

        return CredentialOffer.INSTANCE.run(started, CredentialType.SOURCE_COMMITTED, found.run(), credential);
    }
}
