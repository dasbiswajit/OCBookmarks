package org.schabi.ocbookmarks.api.rest.exceptions;

/**
 * Created by the-scrabi on 14.05.17.
 */
public class PermissionException extends RequestException {
    PermissionException(Exception e) {
        super(e);
    }
}
