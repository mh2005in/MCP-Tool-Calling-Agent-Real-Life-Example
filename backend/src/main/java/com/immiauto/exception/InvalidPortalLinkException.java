package com.immiauto.exception;

/**
 * A party portal link that cannot be used. Unknown, expired, revoked and disabled links share one
 * message so the response never reveals which tokens exist. Mapped to 403 as a SecurityException.
 */
public class InvalidPortalLinkException extends SecurityException {

    public InvalidPortalLinkException() {
        super("This portal link is invalid or has expired");
    }
}
